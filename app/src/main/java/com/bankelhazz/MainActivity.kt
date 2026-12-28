package com.bankelhazz

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.bankelhazz.data.BoardData
import com.bankelhazz.engine.GameEngine
import com.bankelhazz.engine.MovePlan
import com.bankelhazz.model.CardDeckType
import com.bankelhazz.model.GameSettings
import com.bankelhazz.model.GameState
import com.bankelhazz.model.PendingAction
import com.bankelhazz.model.PlayerSetupConfig
import com.bankelhazz.model.Tile
import com.bankelhazz.model.TurnPhase
import com.bankelhazz.ui.BuyPropertyModal
import com.bankelhazz.ui.CardDrawnModal
import com.bankelhazz.ui.ChooseCardDeckModal
import com.bankelhazz.ui.DebtResolutionModal
import com.bankelhazz.ui.GameBoardScreen
import com.bankelhazz.ui.GameOverModal
import com.bankelhazz.ui.InfoNoticeModal
import com.bankelhazz.ui.JailOptionsModal
import com.bankelhazz.ui.MainMenuScreen
import com.bankelhazz.ui.ManagePropertiesModal
import com.bankelhazz.ui.PropertyDeedModal
import com.bankelhazz.ui.RulesDialog
import com.bankelhazz.ui.SettingsDialog
import com.bankelhazz.ui.SetupScreen
import com.bankelhazz.ui.theme.BankColors
import com.bankelhazz.ui.theme.BankElHazzTheme
import com.bankelhazz.util.HapticsManager
import com.bankelhazz.util.LocalStorage
import com.bankelhazz.util.SoundManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class AppScreen { MENU, SETUP, GAME }

private const val STEP_GLIDE_MS = 420L
private const val STEP_PAUSE_MS = 120L
private const val POST_LANDING_PAUSE_MS = 500L
private const val AI_TURN_START_DELAY_MS = 700L
private const val AI_CARD_READ_DELAY_MS = 1500L

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Immersive fullscreen landscape tabletop presentation
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        setContent {
            BankElHazzTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = BankColors.Background
                    ) {
                        BankElHazzApp()
                    }
                }
            }
        }
    }
}

