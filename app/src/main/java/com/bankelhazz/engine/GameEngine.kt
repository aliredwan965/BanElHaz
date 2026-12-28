package com.bankelhazz.engine

import com.bankelhazz.data.BoardData
import com.bankelhazz.data.CardDecks
import com.bankelhazz.model.BuildingTier
import com.bankelhazz.model.CardActionType
import com.bankelhazz.model.CardDeckType
import com.bankelhazz.model.ColorGroup
import com.bankelhazz.model.DiceMode
import com.bankelhazz.model.GameCard
import com.bankelhazz.model.GameSettings
import com.bankelhazz.model.GameState
import com.bankelhazz.model.LogEntry
import com.bankelhazz.model.PendingAction
import com.bankelhazz.model.Player
import com.bankelhazz.model.PlayerSetupConfig
import com.bankelhazz.model.PlayerType
import com.bankelhazz.model.PropertyState
import com.bankelhazz.model.Tile
import com.bankelhazz.model.TileType
import com.bankelhazz.model.TurnPhase
import com.bankelhazz.model.WinCondition
import kotlin.random.Random

data class MovePlan(
    val steps: List<Int>,
    val passedStart: Boolean,
    val sentToJailForTriples: Boolean = false
)

data class RollOutcome(
    val state: GameState,
    val movePlan: MovePlan?
)

/**
 * Pure game engine for بنك الحظ (Bank El-Hazz).
 * Handles all rules: dice (1 or 2), doubles, 3-doubles jail, movement, buying, rent,
 * buildings (كراج / استراحة / سوق + الأقصر solo exception), utilities, jail,
 * حظك / محاكمة cards, mortgage/sell, bankruptcy, win conditions, and AI decisions.
 */
object GameEngine {

    private var logCounter = 1L

    fun createNewGame(
        playerConfigs: List<PlayerSetupConfig>,
        settings: GameSettings
    ): GameState {
        require(playerConfigs.size in 2..4) { "عدد اللاعبين يجب أن يكون بين 2 و 4" }

        val players = playerConfigs.mapIndexed { index, config ->
            val aiFlag = config.isAi || config.type == PlayerType.AI
            Player(
                id = index,
                name = config.name.trim().ifEmpty { "لاعب ${index + 1}" },
                type = if (aiFlag) PlayerType.AI else PlayerType.HUMAN,
                isAi = aiFlag,
                tokenStyle = config.tokenStyle,
                cash = settings.startingCash,
                position = BoardData.START_INDEX
            )
        }

        val properties = BoardData.tiles
            .filter { it.isPurchasable }
            .associate { it.index to PropertyState(tileIndex = it.index) }

        val initialDice = if (settings.diceMode == DiceMode.ONE_DIE) listOf(1) else listOf(1, 1)

        var state = GameState(
            players = players,
            properties = properties,
            currentPlayerIndex = 0,
            turnNumber = 1,
            turnCounter = 1,
            phase = TurnPhase.WAITING_FOR_ROLL,
            lastDiceValues = initialDice,
            consecutiveDoubles = 0,
            hasExtraTurn = false,
            clubFinesPot = 0,
            luckDeckQueue = CardDecks.shuffledLuckIds(),
            courtDeckQueue = CardDecks.shuffledCourtIds(),
            settings = settings,
            pendingAction = PendingAction.None,
            logs = emptyList(),
            highlightedTileIndex = BoardData.START_INDEX
        )

        state = state.appendLog(
            "بدأت جولة جديدة في بنك الحظ بمشاركة ${players.size} لاعبين — بالتوفيق!",
            0xFFF59E0B
        )
        return state
    }

    /**
     * Prepares the start of the active player's turn (handles skip-turn, jail prompt,
     * and recovery from any interrupted transient phase on resume).
     */
    fun prepareTurn(state: GameState): GameState {
        if (state.phase == TurnPhase.GAME_OVER || state.winnerId != null) return state

        // Recover safely if a saved game was interrupted mid-animation
        val recovered = if ((state.phase == TurnPhase.MOVING || state.phase == TurnPhase.RESOLVING_TILE) &&
            state.pendingAction == PendingAction.None
        ) {
            state.copy(phase = TurnPhase.POST_ACTION)
        } else {
            state
        }

        val player = recovered.currentPlayer

        if (player.isBankrupt) {
            return advanceToNextPlayer(recovered)
        }

        if (player.skipNextTurn) {
            val updated = recovered.updatePlayer(player.id) { it.copy(skipNextTurn = false) }
                .appendLog("${player.name} يفوّت هذا الدور بسبب قرار المحاكمة.", 0xFFEF4444)
            return advanceToNextPlayer(updated)
        }

        if (player.inJail && recovered.pendingAction == PendingAction.None && recovered.phase == TurnPhase.WAITING_FOR_ROLL) {
            return recovered.copy(pendingAction = PendingAction.JailOptions)
        }

        return recovered
    }

