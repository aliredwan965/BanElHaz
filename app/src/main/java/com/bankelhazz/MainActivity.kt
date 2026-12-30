package com.bankelhazz

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bankelhazz.data.BoardData
import com.bankelhazz.model.PendingAction
import com.bankelhazz.model.Tile
import com.bankelhazz.model.TurnPhase
import com.bankelhazz.ui.BuyPropertyModal
import com.bankelhazz.ui.CardDrawnModal
import com.bankelhazz.ui.ChooseCardDeckModal
import com.bankelhazz.ui.ClubMembershipModal
import com.bankelhazz.ui.DirectSaleOfferModal
import com.bankelhazz.ui.GameBoardScreen
import com.bankelhazz.ui.GameOverModal
import com.bankelhazz.ui.InfoNoticeModal
import com.bankelhazz.ui.MainMenuScreen
import com.bankelhazz.ui.ManagePropertiesModal
import com.bankelhazz.ui.PropertyDeedModal
import com.bankelhazz.ui.RulesDialog
import com.bankelhazz.ui.SecretAuctionModal
import com.bankelhazz.ui.SettingsDialog
import com.bankelhazz.ui.SetupScreen
import com.bankelhazz.ui.components.StartingWheelModal
import com.bankelhazz.ui.theme.BankColors
import com.bankelhazz.ui.theme.BankElHazzTheme
import com.bankelhazz.viewmodel.GameViewModel

