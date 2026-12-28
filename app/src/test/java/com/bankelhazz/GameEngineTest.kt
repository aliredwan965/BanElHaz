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
    fun boardHasExact34ClockwiseTilesAnd9ColorGroups() {
        assertEquals(34, BoardData.tiles.size)
        assertEquals(9, ColorGroup.entries.size)

        // Exact clockwise landmarks
        assertEquals("البداية", BoardData.tileAt(0).name)
        assertEquals("القدس", BoardData.tileAt(1).name)
        assertEquals("غزة", BoardData.tileAt(2).name)
        assertEquals(TileType.CARD_CHOICE, BoardData.tileAt(3).type)
        assertEquals("بغداد", BoardData.tileAt(6).name)
        assertEquals("نادي الحظ", BoardData.tileAt(7).name)
        assertEquals("بني غازي", BoardData.tileAt(8).name)
        assertEquals("محاكمة", BoardData.tileAt(10).name)
        assertEquals("محطة البنزين", BoardData.tileAt(14).name)
        assertEquals("قطار الشرق السريع", BoardData.tileAt(17).name)
        assertEquals("الإسكندرية", BoardData.tileAt(18).name)
        assertEquals("محاكمة", BoardData.tileAt(20).name)
        assertEquals("القاهرة", BoardData.tileAt(23).name)
        assertEquals("السجن", BoardData.tileAt(24).name)
        assertEquals("الخرطوم", BoardData.tileAt(25).name)
        assertEquals("الأقصر", BoardData.tileAt(27).name)
        assertEquals("محاكمة", BoardData.tileAt(31).name)
        assertEquals("قطر", BoardData.tileAt(33).name)

        // Dynamic indices match clockwise layout
        assertEquals(0, BoardData.START_INDEX)
        assertEquals(1, BoardData.JERUSALEM_INDEX)
        assertEquals(3, BoardData.CARD_CHOICE_INDEX)
        assertEquals(7, BoardData.CLUB_INDEX)
        assertEquals(14, BoardData.GAS_STATION_INDEX)
        assertEquals(17, BoardData.TRAIN_INDEX)
        assertEquals(23, BoardData.CAIRO_INDEX)
        assertEquals(24, BoardData.JAIL_INDEX)
        assertEquals(27, BoardData.LUXOR_INDEX)
    }

    @Test
    fun movementFromStartGoesClockwiseUpToJerusalemAndGaza() {
        val state = GameEngine.createNewGame(twoPlayers(), GameSettings(diceMode = DiceMode.ONE_DIE))
        val outcome = GameEngine.rollDice(state, forcedValues = listOf(2))
        assertEquals(listOf(1, 2), outcome.movePlan?.steps)
        assertEquals("القدس", BoardData.tileAt(1).name)
        assertEquals("غزة", BoardData.tileAt(2).name)
    }

    @Test
    fun nearestCourtBehindDecreasesIndexClockwiseReversed() {
        assertEquals(10, BoardData.nearestCourtBehind(20))
        assertEquals(31, BoardData.nearestCourtBehind(10))
        assertEquals(20, BoardData.nearestCourtBehind(31))
        assertEquals(31, BoardData.nearestCourtBehind(3))
    }

    @Test
    fun cardDecksHave12LuckAnd12CourtCardsAndDynamicTargets() {
        assertEquals(12, CardDecks.luckCards.size)
        assertEquals(12, CardDecks.courtCards.size)
        assertEquals(23, CardDecks.byId("luck_5")?.targetTileIndex) // القاهرة
        assertEquals(1, CardDecks.byId("luck_8")?.targetTileIndex)  // القدس
        assertEquals(14, CardDecks.byId("luck_10")?.targetTileIndex) // محطة البنزين
        assertEquals(24, CardDecks.byId("court_2")?.targetTileIndex) // السجن
    }

    @Test
    fun luxorSoloBuildExceptionWorksImmediately() {
        var state = GameEngine.createNewGame(twoPlayers(), GameSettings(startingCash = 1500))
        // Land player 0 on Luxor (index 27) and buy it
        state = GameEngine.stepPlayerToken(state, BoardData.LUXOR_INDEX)
        state = GameEngine.resolveLanding(state, passedStart = false)
        assertTrue(state.pendingAction is PendingAction.BuyProperty)
        state = GameEngine.buyPendingProperty(state)

        // Luxor alone should allow building immediately!
        assertTrue(GameEngine.canBuildOn(state, 0, BoardData.LUXOR_INDEX))
        state = GameEngine.buildOnCity(state, 0, BoardData.LUXOR_INDEX)
        assertEquals(BuildingTier.GARAGE, state.properties[BoardData.LUXOR_INDEX]?.buildingTier)

        // Meanwhile buying only Gaza (index 2) without Jerusalem (index 1) should NOT allow building
        state = GameEngine.stepPlayerToken(state, 2)
        state = GameEngine.resolveLanding(state, passedStart = false)
        state = GameEngine.buyPendingProperty(state)
        assertFalse(GameEngine.canBuildOn(state, 0, 2))

        // Buying Jerusalem (index 1) completes Palestine group -> building unlocked!
        state = GameEngine.stepPlayerToken(state, 1)
        state = GameEngine.resolveLanding(state, passedStart = false)
        state = GameEngine.buyPendingProperty(state)
        assertTrue(GameEngine.canBuildOn(state, 0, 1))
        assertTrue(GameEngine.canBuildOn(state, 0, 2))
    }

    @Test
    fun threeConsecutiveDoublesSendPlayerToJailAtIndex24() {
        var state = GameEngine.createNewGame(
            twoPlayers(),
            GameSettings(diceMode = DiceMode.TWO_DICE)
        )
        // Double #1 -> lands on بيروت (4)
        var outcome = GameEngine.rollDice(state, forcedValues = listOf(2, 2))
        assertTrue(outcome.state.hasExtraTurn)
        state = GameEngine.resolveLanding(
            GameEngine.stepPlayerToken(outcome.state, 4),
            passedStart = false
        )
        state = GameEngine.skipPendingProperty(state)
        state = GameEngine.endTurn(state)

        // Double #2 -> lands on نادي الحظ / عدن (7 -> 9)
        outcome = GameEngine.rollDice(state, forcedValues = listOf(1, 1))
        assertEquals(2, outcome.state.consecutiveDoubles)
        state = GameEngine.resolveLanding(
            GameEngine.stepPlayerToken(outcome.state, 6),
            passedStart = false
        )
        state = GameEngine.skipPendingProperty(state)
        state = GameEngine.endTurn(state)

        // Double #3 -> Jail (index 24)!
        outcome = GameEngine.rollDice(state, forcedValues = listOf(4, 4))
        assertTrue(outcome.movePlan?.sentToJailForTriples == true)
        assertTrue(outcome.state.currentPlayer.inJail)
        assertEquals(24, outcome.state.currentPlayer.position)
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
        assertEquals(listOf(1, 2, 3, 4, 5), outcome.movePlan?.steps)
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
        state = GameEngine.stepPlayerToken(state, 1)
        state = GameEngine.resolveLanding(state, passedStart = true)
        assertEquals(0, state.winnerId)
        assertTrue(state.pendingAction is PendingAction.GameOver)
    }

    @Test
    fun mortgageAndUnmortgageMathOnCairoIndex23() {
        var state = GameEngine.createNewGame(twoPlayers(), GameSettings(startingCash = 1500))
        state = GameEngine.stepPlayerToken(state, BoardData.CAIRO_INDEX)
        state = GameEngine.resolveLanding(state, passedStart = false)
        state = GameEngine.buyPendingProperty(state)
        assertEquals(1050, state.currentPlayer.cash)

        state = GameEngine.mortgageProperty(state, 0, BoardData.CAIRO_INDEX)
        assertTrue(state.properties[BoardData.CAIRO_INDEX]?.isMortgaged == true)
        assertEquals(1275, state.currentPlayer.cash)

        state = GameEngine.unmortgageProperty(state, 0, BoardData.CAIRO_INDEX)
        assertFalse(state.properties[BoardData.CAIRO_INDEX]?.isMortgaged == true)
        assertEquals(1275 - BoardData.tileAt(BoardData.CAIRO_INDEX).unmortgageCost(), state.currentPlayer.cash)
    }

    @Test
    fun cardChoiceTileAtIndex3AllowsDrawingFromChosenDeck() {
        var state = GameEngine.createNewGame(twoPlayers(), GameSettings())
        state = GameEngine.stepPlayerToken(state, BoardData.CARD_CHOICE_INDEX)
        state = GameEngine.resolveLanding(state, passedStart = false)
        assertEquals(PendingAction.ChooseCardDeck, state.pendingAction)

        state = GameEngine.chooseCardDeck(state, CardDeckType.LUCK)
        val drawn = state.pendingAction as? PendingAction.CardDrawn
        assertNotNull(drawn)
        assertEquals(CardDeckType.LUCK, drawn?.card?.deck)
    }

    @Test
    fun isAiFlagPropagatesAndHumanToAiToHumanTransitionsWork() {
        var state = GameEngine.createNewGame(
            twoPlayers(),
            GameSettings(diceMode = DiceMode.ONE_DIE)
        )
        assertFalse(state.players[0].isAi)
        assertTrue(state.players[1].isAi)
        assertTrue(state.players[1].isBot)

        // Human turn 1 -> moves to القدس (1), skips, ends turn -> AI's turn!
        val humanRoll = GameEngine.rollDice(state, forcedValues = listOf(1))
        state = GameEngine.stepPlayerToken(humanRoll.state, 1)
        state = GameEngine.resolveLanding(state, passedStart = false)
        state = GameEngine.skipPendingProperty(state)
        val prevCounter = state.turnCounter
        state = GameEngine.endTurn(state)

        assertEquals(1, state.currentPlayerIndex)
        assertTrue(state.currentPlayer.isBot)
        assertTrue(state.turnCounter > prevCounter)

        // AI turn -> rolls 2 (غزة), buys automatically (1500 - 250 = 1250 >= 200), ends turn -> back to Human!
        val aiRoll = GameEngine.rollDice(state, forcedValues = listOf(2))
        state = GameEngine.stepPlayerToken(aiRoll.state, 2)
        state = GameEngine.resolveLanding(state, passedStart = false)
        assertTrue(state.pendingAction is PendingAction.BuyProperty)
        assertTrue(GameEngine.shouldAiBuyProperty(state, 2))
        state = GameEngine.buyPendingProperty(state)
        assertEquals(1, state.properties[2]?.ownerId)

        val aiManaged = GameEngine.performAiPostActionManagement(state)
        val afterAi = GameEngine.endTurn(aiManaged)
        assertEquals(0, afterAi.currentPlayerIndex)
        assertFalse(afterAi.currentPlayer.isBot)
    }

    @Test
    fun aiToAiTransitionsAndDoublesExtraTurnIncrementTurnCounter() {
        val twoAis = listOf(
            PlayerSetupConfig("نبيه (AI)", PlayerType.AI, TokenStyle.GOLD_CROWN, isAi = true),
            PlayerSetupConfig("سلمى (AI)", PlayerType.AI, TokenStyle.CYAN_COMPASS, isAi = true)
        )
        var state = GameEngine.createNewGame(twoAis, GameSettings(diceMode = DiceMode.TWO_DICE))
        assertTrue(state.currentPlayer.isAi)

        // AI 0 rolls doubles (1 + 1 = 2 -> غزة)
        val roll1 = GameEngine.rollDice(state, forcedValues = listOf(1, 1))
        assertTrue(roll1.state.hasExtraTurn)
        state = GameEngine.stepPlayerToken(roll1.state, 2)
        state = GameEngine.resolveLanding(state, passedStart = false)
        state = GameEngine.buyPendingProperty(state)
        val counterBeforeExtra = state.turnCounter
        state = GameEngine.endTurn(state)

        // Still AI 0 because of doubles, but turnCounter strictly incremented so LaunchedEffect re-fires!
        assertEquals(0, state.currentPlayerIndex)
        assertTrue(state.turnCounter > counterBeforeExtra)

        // AI 0 rolls non-doubles (2 + 3 = 5 -> 7 نادي الحظ) -> hands turn to AI 1
        val roll2 = GameEngine.rollDice(state, forcedValues = listOf(2, 3))
        state = GameEngine.stepPlayerToken(roll2.state, 7)
        state = GameEngine.resolveLanding(state, passedStart = false)
        state = GameEngine.endTurn(state)

        assertEquals(1, state.currentPlayerIndex)
        assertTrue(state.currentPlayer.isAi)
        assertEquals("سلمى (AI)", state.currentPlayer.name)
    }
}