    /**
     * Rolls 1 or 2 dice according to settings and returns the step-by-step movement plan.
     */
    fun rollDice(
        state: GameState,
        forcedValues: List<Int>? = null,
        random: Random = Random.Default
    ): RollOutcome {
        if (state.phase != TurnPhase.WAITING_FOR_ROLL || state.pendingAction != PendingAction.None) {
            return RollOutcome(state, null)
        }

        val player = state.currentPlayer
        val diceCount = state.settings.diceMode.diceCount
        val rolled = forcedValues ?: List(diceCount) { random.nextInt(1, 7) }
        val total = rolled.sum()
        val isDoubles = diceCount == 2 && rolled.size == 2 && rolled[0] == rolled[1]

        var nextState = state.copy(lastDiceValues = rolled)

        val diceText = if (diceCount == 2) "${rolled[0]} + ${rolled[1]} (المجموع $total)" else "$total"
        nextState = nextState.appendLog("${player.name} رمى النرد: $diceText", player.tokenStyle.hexColor)

        if (isDoubles) {
            val newDoublesCount = state.consecutiveDoubles + 1
            if (newDoublesCount >= 3) {
                nextState = sendPlayerToJail(
                    nextState.copy(consecutiveDoubles = 0, hasExtraTurn = false),
                    player.id,
                    "${player.name} حصل على دبل 3 مرات متتالية ودخل السجن فوراً!"
                ).copy(
                    phase = TurnPhase.POST_ACTION,
                    pendingAction = PendingAction.InfoNotice(
                        title = "إلى السجن!",
                        message = "حصل ${player.name} على نرد متشابه 3 مرات متتالية وتم إرساله إلى السجن مباشرة.",
                        accentHex = 0xFFEF4444
                    )
                )
                return RollOutcome(nextState, MovePlan(emptyList(), passedStart = false, sentToJailForTriples = true))
            } else {
                nextState = nextState.copy(
                    consecutiveDoubles = newDoublesCount,
                    hasExtraTurn = true
                ).appendLog("دبل! يحصل ${player.name} على دور إضافي.", 0xFFF59E0B)
            }
        } else {
            nextState = nextState.copy(consecutiveDoubles = 0, hasExtraTurn = false)
        }

        val steps = computeForwardSteps(player.position, total)
        val passedStart = (player.position + total) >= BoardData.BOARD_SIZE

        nextState = nextState.copy(phase = TurnPhase.MOVING)
        return RollOutcome(nextState, MovePlan(steps = steps, passedStart = passedStart))
    }

    fun computeForwardSteps(fromPosition: Int, stepCount: Int): List<Int> {
        if (stepCount <= 0) return emptyList()
        return (1..stepCount).map { offset ->
            (fromPosition + offset) % BoardData.BOARD_SIZE
        }
    }

    fun computeBackwardSteps(fromPosition: Int, stepCount: Int): List<Int> {
        if (stepCount <= 0) return emptyList()
        return (1..stepCount).map { offset ->
            ((fromPosition - offset) % BoardData.BOARD_SIZE + BoardData.BOARD_SIZE) % BoardData.BOARD_SIZE
        }
    }

    /**
     * Updates the active player's position during step-by-step animation.
     */
    fun stepPlayerToken(state: GameState, tileIndex: Int): GameState {
        val player = state.currentPlayer
        return state.updatePlayer(player.id) { it.copy(position = tileIndex) }
            .copy(highlightedTileIndex = tileIndex)
    }

    /**
     * Resolves the tile the active player landed on after movement completes.
     */
    fun resolveLanding(
        state: GameState,
        passedStart: Boolean,
        allowCardTrigger: Boolean = true
    ): GameState {
        var nextState = state.copy(phase = TurnPhase.RESOLVING_TILE)
        val player = nextState.currentPlayer
        val tile = BoardData.tileAt(player.position)

        // Award Start salary if passed Start (landing on index 0 also awards it once here)
        if (passedStart) {
            nextState = addCash(nextState, player.id, BoardData.START_SALARY)
                .appendLog(
                    "${player.name} مرّ بخانة البداية واستلم ${BoardData.START_SALARY} جنيه.",
                    0xFF10B981
                )
            nextState = checkWinCondition(nextState)
            if (nextState.phase == TurnPhase.GAME_OVER) return nextState
        }

        return when (tile.type) {
            TileType.START -> {
                if (!passedStart) {
                    nextState = addCash(nextState, player.id, BoardData.START_SALARY)
                        .appendLog(
                            "${player.name} وصل إلى البداية واستلم ${BoardData.START_SALARY} جنيه.",
                            0xFF10B981
                        )
                }
                checkWinCondition(nextState.copy(phase = TurnPhase.POST_ACTION))
            }

            TileType.JAIL -> {
                nextState.appendLog("${player.name} في زيارة عابرة للسجن.", 0xFF9CA3AF)
                    .copy(phase = TurnPhase.POST_ACTION)
            }

            TileType.CLUB -> {
                if (nextState.settings.clubFinesPotEnabled && nextState.clubFinesPot > 0) {
                    val pot = nextState.clubFinesPot
                    nextState = addCash(nextState, player.id, pot)
                        .copy(clubFinesPot = 0)
                        .appendLog(
                            "${player.name} نزل في نادي الحظ وربح صندوق الغرامات ($pot جنيه)!",
                            0xFFF59E0B
                        )
                        .copy(
                            phase = TurnPhase.POST_ACTION,
                            pendingAction = PendingAction.InfoNotice(
                                title = "نادي الحظ",
                                message = "مبروك! حصل ${player.name} على صندوق الغرامات المتراكم بقيمة $pot جنيه.",
                                accentHex = 0xFFF59E0B
                            )
                        )
                    checkWinCondition(nextState)
                } else {
                    nextState.appendLog("${player.name} يستريح في نادي الحظ.", 0xFF10B981)
                        .copy(phase = TurnPhase.POST_ACTION)
                }
            }

            TileType.LUCK_CARD -> {
                if (allowCardTrigger) drawCard(nextState, CardDeckType.LUCK)
                else nextState.copy(phase = TurnPhase.POST_ACTION)
            }

            TileType.COURT_CARD -> {
                if (allowCardTrigger) drawCard(nextState, CardDeckType.COURT)
                else nextState.copy(phase = TurnPhase.POST_ACTION)
            }

            TileType.CARD_CHOICE -> {
                if (allowCardTrigger) {
                    nextState.appendLog("${player.name} وصل إلى خانة الاختيار: حظك أو محاكمة.", 0xFFF59E0B)
                        .copy(pendingAction = PendingAction.ChooseCardDeck)
                } else {
                    nextState.copy(phase = TurnPhase.POST_ACTION)
                }
            }

            TileType.CITY, TileType.TRAIN_UTILITY, TileType.GAS_UTILITY -> {
                resolvePropertyLanding(nextState, tile)
            }
        }
    }

