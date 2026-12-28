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
import com.bankelhazz.model.WinCondition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineTest {

    private fun twoPlayers() = listOf(
        PlayerSetupConfig("علي", PlayerType.HUMAN, TokenStyle.GOLD_CROWN),
        PlayerSetupConfig("نبيه", PlayerType.AI, TokenStyle.EMERALD_STAR)
    )

    @Test
    fun boardHasExact34TilesAnd9ColorGroups() {
        assertEquals(34, BoardData.tiles.size)
        assertEquals(9, ColorGroup.entries.size)
        assertEquals("البداية", BoardData.tileAt(0).name)
        assertEquals("الأقصر", BoardData.tileAt(7).name)
        assertEquals("السجن", BoardData.tileAt(10).name)
        assertEquals("القاهرة", BoardData.tileAt(11).name)
        assertEquals("قطار الشرق السريع", BoardData.tileAt(17).name)
        assertEquals("محطة البنزين", BoardData.tileAt(20).name)
        assertEquals("نادي الحظ", BoardData.tileAt(27).name)
        assertEquals(TileType.CARD_CHOICE, BoardData.tileAt(31).type)
        assertEquals("القدس", BoardData.tileAt(33).name)
    }

    @Test
    fun cardDecksHave12LuckAnd12CourtCards() {
        assertEquals(12, CardDecks.luckCards.size)
        assertEquals(12, CardDecks.courtCards.size)
    }

    @Test
    fun luxorSoloBuildExceptionWorksImmediately() {
        var state = GameEngine.createNewGame(twoPlayers(), GameSettings(startingCash = 1500))
        // Land player 0 on Luxor (index 7) and buy it
        state = GameEngine.stepPlayerToken(state, BoardData.LUXOR_INDEX)
        state = GameEngine.resolveLanding(state, passedStart = false)
        assertTrue(state.pendingAction is PendingAction.BuyProperty)
        state = GameEngine.buyPendingProperty(state)

        // Luxor alone should allow building immediately!
        assertTrue(GameEngine.canBuildOn(state, 0, BoardData.LUXOR_INDEX))
        state = GameEngine.buildOnCity(state, 0, BoardData.LUXOR_INDEX)
        assertEquals(BuildingTier.GARAGE, state.properties[BoardData.LUXOR_INDEX]?.buildingTier)

        // Meanwhile buying only Gaza (32) without Jerusalem (33) should NOT allow building
        state = GameEngine.stepPlayerToken(state, 32)
        state = GameEngine.resolveLanding(state, passedStart = false)
        state = GameEngine.buyPendingProperty(state)
        assertFalse(GameEngine.canBuildOn(state, 0, 32))

        // Buying Jerusalem (33) completes Palestine group -> building unlocked!
        state = GameEngine.stepPlayerToken(state, 33)
        state = GameEngine.resolveLanding(state, passedStart = false)
        state = GameEngine.buyPendingProperty(state)
        assertTrue(GameEngine.canBuildOn(state, 0, 32))
        assertTrue(GameEngine.canBuildOn(state, 0, 33))
    }

    @Test
    fun threeConsecutiveDoublesSendPlayerToJail() {
        var state = GameEngine.createNewGame(
            twoPlayers(),
            GameSettings(diceMode = DiceMode.TWO_DICE)
        )
        // Double #1
        var outcome = GameEngine.rollDice(state, forcedValues = listOf(2, 2))
        assertTrue(outcome.state.hasExtraTurn)
        state = GameEngine.resolveLanding(
            GameEngine.stepPlayerToken(outcome.state, 4),
            passedStart = false
        )
        state = GameEngine.skipPendingProperty(state)
        state = GameEngine.endTurn(state) // keeps same player because of doubles

        // Double #2
        outcome = GameEngine.rollDice(state, forcedValues = listOf(3, 3))
        assertEquals(2, outcome.state.consecutiveDoubles)
        state = GameEngine.resolveLanding(
            GameEngine.stepPlayerToken(outcome.state, 10),
            passedStart = false
        )
        state = GameEngine.endTurn(state)

        // Double #3 -> Jail!
        outcome = GameEngine.rollDice(state, forcedValues = listOf(4, 4))
        assertTrue(outcome.movePlan?.sentToJailForTriples == true)
        assertTrue(outcome.state.currentPlayer.inJail)
        assertEquals(BoardData.JAIL_INDEX, outcome.state.currentPlayer.position)
    }

    @Test
    fun oneDieModeHasNoDoublesRule() {
        val state = GameEngine.createNewGame(
            twoPlayers(),
            GameSettings(diceMode = DiceMode.ONE_DIE)
        )
        val outcome = GameEngine.rollDice(state, forcedValues = listOf(5))
        assertEquals(listOf(5), outcome.state.lastDiceValues)
        assertFalse(outcome.state.hasExtraTurn)
        assertEquals(5, outcome.movePlan?.steps?.size)
    }

    @Test
    fun targetWealthWinConditionTriggers() {
        var state = GameEngine.createNewGame(
            twoPlayers(),
            GameSettings(
                startingCash = 1850,
                winCondition = WinCondition.TARGET_WEALTH,
                targetWealth = 2000
            )
        )
        // Pass Start (+200) -> cash becomes 2050 >= 2000 -> winner!
        state = GameEngine.stepPlayerToken(state, 1)
        state = GameEngine.resolveLanding(state, passedStart = true)
        assertEquals(0, state.winnerId)
        assertTrue(state.pendingAction is PendingAction.GameOver)
    }

    @Test
    fun mortgageAndUnmortgageAndSellBuildingMath() {
        var state = GameEngine.createNewGame(twoPlayers(), GameSettings(startingCash = 1500))
        // Buy Cairo (index 11, price 450)
        state = GameEngine.stepPlayerToken(state, BoardData.CAIRO_INDEX)
        state = GameEngine.resolveLanding(state, passedStart = false)
        state = GameEngine.buyPendingProperty(state)
        assertEquals(1050, state.currentPlayer.cash)

        // Mortgage Cairo (+225)
        state = GameEngine.mortgageProperty(state, 0, BoardData.CAIRO_INDEX)
        assertTrue(state.properties[BoardData.CAIRO_INDEX]?.isMortgaged == true)
        assertEquals(1275, state.currentPlayer.cash)

        // Unmortgage Cairo (-248, 225 * 1.10 rounded)
        state = GameEngine.unmortgageProperty(state, 0, BoardData.CAIRO_INDEX)
        assertFalse(state.properties[BoardData.CAIRO_INDEX]?.isMortgaged == true)
        assertEquals(1275 - BoardData.tileAt(BoardData.CAIRO_INDEX).unmortgageCost(), state.currentPlayer.cash)
    }

    @Test
    fun cardChoiceTileAllowsDrawingFromChosenDeck() {
        var state = GameEngine.createNewGame(twoPlayers(), GameSettings())
        state = GameEngine.stepPlayerToken(state, 31)
        state = GameEngine.resolveLanding(state, passedStart = false)
        assertEquals(PendingAction.ChooseCardDeck, state.pendingAction)

        state = GameEngine.chooseCardDeck(state, CardDeckType.LUCK)
        val drawn = state.pendingAction as? PendingAction.CardDrawn
        assertNotNull(drawn)
        assertEquals(CardDeckType.LUCK, drawn?.card?.deck)
    }
}