@Composable
private fun BankElHazzApp() {
    val context = LocalContext.current
    val storage = remember { LocalStorage(context) }
    val sound = remember { SoundManager() }
    val haptics = remember { HapticsManager(context) }
    val scope = rememberCoroutineScope()

    var currentScreen by remember { mutableStateOf(AppScreen.MENU) }
    var settings by remember { mutableStateOf(storage.loadSettings()) }
    var savedGamePreview by remember { mutableStateOf(storage.loadGame()) }
    var gameState by remember { mutableStateOf<GameState?>(null) }
    var lastConfigs by remember { mutableStateOf<List<PlayerSetupConfig>>(emptyList()) }

    var isDiceRolling by remember { mutableStateOf(false) }
    var isAnimatingMove by remember { mutableStateOf(false) }
    var inspectedTile by remember { mutableStateOf<Tile?>(null) }
    var showManageAssets by remember { mutableStateOf(false) }
    var showRules by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

    fun resetTransientUiFlags() {
        isDiceRolling = false
        isAnimatingMove = false
        inspectedTile = null
        showManageAssets = false
    }

    // Sync audio & haptics settings
    LaunchedEffect(settings.soundEnabled, settings.hapticsEnabled) {
        sound.enabled = settings.soundEnabled
        haptics.enabled = settings.hapticsEnabled
    }

    // Auto-save whenever gameState updates outside step animation
    LaunchedEffect(gameState, isAnimatingMove) {
        val st = gameState
        if (st != null && !isAnimatingMove && currentScreen == AppScreen.GAME) {
            storage.saveGame(st)
            savedGamePreview = st
            if (st.winnerId != null) {
                sound.playVictory()
                haptics.important()
            }
        }
    }

    /**
     * Smooth, slower step-by-step car movement coroutine (~420ms glide + ~120ms pause per tile,
     * followed by ~500ms landing pause before opening any Buy/Rent/Card modal).
     * Always resets isDiceRolling & isAnimatingMove in finally so turns can never stall.
     */
    suspend fun animateMoveAndResolve(baseState: GameState, plan: MovePlan): GameState {
        isDiceRolling = true
        isAnimatingMove = true
        return try {
            sound.playDiceRoll()
            haptics.dice()
            delay(420L)
            isDiceRolling = false

            var cur = baseState
            gameState = cur

            for (stepTileIndex in plan.steps) {
                cur = GameEngine.stepPlayerToken(cur, stepTileIndex)
                gameState = cur
                sound.playStep()
                haptics.step()
                delay(STEP_GLIDE_MS + STEP_PAUSE_MS)
            }

            // Brief pause so players clearly see where the car stopped before modals appear
            delay(POST_LANDING_PAUSE_MS)

            val resolved = GameEngine.resolveLanding(cur, passedStart = plan.passedStart)
            gameState = resolved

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
            isDiceRolling = false
            isAnimatingMove = false
        }
    }

    fun triggerHumanRoll() {
        val st = gameState ?: return
        if (isAnimatingMove || isDiceRolling || st.currentPlayer.isBot) return
        val outcome = GameEngine.rollDice(st)
        val plan = outcome.movePlan
        if (plan == null) {
            gameState = outcome.state
            return
        }
        if (plan.sentToJailForTriples) {
            sound.playPenalty()
            haptics.important()
            gameState = outcome.state
        } else {
            scope.launch {
                animateMoveAndResolve(outcome.state, plan)
            }
        }
    }

    fun triggerHumanJailWaitOrRoll() {
        val st = gameState ?: return
        if (isAnimatingMove || isDiceRolling || st.currentPlayer.isBot) return
        val outcome = GameEngine.tryJailWaitOrRoll(st)
        val plan = outcome.movePlan
        if (plan != null && plan.steps.isNotEmpty()) {
            scope.launch {
                animateMoveAndResolve(outcome.state, plan)
            }
        } else {
            sound.playPenalty()
            gameState = outcome.state
        }
    }

    // ==================== RELIABLE AUTOMATED AI TURN LOOP ====================
    // Keyed on (currentScreen, currentPlayerIndex, turnCounter) so every AI turn,
    // AI extra-turn (doubles), and AI -> AI transition is guaranteed to execute
    // from start to end without waiting for any human tap or getting silently dropped.
    LaunchedEffect(
        currentScreen,
        gameState?.currentPlayerIndex,
        gameState?.turnCounter
    ) {
        if (currentScreen != AppScreen.GAME) return@LaunchedEffect
        val initial = gameState ?: return@LaunchedEffect
        if (initial.winnerId != null || !initial.currentPlayer.isBot) return@LaunchedEffect

        val aiPlayerIndex = initial.currentPlayerIndex
        val aiTurnCounter = initial.turnCounter

        // Clear any stray modal/flags and pause ~700ms so user clearly sees turn switch
        isDiceRolling = false
        isAnimatingMove = false
        delay(AI_TURN_START_DELAY_MS)

        var safetySteps = 0
        while (safetySteps < 30) {
            safetySteps++
            val st = gameState ?: break
            if (currentScreen != AppScreen.GAME) break
            if (st.winnerId != null || st.phase == TurnPhase.GAME_OVER) break
            if (st.currentPlayerIndex != aiPlayerIndex || st.turnCounter != aiTurnCounter) break
            if (!st.currentPlayer.isBot) break

            val player = st.currentPlayer

            when (val pending = st.pendingAction) {
                PendingAction.JailOptions -> {
                    when {
                        player.jailPardonCards > 0 -> {
                            sound.playCoin()
                            gameState = GameEngine.useJailPardonCard(st)
                            delay(500L)
                        }
                        player.cash >= BoardData.JAIL_FINE -> {
                            sound.playCoin()
                            gameState = GameEngine.payJailFine(st)
                            delay(500L)
                        }
                        else -> {
                            val outcome = GameEngine.tryJailWaitOrRoll(st)
                            val plan = outcome.movePlan
                            if (plan != null && plan.steps.isNotEmpty()) {
                                animateMoveAndResolve(outcome.state, plan)
                            } else {
                                sound.playPenalty()
                                gameState = outcome.state
                                delay(550L)
                            }
                        }
                    }
                }

                is PendingAction.BuyProperty -> {
                    delay(450L)
                    if (GameEngine.shouldAiBuyProperty(st, pending.tileIndex)) {
                        sound.playCoin()
                        gameState = GameEngine.buyPendingProperty(st)
                    } else {
                        gameState = GameEngine.skipPendingProperty(st)
                    }
                    delay(400L)
                }

                PendingAction.ChooseCardDeck -> {
                    delay(500L)
                    sound.playCard()
                    gameState = GameEngine.chooseCardDeck(st, CardDeckType.LUCK)
                }

                is PendingAction.CardDrawn -> {
                    // Display the drawn card clearly (~1.5s) then apply & auto-dismiss
                    delay(AI_CARD_READ_DELAY_MS)
                    val prevPos = player.position
                    val afterCard = GameEngine.executePendingCard(st)
                    gameState = afterCard
                    val newPos = afterCard.players.firstOrNull { it.id == player.id }?.position ?: prevPos
                    if (newPos != prevPos) {
                        sound.playStep()
                        delay(550L)
                    } else {
                        delay(350L)
                    }
                }

                is PendingAction.InfoNotice -> {
                    delay(900L)
                    gameState = GameEngine.dismissInfoNotice(st)
                    delay(250L)
                }

                is PendingAction.DebtResolution -> {
                    delay(550L)
                    sound.playPenalty()
                    gameState = GameEngine.resolveAiDebt(st)
                    delay(450L)
                }

                is PendingAction.GameOver -> break

                PendingAction.None -> {
                    when (st.phase) {
                        TurnPhase.WAITING_FOR_ROLL -> {
                            val outcome = GameEngine.rollDice(st)
                            val plan = outcome.movePlan
                            if (plan == null) {
                                gameState = outcome.state
                                delay(400L)
                            } else if (plan.sentToJailForTriples) {
                                sound.playPenalty()
                                haptics.important()
                                gameState = outcome.state
                                delay(600L)
                            } else {
                                animateMoveAndResolve(outcome.state, plan)
                            }
                        }

                        TurnPhase.POST_ACTION -> {
                            delay(480L)
                            val managed = GameEngine.performAiPostActionManagement(st)
                            if (managed != st) {
                                sound.playBuild()
                                gameState = managed
                                delay(450L)
                            }
                            gameState = GameEngine.endTurn(managed)
                            // Turn finished (or extra turn incremented turnCounter) -> exit loop
                            break
                        }

                        TurnPhase.MOVING, TurnPhase.RESOLVING_TILE -> {
                            // Safety recovery so AI can never stall on a transient phase
                            gameState = st.copy(phase = TurnPhase.POST_ACTION)
                        }

                        TurnPhase.GAME_OVER -> break
                    }
                }
            }
        }
    }

    // Main screen router
    when (currentScreen) {
        AppScreen.MENU -> {
            MainMenuScreen(
                savedGame = savedGamePreview,
                settings = settings,
                onNewGame = {
                    haptics.tap()
                    resetTransientUiFlags()
                    currentScreen = AppScreen.SETUP
                },
                onResumeGame = {
                    haptics.tap()
                    resetTransientUiFlags()
                    val loaded = storage.loadGame()
                    if (loaded != null) {
                        gameState = GameEngine.prepareTurn(loaded)
                        settings = loaded.settings
                        currentScreen = AppScreen.GAME
                    }
                },
                onOpenRules = {
                    haptics.tap()
                    showRules = true
                },
                onOpenSettings = {
                    haptics.tap()
                    showSettings = true
                }
            )
        }

        AppScreen.SETUP -> {
            SetupScreen(
                initialSettings = settings,
                onBack = {
                    haptics.tap()
                    currentScreen = AppScreen.MENU
                },
                onStartGame = { configs, newSettings ->
                    haptics.important()
                    resetTransientUiFlags()
                    settings = newSettings
                    storage.saveSettings(newSettings)
                    lastConfigs = configs
                    val fresh = GameEngine.createNewGame(configs, newSettings)
                    gameState = fresh
                    storage.saveGame(fresh)
                    savedGamePreview = fresh
                    currentScreen = AppScreen.GAME
                }
            )
        }

        AppScreen.GAME -> {
            val st = gameState
            if (st != null) {
                GameBoardScreen(
                    state = st,
                    isDiceRolling = isDiceRolling,
                    onRollDice = {
                        haptics.tap()
                        triggerHumanRoll()
                    },
                    onEndTurn = {
                        if (!st.currentPlayer.isBot && !isAnimatingMove && !isDiceRolling) {
                            haptics.tap()
                            isDiceRolling = false
                            isAnimatingMove = false
                            gameState = GameEngine.endTurn(st)
                        }
                    },
                    onTileClick = { tile ->
                        haptics.tap()
                        inspectedTile = tile
                    },
                    onOpenManageAssets = {
                        haptics.tap()
                        showManageAssets = true
                    },
                    onOpenRules = {
                        haptics.tap()
                        showRules = true
                    },
                    onOpenSettings = {
                        haptics.tap()
                        showSettings = true
                    }
                )

                // Human-driven PendingAction modals (CardDrawn & GameOver visible for all; AI cards auto-dismiss)
                val isHuman = !st.currentPlayer.isBot
                when (val pending = st.pendingAction) {
                    is PendingAction.BuyProperty -> if (isHuman) {
                        BuyPropertyModal(
                            tile = BoardData.tileAt(pending.tileIndex),
                            state = st,
                            onBuy = {
                                sound.playCoin()
                                haptics.important()
                                gameState = GameEngine.buyPendingProperty(st)
                            },
                            onSkip = {
                                haptics.tap()
                                gameState = GameEngine.skipPendingProperty(st)
                            }
                        )
                    }

                    is PendingAction.CardDrawn -> {
                        CardDrawnModal(
                            card = pending.card,
                            isAiTurn = !isHuman,
                            onExecute = {
                                if (isHuman) {
                                    haptics.tap()
                                    gameState = GameEngine.executePendingCard(st)
                                }
                            }
                        )
                    }

                    PendingAction.ChooseCardDeck -> if (isHuman) {
                        ChooseCardDeckModal(
                            onChooseDeck = { deck ->
                                sound.playCard()
                                haptics.tap()
                                gameState = GameEngine.chooseCardDeck(st, deck)
                            }
                        )
                    }

                    PendingAction.JailOptions -> if (isHuman) {
                        JailOptionsModal(
                            state = st,
                            onPayFine = {
                                sound.playCoin()
                                haptics.tap()
                                gameState = GameEngine.payJailFine(st)
                            },
                            onUsePardon = {
                                sound.playCoin()
                                haptics.important()
                                gameState = GameEngine.useJailPardonCard(st)
                            },
                            onWaitOrRoll = {
                                haptics.tap()
                                triggerHumanJailWaitOrRoll()
                            }
                        )
                    }

                    is PendingAction.DebtResolution -> if (isHuman) {
                        DebtResolutionModal(
                            debt = pending,
                            state = st,
                            onSellBuilding = { tileIdx ->
                                sound.playCoin()
                                gameState = GameEngine.sellBuilding(st, st.currentPlayer.id, tileIdx)
                            },
                            onMortgage = { tileIdx ->
                                sound.playCoin()
                                gameState = GameEngine.mortgageProperty(st, st.currentPlayer.id, tileIdx)
                            },
                            onSellProperty = { tileIdx ->
                                sound.playCoin()
                                gameState = GameEngine.sellPropertyToBank(st, st.currentPlayer.id, tileIdx)
                            },
                            onSettleDebt = {
                                sound.playCoin()
                                haptics.important()
                                gameState = GameEngine.settlePendingDebt(st)
                            },
                            onDeclareBankruptcy = {
                                sound.playPenalty()
                                haptics.important()
                                gameState = GameEngine.declareBankruptcy(st)
                            }
                        )
                    }

                    is PendingAction.InfoNotice -> if (isHuman) {
                        InfoNoticeModal(
                            notice = pending,
                            onDismiss = {
                                haptics.tap()
                                gameState = GameEngine.dismissInfoNotice(st)
                            }
                        )
                    }

                    is PendingAction.GameOver -> {
                        GameOverModal(
                            gameOver = pending,
                            state = st,
                            onPlayAgain = {
                                haptics.important()
                                resetTransientUiFlags()
                                val replayConfigs = lastConfigs.ifEmpty {
                                    st.players.map {
                                        PlayerSetupConfig(it.name, it.type, it.tokenStyle, it.isBot)
                                    }
                                }
                                val fresh = GameEngine.createNewGame(replayConfigs, st.settings)
                                gameState = fresh
                                storage.saveGame(fresh)
                                savedGamePreview = fresh
                            },
                            onMainMenu = {
                                haptics.tap()
                                resetTransientUiFlags()
                                storage.clearSavedGame()
                                savedGamePreview = null
                                currentScreen = AppScreen.MENU
                            }
                        )
                    }

                    PendingAction.None -> Unit
                }

                // Tapped tile Property Deed modal
                inspectedTile?.let { tile ->
                    PropertyDeedModal(
                        tile = tile,
                        state = st,
                        onBuild = { idx ->
                            sound.playBuild()
                            haptics.important()
                            gameState = GameEngine.buildOnCity(st, st.currentPlayer.id, idx)
                        },
                        onSellBuilding = { idx ->
                            sound.playCoin()
                            gameState = GameEngine.sellBuilding(st, st.currentPlayer.id, idx)
                        },
                        onMortgage = { idx ->
                            sound.playCoin()
                            gameState = GameEngine.mortgageProperty(st, st.currentPlayer.id, idx)
                        },
                        onUnmortgage = { idx ->
                            sound.playCoin()
                            gameState = GameEngine.unmortgageProperty(st, st.currentPlayer.id, idx)
                        },
                        onSellProperty = { idx ->
                            sound.playPenalty()
                            gameState = GameEngine.sellPropertyToBank(st, st.currentPlayer.id, idx)
                        },
                        onDismiss = { inspectedTile = null }
                    )
                }

                // Buildings & Assets management modal
                if (showManageAssets) {
                    ManagePropertiesModal(
                        state = st,
                        onBuild = { idx ->
                            sound.playBuild()
                            haptics.important()
                            gameState = GameEngine.buildOnCity(st, st.currentPlayer.id, idx)
                        },
                        onSellBuilding = { idx ->
                            sound.playCoin()
                            gameState = GameEngine.sellBuilding(st, st.currentPlayer.id, idx)
                        },
                        onMortgage = { idx ->
                            sound.playCoin()
                            gameState = GameEngine.mortgageProperty(st, st.currentPlayer.id, idx)
                        },
                        onUnmortgage = { idx ->
                            sound.playCoin()
                            gameState = GameEngine.unmortgageProperty(st, st.currentPlayer.id, idx)
                        },
                        onSellProperty = { idx ->
                            sound.playPenalty()
                            gameState = GameEngine.sellPropertyToBank(st, st.currentPlayer.id, idx)
                        },
                        onDismiss = { showManageAssets = false }
                    )
                }
            }
        }
    }

    if (showRules) {
        RulesDialog(onDismiss = { showRules = false })
    }

    if (showSettings) {
        SettingsDialog(
            settings = gameState?.settings ?: settings,
            inActiveGame = currentScreen == AppScreen.GAME,
            onUpdateSettings = { updated ->
                settings = updated
                storage.saveSettings(updated)
                gameState = gameState?.copy(settings = updated)
            },
            onExitToMenu = {
                gameState?.let {
                    storage.saveGame(it)
                    savedGamePreview = it
                }
                resetTransientUiFlags()
                showSettings = false
                currentScreen = AppScreen.MENU
            },
            onDismiss = { showSettings = false }
        )
    }
}