    private fun resolvePropertyLanding(state: GameState, tile: Tile): GameState {
        val player = state.currentPlayer
        val prop = state.properties[tile.index] ?: return state.copy(phase = TurnPhase.POST_ACTION)

        // Check free gas visit card buff
        if (tile.type == TileType.GAS_UTILITY && player.freeGasVisit) {
            var nextState = state.updatePlayer(player.id) { it.copy(freeGasVisit = false) }
            if (prop.ownerId == null) {
                return nextState.copy(pendingAction = PendingAction.BuyProperty(tile.index))
            }
            return nextState
                .appendLog("${player.name} استخدم قسيمة الوقود المجاني في محطة البنزين!", 0xFF10B981)
                .copy(phase = TurnPhase.POST_ACTION)
        }

        val ownerId = prop.ownerId
        if (ownerId == null) {
            // Unowned property: offer purchase
            return state.copy(pendingAction = PendingAction.BuyProperty(tile.index))
        }

        if (ownerId == player.id) {
            return state
                .appendLog("${player.name} نزل في ملكه الخاص (${tile.name}).", 0xFF9CA3AF)
                .copy(phase = TurnPhase.POST_ACTION)
        }

        if (prop.isMortgaged) {
            return state
                .appendLog("${tile.name} مرهونة حالياً — لا يوجد إيجار.", 0xFF9CA3AF)
                .copy(phase = TurnPhase.POST_ACTION)
        }

        val owner = state.players.firstOrNull { it.id == ownerId && !it.isBankrupt }
            ?: return state.copy(phase = TurnPhase.POST_ACTION)

        val rent = calculateRent(state, tile)
        val reason = when (tile.type) {
            TileType.TRAIN_UTILITY -> "تذكرة قطار الشرق السريع لصالح ${owner.name}"
            TileType.GAS_UTILITY -> "رسوم محطة البنزين (${state.lastDiceTotal} × ${BoardData.GAS_PER_PIP_FEE}) لصالح ${owner.name}"
            else -> "إيجار ${tile.name} لصالح ${owner.name}"
        }

        return chargePlayer(
            state = state,
            payerId = player.id,
            amount = rent,
            creditorId = owner.id,
            reason = reason,
            showNotice = true
        )
    }

    fun calculateRent(state: GameState, tile: Tile): Int {
        val prop = state.properties[tile.index] ?: return 0
        if (prop.isMortgaged || prop.ownerId == null) return 0
        return when (tile.type) {
            TileType.CITY -> {
                val ownsGroup = tile.colorGroup?.let { ownsFullColorGroup(state, prop.ownerId, it) } == true
                tile.rentForTier(prop.buildingTier, ownsGroup)
            }
            TileType.TRAIN_UTILITY -> BoardData.TRAIN_OWNER_FEE
            TileType.GAS_UTILITY -> state.lastDiceTotal.coerceAtLeast(1) * BoardData.GAS_PER_PIP_FEE
            else -> 0
        }
    }

    fun buyPendingProperty(state: GameState): GameState {
        val pending = state.pendingAction as? PendingAction.BuyProperty ?: return state
        val tile = BoardData.tileAt(pending.tileIndex)
        val player = state.currentPlayer

        if (player.cash < tile.price) return state

        val updatedProps = state.properties.toMutableMap()
        updatedProps[tile.index] = PropertyState(tileIndex = tile.index, ownerId = player.id)

        val nextState = state.updatePlayer(player.id) { it.copy(cash = it.cash - tile.price) }
            .copy(
                properties = updatedProps,
                pendingAction = PendingAction.None,
                phase = TurnPhase.POST_ACTION
            )
            .appendLog("${player.name} اشترى ${tile.name} بمبلغ ${tile.price} جنيه.", player.tokenStyle.hexColor)

        return checkWinCondition(nextState)
    }

    fun skipPendingProperty(state: GameState): GameState {
        val pending = state.pendingAction as? PendingAction.BuyProperty ?: return state
        val tile = BoardData.tileAt(pending.tileIndex)
        val player = state.currentPlayer

        val cleared = state.copy(pendingAction = PendingAction.None)
        // If unowned Orient Express Train is skipped, charge small transit ticket fee (25 جنيه)
        if (tile.type == TileType.TRAIN_UTILITY) {
            return chargePlayer(
                state = cleared,
                payerId = player.id,
                amount = BoardData.TRAIN_UNOWNED_FEE,
                creditorId = null,
                reason = "تذكرة قطار الشرق السريع للبنك",
                showNotice = false
            )
        }

        return cleared
            .appendLog("${player.name} تخطّى شراء ${tile.name}.", 0xFF9CA3AF)
            .copy(phase = TurnPhase.POST_ACTION)
    }

    // ==================== CARDS ====================

    fun chooseCardDeck(state: GameState, deckType: CardDeckType): GameState {
        if (state.pendingAction != PendingAction.ChooseCardDeck) return state
        return drawCard(state.copy(pendingAction = PendingAction.None), deckType)
    }

    fun drawCard(state: GameState, deckType: CardDeckType): GameState {
        val queue = when (deckType) {
            CardDeckType.LUCK -> state.luckDeckQueue.ifEmpty { CardDecks.shuffledLuckIds() }
            CardDeckType.COURT -> state.courtDeckQueue.ifEmpty { CardDecks.shuffledCourtIds() }
        }

        val drawnId = queue.first()
        val remaining = queue.drop(1).ifEmpty {
            when (deckType) {
                CardDeckType.LUCK -> CardDecks.shuffledLuckIds()
                CardDeckType.COURT -> CardDecks.shuffledCourtIds()
            }
        }

        val card = CardDecks.byId(drawnId) ?: return state.copy(phase = TurnPhase.POST_ACTION)
        val updatedState = when (deckType) {
            CardDeckType.LUCK -> state.copy(luckDeckQueue = remaining)
            CardDeckType.COURT -> state.copy(courtDeckQueue = remaining)
        }

        return updatedState
            .appendLog("${state.currentPlayer.name} سحب بطاقة ${deckType.arabicName}: ${card.title}", 0xFFF59E0B)
            .copy(pendingAction = PendingAction.CardDrawn(card))
    }

