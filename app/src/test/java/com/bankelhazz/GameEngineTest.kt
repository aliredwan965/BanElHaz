package com.bankelhazz

import com.bankelhazz.data.BoardData
import com.bankelhazz.data.CardDecks
import com.bankelhazz.engine.GameEngine
import com.bankelhazz.model.BuildingTier
import com.bankelhazz.model.CardDeckType
import com.bankelhazz.model.ColorGroup
import com.bankelhazz.model.DiceMode
import com.bankelhazz.model.GameSettings
import com.bankelhazz.model.PendingAction
import com.bankelhazz.model.PlayerSetupConfig
import com.bankelhazz.model.PlayerType
import com.bankelhazz.model.TileType
import com.bankelhazz.model.TokenStyle
import com.bankelhazz.model.TurnPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineTest {

    private fun twoPlayers() = listOf(
        PlayerSetupConfig("علي", PlayerType.HUMAN, TokenStyle.GOLD_CROWN),
        PlayerSetupConfig("نبيه (AI)", PlayerType.AI, TokenStyle.CYAN_COMPASS)
    )

    private fun sixPlayers() = List(6) { i ->
        PlayerSetupConfig(
            name = "لاعب ${i + 1}",
            type = if (i == 0) PlayerType.HUMAN else PlayerType.AI,
            tokenStyle = TokenStyle.entries[i]
        )
    }

    @Test
    fun boardHasExact34ClockwiseTiles9AuthenticColorGroupsAndEconomy() {
        assertEquals(34, BoardData.tiles.size)
        assertEquals(9, ColorGroup.entries.size)
        assertEquals(250, BoardData.START_SALARY)
        assertEquals(300, BoardData.tileAt(BoardData.GAS_STATION_INDEX).price)
        assertEquals(40, BoardData.GAS_STATION_FEE)
        assertEquals(TileType.EXPRESS_BUS, BoardData.tileAt(BoardData.EXPRESS_BUS_INDEX).type)
        assertEquals("النادي", BoardData.tileAt(BoardData.CLUB_INDEX).name)
        assertEquals(ColorGroup.NAVY, BoardData.tileAt(1).colorGroup)
        assertEquals(ColorGroup.WHITE_LUXOR, BoardData.tileAt(27).colorGroup)
        assertEquals(ColorGroup.YELLOW, BoardData.tileAt(33).colorGroup)
    }

    @Test
    fun supportsSixPlayers1200StartingCashAndStartingWheel() {
        val state = GameEngine.createNewGame(sixPlayers(), GameSettings())
        assertEquals(6, state.players.size)
        assertEquals(1200, state.players[0].cash)
        assertEquals(TurnPhase.STARTING_WHEEL, state.phase)

        val started = GameEngine.selectStartingPlayer(state, 3)
        assertEquals(3, started.currentPlayerIndex)
        assertEquals(TurnPhase.WAITING_FOR_ROLL, started.phase)
    }

    @Test
    fun directBuildUpgradePriceDifference75PercentReturnAndGroupMortgageWipe() {
        var state = GameEngine.createNewGame(
            twoPlayers(),
            GameSettings(startingCash = 2000),
            skipStartingWheel = true
        )
        // Buy Jerusalem (1, price 300) and Gaza (2, price 250) -> Navy group complete!
        state = GameEngine.stepPlayerToken(state, 1)
        state = GameEngine.resolveLanding(state, passedStart = false)
        state = GameEngine.buyPendingProperty(state)

        state = GameEngine.stepPlayerToken(state, 2)
        state = GameEngine.resolveLanding(state, passedStart = false)
        state = GameEngine.buyPendingProperty(state)

        // Direct build جراج on Jerusalem (50% of 300 = 150)
        val cashBeforeGarage = state.currentPlayer.cash
        state = GameEngine.buildOrUpgradeCity(state, 0, 1, BuildingTier.GARAGE)
        assertEquals(BuildingTier.GARAGE, state.properties[1]?.buildingTier)
        assertEquals(cashBeforeGarage - 150, state.currentPlayer.cash)

        // Upgrade directly from جراج (150) to سوق (300) paying ONLY difference (150)!
        val cashBeforeMarket = state.currentPlayer.cash
        state = GameEngine.buildOrUpgradeCity(state, 0, 1, BuildingTier.MARKET)
        assertEquals(BuildingTier.MARKET, state.properties[1]?.buildingTier)
        assertEquals(cashBeforeMarket - 150, state.currentPlayer.cash)

        // Build جراج on Gaza (50% of 250 = 125)
        state = GameEngine.buildOrUpgradeCity(state, 0, 2, BuildingTier.GARAGE)
        assertEquals(BuildingTier.GARAGE, state.properties[2]?.buildingTier)

        // CRITICAL RULE: Mortgaging Gaza MUST automatically return ALL buildings in Navy group at 75% refund!
        val cashBeforeMortgage = state.currentPlayer.cash
        val expectedRefund = BoardData.tileAt(1).returnBuildingRefund(BuildingTier.MARKET) +
            BoardData.tileAt(2).returnBuildingRefund(BuildingTier.GARAGE) +
            BoardData.tileAt(2).mortgageValue()

        state = GameEngine.mortgageProperty(state, 0, 2)
        assertTrue(state.properties[2]?.isMortgaged == true)
        assertEquals(BuildingTier.NONE, state.properties[1]?.buildingTier)
        assertEquals(BuildingTier.NONE, state.properties[2]?.buildingTier)
        assertEquals(cashBeforeMortgage + expectedRefund, state.currentPlayer.cash)

        // Mortgaged Gaza CANNOT be sold/auctioned and building in Navy group is locked!
        assertFalse(GameEngine.canSellOrAuction(state, 0, 2))
        assertFalse(GameEngine.canBuildTier(state, 0, 1, BuildingTier.GARAGE))
        // Mortgaged Gaza still collects 25% of base rent!
        assertEquals(BoardData.tileAt(2).mortgagedRent(), GameEngine.calculateRent(state, BoardData.tileAt(2)))
    }

    @Test
    fun clubMembershipMaxTwoExpressBusDoubleRollAndAutoJailSafetyCard() {
        var state = GameEngine.createNewGame(
            twoPlayers(),
            GameSettings(startingCash = 1200, diceMode = DiceMode.ONE_DIE),
            skipStartingWheel = true
        )
        // Land on Club (7) -> offered membership (150 EGP)
        state = GameEngine.stepPlayerToken(state, BoardData.CLUB_INDEX)
        state = GameEngine.resolveLanding(state, passedStart = false)
        assertEquals(PendingAction.ClubMembershipOffer, state.pendingAction)
        state = GameEngine.buyClubMembership(state)
        assertTrue(0 in state.clubMemberIds)
        assertEquals(1050, state.currentPlayer.cash)

        // Land on Express Bus (17) -> next roll doubles!
        state = GameEngine.stepPlayerToken(state, BoardData.EXPRESS_BUS_INDEX)
        state = GameEngine.resolveLanding(state, passedStart = false)
        assertTrue(state.currentPlayer.doubleNextRoll)
        state = state.copy(phase = TurnPhase.WAITING_FOR_ROLL)
        val busRoll = GameEngine.rollDice(state, forcedValues = listOf(4))
        assertEquals(8, busRoll.movePlan?.steps?.size)
        assertFalse(busRoll.state.currentPlayer.doubleNextRoll)

        // Safety card (بطاقة الأمان) automatically prevents Jail!
        val withSafety = state.copy(
            players = state.players.map { if (it.id == 0) it.copy(safetyCards = 1) else it }
        )
        val protected = GameEngine.attemptSendToJail(withSafety, 0, "اختبار السجن")
        assertFalse(protected.players[0].inJail)
        assertEquals(0, protected.players[0].safetyCards)
    }

    @Test
    fun bankPaysNextCardCoversPaymentAndFifoDecksRotateToBottom() {
        var state = GameEngine.createNewGame(twoPlayers(), GameSettings(), skipStartingWheel = true)

        // FIFO queue: top card moves to bottom
        val topLuck = state.luckDeckQueue.first()
        state = GameEngine.drawCard(state, CardDeckType.LUCK)
        assertEquals(topLuck, state.luckDeckQueue.last())
        assertEquals(12, state.luckDeckQueue.size)

        // Bank Pays For You card covers mandatory payment automatically without deducting cash
        val withBankCard = state.copy(
            pendingAction = PendingAction.None,
            players = state.players.map { if (it.id == 0) it.copy(bankPaysNextCards = 1) else it }
        )
        val cashBefore = withBankCard.players[0].cash
        val afterCharge = GameEngine.chargePlayer(withBankCard, payerId = 0, amount = 100, creditorId = 1, reason = "إيجار")
        assertEquals(cashBefore, afterCharge.players[0].cash)
        assertEquals(1300, afterCharge.players[1].cash)
        assertEquals(0, afterCharge.players[0].bankPaysNextCards)
        assertTrue(afterCharge.lastPayment?.coveredByBankCard == true)
    }

    @Test
    fun secretAuctionProducesRealisticAiBidAndTransfersProperty() {
        var state = GameEngine.createNewGame(twoPlayers(), GameSettings(startingCash = 1200), skipStartingWheel = true)
        state = GameEngine.stepPlayerToken(state, BoardData.LUXOR_INDEX)
        state = GameEngine.resolveLanding(state, passedStart = false)
        state = GameEngine.buyPendingProperty(state)

        state = GameEngine.startSecretAuction(state, sellerId = 0, tileIndex = BoardData.LUXOR_INDEX)
        val auction = state.pendingAction as? PendingAction.SecretAuction
        assertNotNull(auction)
        assertTrue(auction!!.biddingComplete)
        assertTrue((auction.submittedBids[1] ?: 0) > 0)

        state = GameEngine.acceptAuctionBid(state, winningBidderId = 1)
        assertEquals(1, state.properties[BoardData.LUXOR_INDEX]?.ownerId)
    }
}
