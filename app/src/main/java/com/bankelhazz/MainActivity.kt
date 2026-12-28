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
import com.bankelhazz.model.PlayerType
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

    fun animateMoveAndResolve(baseState: GameState, plan: MovePlan) {
        scope.launch {
            isDiceRolling = true
            isAnimatingMove = true
            sound.playDiceRoll()
            haptics.dice()
            delay(380L)
            isDiceRolling = false

            var cur = baseState
            gameState = cur

            for (stepTileIndex in plan.steps) {
                delay(130L)
                cur = GameEngine.stepPlayerToken(cur, stepTileIndex)
                gameState = cur
                sound.playStep()
                haptics.step()
            }

            delay(120L)
            val resolved = GameEngine.resolveLanding(cur, passedStart = plan.passedStart)
            gameState = resolved
            isAnimatingMove = false

            when (resolved.pendingAction) {
                is PendingAction.CardDrawn, PendingAction.ChooseCardDeck -> sound.playCard()
                is PendingAction.DebtResolution -> {
                    sound.playPenalty()
                    haptics.important()
                }
                else -> Unit
            }
        }
    }

    fun triggerRoll() {
        val st = gameState ?: return
        if (isAnimatingMove || isDiceRolling) return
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
            animateMoveAndResolve(outcome.state, plan)
        }
    }

    fun triggerJailWaitOrRoll() {
        val st = gameState ?: return
        val outcome = GameEngine.tryJailWaitOrRoll(st)
        val plan = outcome.movePlan
        if (plan != null && plan.steps.isNotEmpty()) {
            animateMoveAndResolve(outcome.state, plan)
        } else {
            sound.playPenalty()
            gameState = outcome.state
        }
    }

    // AI Turn Orchestrator
    LaunchedEffect(
        currentScreen,
        gameState?.currentPlayerIndex,
        gameState?.phase,
        gameState?.pendingAction,
        isAnimatingMove,
        isDiceRolling
    ) {
        if (currentScreen != AppScreen.GAME) return@LaunchedEffect
        val st = gameState ?: return@LaunchedEffect
        if (st.winnerId != null || isAnimatingMove || isDiceRolling) return@LaunchedEffect
        if (st.currentPlayer.type != PlayerType.AI) return@LaunchedEffect

        val player = st.currentPlayer
        when (val pending = st.pendingAction) {
            PendingAction.JailOptions -> {
                delay(550L)
                when {
                    player.jailPardonCards > 0 -> {
                        sound.playCoin()
                        gameState = GameEngine.useJailPardonCard(st)
                    }
                    player.cash >= 250 -> {
                        sound.playCoin()
                        gameState = GameEngine.payJailFine(st)
                    }
                    else -> triggerJailWaitOrRoll()
                }
            }

            is PendingAction.BuyProperty -> {
                delay(550L)
                if (GameEngine.shouldAiBuyProperty(st, pending.tileIndex)) {
                    sound.playCoin()
                    gameState = GameEngine.buyPendingProperty(st)
                } else {
                    gameState = GameEngine.skipPendingProperty(st)
                }
            }

            PendingAction.ChooseCardDeck -> {
                delay(500L)
                sound.playCard()
                gameState = GameEngine.chooseCardDeck(st, CardDeckType.LUCK)
            }

            is PendingAction.CardDrawn -> {
                delay(950L)
                gameState = GameEngine.executePendingCard(st)
            }

            is PendingAction.InfoNotice -> {
                delay(800L)
                gameState = GameEngine.dismissInfoNotice(st)
            }

            is PendingAction.DebtResolution -> {
                delay(600L)
                gameState = GameEngine.resolveAiDebt(st)
            }

            is PendingAction.GameOver -> Unit

            PendingAction.None -> {
                when (st.phase) {
                    TurnPhase.WAITING_FOR_ROLL -> {
                        delay(520L)
                        triggerRoll()
                    }
                    TurnPhase.POST_ACTION -> {
                        delay(520L)
                        val managed = GameEngine.performAiPostActionManagement(st)
                        gameState = GameEngine.endTurn(managed)
                    }
                    else -> Unit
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
                    currentScreen = AppScreen.SETUP
                },
                onResumeGame = {
                    haptics.tap()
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
                        triggerRoll()
                    },
                    onEndTurn = {
                        haptics.tap()
                        gameState = GameEngine.endTurn(st)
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

                // Human-driven PendingAction modals (and CardDrawn/GameOver visible for all)
                val isHuman = st.currentPlayer.type == PlayerType.HUMAN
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
                                triggerJailWaitOrRoll()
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
                                val replayConfigs = lastConfigs.ifEmpty {
                                    st.players.map { PlayerSetupConfig(it.name, it.type, it.tokenStyle) }
                                }
                                val fresh = GameEngine.createNewGame(replayConfigs, st.settings)
                                gameState = fresh
                                storage.saveGame(fresh)
                                savedGamePreview = fresh
                            },
                            onMainMenu = {
                                haptics.tap()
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
                showSettings = false
                currentScreen = AppScreen.MENU
            },
            onDismiss = { showSettings = false }
        )
    }
}