    fun executePendingCard(state: GameState): GameState {
        val pending = state.pendingAction as? PendingAction.CardDrawn ?: return state
        val card = pending.card
        val player = state.currentPlayer
        var nextState = state.copy(pendingAction = PendingAction.None)

        return when (card.action) {
            CardActionType.ADD_CASH -> {
                nextState = addCash(nextState, player.id, card.amount)
                    .appendLog("${player.name} استلم ${card.amount} جنيه (${card.title}).", 0xFF10B981)
                    .copy(phase = TurnPhase.POST_ACTION)
                checkWinCondition(nextState)
            }

            CardActionType.PAY_BANK -> {
                chargePlayer(
                    state = nextState,
                    payerId = player.id,
                    amount = card.amount,
                    creditorId = null,
                    reason = card.title,
                    showNotice = false
                )
            }

            CardActionType.MOVE_TO_START -> {
                nextState = nextState.updatePlayer(player.id) { it.copy(position = BoardData.START_INDEX) }
                    .copy(highlightedTileIndex = BoardData.START_INDEX)
                nextState = addCash(nextState, player.id, card.amount)
                    .appendLog("${player.name} انتقل إلى البداية واستلم ${card.amount} جنيه.", 0xFF10B981)
                    .copy(phase = TurnPhase.POST_ACTION)
                checkWinCondition(nextState)
            }

            CardActionType.MOVE_TO_TILE -> {
                val target = card.targetTileIndex ?: BoardData.START_INDEX
                val passedStart = card.awardSalaryIfPassedStart && target < player.position
                nextState = nextState.updatePlayer(player.id) { it.copy(position = target) }
                    .copy(highlightedTileIndex = target)
                resolveLanding(nextState, passedStart = passedStart, allowCardTrigger = true)
            }

            CardActionType.MOVE_RELATIVE -> {
                val rawPos = player.position + card.amount
                val passedStart = card.awardSalaryIfPassedStart && rawPos >= BoardData.BOARD_SIZE
                val newPos = ((rawPos % BoardData.BOARD_SIZE) + BoardData.BOARD_SIZE) % BoardData.BOARD_SIZE
                nextState = nextState.updatePlayer(player.id) { it.copy(position = newPos) }
                    .copy(highlightedTileIndex = newPos)
                resolveLanding(nextState, passedStart = passedStart, allowCardTrigger = true)
            }

            CardActionType.COLLECT_FROM_EACH_PLAYER -> {
                val opponents = nextState.activePlayers.filter { it.id != player.id }
                var totalCollected = 0
                for (opp in opponents) {
                    val paid = minOf(opp.cash, card.amount)
                    nextState = nextState.updatePlayer(opp.id) { it.copy(cash = it.cash - paid) }
                    totalCollected += paid
                }
                nextState = addCash(nextState, player.id, totalCollected)
                    .appendLog(
                        "${player.name} جمع $totalCollected جنيه من اللاعبين (${card.title}).",
                        0xFF10B981
                    )
                    .copy(phase = TurnPhase.POST_ACTION)
                checkWinCondition(nextState)
            }

            CardActionType.PAY_EACH_PLAYER -> {
                val opponents = nextState.activePlayers.filter { it.id != player.id }
                val totalOwed = opponents.size * card.amount
                if (totalOwed == 0) {
                    nextState.copy(phase = TurnPhase.POST_ACTION)
                } else if (nextState.currentPlayer.cash >= totalOwed) {
                    nextState = nextState.updatePlayer(player.id) { it.copy(cash = it.cash - totalOwed) }
                    for (opp in opponents) {
                        nextState = addCash(nextState, opp.id, card.amount)
                    }
                    checkWinCondition(
                        nextState
                            .appendLog("${player.name} دفع ${card.amount} جنيه لكل لاعب آخر.", 0xFFEF4444)
                            .copy(phase = TurnPhase.POST_ACTION)
                    )
                } else {
                    // Use DebtResolution with creditorId = -2 sentinel for distributing to opponents or simplified bank-routed compensation
                    // Distribute upon settlement or settle immediately to opponents when resolved
                    nextState.copy(
                        phase = TurnPhase.RESOLVING_TILE,
                        pendingAction = PendingAction.DebtResolution(
                            amountOwed = totalOwed,
                            creditorId = -2,
                            reason = "${card.title} (${card.amount} جنيه لكل لاعب)"
                        )
                    )
                }
            }

            CardActionType.MOVE_TO_GAS_FREE -> {
                val target = BoardData.GAS_STATION_INDEX
                val passedStart = card.awardSalaryIfPassedStart && target < player.position
                nextState = nextState.updatePlayer(player.id) {
                    it.copy(position = target, freeGasVisit = true)
                }.copy(highlightedTileIndex = target)
                resolveLanding(nextState, passedStart = passedStart, allowCardTrigger = false)
            }

            CardActionType.KEEP_JAIL_PARDON -> {
                nextState.updatePlayer(player.id) { it.copy(jailPardonCards = it.jailPardonCards + 1) }
                    .appendLog("${player.name} احتفظ ببطاقة عفو من السجن!", 0xFFF59E0B)
                    .copy(phase = TurnPhase.POST_ACTION)
            }

            CardActionType.GO_TO_JAIL -> {
                sendPlayerToJail(
                    nextState.copy(hasExtraTurn = false, consecutiveDoubles = 0),
                    player.id,
                    "${player.name} دخل السجن فوراً بأمر المحاكمة!"
                ).copy(phase = TurnPhase.POST_ACTION)
            }

            CardActionType.PAY_PER_PROPERTY -> {
                val ownedCount = nextState.properties.values.count { it.ownerId == player.id }
                val totalTax = ownedCount * card.amount
                if (totalTax == 0) {
                    nextState.appendLog("${player.name} لا يملك مدناً — لا ضريبة عقارية.", 0xFF9CA3AF)
                        .copy(phase = TurnPhase.POST_ACTION)
                } else {
                    chargePlayer(
                        state = nextState,
                        payerId = player.id,
                        amount = totalTax,
                        creditorId = null,
                        reason = "ضريبة عقارية ($ownedCount أملاك × ${card.amount} جنيه)",
                        showNotice = false
                    )
                }
            }

            CardActionType.SKIP_NEXT_TURN -> {
                nextState.updatePlayer(player.id) { it.copy(skipNextTurn = true) }
                    .appendLog("${player.name} سيفوت دوره القادم بسبب التحقيق.", 0xFFEF4444)
                    .copy(phase = TurnPhase.POST_ACTION)
            }

            CardActionType.MOVE_BACK_NEAREST_COURT -> {
                val nearestCourt = BoardData.nearestCourtBehind(player.position)
                nextState.updatePlayer(player.id) { it.copy(position = nearestCourt) }
                    .copy(
                        highlightedTileIndex = nearestCourt,
                        phase = TurnPhase.POST_ACTION
                    )
                    .appendLog("${player.name} عاد إلى أقرب خانة محاكمة للخلف.", 0xFFEF4444)
            }
        }
    }