private enum class AppScreen { MENU, SETUP, GAME }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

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
private fun BankElHazzApp(vm: GameViewModel = viewModel()) {
    val uiState by vm.uiState.collectAsStateWithLifecycle()

    var currentScreen by remember {
        mutableStateOf(if (uiState.isInGame && uiState.gameState != null) AppScreen.GAME else AppScreen.MENU)
    }
    var inspectedTile by remember { mutableStateOf<Tile?>(null) }
    var showManageAssets by remember { mutableStateOf(false) }
    var showRules by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

    fun clearLocalDialogs() {
        inspectedTile = null
        showManageAssets = false
    }

    when (currentScreen) {
        AppScreen.MENU -> {
            MainMenuScreen(
                savedGame = uiState.savedGamePreview,
                settings = uiState.settings,
                onNewGame = {
                    vm.haptics.tap()
                    clearLocalDialogs()
                    currentScreen = AppScreen.SETUP
                },
                onResumeGame = {
                    vm.haptics.tap()
                    clearLocalDialogs()
                    if (vm.resumeSavedGame()) {
                        currentScreen = AppScreen.GAME
                    }
                },
                onOpenRules = {
                    vm.haptics.tap()
                    showRules = true
                },
                onOpenSettings = {
                    vm.haptics.tap()
                    showSettings = true
                }
            )
        }

        AppScreen.SETUP -> {
            SetupScreen(
                initialSettings = uiState.settings,
                onBack = {
                    vm.haptics.tap()
                    currentScreen = AppScreen.MENU
                },
                onStartGame = { configs, newSettings ->
                    vm.haptics.important()
                    clearLocalDialogs()
                    vm.startNewGame(configs, newSettings)
                    currentScreen = AppScreen.GAME
                }
            )
        }

        AppScreen.GAME -> {
            val st = uiState.gameState
            if (st != null) {
                GameBoardScreen(
                    state = st,
                    isDiceRolling = uiState.isDiceRolling,
                    activePaymentBanner = uiState.activePaymentBanner,
                    onRollDice = { vm.onHumanRollDice() },
                    onTileClick = { tile ->
                        vm.haptics.tap()
                        inspectedTile = tile
                    },
                    onOpenManageAssets = {
                        vm.haptics.tap()
                        showManageAssets = true
                    },
                    onOpenRules = {
                        vm.haptics.tap()
                        showRules = true
                    },
                    onOpenSettings = {
                        vm.haptics.tap()
                        showSettings = true
                    }
                )

                // Starting Turn Wheel ("عجلة البداية") at the beginning of every new match
                if (st.phase == TurnPhase.STARTING_WHEEL) {
                    StartingWheelModal(
                        players = st.players,
                        onWinnerSelected = { winnerIdx -> vm.onStartingWheelFinished(winnerIdx) }
                    )
                }

                val isHuman = !st.currentPlayer.isBot
                when (val pending = st.pendingAction) {
                    is PendingAction.BuyProperty -> if (isHuman) {
                        BuyPropertyModal(
                            tile = BoardData.tileAt(pending.tileIndex),
                            state = st,
                            onBuy = { vm.onBuyPendingProperty() },
                            onSkip = { vm.onSkipPendingProperty() }
                        )
                    }

                    PendingAction.ClubMembershipOffer -> if (isHuman) {
                        ClubMembershipModal(
                            state = st,
                            onBuyMembership = { vm.onBuyClubMembership() },
                            onPayEntry = { vm.onPayClubEntryFee() }
                        )
                    }

                    is PendingAction.CardDrawn -> {
                        CardDrawnModal(
                            card = pending.card,
                            isAiTurn = !isHuman,
                            onExecute = { if (isHuman) vm.onExecutePendingCard() }
                        )
                    }

                    PendingAction.ChooseCardDeck -> if (isHuman) {
                        ChooseCardDeckModal(
                            onChooseDeck = { deck -> vm.onChooseCardDeck(deck) }
                        )
                    }

                    is PendingAction.DirectSaleOffer -> {
                        DirectSaleOfferModal(
                            offer = pending,
                            state = st,
                            onAccept = { vm.onAcceptDirectSale() },
                            onDecline = { vm.onDeclineDirectSale() }
                        )
                    }

                    is PendingAction.SecretAuction -> {
                        SecretAuctionModal(
                            auction = pending,
                            state = st,
                            onSubmitHumanBid = { bidderId, amount -> vm.onSubmitHumanAuctionBid(bidderId, amount) },
                            onAcceptBid = { bidderId -> vm.onAcceptAuctionBid(bidderId) },
                            onCancelAuction = { vm.onCancelAuction() }
                        )
                    }

                    is PendingAction.InfoNotice -> if (isHuman) {
                        InfoNoticeModal(
                            notice = pending,
                            onDismiss = { vm.onDismissInfoNotice() }
                        )
                    }

                    is PendingAction.GameOver -> {
                        GameOverModal(
                            gameOver = pending,
                            state = st,
                            onPlayAgain = {
                                vm.haptics.important()
                                clearLocalDialogs()
                                vm.replayCurrentMatch()
                            },
                            onMainMenu = {
                                vm.haptics.tap()
                                clearLocalDialogs()
                                vm.exitToMainMenu(clearSave = true)
                                currentScreen = AppScreen.MENU
                            }
                        )
                    }

                    PendingAction.None -> Unit
                }

                inspectedTile?.let { tile ->
                    PropertyDeedModal(
                        tile = tile,
                        state = st,
                        onBuildTier = { idx, tier -> vm.onBuildOrUpgradeCity(idx, tier) },
                        onReturnBuilding = { idx -> vm.onReturnBuilding(idx) },
                        onMortgage = { idx -> vm.onMortgage(idx) },
                        onUnmortgage = { idx -> vm.onUnmortgage(idx) },
                        onProposeDirectSale = { idx, buyerId, price -> vm.onProposeDirectSale(idx, buyerId, price) },
                        onStartSecretAuction = { idx -> vm.onStartSecretAuction(idx) },
                        onDismiss = {
                            inspectedTile = null
                            vm.onModalClosed()
                        }
                    )
                }

                if (showManageAssets) {
                    ManagePropertiesModal(
                        state = st,
                        onBuildTier = { idx, tier -> vm.onBuildOrUpgradeCity(idx, tier) },
                        onReturnBuilding = { idx -> vm.onReturnBuilding(idx) },
                        onMortgage = { idx -> vm.onMortgage(idx) },
                        onUnmortgage = { idx -> vm.onUnmortgage(idx) },
                        onStartSecretAuction = { idx -> vm.onStartSecretAuction(idx) },
                        onDismiss = {
                            showManageAssets = false
                            vm.onModalClosed()
                        }
                    )
                }
            }
        }
    }

    if (showRules) {
        RulesDialog(onDismiss = {
            showRules = false
            vm.onModalClosed()
        })
    }

    if (showSettings) {
        SettingsDialog(
            settings = uiState.gameState?.settings ?: uiState.settings,
            inActiveGame = currentScreen == AppScreen.GAME,
            onUpdateSettings = { updated -> vm.updateSettings(updated) },
            onExitToMenu = {
                clearLocalDialogs()
                showSettings = false
                vm.exitToMainMenu(clearSave = false)
                currentScreen = AppScreen.MENU
            },
            onDismiss = {
                showSettings = false
                vm.onModalClosed()
            }
        )
    }
}
