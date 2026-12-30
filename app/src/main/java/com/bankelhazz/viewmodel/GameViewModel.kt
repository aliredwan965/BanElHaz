package com.bankelhazz.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bankelhazz.engine.GameEngine
import com.bankelhazz.engine.MovePlan
import com.bankelhazz.model.BuildingTier
import com.bankelhazz.model.CardDeckType
import com.bankelhazz.model.CashPaymentBreakdown
import com.bankelhazz.model.GameSettings
import com.bankelhazz.model.GameState
import com.bankelhazz.model.PendingAction
import com.bankelhazz.model.PlayerSetupConfig
import com.bankelhazz.model.TurnPhase
import com.bankelhazz.util.HapticsManager
import com.bankelhazz.util.LocalStorage
import com.bankelhazz.util.SoundManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class GameUiState(
    val gameState: GameState? = null,
    val settings: GameSettings = GameSettings(),
    val savedGamePreview: GameState? = null,
    val activePaymentBanner: CashPaymentBreakdown? = null,
    val isDiceRolling: Boolean = false,
    val isAnimatingMove: Boolean = false,
    val isAiRunning: Boolean = false,
    val isInGame: Boolean = false
)

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val storage = LocalStorage(application)
    val sound = SoundManager()
    val haptics = HapticsManager(application)

    private val _uiState = MutableStateFlow(
        GameUiState(
            settings = storage.loadSettings(),
            savedGamePreview = storage.loadGame()
        )
    )
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var lastConfigs: List<PlayerSetupConfig> = emptyList()
    private var lastShownPaymentId: Long = -1L
    private val aiMutex = Mutex()
    private var aiJob: Job? = null
    private var moveJob: Job? = null
    private var autoEndJob: Job? = null
    private var paymentBannerJob: Job? = null

    init {
        syncFeedbackSettings(_uiState.value.settings)
    }

    private fun syncFeedbackSettings(settings: GameSettings) {
        sound.enabled = settings.soundEnabled
        haptics.enabled = settings.hapticsEnabled
    }

    private fun cancelActiveJobsAndResetFlags() {
        aiJob?.cancel()
        aiJob = null
        moveJob?.cancel()
        moveJob = null
        autoEndJob?.cancel()
        autoEndJob = null
        paymentBannerJob?.cancel()
        paymentBannerJob = null
        _uiState.update {
            it.copy(
                isDiceRolling = false,
                isAnimatingMove = false,
                isAiRunning = false,
                activePaymentBanner = null
            )
        }
    }

    private fun commitGameState(newState: GameState, persist: Boolean = true) {
        val payment = newState.lastPayment
        if (payment != null && payment.id != lastShownPaymentId) {
            lastShownPaymentId = payment.id
            showPaymentBanner(payment)
        }
        _uiState.update {
            it.copy(
                gameState = newState,
                savedGamePreview = if (persist) newState else it.savedGamePreview
            )
        }
        if (persist) {
            storage.saveGame(newState)
        }
        if (newState.winnerId != null) {
            sound.playVictory()
            haptics.important()
        }
    }

    private fun showPaymentBanner(payment: CashPaymentBreakdown) {
        paymentBannerJob?.cancel()
        _uiState.update { it.copy(activePaymentBanner = payment) }
        paymentBannerJob = viewModelScope.launch {
            delay(PAYMENT_BANNER_MS)
            _uiState.update { cur ->
                if (cur.activePaymentBanner?.id == payment.id) cur.copy(activePaymentBanner = null) else cur
            }
        }
    }

    // ==================== SESSION LIFECYCLE ====================

    fun startNewGame(configs: List<PlayerSetupConfig>, newSettings: GameSettings) {
        cancelActiveJobsAndResetFlags()
        lastConfigs = configs
        storage.saveSettings(newSettings)
        syncFeedbackSettings(newSettings)

        val fresh = GameEngine.createNewGame(configs, newSettings, skipStartingWheel = false)
        storage.saveGame(fresh)
        _uiState.update {
            it.copy(
                gameState = fresh,
                settings = newSettings,
                savedGamePreview = fresh,
                isDiceRolling = false,
                isAnimatingMove = false,
                isInGame = true
            )
        }
    }

    fun onStartingWheelFinished(selectedPlayerIndex: Int) {
        val st = _uiState.value.gameState ?: return
        if (st.phase != TurnPhase.STARTING_WHEEL) return
        sound.playCoin()
        haptics.important()
        val ready = GameEngine.selectStartingPlayer(st, selectedPlayerIndex)
        commitGameState(ready)
        maybeRunAiTurn()
    }

    fun resumeSavedGame(): Boolean {
        cancelActiveJobsAndResetFlags()
        val loaded = storage.loadGame() ?: return false
        val prepared = GameEngine.prepareTurn(loaded)
        syncFeedbackSettings(prepared.settings)
        storage.saveGame(prepared)
        _uiState.update {
            it.copy(
                gameState = prepared,
                settings = prepared.settings,
                savedGamePreview = prepared,
                isDiceRolling = false,
                isAnimatingMove = false,
                isInGame = true
            )
        }
        scheduleAutoEndTurnIfNeeded()
        return true
    }

    fun replayCurrentMatch() {
        val current = _uiState.value.gameState ?: return
        val configs = lastConfigs.ifEmpty {
            current.players.map {
                PlayerSetupConfig(it.name, it.type, it.tokenStyle, it.avatar, it.isBot)
            }
        }
        startNewGame(configs, current.settings)
    }

    fun exitToMainMenu(clearSave: Boolean = false) {
        val current = _uiState.value.gameState
        cancelActiveJobsAndResetFlags()
        if (clearSave) {
            storage.clearSavedGame()
            _uiState.update { it.copy(savedGamePreview = null, isInGame = false) }
        } else {
            if (current != null) {
                storage.saveGame(current)
            }
            _uiState.update { it.copy(savedGamePreview = current ?: it.savedGamePreview, isInGame = false) }
        }
    }

    fun updateSettings(updated: GameSettings) {
        storage.saveSettings(updated)
        syncFeedbackSettings(updated)
        _uiState.update { cur ->
            val updatedGame = cur.gameState?.copy(settings = updated)
            if (updatedGame != null) {
                storage.saveGame(updatedGame)
            }
            cur.copy(
                settings = updated,
                gameState = updatedGame,
                savedGamePreview = updatedGame ?: cur.savedGamePreview
            )
        }
    }

    // ==================== HUMAN ACTIONS ====================

    fun onHumanRollDice() {
        val ui = _uiState.value
        val st = ui.gameState ?: return
        if (!ui.isInGame || ui.isAnimatingMove || ui.isDiceRolling || st.currentPlayer.isBot) return
        if (st.phase != TurnPhase.WAITING_FOR_ROLL || st.pendingAction != PendingAction.None) return

        autoEndJob?.cancel()
        haptics.tap()
        val outcome = GameEngine.rollDice(st)
        val plan = outcome.movePlan
        if (plan == null) {
            commitGameState(outcome.state)
            scheduleAutoEndTurnIfNeeded()
            return
        }
        if (plan.sentToJailForTriples) {
            sound.playPenalty()
            haptics.important()
            commitGameState(outcome.state)
            scheduleAutoEndTurnIfNeeded()
        } else {
            moveJob?.cancel()
            moveJob = viewModelScope.launch {
                animateMoveAndResolve(outcome.state, plan)
                scheduleAutoEndTurnIfNeeded()
            }
        }
    }

    fun onBuyPendingProperty() {
        val st = _uiState.value.gameState ?: return
        if (st.currentPlayer.isBot) return
        sound.playCoin()
        haptics.important()
        commitGameState(GameEngine.buyPendingProperty(st))
        scheduleAutoEndTurnIfNeeded()
    }

    fun onSkipPendingProperty() {
        val st = _uiState.value.gameState ?: return
        if (st.currentPlayer.isBot) return
        haptics.tap()
        commitGameState(GameEngine.skipPendingProperty(st))
        scheduleAutoEndTurnIfNeeded()
    }

    fun onBuyClubMembership() {
        val st = _uiState.value.gameState ?: return
        if (st.currentPlayer.isBot) return
        sound.playCoin()
        haptics.important()
        commitGameState(GameEngine.buyClubMembership(st))
        scheduleAutoEndTurnIfNeeded()
    }

    fun onPayClubEntryFee() {
        val st = _uiState.value.gameState ?: return
        if (st.currentPlayer.isBot) return
        haptics.tap()
        commitGameState(GameEngine.payClubEntryFee(st))
        scheduleAutoEndTurnIfNeeded()
    }

    fun onChooseCardDeck(deck: CardDeckType) {
        val st = _uiState.value.gameState ?: return
        if (st.currentPlayer.isBot) return
        sound.playCard()
        haptics.tap()
        commitGameState(GameEngine.chooseCardDeck(st, deck))
        scheduleAutoEndTurnIfNeeded()
    }

    fun onExecutePendingCard() {
        val st = _uiState.value.gameState ?: return
        if (st.currentPlayer.isBot) return
        haptics.tap()
        commitGameState(GameEngine.executePendingCard(st))
        scheduleAutoEndTurnIfNeeded()
    }

    fun onDismissInfoNotice() {
        val st = _uiState.value.gameState ?: return
        if (st.currentPlayer.isBot) return
        haptics.tap()
        commitGameState(GameEngine.dismissInfoNotice(st))
        scheduleAutoEndTurnIfNeeded()
    }

    // ==================== BUILDING, MORTGAGE, DIRECT SALE & SECRET AUCTION ====================

    fun onBuildOrUpgradeCity(tileIndex: Int, targetTier: BuildingTier) {
        val st = _uiState.value.gameState ?: return
        if (st.currentPlayer.isBot) return
        sound.playBuild()
        haptics.important()
        commitGameState(GameEngine.buildOrUpgradeCity(st, st.currentPlayer.id, tileIndex, targetTier))
    }

    fun onReturnBuilding(tileIndex: Int) {
        val st = _uiState.value.gameState ?: return
        if (st.currentPlayer.isBot) return
        sound.playCoin()
        commitGameState(GameEngine.returnBuildingToBank(st, st.currentPlayer.id, tileIndex))
    }

    fun onMortgage(tileIndex: Int) {
        val st = _uiState.value.gameState ?: return
        if (st.currentPlayer.isBot) return
        sound.playCoin()
        commitGameState(GameEngine.mortgageProperty(st, st.currentPlayer.id, tileIndex))
    }

    fun onUnmortgage(tileIndex: Int) {
        val st = _uiState.value.gameState ?: return
        if (st.currentPlayer.isBot) return
        sound.playCoin()
        commitGameState(GameEngine.unmortgageProperty(st, st.currentPlayer.id, tileIndex))
    }

    fun onProposeDirectSale(tileIndex: Int, buyerId: Int, price: Int) {
        val st = _uiState.value.gameState ?: return
        if (st.currentPlayer.isBot) return
        haptics.tap()
        commitGameState(GameEngine.proposeDirectSale(st, st.currentPlayer.id, tileIndex, buyerId, price))
    }

    fun onAcceptDirectSale() {
        val st = _uiState.value.gameState ?: return
        sound.playCoin()
        haptics.important()
        commitGameState(GameEngine.acceptDirectSale(st))
    }

    fun onDeclineDirectSale() {
        val st = _uiState.value.gameState ?: return
        haptics.tap()
        commitGameState(GameEngine.declineDirectSale(st))
    }

    fun onStartSecretAuction(tileIndex: Int) {
        val st = _uiState.value.gameState ?: return
        if (st.currentPlayer.isBot) return
        haptics.important()
        commitGameState(GameEngine.startSecretAuction(st, st.currentPlayer.id, tileIndex))
    }

    fun onSubmitHumanAuctionBid(bidderId: Int, bidAmount: Int) {
        val st = _uiState.value.gameState ?: return
        haptics.tap()
        commitGameState(GameEngine.submitHumanAuctionBid(st, bidderId, bidAmount))
    }

    fun onAcceptAuctionBid(winningBidderId: Int) {
        val st = _uiState.value.gameState ?: return
        sound.playCoin()
        haptics.important()
        commitGameState(GameEngine.acceptAuctionBid(st, winningBidderId))
    }

    fun onCancelAuction() {
        val st = _uiState.value.gameState ?: return
        haptics.tap()
        commitGameState(GameEngine.cancelAuction(st))
    }

    fun onModalClosed() {
        scheduleAutoEndTurnIfNeeded()
    }

    // ==================== AUTO-END TURN ====================

    private fun scheduleAutoEndTurnIfNeeded() {
        val ui = _uiState.value
        val st = ui.gameState ?: return
        if (!ui.isInGame || st.winnerId != null || st.phase == TurnPhase.GAME_OVER || st.phase == TurnPhase.STARTING_WHEEL) return
        if (st.currentPlayer.isBot) {
            maybeRunAiTurn()
            return
        }
        if (st.phase != TurnPhase.POST_ACTION || st.pendingAction != PendingAction.None) return

        autoEndJob?.cancel()
        autoEndJob = viewModelScope.launch {
            val current = _uiState.value.gameState ?: return@launch
            if (!_uiState.value.isInGame || current.winnerId != null || current.currentPlayer.isBot) return@launch
            if (current.phase != TurnPhase.POST_ACTION || current.pendingAction != PendingAction.None) return@launch

            val isDoublesExtra = current.hasExtraTurn && !current.currentPlayer.inJail && !current.currentPlayer.isBankrupt
            if (!isDoublesExtra) {
                delay(AUTO_END_TURN_DELAY_MS)
            }

            val latest = _uiState.value.gameState ?: return@launch
            if (!_uiState.value.isInGame || latest.winnerId != null || latest.currentPlayer.isBot) return@launch
            if (latest.phase != TurnPhase.POST_ACTION || latest.pendingAction != PendingAction.None) return@launch

            val next = GameEngine.endTurn(latest)
            commitGameState(next)
            maybeRunAiTurn()
        }
    }

    // ==================== SNAPPY STEP-BY-STEP MOVEMENT ====================

    private suspend fun animateMoveAndResolve(baseState: GameState, plan: MovePlan): GameState {
        _uiState.update { it.copy(isDiceRolling = true, isAnimatingMove = true) }
        return try {
            sound.playDiceRoll()
            haptics.dice()
            delay(DICE_ROLL_MS)
            _uiState.update { it.copy(isDiceRolling = false) }

            var cur = baseState
            commitGameState(cur, persist = false)

            for (stepTileIndex in plan.steps) {
                cur = GameEngine.stepPlayerToken(cur, stepTileIndex)
                commitGameState(cur, persist = false)
                sound.playStep()
                haptics.step()
                delay(STEP_GLIDE_MS + STEP_PAUSE_MS)
            }

            delay(POST_LANDING_PAUSE_MS)

            val resolved = GameEngine.resolveLanding(cur, passedStart = plan.passedStart)
            commitGameState(resolved, persist = true)

            when (resolved.pendingAction) {
                is PendingAction.CardDrawn, PendingAction.ChooseCardDeck -> sound.playCard()
                else -> Unit
            }
            resolved
        } finally {
            _uiState.update { it.copy(isDiceRolling = false, isAnimatingMove = false) }
        }
    }

    // ==================== VIEWMODELSCOPE AI TURN RUNNER ====================

    fun maybeRunAiTurn() {
        val ui = _uiState.value
        val st = ui.gameState ?: return
        if (!ui.isInGame || st.winnerId != null || st.phase == TurnPhase.GAME_OVER || st.phase == TurnPhase.STARTING_WHEEL) return
        if (!st.currentPlayer.isBot) return
        if (aiJob?.isActive == true) return

        _uiState.update { it.copy(isAiRunning = true) }

        aiJob = viewModelScope.launch {
            aiMutex.withLock {
                try {
                    _uiState.update { it.copy(isDiceRolling = false, isAnimatingMove = false, isAiRunning = true) }

                    var lastProcessedTurnKey = -1
                    var guardSteps = 0

                    while (guardSteps < 80) {
                        guardSteps++
                        val curUi = _uiState.value
                        val cur = curUi.gameState ?: break
                        if (!curUi.isInGame || cur.winnerId != null || cur.phase == TurnPhase.GAME_OVER || cur.phase == TurnPhase.STARTING_WHEEL) break
                        if (!cur.currentPlayer.isBot) break

                        val turnKey = cur.currentPlayerIndex * 100_000 + cur.turnCounter
                        if (turnKey != lastProcessedTurnKey) {
                            lastProcessedTurnKey = turnKey
                            delay(AI_TURN_START_DELAY_MS)
                        }

                        val latest = _uiState.value.gameState ?: break
                        if (!_uiState.value.isInGame || latest.winnerId != null || !latest.currentPlayer.isBot) break

                        val player = latest.currentPlayer

                        when (val pending = latest.pendingAction) {
                            is PendingAction.BuyProperty -> {
                                delay(350L)
                                if (GameEngine.shouldAiBuyProperty(latest, pending.tileIndex)) {
                                    sound.playCoin()
                                    commitGameState(GameEngine.buyPendingProperty(latest))
                                } else {
                                    commitGameState(GameEngine.skipPendingProperty(latest))
                                }
                                delay(280L)
                            }

                            PendingAction.ClubMembershipOffer -> {
                                delay(350L)
                                if (GameEngine.shouldAiBuyClubMembership(latest)) {
                                    sound.playCoin()
                                    commitGameState(GameEngine.buyClubMembership(latest))
                                } else {
                                    commitGameState(GameEngine.payClubEntryFee(latest))
                                }
                                delay(280L)
                            }

                            PendingAction.ChooseCardDeck -> {
                                delay(350L)
                                sound.playCard()
                                commitGameState(GameEngine.chooseCardDeck(latest, CardDeckType.LUCK))
                            }

                            is PendingAction.CardDrawn -> {
                                delay(AI_CARD_READ_DELAY_MS)
                                val prevPos = player.position
                                val afterCard = GameEngine.executePendingCard(latest)
                                commitGameState(afterCard)
                                val newPos = afterCard.players.firstOrNull { it.id == player.id }?.position ?: prevPos
                                if (newPos != prevPos) {
                                    sound.playStep()
                                    delay(350L)
                                } else {
                                    delay(220L)
                                }
                            }

                            is PendingAction.InfoNotice -> {
                                delay(750L)
                                commitGameState(GameEngine.dismissInfoNotice(latest))
                                delay(200L)
                            }

                            is PendingAction.DirectSaleOffer, is PendingAction.SecretAuction -> {
                                // Human trade modals pause AI until resolved
                                break
                            }

                            is PendingAction.GameOver -> break

                            PendingAction.None -> {
                                when (latest.phase) {
                                    TurnPhase.WAITING_FOR_ROLL -> {
                                        val outcome = GameEngine.rollDice(latest)
                                        val plan = outcome.movePlan
                                        if (plan == null) {
                                            commitGameState(outcome.state)
                                            delay(300L)
                                        } else if (plan.sentToJailForTriples) {
                                            sound.playPenalty()
                                            haptics.important()
                                            commitGameState(outcome.state)
                                            delay(450L)
                                        } else {
                                            animateMoveAndResolve(outcome.state, plan)
                                        }
                                    }

                                    TurnPhase.POST_ACTION -> {
                                        delay(300L)
                                        val managed = GameEngine.performAiPostActionManagement(latest)
                                        if (managed != latest) {
                                            sound.playBuild()
                                            commitGameState(managed)
                                            delay(300L)
                                        }
                                        val ended = GameEngine.endTurn(managed)
                                        commitGameState(ended)
                                    }

                                    TurnPhase.MOVING, TurnPhase.RESOLVING_TILE -> {
                                        commitGameState(latest.copy(phase = TurnPhase.POST_ACTION))
                                    }

                                    TurnPhase.STARTING_WHEEL, TurnPhase.GAME_OVER -> break
                                }
                            }
                        }
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } finally {
                    _uiState.update {
                        it.copy(
                            isDiceRolling = false,
                            isAnimatingMove = false,
                            isAiRunning = false
                        )
                    }
                }
            }
        }
    }

    companion object {
        const val DICE_ROLL_MS = 300L
        const val STEP_GLIDE_MS = 180L
        const val STEP_PAUSE_MS = 30L
        const val POST_LANDING_PAUSE_MS = 200L
        const val AUTO_END_TURN_DELAY_MS = 400L
        const val AI_TURN_START_DELAY_MS = 500L
        const val AI_CARD_READ_DELAY_MS = 1300L
        const val PAYMENT_BANNER_MS = 2000L
    }
}