    // ==================== JAIL ACTIONS ====================

    fun sendPlayerToJail(state: GameState, playerId: Int, logMessage: String): GameState {
        return state.updatePlayer(playerId) {
            it.copy(
                position = BoardData.JAIL_INDEX,
                inJail = true,
                jailTurnsRemaining = 2
            )
        }.copy(highlightedTileIndex = BoardData.JAIL_INDEX)
            .appendLog(logMessage, 0xFFEF4444)
    }

    fun payJailFine(state: GameState): GameState {
        val player = state.currentPlayer
        if (!player.inJail || player.cash < BoardData.JAIL_FINE) return state

        val potGain = if (state.settings.clubFinesPotEnabled) BoardData.JAIL_FINE else 0
        return state.updatePlayer(player.id) {
            it.copy(
                cash = it.cash - BoardData.JAIL_FINE,
                inJail = false,
                jailTurnsRemaining = 0
            )
        }.copy(
            clubFinesPot = state.clubFinesPot + potGain,
            pendingAction = PendingAction.None,
            phase = TurnPhase.WAITING_FOR_ROLL
        ).appendLog("${player.name} دفع كفالة ${BoardData.JAIL_FINE} جنيه وخرج من السجن.", 0xFFF59E0B)
    }

    fun useJailPardonCard(state: GameState): GameState {
        val player = state.currentPlayer
        if (!player.inJail || player.jailPardonCards <= 0) return state

        return state.updatePlayer(player.id) {
            it.copy(
                jailPardonCards = it.jailPardonCards - 1,
                inJail = false,
                jailTurnsRemaining = 0
            )
        }.copy(
            pendingAction = PendingAction.None,
            phase = TurnPhase.WAITING_FOR_ROLL
        ).appendLog("${player.name} استخدم بطاقة العفو وخرج من السجن مجاناً!", 0xFF10B981)
    }

    /**
     * In Jail: wait a turn (or roll for doubles in 2-Dice mode).
     */
    fun tryJailWaitOrRoll(
        state: GameState,
        forcedValues: List<Int>? = null,
        random: Random = Random.Default
    ): RollOutcome {
        val player = state.currentPlayer
        if (!player.inJail) return RollOutcome(state, null)

        var nextState = state.copy(pendingAction = PendingAction.None)

        if (state.settings.diceMode == DiceMode.TWO_DICE) {
            val rolled = forcedValues ?: List(2) { random.nextInt(1, 7) }
            val isDoubles = rolled.size == 2 && rolled[0] == rolled[1]
            nextState = nextState.copy(lastDiceValues = rolled)

            if (isDoubles) {
                val total = rolled.sum()
                nextState = nextState.updatePlayer(player.id) {
                    it.copy(inJail = false, jailTurnsRemaining = 0)
                }.appendLog(
                    "${player.name} رمى دبل (${rolled[0]} + ${rolled[1]}) وخرج من السجن!",
                    0xFF10B981
                ).copy(
                    phase = TurnPhase.MOVING,
                    hasExtraTurn = false,
                    consecutiveDoubles = 0
                )
                val steps = computeForwardSteps(BoardData.JAIL_INDEX, total)
                val passedStart = (BoardData.JAIL_INDEX + total) >= BoardData.BOARD_SIZE
                return RollOutcome(nextState, MovePlan(steps = steps, passedStart = passedStart))
            }
        }

        val remaining = player.jailTurnsRemaining - 1
        return if (remaining <= 0) {
            nextState = nextState.updatePlayer(player.id) {
                it.copy(inJail = false, jailTurnsRemaining = 0)
            }.appendLog(
                "${player.name} أنهى مدة السجن وأصبح حراً في دوره القادم.",
                0xFFF59E0B
            ).copy(phase = TurnPhase.POST_ACTION)
            RollOutcome(nextState, null)
        } else {
            nextState = nextState.updatePlayer(player.id) {
                it.copy(jailTurnsRemaining = remaining)
            }.appendLog(
                "${player.name} بقي في السجن (يتبقى $remaining دور).",
                0xFFEF4444
            ).copy(phase = TurnPhase.POST_ACTION)
            RollOutcome(nextState, null)
        }
    }

    // ==================== BUILDINGS & PROPERTIES ====================

    fun ownsFullColorGroup(state: GameState, playerId: Int, group: ColorGroup): Boolean {
        val groupTiles = BoardData.tilesInGroup(group)
        if (groupTiles.isEmpty()) return false
        return groupTiles.all { tile ->
            val prop = state.properties[tile.index]
            prop != null && prop.ownerId == playerId
        }
    }

    fun canBuildOn(state: GameState, playerId: Int, tileIndex: Int): Boolean {
        val tile = BoardData.tileAt(tileIndex)
        if (tile.type != TileType.CITY) return false
        val group = tile.colorGroup ?: return false
        val prop = state.properties[tileIndex] ?: return false
        if (prop.ownerId != playerId || prop.isMortgaged) return false
        val nextTier = prop.buildingTier.next() ?: return false

        // Luxor (Group 8) is a solo group, so ownsFullColorGroup returns true when owned alone!
        if (!ownsFullColorGroup(state, playerId, group)) return false

        // Ensure no city in the same group is currently mortgaged
        val anyMortgagedInGroup = BoardData.tilesInGroup(group).any { t ->
            state.properties[t.index]?.isMortgaged == true
        }
        if (anyMortgagedInGroup) return false

        val player = state.players.firstOrNull { it.id == playerId } ?: return false
        return player.cash >= tile.buildCost(nextTier)
    }

