package com.bankelhazz.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bankelhazz.data.BoardData
import com.bankelhazz.engine.GameEngine
import com.bankelhazz.engine.MovePlan
import com.bankelhazz.model.CardDeckType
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
    val isDiceRolling: Boolean = false,
    val isAnimatingMove: Boolean = false,
    val isAiRunning: Boolean = false,
    val lastAiDebugNote: String = "",
    val isInGame: Boolean = false
)

/**
 * Owns all Bank El-Hazz game state, snappier step-by-step car movement animation,
 * auto-save persistence, and a rock-solid viewModelScope AI turn runner guarded by
 * a Mutex + Job with try/finally cleanup so AI turns never get cancelled or stuck.
 */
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
    private val aiMutex = Mutex()
    private var aiJob: Job? = null
    private var moveJob: Job? = null
    private var autoEndJob: Job? = null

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
        _uiState.update { it.copy(isDiceRolling = false, isAnimatingMove = false, isAiRunning = false) }
    }

    private fun commitGameState(newState: GameState, persist: Boolean = true) {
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

    // ==================== SESSION LIFECYCLE ====================

    fun startNewGame(configs: List<PlayerSetupConfig>, newSettings: GameSettings) {
        cancelActiveJobsAndResetFlags()
        lastConfigs = configs
        storage.saveSettings(newSettings)
        syncFeedbackSettings(newSettings)

        val fresh = GameEngine.createNewGame(configs, newSettings)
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
                PlayerSetupConfig(it.name, it.type, it.tokenStyle, it.isBot)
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

    fun onPayJailFine() {
        val st = _uiState.value.gameState ?: return
        if (st.currentPlayer.isBot) return
        sound.playCoin()
        haptics.tap()
        commitGameState(GameEngine.payJailFine(st))
        scheduleAutoEndTurnIfNeeded()
    }

    fun onUseJailPardon() {
        val st = _uiState.value.gameState ?: return
        if (st.currentPlayer.isBot) return
        sound.playCoin()
        haptics.important()
        commitGameState(GameEngine.useJailPardonCard(st))
        scheduleAutoEndTurnIfNeeded()
    }

    fun onHumanJailWaitOrRoll() {
        val ui = _uiState.value
        val st = ui.gameState ?: return
        if (ui.isAnimatingMove || ui.isDiceRolling || st.currentPlayer.isBot) return
        haptics.tap()
        val outcome = GameEngine.tryJailWaitOrRoll(st)
        val plan = outcome.movePlan
        if (plan != null && plan.steps.isNotEmpty()) {
            moveJob?.cancel()
            moveJob = viewModelScope.launch {
                animateMoveAndResolve(outcome.state, plan)
                scheduleAutoEndTurnIfNeeded()
            }
        } else {
            sound.playPenalty()
            commitGameState(outcome.state)
            scheduleAutoEndTurnIfNeeded()
        }
    }

    fun onSettleDebt() {
        val st = _uiState.value.gameState ?: return
        if (st.currentPlayer.isBot) return
        sound.playCoin()
        haptics.important()
        commitGameState(GameEngine.settlePendingDebt(st))
        scheduleAutoEndTurnIfNeeded()
    }

    fun onDeclareBankruptcy() {
        val st = _uiState.value.gameState ?: return
        if (st.currentPlayer.isBot) return
        sound.playPenalty()
        haptics.important()
        commitGameState(GameEngine.declareBankruptcy(st))
        scheduleAutoEndTurnIfNeeded()
    }

    fun onDismissInfoNotice() {
        val st = _uiState.value.gameState ?: return
        if (st.currentPlayer.isBot) return
        haptics.tap()
        commitGameState(GameEngine.dismissInfoNotice(st))
        scheduleAutoEndTurnIfNeeded()
    }

    /**
     * Automatically advances the turn after a human completes their tile action:
     * - Doubles in 2-Dice mode (not jailed): resets immediately to WAITING_FOR_ROLL for another roll.
     * - Otherwise: waits ~400ms smoothly, calls endTurn(), and triggers maybeRunAiTurn().
     */
    private fun scheduleAutoEndTurnIfNeeded() {
        val ui = _uiState.value
        val st = ui.gameState ?: return
        if (!ui.isInGame || st.winnerId != null || st.phase == TurnPhase.GAME_OVER) return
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

    fun onBuildCity(tileIndex: Int) {
        val st = _uiState.value.gameState ?: return
        if (st.currentPlayer.isBot) return
        sound.playBuild()
        haptics.important()
        commitGameState(GameEngine.buildOnCity(st, st.currentPlayer.id, tileIndex))
    }

    fun onSellBuilding(tileIndex: Int) {
        val st = _uiState.value.gameState ?: return
        if (st.currentPlayer.isBot) return
        sound.playCoin()
        commitGameState(GameEngine.sellBuilding(st, st.currentPlayer.id, tileIndex))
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

    fun onSellProperty(tileIndex: Int) {
        val st = _uiState.value.gameState ?: return
        if (st.currentPlayer.isBot) return
        sound.playPenalty()
        commitGameState(GameEngine.sellPropertyToBank(st, st.currentPlayer.id, tileIndex))
    }

    fun onModalClosed() {
        scheduleAutoEndTurnIfNeeded()
    }

    // ==================== SNAPPY STEP-BY-STEP MOVEMENT ====================

    /**
     * Animates dice roll + snappy tile-to-tile car movement (~180ms glide + ~30ms pause per tile)
     * followed by ~200ms post-landing pause before resolving the tile & opening modals.
     */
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

            // Brief ~200ms pause so the player clearly sees where the car stopped
            delay(POST_LANDING_PAUSE_MS)

            val resolved = GameEngine.resolveLanding(cur, passedStart = plan.passedStart)
            commitGameState(resolved, persist = true)

            when (resolved.pendingAction) {
                is PendingAction.CardDrawn, PendingAction.ChooseCardDeck -> sound.playCard()
                is PendingAction.DebtResolution -> {
                    sound.playPenalty()
                    haptics.important()
                }
                else -> Unit
            }
            resolved
        } finally {
            _uiState.update { it.copy(isDiceRolling = false, isAnimatingMove = false) }
        }
    }

    // ==================== VIEWMODELSCOPE AI TURN RUNNER ====================

    /**
     * Directly triggers the automated AI turn loop inside viewModelScope whenever
     * it is an AI player's turn. Guarded by aiJob + aiMutex with try/finally cleanup
     * so AI turns survive UI recompositions and never freeze or wait for human taps.
     */
    fun maybeRunAiTurn() {
        val ui = _uiState.value
        val st = ui.gameState
        if (st == null) {
            _uiState.update { it.copy(lastAiDebugNote = "skip:nullState") }
            return
        }
        if (!ui.isInGame || st.winnerId != null || st.phase == TurnPhase.GAME_OVER) {
            _uiState.update { it.copy(lastAiDebugNote = "skip:notInGameOrOver") }
            return
        }
        if (!st.currentPlayer.isBot) {
            _uiState.update { it.copy(lastAiDebugNote = "humanTurn") }
            return
        }
        if (aiJob?.isActive == true) {
            _uiState.update { it.copy(lastAiDebugNote = "skip:aiJobActive") }
            return
        }

        _uiState.update { it.copy(isAiRunning = true, lastAiDebugNote = "aiLaunching") }

        aiJob = viewModelScope.launch {
            aiMutex.withLock {
                try {
                    _uiState.update {
                        it.copy(
                            isDiceRolling = false,
                            isAnimatingMove = false,
                            isAiRunning = true,
                            lastAiDebugNote = "aiLoopStart"
                        )
                    }

                    var lastProcessedTurnKey = -1
                    var guardSteps = 0

                    while (guardSteps < 80) {
                        guardSteps++
                        val curUi = _uiState.value
                        val cur = curUi.gameState ?: break
                        if (!curUi.isInGame || cur.winnerId != null || cur.phase == TurnPhase.GAME_OVER) break
                        if (!cur.currentPlayer.isBot) break

                        // Pause briefly at the start of each new AI turn / extra turn so user sees turn switch
                        val turnKey = cur.currentPlayerIndex * 100_000 + cur.turnCounter
                        if (turnKey != lastProcessedTurnKey) {
                            lastProcessedTurnKey = turnKey
                            delay(AI_TURN_START_DELAY_MS)
                        }

                        val latest = _uiState.value.gameState ?: break
                        if (!_uiState.value.isInGame || latest.winnerId != null || !latest.currentPlayer.isBot) break

                        val player = latest.currentPlayer

                        when (val pending = latest.pendingAction) {
                            PendingAction.JailOptions -> {
                                when {
                                    player.jailPardonCards > 0 -> {
                                        sound.playCoin()
                                        commitGameState(GameEngine.useJailPardonCard(latest))
                                        delay(350L)
                                    }
                                    player.cash >= BoardData.JAIL_FINE -> {
                                        sound.playCoin()
                                        commitGameState(GameEngine.payJailFine(latest))
                                        delay(350L)
                                    }
                                    else -> {
                                        val outcome = GameEngine.tryJailWaitOrRoll(latest)
                                        val plan = outcome.movePlan
                                        if (plan != null && plan.steps.isNotEmpty()) {
                                            animateMoveAndResolve(outcome.state, plan)
                                        } else {
                                            sound.playPenalty()
                                            commitGameState(outcome.state)
                                            delay(400L)
                                        }
                                    }
                                }
                            }

                            is PendingAction.BuyProperty -> {
                                delay(350L)
                                if (GameEngine.shouldAiBuyProperty(latest, pending.tileIndex)) {
                                    sound.playCoin()
                                    commitGameState(GameEngine.buyPendingProperty(latest))
                                } else {
                                    commitGameState(GameEngine.skipPendingProperty(latest))
                                }
                                delay(300L)
                            }

                            PendingAction.ChooseCardDeck -> {
                                delay(350L)
                                sound.playCard()
                                commitGameState(GameEngine.chooseCardDeck(latest, CardDeckType.LUCK))
                            }

                            is PendingAction.CardDrawn -> {
                                // Show readable card dialog briefly, apply effect, and auto-dismiss
                                delay(AI_CARD_READ_DELAY_MS)
                                val prevPos = player.position
                                val afterCard = GameEngine.executePendingCard(latest)
                                commitGameState(afterCard)
                                val newPos = afterCard.players.firstOrNull { it.id == player.id }?.position ?: prevPos
                                if (newPos != prevPos) {
                                    sound.playStep()
                                    delay(350L)
                                } else {
                                    delay(250L)
                                }
                            }

                            is PendingAction.InfoNotice -> {
                                delay(750L)
                                commitGameState(GameEngine.dismissInfoNotice(latest))
                                delay(200L)
                            }

                            is PendingAction.DebtResolution -> {
                                delay(400L)
                                sound.playPenalty()
                                commitGameState(GameEngine.resolveAiDebt(latest))
                                delay(300L)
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
                                        delay(320L)
                                        val managed = GameEngine.performAiPostActionManagement(latest)
                                        if (managed != latest) {
                                            sound.playBuild()
                                            commitGameState(managed)
                                            delay(320L)
                                        }
                                        val ended = GameEngine.endTurn(managed)
                                        commitGameState(ended)
                                        // Loop continues automatically if AI got doubles OR next player is also AI!
                                    }

                                    TurnPhase.MOVING, TurnPhase.RESOLVING_TILE -> {
                                        commitGameState(latest.copy(phase = TurnPhase.POST_ACTION))
                                    }

                                    TurnPhase.GAME_OVER -> break
                                }
                            }
                        }
                    }
                    _uiState.update { it.copy(lastAiDebugNote = "aiDone:$guardSteps") }
                } catch (ce: CancellationException) {
                    _uiState.update { it.copy(lastAiDebugNote = "aiCancelled") }
                    throw ce
                } catch (t: Throwable) {
                    _uiState.update {
                        it.copy(lastAiDebugNote = "ERR:${t::class.simpleName}:${t.message?.take(28)}")
                    }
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
        const val DICE_ROLL_MS = 320L
        const val STEP_GLIDE_MS = 180L
        const val STEP_PAUSE_MS = 30L
        const val POST_LANDING_PAUSE_MS = 200L
        const val AUTO_END_TURN_DELAY_MS = 400L
        const val AI_TURN_START_DELAY_MS = 550L
        const val AI_CARD_READ_DELAY_MS = 1350L
    }
}