    fun buildOnCity(state: GameState, playerId: Int, tileIndex: Int): GameState {
        if (!canBuildOn(state, playerId, tileIndex)) return state
        val tile = BoardData.tileAt(tileIndex)
        val prop = state.properties[tileIndex] ?: return state
        val nextTier = prop.buildingTier.next() ?: return state
        val cost = tile.buildCost(nextTier)
        val player = state.players.first { it.id == playerId }

        val updatedProps = state.properties.toMutableMap()
        updatedProps[tileIndex] = prop.copy(buildingTier = nextTier)

        return state.updatePlayer(playerId) { it.copy(cash = it.cash - cost) }
            .copy(properties = updatedProps)
            .appendLog(
                "${player.name} بنى ${nextTier.arabicName} في ${tile.name} مقابل $cost جنيه.",
                tile.colorGroup?.hexColor ?: 0xFFF59E0B
            )
    }

    fun canSellBuilding(state: GameState, playerId: Int, tileIndex: Int): Boolean {
        val prop = state.properties[tileIndex] ?: return false
        return prop.ownerId == playerId && prop.buildingTier != BuildingTier.NONE
    }

    fun sellBuilding(state: GameState, playerId: Int, tileIndex: Int): GameState {
        if (!canSellBuilding(state, playerId, tileIndex)) return state
        val tile = BoardData.tileAt(tileIndex)
        val prop = state.properties[tileIndex] ?: return state
        val prevTier = prop.buildingTier.previous() ?: return state
        val refund = tile.sellBuildingRefund(prop.buildingTier)
        val player = state.players.first { it.id == playerId }

        val updatedProps = state.properties.toMutableMap()
        updatedProps[tileIndex] = prop.copy(buildingTier = prevTier)

        return addCash(state, playerId, refund)
            .copy(properties = updatedProps)
            .appendLog(
                "${player.name} باع ${prop.buildingTier.arabicName} في ${tile.name} واسترد $refund جنيه.",
                0xFFF59E0B
            )
    }

    fun canMortgage(state: GameState, playerId: Int, tileIndex: Int): Boolean {
        val prop = state.properties[tileIndex] ?: return false
        return prop.ownerId == playerId && !prop.isMortgaged && prop.buildingTier == BuildingTier.NONE
    }

    fun mortgageProperty(state: GameState, playerId: Int, tileIndex: Int): GameState {
        if (!canMortgage(state, playerId, tileIndex)) return state
        val tile = BoardData.tileAt(tileIndex)
        val prop = state.properties[tileIndex] ?: return state
        val value = tile.mortgageValue()
        val player = state.players.first { it.id == playerId }

        val updatedProps = state.properties.toMutableMap()
        updatedProps[tileIndex] = prop.copy(isMortgaged = true)

        return addCash(state, playerId, value)
            .copy(properties = updatedProps)
            .appendLog("${player.name} رهن ${tile.name} وحصل على $value جنيه.", 0xFFF59E0B)
    }

    fun canUnmortgage(state: GameState, playerId: Int, tileIndex: Int): Boolean {
        val prop = state.properties[tileIndex] ?: return false
        val tile = BoardData.tileAt(tileIndex)
        val player = state.players.firstOrNull { it.id == playerId } ?: return false
        return prop.ownerId == playerId && prop.isMortgaged && player.cash >= tile.unmortgageCost()
    }

    fun unmortgageProperty(state: GameState, playerId: Int, tileIndex: Int): GameState {
        if (!canUnmortgage(state, playerId, tileIndex)) return state
        val tile = BoardData.tileAt(tileIndex)
        val prop = state.properties[tileIndex] ?: return state
        val cost = tile.unmortgageCost()
        val player = state.players.first { it.id == playerId }

        val updatedProps = state.properties.toMutableMap()
        updatedProps[tileIndex] = prop.copy(isMortgaged = false)

        return state.updatePlayer(playerId) { it.copy(cash = it.cash - cost) }
            .copy(properties = updatedProps)
            .appendLog("${player.name} فكّ رهن ${tile.name} مقابل $cost جنيه.", 0xFF10B981)
    }

    fun sellPropertyToBank(state: GameState, playerId: Int, tileIndex: Int): GameState {
        val prop = state.properties[tileIndex] ?: return state
        if (prop.ownerId != playerId) return state
        val tile = BoardData.tileAt(tileIndex)
        val player = state.players.first { it.id == playerId }

        // Refund building tiers + 50% property value if not already mortgaged
        var refund = if (prop.isMortgaged) 0 else tile.mortgageValue()
        var tier: BuildingTier? = prop.buildingTier
        while (tier != null && tier != BuildingTier.NONE) {
            refund += tile.sellBuildingRefund(tier)
            tier = tier.previous()
        }

        val updatedProps = state.properties.toMutableMap()
        updatedProps[tileIndex] = PropertyState(tileIndex = tileIndex, ownerId = null)

        return addCash(state, playerId, refund)
            .copy(properties = updatedProps)
            .appendLog("${player.name} باع ${tile.name} للبنك مقابل $refund جنيه.", 0xFFEF4444)
    }

    // ==================== PAYMENTS, DEBT & BANKRUPTCY ====================

    fun chargePlayer(
        state: GameState,
        payerId: Int,
        amount: Int,
        creditorId: Int?,
        reason: String,
        showNotice: Boolean
    ): GameState {
        if (amount <= 0) return state.copy(phase = TurnPhase.POST_ACTION)
        val payer = state.players.first { it.id == payerId }

        if (payer.cash >= amount) {
            var nextState = state.updatePlayer(payerId) { it.copy(cash = it.cash - amount) }
            if (creditorId != null && creditorId >= 0) {
                nextState = addCash(nextState, creditorId, amount)
            } else if (creditorId == null && nextState.settings.clubFinesPotEnabled) {
                nextState = nextState.copy(clubFinesPot = nextState.clubFinesPot + amount)
            }

            nextState = nextState.appendLog("${payer.name} دفع $amount جنيه ($reason).", 0xFFEF4444)
            nextState = nextState.copy(
                phase = TurnPhase.POST_ACTION,
                pendingAction = if (showNotice) {
                    PendingAction.InfoNotice(
                        title = "دفع إيجار / رسوم",
                        message = "دفع ${payer.name} مبلغ $amount جنيه — $reason.",
                        accentHex = 0xFFEF4444
                    )
                } else {
                    PendingAction.None
                }
            )
            return checkWinCondition(nextState)
        }

        // Insufficient cash: trigger debt resolution so player can mortgage/sell or go bankrupt
        return state.copy(
            phase = TurnPhase.RESOLVING_TILE,
            pendingAction = PendingAction.DebtResolution(
                amountOwed = amount,
                creditorId = creditorId,
                reason = reason
            )
        ).appendLog(
            "${payer.name} لا يملك رصيداً كافياً لسداد $amount جنيه ($reason)!",
            0xFFEF4444
        )
    }

    fun settlePendingDebt(state: GameState): GameState {
        val debt = state.pendingAction as? PendingAction.DebtResolution ?: return state
        val player = state.currentPlayer
        if (player.cash < debt.amountOwed) return state

        var nextState = state.updatePlayer(player.id) { it.copy(cash = it.cash - debt.amountOwed) }
            .copy(pendingAction = PendingAction.None, phase = TurnPhase.POST_ACTION)

        when {
            debt.creditorId == -2 -> {
                val opponents = nextState.activePlayers.filter { it.id != player.id }
                val share = if (opponents.isNotEmpty()) debt.amountOwed / opponents.size else 0
                for (opp in opponents) {
                    nextState = addCash(nextState, opp.id, share)
                }
            }
            debt.creditorId != null && debt.creditorId >= 0 -> {
                nextState = addCash(nextState, debt.creditorId, debt.amountOwed)
            }
            else -> {
                if (nextState.settings.clubFinesPotEnabled) {
                    nextState = nextState.copy(clubFinesPot = nextState.clubFinesPot + debt.amountOwed)
                }
            }
        }

        nextState = nextState.appendLog(
            "${player.name} سدّد مبلغ ${debt.amountOwed} جنيه (${debt.reason}).",
            0xFF10B981
        )
        return checkWinCondition(nextState)
    }

    fun declareBankruptcy(state: GameState): GameState {
        val debt = state.pendingAction as? PendingAction.DebtResolution
        val player = state.currentPlayer

        var nextState = state
        val remainingCash = player.cash.coerceAtLeast(0)

        if (debt?.creditorId != null && debt.creditorId >= 0 && remainingCash > 0) {
            nextState = addCash(nextState, debt.creditorId, remainingCash)
        } else if (debt?.creditorId == -2 && remainingCash > 0) {
            val opponents = nextState.activePlayers.filter { it.id != player.id }
            val share = if (opponents.isNotEmpty()) remainingCash / opponents.size else 0
            for (opp in opponents) {
                nextState = addCash(nextState, opp.id, share)
            }
        }

        val updatedProps = nextState.properties.mapValues { (_, prop) ->
            if (prop.ownerId == player.id) PropertyState(tileIndex = prop.tileIndex) else prop
        }

        nextState = nextState.updatePlayer(player.id) {
            it.copy(cash = 0, isBankrupt = true, inJail = false)
        }.copy(
            properties = updatedProps,
            pendingAction = PendingAction.None,
            hasExtraTurn = false,
            consecutiveDoubles = 0,
            phase = TurnPhase.POST_ACTION
        ).appendLog("أعلن ${player.name} إفلاسه وخرج من المنافسة!", 0xFFEF4444)

        nextState = checkWinCondition(nextState)
        return if (nextState.phase == TurnPhase.GAME_OVER) nextState else advanceToNextPlayer(nextState)
    }

    fun dismissInfoNotice(state: GameState): GameState {
        if (state.pendingAction is PendingAction.InfoNotice) {
            return state.copy(pendingAction = PendingAction.None)
        }
        return state
    }

    // ==================== TURN & WIN CONDITIONS ====================

    fun endTurn(state: GameState): GameState {
        if (state.phase == TurnPhase.GAME_OVER) return state
        if (state.pendingAction != PendingAction.None) return state

        val checked = checkWinCondition(state)
        if (checked.phase == TurnPhase.GAME_OVER) return checked

        val player = checked.currentPlayer
        if (checked.hasExtraTurn && !player.inJail && !player.isBankrupt) {
            return checked.copy(
                turnCounter = checked.turnCounter + 1,
                hasExtraTurn = false,
                phase = TurnPhase.WAITING_FOR_ROLL
            )
        }

        return advanceToNextPlayer(checked)
    }

    private fun advanceToNextPlayer(state: GameState): GameState {
        val checked = checkWinCondition(state)
        if (checked.phase == TurnPhase.GAME_OVER) return checked

        val count = checked.players.size
        var nextIndex = (checked.currentPlayerIndex + 1) % count
        var guard = 0
        while (checked.players[nextIndex].isBankrupt && guard < count) {
            nextIndex = (nextIndex + 1) % count
            guard++
        }

        val nextTurnNumber = if (nextIndex <= checked.currentPlayerIndex) {
            checked.turnNumber + 1
        } else {
            checked.turnNumber
        }

        val nextState = checked.copy(
            currentPlayerIndex = nextIndex,
            turnNumber = nextTurnNumber,
            turnCounter = checked.turnCounter + 1,
            phase = TurnPhase.WAITING_FOR_ROLL,
            consecutiveDoubles = 0,
            hasExtraTurn = false,
            pendingAction = PendingAction.None
        )
        return prepareTurn(nextState)
    }

    fun checkWinCondition(state: GameState): GameState {
        if (state.winnerId != null) return state
        val active = state.activePlayers

        // Last standing wins in both modes if everyone else is bankrupt
        if (active.size == 1) {
            val winner = active.first()
            val reason = "فاز ${winner.name} بصفته آخر لاعب غير مفلس في بنك الحظ!"
            return state.copy(
                winnerId = winner.id,
                phase = TurnPhase.GAME_OVER,
                pendingAction = PendingAction.GameOver(winner.id, reason)
            ).appendLog("🏆 $reason", 0xFFF59E0B)
        }

        if (state.settings.winCondition == WinCondition.TARGET_WEALTH) {
            val target = state.settings.targetWealth
            val winner = active.firstOrNull { it.cash >= target }
            if (winner != null) {
                val reason = "وصل ${winner.name} إلى المستهدف ($target جنيه) برصيد ${winner.cash} جنيه!"
                return state.copy(
                    winnerId = winner.id,
                    phase = TurnPhase.GAME_OVER,
                    pendingAction = PendingAction.GameOver(winner.id, reason)
                ).appendLog("🏆 $reason", 0xFFF59E0B)
            }
        }

        return state
    }

    /**
     * Computes player's total net worth (cash + property prices + building values).
     */
    fun calculateNetWorth(state: GameState, playerId: Int): Int {
        val player = state.players.firstOrNull { it.id == playerId } ?: return 0
        var total = player.cash
        state.properties.values.filter { it.ownerId == playerId }.forEach { prop ->
            val tile = BoardData.tileAt(prop.tileIndex)
            total += if (prop.isMortgaged) tile.mortgageValue() else tile.price
            var tier: BuildingTier? = prop.buildingTier
            while (tier != null && tier != BuildingTier.NONE) {
                total += tile.buildCost(tier)
                tier = tier.previous()
            }
        }
        return total
    }

    // ==================== AI LOGIC ====================

    /**
     * Executes one smart AI decision step for the current pending action or post-action phase.
     */
    fun performAiPostActionManagement(state: GameState): GameState {
        var current = state
        val player = current.currentPlayer

        // 1. Unmortgage profitable properties if flush with cash
        val mortgaged = current.properties.values.filter { it.ownerId == player.id && it.isMortgaged }
        for (prop in mortgaged) {
            val tile = BoardData.tileAt(prop.tileIndex)
            if (current.currentPlayer.cash >= tile.unmortgageCost() + 350) {
                current = unmortgageProperty(current, player.id, prop.tileIndex)
            }
        }

        // 2. Don't spend below win threshold if very close to winning in TARGET_WEALTH mode
        val nearTargetWin = current.settings.winCondition == WinCondition.TARGET_WEALTH &&
            current.currentPlayer.cash >= current.settings.targetWealth - 250

        if (!nearTargetWin) {
            // Strategically build on Luxor or completed color groups when having surplus cash
            val buildable = current.properties.values
                .filter { it.ownerId == player.id && canBuildOn(current, player.id, it.tileIndex) }
                .sortedByDescending { BoardData.tileAt(it.tileIndex).price }

            for (prop in buildable) {
                val tile = BoardData.tileAt(prop.tileIndex)
                val nextTier = prop.buildingTier.next() ?: continue
                val cost = tile.buildCost(nextTier)
                if (current.currentPlayer.cash - cost >= 250) {
                    current = buildOnCity(current, player.id, prop.tileIndex)
                    break // Build one upgrade per turn to keep pacing natural
                }
            }
        }

        return current
    }

    fun shouldAiBuyProperty(state: GameState, tileIndex: Int): Boolean {
        val player = state.currentPlayer
        val tile = BoardData.tileAt(tileIndex)
        if (player.cash < tile.price) return false

        // Don't spend if very close to target wealth win
        if (state.settings.winCondition == WinCondition.TARGET_WEALTH &&
            player.cash >= state.settings.targetWealth - 150
        ) {
            return false
        }

        val isLuxor = tile.index == BoardData.LUXOR_INDEX
        val completesGroup = tile.colorGroup?.let { group ->
            val others = BoardData.tilesInGroup(group).filter { it.index != tile.index }
            others.isNotEmpty() && others.all { state.properties[it.index]?.ownerId == player.id }
        } == true

        val reserveNeeded = if (isLuxor || completesGroup) 100 else 200
        return (player.cash - tile.price) >= reserveNeeded
    }

    fun resolveAiDebt(state: GameState): GameState {
        var current = state
        val debt = current.pendingAction as? PendingAction.DebtResolution ?: return current
        val playerId = current.currentPlayer.id

        // Step 1: sell buildings on lowest-value properties first
        while (current.currentPlayer.cash < debt.amountOwed) {
            val withBuildings = current.properties.values
                .filter { it.ownerId == playerId && it.buildingTier != BuildingTier.NONE }
                .sortedBy { BoardData.tileAt(it.tileIndex).price }
            val nextToSell = withBuildings.firstOrNull() ?: break
            current = sellBuilding(current, playerId, nextToSell.tileIndex)
        }

        // Step 2: mortgage unmortgaged properties
        while (current.currentPlayer.cash < debt.amountOwed) {
            val mortgageable = current.properties.values
                .filter { it.ownerId == playerId && !it.isMortgaged && it.buildingTier == BuildingTier.NONE }
                .sortedBy { BoardData.tileAt(it.tileIndex).price }
            val nextToMortgage = mortgageable.firstOrNull() ?: break
            current = mortgageProperty(current, playerId, nextToMortgage.tileIndex)
        }

        return if (current.currentPlayer.cash >= debt.amountOwed) {
            settlePendingDebt(current)
        } else {
            declareBankruptcy(current)
        }
    }

    // ==================== HELPERS ====================

    private fun addCash(state: GameState, playerId: Int, amount: Int): GameState {
        if (amount == 0) return state
        return state.updatePlayer(playerId) { it.copy(cash = it.cash + amount) }
    }

    private fun GameState.updatePlayer(playerId: Int, transform: (Player) -> Player): GameState {
        val updated = players.map { if (it.id == playerId) transform(it) else it }
        return copy(players = updated)
    }

    private fun GameState.appendLog(message: String, accentHex: Long): GameState {
        val entry = LogEntry(
            id = logCounter++,
            turnNumber = turnNumber,
            message = message,
            accentHex = accentHex
        )
        return copy(logs = (listOf(entry) + logs).take(80))
    }
}
