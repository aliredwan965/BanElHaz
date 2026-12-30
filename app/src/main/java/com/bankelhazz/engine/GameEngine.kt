package com.bankelhazz.engine

import com.bankelhazz.data.BoardData
import com.bankelhazz.data.CardDecks
import com.bankelhazz.model.BuildingTier
import com.bankelhazz.model.CardActionType
import com.bankelhazz.model.CardDeckType
import com.bankelhazz.model.CashPaymentBreakdown
import com.bankelhazz.model.ColorGroup
import com.bankelhazz.model.DiceMode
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
import kotlin.math.roundToInt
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
 * Authentic Egyptian "بنك الحظ" (Bank El-Hazz) pure game engine.
 * Supports 2-6 players, Starting Wheel, 1200 EGP start, +250 Start salary,
 * 9 color groups, direct/upgrade buildings (75% return, group wipe on mortgage),
 * Club (max 2 members @ 150 EGP, 20 EGP fee), Gas Station (300 EGP / 40 EGP fee),
 * Express Bus (double next roll), Jail (1-turn auto free exit + auto بطاقة الأمان),
 * FIFO حظك & محاكمة decks, auto البنك يدفع عنك, Direct Sale, Secret Auction,
 * 25% mortgaged rent, auto-liquidation before bankruptcy, and full AI.
 */
object GameEngine {

    private var logCounter = 1L
    private var paymentCounter = 1L
    private val BILL_DENOMINATIONS = listOf(500, 200, 100, 50, 20, 10, 5)

    fun createNewGame(
        playerConfigs: List<PlayerSetupConfig>,
        settings: GameSettings,
        skipStartingWheel: Boolean = false
    ): GameState {
        require(playerConfigs.size in 2..6) { "عدد اللاعبين يجب أن يكون بين 2 و 6" }

        val players = playerConfigs.mapIndexed { index, config ->
            val aiFlag = config.isAi || config.type == PlayerType.AI
            Player(
                id = index,
                name = config.name.trim().ifEmpty { "لاعب ${index + 1}" },
                type = if (aiFlag) PlayerType.AI else PlayerType.HUMAN,
                isAi = aiFlag,
                avatar = config.avatar,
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
            phase = if (skipStartingWheel) TurnPhase.WAITING_FOR_ROLL else TurnPhase.STARTING_WHEEL,
            lastDiceValues = initialDice,
            consecutiveDoubles = 0,
            hasExtraTurn = false,
            clubMemberIds = emptyList(),
            luckDeckQueue = CardDecks.shuffledLuckIds(),
            courtDeckQueue = CardDecks.shuffledCourtIds(),
            settings = settings,
            pendingAction = PendingAction.None,
            logs = emptyList(),
            highlightedTileIndex = BoardData.START_INDEX
        )

        state = state.appendLog(
            "بدأت جولة جديدة في بنك الحظ بمشاركة ${players.size} لاعبين — رأس المال ${settings.startingCash} جنيه لكل لاعب!",
            0xFFF59E0B
        )
        return state
    }

    /**
     * Completes the Starting Wheel ("عجلة البداية") and gives Turn 1 to the selected player.
     */
    fun selectStartingPlayer(state: GameState, playerIndex: Int): GameState {
        val safeIdx = playerIndex.coerceIn(0, state.players.lastIndex)
        val starter = state.players[safeIdx]
        return state.copy(
            currentPlayerIndex = safeIdx,
            turnCounter = state.turnCounter + 1,
            phase = TurnPhase.WAITING_FOR_ROLL,
            pendingAction = PendingAction.None
        ).appendLog("🎡 عجلة البداية اختارت ${starter.name} ليبدأ اللعب أولاً!", starter.tokenStyle.hexColor)
    }

    /**
     * Prepares the start of the active player's turn:
     * - Recovers safely from any interrupted transient phase on resume.
     * - Handles automatic 1-turn Jail skip and FREE release on the following turn.
     */
    fun prepareTurn(state: GameState): GameState {
        if (state.phase == TurnPhase.GAME_OVER || state.winnerId != null) return state
        if (state.phase == TurnPhase.STARTING_WHEEL) return state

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

        // Authentic Jail rule: miss 1 turn, then exit automatically for FREE on the following turn!
        if (player.inJail) {
            val remaining = player.jailTurnsRemaining - 1
            val released = remaining <= 0
            val updated = recovered.updatePlayer(player.id) {
                it.copy(
                    inJail = !released,
                    jailTurnsRemaining = remaining.coerceAtLeast(0)
                )
            }.appendLog(
                "${player.name} يقضي دوره في السجن (دور واحد) وسيخرج مجاناً في دوره القادم.",
                0xFFEF4444
            )
            return advanceToNextPlayer(updated)
        }

        return recovered
    }

    /**
     * Rolls 1 or 2 dice according to settings (and doubles movement if Express Bus buff is active).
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
        val baseTotal = rolled.sum()
        val hadExpressBus = player.doubleNextRoll
        val effectiveTotal = if (hadExpressBus) baseTotal * 2 else baseTotal
        val isDoubles = diceCount == 2 && rolled.size == 2 && rolled[0] == rolled[1]

        var nextState = state.copy(lastDiceValues = rolled)
        if (hadExpressBus) {
            nextState = nextState.updatePlayer(player.id) { it.copy(doubleNextRoll = false) }
        }

        val diceText = if (diceCount == 2) "${rolled[0]} + ${rolled[1]} ($baseTotal)" else "$baseTotal"
        val busNote = if (hadExpressBus) " × 2 بالأتوبيس السريع = $effectiveTotal خطوة!" else ""
        nextState = nextState.appendLog("${player.name} رمى النرد: $diceText$busNote", player.tokenStyle.hexColor)

        if (isDoubles) {
            val newDoublesCount = state.consecutiveDoubles + 1
            if (newDoublesCount >= 3) {
                nextState = attemptSendToJail(
                    nextState.copy(consecutiveDoubles = 0, hasExtraTurn = false),
                    player.id,
                    "${player.name} حصل على دبل 3 مرات متتالية!"
                ).copy(phase = TurnPhase.POST_ACTION)
                return RollOutcome(nextState, MovePlan(emptyList(), passedStart = false, sentToJailForTriples = true))
            } else {
                nextState = nextState.copy(
                    consecutiveDoubles = newDoublesCount,
                    hasExtraTurn = true
                ).appendLog("دبل! يحصل ${player.name} على رمية إضافية.", 0xFFF59E0B)
            }
        } else {
            nextState = nextState.copy(consecutiveDoubles = 0, hasExtraTurn = false)
        }

        val steps = computeForwardSteps(player.position, effectiveTotal)
        val passedStart = (player.position + effectiveTotal) >= BoardData.BOARD_SIZE

        nextState = nextState.copy(phase = TurnPhase.MOVING)
        return RollOutcome(nextState, MovePlan(steps = steps, passedStart = passedStart))
    }

    fun computeForwardSteps(fromPosition: Int, stepCount: Int): List<Int> {
        if (stepCount <= 0) return emptyList()
        return (1..stepCount).map { offset ->
            (fromPosition + offset) % BoardData.BOARD_SIZE
        }
    }

    fun stepPlayerToken(state: GameState, tileIndex: Int): GameState {
        val player = state.currentPlayer
        return state.updatePlayer(player.id) { it.copy(position = tileIndex) }
            .copy(highlightedTileIndex = tileIndex)
    }

    /**
     * Resolves the landed tile after step-by-step movement completes.
     */
    fun resolveLanding(
        state: GameState,
        passedStart: Boolean,
        allowCardTrigger: Boolean = true
    ): GameState {
        var nextState = state.copy(phase = TurnPhase.RESOLVING_TILE)
        val player = nextState.currentPlayer
        val tile = BoardData.tileAt(player.position)

        // +250 جنيه every time a player passes or lands on البداية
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
                // Authentic rule: landing on السجن sends the player to Jail (unless protected by بطاقة الأمان)
                attemptSendToJail(
                    nextState.copy(hasExtraTurn = false, consecutiveDoubles = 0),
                    player.id,
                    "${player.name} نزل في خانة السجن!"
                ).copy(phase = TurnPhase.POST_ACTION)
            }

            TileType.EXPRESS_BUS -> {
                nextState.updatePlayer(player.id) { it.copy(doubleNextRoll = true) }
                    .appendLog(
                        "🚌 ${player.name} ركب الأتوبيس السريع — سيتحرك ضعف رقم النرد في دوره القادم!",
                        0xFFF59E0B
                    )
                    .copy(phase = TurnPhase.POST_ACTION)
            }

            TileType.CLUB -> {
                resolveClubLanding(nextState)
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

            TileType.CITY, TileType.GAS_UTILITY -> {
                resolvePropertyLanding(nextState, tile)
            }
        }
    }

    // ==================== CLUB (النادي) ====================

    private fun resolveClubLanding(state: GameState): GameState {
        val player = state.currentPlayer
        if (player.id in state.clubMemberIds) {
            return state
                .appendLog("🏆 ${player.name} عضو في النادي — دخول مجاني!", 0xFF10B981)
                .copy(phase = TurnPhase.POST_ACTION)
        }

        val spotsAvailable = state.clubMemberIds.size < BoardData.CLUB_MAX_MEMBERS
        if (spotsAvailable && player.cash >= BoardData.CLUB_MEMBERSHIP_PRICE) {
            return state.copy(pendingAction = PendingAction.ClubMembershipOffer)
        }

        return chargePlayer(
            state = state,
            payerId = player.id,
            amount = BoardData.CLUB_NON_MEMBER_FEE,
            creditorId = null,
            reason = "رسوم دخول النادي (${BoardData.CLUB_NON_MEMBER_FEE} جنيه)"
        )
    }

    fun buyClubMembership(state: GameState): GameState {
        if (state.pendingAction != PendingAction.ClubMembershipOffer) return state
        val player = state.currentPlayer
        if (state.clubMemberIds.size >= BoardData.CLUB_MAX_MEMBERS ||
            player.id in state.clubMemberIds ||
            player.cash < BoardData.CLUB_MEMBERSHIP_PRICE
        ) {
            return payClubEntryFee(state)
        }

        val payment = buildCashPayment(
            payerName = player.name,
            receiverName = "النادي",
            amountDue = BoardData.CLUB_MEMBERSHIP_PRICE,
            reason = "عضوية النادي الدائمة"
        )

        return state.updatePlayer(player.id) { it.copy(cash = it.cash - BoardData.CLUB_MEMBERSHIP_PRICE) }
            .copy(
                clubMemberIds = state.clubMemberIds + player.id,
                pendingAction = PendingAction.None,
                phase = TurnPhase.POST_ACTION,
                lastPayment = payment
            )
            .appendLog(
                "🏆 ${player.name} اشترى عضوية النادي الدائمة بمبلغ ${BoardData.CLUB_MEMBERSHIP_PRICE} جنيه!",
                0xFFF59E0B
            )
    }

    fun payClubEntryFee(state: GameState): GameState {
        val cleared = state.copy(pendingAction = PendingAction.None)
        return chargePlayer(
            state = cleared,
            payerId = cleared.currentPlayer.id,
            amount = BoardData.CLUB_NON_MEMBER_FEE,
            creditorId = null,
            reason = "رسوم دخول النادي (${BoardData.CLUB_NON_MEMBER_FEE} جنيه)"
        )
    }

    // ==================== PROPERTIES & RENT ====================

    private fun resolvePropertyLanding(state: GameState, tile: Tile): GameState {
        val player = state.currentPlayer
        val prop = state.properties[tile.index] ?: return state.copy(phase = TurnPhase.POST_ACTION)

        if (tile.type == TileType.GAS_UTILITY && player.freeGasVisit) {
            val nextState = state.updatePlayer(player.id) { it.copy(freeGasVisit = false) }
            if (prop.ownerId == null) {
                return nextState.copy(pendingAction = PendingAction.BuyProperty(tile.index))
            }
            return nextState
                .appendLog("⛽ ${player.name} زار محطة البنزين بدون دفع رسوم (بطاقة حظك)!", 0xFF10B981)
                .copy(phase = TurnPhase.POST_ACTION)
        }

        val ownerId = prop.ownerId
        if (ownerId == null) {
            return state.copy(pendingAction = PendingAction.BuyProperty(tile.index))
        }

        if (ownerId == player.id) {
            return state
                .appendLog("${player.name} نزل في ملكه الخاص (${tile.name}).", 0xFF9CA3AF)
                .copy(phase = TurnPhase.POST_ACTION)
        }

        val owner = state.players.firstOrNull { it.id == ownerId && !it.isBankrupt }
            ?: return state.copy(phase = TurnPhase.POST_ACTION)

        val rent = calculateRent(state, tile)
        val mortgageNote = if (prop.isMortgaged) " (ربع الإيجار - مرهونة)" else ""
        val reason = if (tile.type == TileType.GAS_UTILITY) {
            "رسوم محطة البنزين$mortgageNote لصالح ${owner.name}"
        } else {
            "إيجار ${tile.name}$mortgageNote لصالح ${owner.name}"
        }

        return chargePlayer(
            state = state,
            payerId = player.id,
            amount = rent,
            creditorId = owner.id,
            reason = reason
        )
    }

    fun calculateRent(state: GameState, tile: Tile): Int {
        val prop = state.properties[tile.index] ?: return 0
        if (prop.ownerId == null) return 0
        if (prop.isMortgaged) {
            // Authentic rule: mortgaged properties still collect 25% (ربع) of base rent!
            return tile.mortgagedRent()
        }
        return when (tile.type) {
            TileType.CITY -> {
                val ownsGroup = tile.colorGroup?.let { ownsFullColorGroup(state, prop.ownerId, it) } == true
                tile.rentForTier(prop.buildingTier, ownsGroup, isMortgaged = false)
            }
            TileType.GAS_UTILITY -> BoardData.GAS_STATION_FEE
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

        val payment = buildCashPayment(
            payerName = player.name,
            receiverName = "البنك",
            amountDue = tile.price,
            reason = "شراء ${tile.name}"
        )

        val nextState = state.updatePlayer(player.id) { it.copy(cash = it.cash - tile.price) }
            .copy(
                properties = updatedProps,
                pendingAction = PendingAction.None,
                phase = TurnPhase.POST_ACTION,
                lastPayment = payment
            )
            .appendLog("${player.name} اشترى ${tile.name} بمبلغ ${tile.price} جنيه.", player.tokenStyle.hexColor)

        return checkWinCondition(nextState)
    }

    fun skipPendingProperty(state: GameState): GameState {
        val pending = state.pendingAction as? PendingAction.BuyProperty ?: return state
        val tile = BoardData.tileAt(pending.tileIndex)
        val player = state.currentPlayer

        return state.copy(pendingAction = PendingAction.None, phase = TurnPhase.POST_ACTION)
            .appendLog("${player.name} تخطّى شراء ${tile.name}.", 0xFF9CA3AF)
    }

    // ==================== CARDS (STRICT FIFO QUEUE) ====================

    fun chooseCardDeck(state: GameState, deckType: CardDeckType): GameState {
        if (state.pendingAction != PendingAction.ChooseCardDeck) return state
        return drawCard(state.copy(pendingAction = PendingAction.None), deckType)
    }

    /**
     * Draws top card and places it at the BOTTOM of the FIFO queue so it won't reappear
     * until all other 11 cards in that deck have been drawn.
     */
    fun drawCard(state: GameState, deckType: CardDeckType): GameState {
        val queue = when (deckType) {
            CardDeckType.LUCK -> state.luckDeckQueue.ifEmpty { CardDecks.shuffledLuckIds() }
            CardDeckType.COURT -> state.courtDeckQueue.ifEmpty { CardDecks.shuffledCourtIds() }
        }

        val drawnId = queue.first()
        val rotatedQueue = queue.drop(1) + drawnId
        val card = CardDecks.byId(drawnId) ?: return state.copy(phase = TurnPhase.POST_ACTION)

        val updatedState = when (deckType) {
            CardDeckType.LUCK -> state.copy(luckDeckQueue = rotatedQueue)
            CardDeckType.COURT -> state.copy(courtDeckQueue = rotatedQueue)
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
                    .appendLog("${player.name} قبض ${card.amount} جنيه (${card.title}).", 0xFF10B981)
                    .copy(phase = TurnPhase.POST_ACTION)
                checkWinCondition(nextState)
            }

            CardActionType.PAY_BANK -> {
                chargePlayer(
                    state = nextState,
                    payerId = player.id,
                    amount = card.amount,
                    creditorId = null,
                    reason = card.title
                )
            }

            CardActionType.MOVE_TO_START -> {
                nextState = nextState.updatePlayer(player.id) { it.copy(position = BoardData.START_INDEX) }
                    .copy(highlightedTileIndex = BoardData.START_INDEX)
                nextState = addCash(nextState, player.id, card.amount)
                    .appendLog("${player.name} انتقل إلى البداية وقبض ${card.amount} جنيه.", 0xFF10B981)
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
                    .appendLog("🎂 ${player.name} جمع $totalCollected جنيه من اللاعبين (${card.title}).", 0xFF10B981)
                    .copy(phase = TurnPhase.POST_ACTION)
                checkWinCondition(nextState)
            }

            CardActionType.PAY_EACH_PLAYER -> {
                val opponents = nextState.activePlayers.filter { it.id != player.id }
                val totalOwed = opponents.size * card.amount
                if (totalOwed == 0) {
                    nextState.copy(phase = TurnPhase.POST_ACTION)
                } else {
                    chargePlayerToOpponents(nextState, player.id, opponents.map { it.id }, card.amount, card.title)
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

            CardActionType.KEEP_SAFETY_CARD -> {
                nextState.updatePlayer(player.id) { it.copy(safetyCards = it.safetyCards + 1) }
                    .appendLog("🛡️ ${player.name} احتفظ ببطاقة الأمان (تحميه من السجن تلقائياً)!", 0xFF10B981)
                    .copy(phase = TurnPhase.POST_ACTION)
            }

            CardActionType.KEEP_BANK_PAYS_CARD -> {
                nextState.updatePlayer(player.id) { it.copy(bankPaysNextCards = it.bankPaysNextCards + 1) }
                    .appendLog("🏦 ${player.name} احتفظ ببطاقة (البنك يدفع عنك)!", 0xFFF59E0B)
                    .copy(phase = TurnPhase.POST_ACTION)
            }

            CardActionType.GO_TO_JAIL -> {
                attemptSendToJail(
                    nextState.copy(hasExtraTurn = false, consecutiveDoubles = 0),
                    player.id,
                    "${player.name} أُمر بدخول السجن فوراً!"
                ).copy(phase = TurnPhase.POST_ACTION)
            }

            CardActionType.PAY_PER_CITY -> {
                val ownedCities = nextState.properties.values.count {
                    it.ownerId == player.id && BoardData.tileAt(it.tileIndex).type == TileType.CITY
                }
                val totalTax = ownedCities * card.amount
                if (totalTax == 0) {
                    nextState.appendLog("${player.name} لا يملك مدناً — لا ضريبة عقارية.", 0xFF9CA3AF)
                        .copy(phase = TurnPhase.POST_ACTION)
                } else {
                    chargePlayer(
                        state = nextState,
                        payerId = player.id,
                        amount = totalTax,
                        creditorId = null,
                        reason = "ضريبة عقارية ($ownedCities مدن × ${card.amount} جنيه)"
                    )
                }
            }

            CardActionType.PAY_PER_BUILDING -> {
                val buildingCount = nextState.properties.values.count {
                    it.ownerId == player.id && it.buildingTier != BuildingTier.NONE
                }
                val totalCost = buildingCount * card.amount
                if (totalCost == 0) {
                    nextState.appendLog("${player.name} لا يملك مباني — لا مصاريف صيانة.", 0xFF9CA3AF)
                        .copy(phase = TurnPhase.POST_ACTION)
                } else {
                    chargePlayer(
                        state = nextState,
                        payerId = player.id,
                        amount = totalCost,
                        creditorId = null,
                        reason = "مصاريف صيانة ($buildingCount مباني × ${card.amount} جنيه)"
                    )
                }
            }
        }
    }

    // ==================== JAIL + AUTO بطاقة الأمان ====================

    fun attemptSendToJail(state: GameState, playerId: Int, triggerReason: String): GameState {
        val player = state.players.first { it.id == playerId }
        if (player.safetyCards > 0) {
            return state.updatePlayer(playerId) {
                it.copy(safetyCards = it.safetyCards - 1)
            }.appendLog(
                "🛡️ بطاقة الأمان أنقذت ${player.name} تلقائياً من السجن! ($triggerReason)",
                0xFF10B981
            )
        }

        return state.updatePlayer(playerId) {
            it.copy(
                position = BoardData.JAIL_INDEX,
                inJail = true,
                jailTurnsRemaining = 1
            )
        }.copy(highlightedTileIndex = BoardData.JAIL_INDEX)
            .appendLog("🔒 $triggerReason دخل ${player.name} السجن (يفوّت دوراً واحداً ثم يخرج مجاناً).", 0xFFEF4444)
    }

    // ==================== BUILDINGS (جراج / استراحة / سوق) ====================

    fun ownsFullColorGroup(state: GameState, playerId: Int, group: ColorGroup): Boolean {
        val groupTiles = BoardData.tilesInGroup(group)
        if (groupTiles.isEmpty()) return false
        return groupTiles.all { tile ->
            state.properties[tile.index]?.ownerId == playerId
        }
    }

    fun isGroupUnlockedForBuilding(state: GameState, playerId: Int, group: ColorGroup): Boolean {
        if (!ownsFullColorGroup(state, playerId, group)) return false
        return BoardData.tilesInGroup(group).none { tile ->
            state.properties[tile.index]?.isMortgaged == true
        }
    }

    /**
     * Checks if player can build or upgrade directly to [targetTier] paying only the price difference.
     */
    fun canBuildTier(state: GameState, playerId: Int, tileIndex: Int, targetTier: BuildingTier): Boolean {
        if (targetTier == BuildingTier.NONE) return false
        val tile = BoardData.tileAt(tileIndex)
        if (tile.type != TileType.CITY) return false
        val group = tile.colorGroup ?: return false
        val prop = state.properties[tileIndex] ?: return false
        if (prop.ownerId != playerId || prop.isMortgaged) return false
        if (targetTier.level <= prop.buildingTier.level) return false
        if (!isGroupUnlockedForBuilding(state, playerId, group)) return false

        val cost = tile.upgradeCost(prop.buildingTier, targetTier)
        val player = state.players.firstOrNull { it.id == playerId } ?: return false
        return player.cash >= cost
    }

    fun canBuildOn(state: GameState, playerId: Int, tileIndex: Int): Boolean {
        val prop = state.properties[tileIndex] ?: return false
        val next = prop.buildingTier.next() ?: return false
        return canBuildTier(state, playerId, tileIndex, next)
    }

    fun buildOrUpgradeCity(
        state: GameState,
        playerId: Int,
        tileIndex: Int,
        targetTier: BuildingTier
    ): GameState {
        if (!canBuildTier(state, playerId, tileIndex, targetTier)) return state
        val tile = BoardData.tileAt(tileIndex)
        val prop = state.properties[tileIndex] ?: return state
        val cost = tile.upgradeCost(prop.buildingTier, targetTier)
        val player = state.players.first { it.id == playerId }

        val updatedProps = state.properties.toMutableMap()
        updatedProps[tileIndex] = prop.copy(buildingTier = targetTier)

        val actionWord = if (prop.buildingTier == BuildingTier.NONE) "بنى" else "طوّر إلى"
        val payment = buildCashPayment(
            payerName = player.name,
            receiverName = "البنك",
            amountDue = cost,
            reason = "$actionWord ${targetTier.arabicName} في ${tile.name}"
        )

        return state.updatePlayer(playerId) { it.copy(cash = it.cash - cost) }
            .copy(properties = updatedProps, lastPayment = payment)
            .appendLog(
                "🏗️ ${player.name} $actionWord ${targetTier.arabicName} في ${tile.name} مقابل $cost جنيه.",
                tile.colorGroup?.hexColor ?: 0xFFF59E0B
            )
    }

    fun buildOnCity(state: GameState, playerId: Int, tileIndex: Int): GameState {
        val next = state.properties[tileIndex]?.buildingTier?.next() ?: return state
        return buildOrUpgradeCity(state, playerId, tileIndex, next)
    }

    fun canReturnBuilding(state: GameState, playerId: Int, tileIndex: Int): Boolean {
        val prop = state.properties[tileIndex] ?: return false
        return prop.ownerId == playerId && prop.buildingTier != BuildingTier.NONE
    }

    /**
     * Returns the city's building to the bank for a 75% refund of its build cost.
     */
    fun returnBuildingToBank(state: GameState, playerId: Int, tileIndex: Int): GameState {
        if (!canReturnBuilding(state, playerId, tileIndex)) return state
        val tile = BoardData.tileAt(tileIndex)
        val prop = state.properties[tileIndex] ?: return state
        val refund = tile.returnBuildingRefund(prop.buildingTier)
        val player = state.players.first { it.id == playerId }

        val updatedProps = state.properties.toMutableMap()
        updatedProps[tileIndex] = prop.copy(buildingTier = BuildingTier.NONE)

        return addCash(state, playerId, refund)
            .copy(properties = updatedProps)
            .appendLog(
                "${player.name} أعاد ${prop.buildingTier.arabicName} في ${tile.name} للبنك واسترد $refund جنيه (75%).",
                0xFFF59E0B
            )
    }

    // ==================== MORTGAGE (WITH GROUP BUILDING WIPE) ====================

    fun canMortgage(state: GameState, playerId: Int, tileIndex: Int): Boolean {
        val prop = state.properties[tileIndex] ?: return false
        return prop.ownerId == playerId && !prop.isMortgaged
    }

    /**
     * Mortgages a property for 50% of its price.
     * CRITICAL RULE: If mortgaging ANY city in a color group, ALL buildings across that entire
     * color group automatically return to the bank (refunding 75% of their cost)!
     */
    fun mortgageProperty(state: GameState, playerId: Int, tileIndex: Int): GameState {
        if (!canMortgage(state, playerId, tileIndex)) return state
        val tile = BoardData.tileAt(tileIndex)
        val player = state.players.first { it.id == playerId }

        var nextState = state
        val updatedProps = nextState.properties.toMutableMap()
        var totalBuildingRefund = 0
        var clearedBuildingsCount = 0

        // Automatically return ALL buildings across the entire color group at 75% refund
        tile.colorGroup?.let { group ->
            BoardData.tilesInGroup(group).forEach { groupTile ->
                val gProp = updatedProps[groupTile.index]
                if (gProp != null && gProp.ownerId == playerId && gProp.buildingTier != BuildingTier.NONE) {
                    totalBuildingRefund += groupTile.returnBuildingRefund(gProp.buildingTier)
                    clearedBuildingsCount++
                    updatedProps[groupTile.index] = gProp.copy(buildingTier = BuildingTier.NONE)
                }
            }
        }

        val targetProp = updatedProps[tileIndex] ?: return state
        val mortgageVal = tile.mortgageValue()
        updatedProps[tileIndex] = targetProp.copy(isMortgaged = true)

        nextState = addCash(nextState, playerId, mortgageVal + totalBuildingRefund)
            .copy(properties = updatedProps)

        val extraNote = if (clearedBuildingsCount > 0) {
            " (تمت إعادة $clearedBuildingsCount مباني بالمجموعة للبنك واسترداد $totalBuildingRefund جنيه)"
        } else {
            ""
        }
        return nextState.appendLog(
            "${player.name} رهن ${tile.name} مقابل $mortgageVal جنيه$extraNote.",
            0xFFF59E0B
        )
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

    // ==================== DIRECT SALE & SECRET AUCTION ====================

    fun canSellOrAuction(state: GameState, playerId: Int, tileIndex: Int): Boolean {
        val prop = state.properties[tileIndex] ?: return false
        // Authentic rule: mortgaged cities CANNOT be sold directly or auctioned until unmortgaged!
        return prop.ownerId == playerId && !prop.isMortgaged && state.activePlayers.size >= 2
    }

    fun proposeDirectSale(
        state: GameState,
        sellerId: Int,
        tileIndex: Int,
        buyerId: Int,
        price: Int
    ): GameState {
        if (!canSellOrAuction(state, sellerId, tileIndex) || price <= 0) return state
        val buyer = state.players.firstOrNull { it.id == buyerId && !it.isBankrupt && it.id != sellerId }
            ?: return state
        val seller = state.players.first { it.id == sellerId }
        val tile = BoardData.tileAt(tileIndex)

        if (buyer.cash < price) {
            return state.appendLog("${buyer.name} لا يملك رصيداً كافياً ($price جنيه) لشراء ${tile.name}.", 0xFFEF4444)
        }

        val offer = PendingAction.DirectSaleOffer(
            tileIndex = tileIndex,
            sellerId = sellerId,
            buyerId = buyerId,
            price = price
        )

        // If buyer is AI, evaluate immediately!
        if (buyer.isBot) {
            val aiMaxFairPrice = computeAiValuation(state, buyerId, tileIndex)
            return if (price <= aiMaxFairPrice && (buyer.cash - price) >= 150) {
                executePropertyTransfer(state, tileIndex, sellerId, buyerId, price, "بيع مباشر")
            } else {
                state.appendLog(
                    "رفض ${buyer.name} عرض شراء ${tile.name} من ${seller.name} بمبلغ $price جنيه.",
                    0xFF9CA3AF
                )
            }
        }

        return state.copy(pendingAction = offer)
            .appendLog("${seller.name} عرض بيع ${tile.name} على ${buyer.name} بمبلغ $price جنيه.", 0xFFF59E0B)
    }

    fun acceptDirectSale(state: GameState): GameState {
        val offer = state.pendingAction as? PendingAction.DirectSaleOffer ?: return state
        val cleared = state.copy(pendingAction = PendingAction.None)
        return executePropertyTransfer(cleared, offer.tileIndex, offer.sellerId, offer.buyerId, offer.price, "بيع مباشر")
    }

    fun declineDirectSale(state: GameState): GameState {
        val offer = state.pendingAction as? PendingAction.DirectSaleOffer ?: return state
        val buyer = state.players.first { it.id == offer.buyerId }
        val tile = BoardData.tileAt(offer.tileIndex)
        return state.copy(pendingAction = PendingAction.None)
            .appendLog("رفض ${buyer.name} شراء ${tile.name}.", 0xFF9CA3AF)
    }

    fun startSecretAuction(state: GameState, sellerId: Int, tileIndex: Int): GameState {
        if (!canSellOrAuction(state, sellerId, tileIndex)) return state
        val tile = BoardData.tileAt(tileIndex)
        val seller = state.players.first { it.id == sellerId }
        val opponents = state.activePlayers.filter { it.id != sellerId }
        if (opponents.isEmpty()) return state

        val initialBids = mutableMapOf<Int, Int>()
        val humanBidders = mutableListOf<Int>()

        for (opp in opponents) {
            if (opp.isBot) {
                val bid = computeAiAuctionBid(state, opp.id, tileIndex)
                if (bid > 0) initialBids[opp.id] = bid
            } else {
                humanBidders.add(opp.id)
            }
        }

        val auction = PendingAction.SecretAuction(
            tileIndex = tileIndex,
            sellerId = sellerId,
            pendingHumanBidderIds = humanBidders,
            submittedBids = initialBids,
            biddingComplete = humanBidders.isEmpty()
        )

        return state.copy(pendingAction = auction)
            .appendLog("🔨 ${seller.name} طرح ${tile.name} في مزاد سري!", 0xFFF59E0B)
    }

    fun submitHumanAuctionBid(state: GameState, bidderId: Int, bidAmount: Int): GameState {
        val auction = state.pendingAction as? PendingAction.SecretAuction ?: return state
        val bidder = state.players.firstOrNull { it.id == bidderId } ?: return state
        val validBid = bidAmount.coerceIn(0, bidder.cash)

        val updatedBids = auction.submittedBids.toMutableMap()
        if (validBid > 0) {
            updatedBids[bidderId] = validBid
        }
        val remainingHumans = auction.pendingHumanBidderIds.filter { it != bidderId }
        return state.copy(
            pendingAction = auction.copy(
                pendingHumanBidderIds = remainingHumans,
                submittedBids = updatedBids,
                biddingComplete = remainingHumans.isEmpty()
            )
        )
    }

    fun acceptAuctionBid(state: GameState, winningBidderId: Int): GameState {
        val auction = state.pendingAction as? PendingAction.SecretAuction ?: return state
        val price = auction.submittedBids[winningBidderId] ?: return state
        val cleared = state.copy(pendingAction = PendingAction.None)
        return executePropertyTransfer(
            cleared,
            auction.tileIndex,
            auction.sellerId,
            winningBidderId,
            price,
            "مزاد سري"
        )
    }

    fun cancelAuction(state: GameState): GameState {
        val auction = state.pendingAction as? PendingAction.SecretAuction ?: return state
        val tile = BoardData.tileAt(auction.tileIndex)
        return state.copy(pendingAction = PendingAction.None)
            .appendLog("تم إلغاء المزاد السري على ${tile.name}.", 0xFF9CA3AF)
    }

    private fun executePropertyTransfer(
        state: GameState,
        tileIndex: Int,
        sellerId: Int,
        buyerId: Int,
        price: Int,
        modeLabel: String
    ): GameState {
        val prop = state.properties[tileIndex] ?: return state
        if (prop.ownerId != sellerId || prop.isMortgaged) return state
        val buyer = state.players.first { it.id == buyerId }
        val seller = state.players.first { it.id == sellerId }
        if (buyer.cash < price) return state

        val tile = BoardData.tileAt(tileIndex)
        var nextState = state
        val updatedProps = nextState.properties.toMutableMap()

        // If seller had buildings on the group, return them to bank at 75% first since group ownership breaks
        tile.colorGroup?.let { group ->
            if (!group.isSoloGroup) {
                BoardData.tilesInGroup(group).forEach { gt ->
                    val gp = updatedProps[gt.index]
                    if (gp != null && gp.ownerId == sellerId && gp.buildingTier != BuildingTier.NONE) {
                        val refund = gt.returnBuildingRefund(gp.buildingTier)
                        nextState = addCash(nextState, sellerId, refund)
                        updatedProps[gt.index] = gp.copy(buildingTier = BuildingTier.NONE)
                    }
                }
            }
        }

        updatedProps[tileIndex] = updatedProps[tileIndex]!!.copy(ownerId = buyerId, buildingTier = BuildingTier.NONE)

        val payment = buildCashPayment(
            payerName = buyer.name,
            receiverName = seller.name,
            amountDue = price,
            reason = "$modeLabel: ${tile.name}"
        )

        nextState = nextState
            .updatePlayer(buyerId) { it.copy(cash = it.cash - price) }
            .updatePlayer(sellerId) { it.copy(cash = it.cash + price) }
            .copy(properties = updatedProps, lastPayment = payment)
            .appendLog(
                "🤝 $modeLabel: اشترى ${buyer.name} مدينة ${tile.name} من ${seller.name} بمبلغ $price جنيه!",
                0xFF10B981
            )

        return checkWinCondition(nextState)
    }

    // ==================== PAYMENTS, AUTO-LIQUIDATION & BANKRUPTCY ====================

    fun chargePlayer(
        state: GameState,
        payerId: Int,
        amount: Int,
        creditorId: Int?,
        reason: String
    ): GameState {
        if (amount <= 0) return state.copy(phase = TurnPhase.POST_ACTION)
        val payer = state.players.first { it.id == payerId }
        val receiverName = creditorId?.let { id -> state.players.firstOrNull { it.id == id }?.name } ?: "البنك"

        // Automatic "البنك يدفع عنك" keepable card!
        if (payer.bankPaysNextCards > 0) {
            var covered = state.updatePlayer(payerId) { it.copy(bankPaysNextCards = it.bankPaysNextCards - 1) }
            if (creditorId != null && creditorId >= 0) {
                covered = addCash(covered, creditorId, amount)
            }
            val payment = CashPaymentBreakdown(
                id = paymentCounter++,
                payerName = payer.name,
                receiverName = receiverName,
                amountDue = amount,
                billsHanded = emptyList(),
                changeReturned = emptyList(),
                coveredByBankCard = true,
                reason = reason
            )
            return checkWinCondition(
                covered.copy(phase = TurnPhase.POST_ACTION, lastPayment = payment)
                    .appendLog("🏦 بطاقة (البنك يدفع عنك) غطّت $amount جنيه عن ${payer.name} ($reason)!", 0xFF10B981)
            )
        }

        var working = state
        // Automatic bank asset liquidation if cash is insufficient
        if (working.players.first { it.id == payerId }.cash < amount) {
            working = autoLiquidateForAmount(working, payerId, amount)
        }

        val updatedPayer = working.players.first { it.id == payerId }
        if (updatedPayer.cash >= amount) {
            val payment = buildCashPayment(
                payerName = updatedPayer.name,
                receiverName = receiverName,
                amountDue = amount,
                reason = reason
            )
            var nextState = working.updatePlayer(payerId) { it.copy(cash = it.cash - amount) }
            if (creditorId != null && creditorId >= 0) {
                nextState = addCash(nextState, creditorId, amount)
            }
            return checkWinCondition(
                nextState.copy(phase = TurnPhase.POST_ACTION, lastPayment = payment)
                    .appendLog("${updatedPayer.name} دفع $amount جنيه ($reason).", 0xFFEF4444)
            )
        }

        // Still cannot pay after full liquidation -> Bankruptcy!
        return executeBankruptcy(working, payerId, creditorId, reason)
    }

    private fun chargePlayerToOpponents(
        state: GameState,
        payerId: Int,
        opponentIds: List<Int>,
        amountEach: Int,
        reason: String
    ): GameState {
        val totalOwed = opponentIds.size * amountEach
        val payer = state.players.first { it.id == payerId }

        if (payer.bankPaysNextCards > 0) {
            var covered = state.updatePlayer(payerId) { it.copy(bankPaysNextCards = it.bankPaysNextCards - 1) }
            opponentIds.forEach { oppId -> covered = addCash(covered, oppId, amountEach) }
            val payment = CashPaymentBreakdown(
                id = paymentCounter++,
                payerName = payer.name,
                receiverName = "اللاعبين",
                amountDue = totalOwed,
                billsHanded = emptyList(),
                changeReturned = emptyList(),
                coveredByBankCard = true,
                reason = reason
            )
            return checkWinCondition(
                covered.copy(phase = TurnPhase.POST_ACTION, lastPayment = payment)
                    .appendLog("🏦 بطاقة (البنك يدفع عنك) غطّت تعويض اللاعبين ($totalOwed جنيه) عن ${payer.name}!", 0xFF10B981)
            )
        }

        var working = state
        if (working.players.first { it.id == payerId }.cash < totalOwed) {
            working = autoLiquidateForAmount(working, payerId, totalOwed)
        }

        val updatedPayer = working.players.first { it.id == payerId }
        if (updatedPayer.cash >= totalOwed) {
            val payment = buildCashPayment(updatedPayer.name, "اللاعبين", totalOwed, reason)
            var nextState = working.updatePlayer(payerId) { it.copy(cash = it.cash - totalOwed) }
            opponentIds.forEach { oppId -> nextState = addCash(nextState, oppId, amountEach) }
            return checkWinCondition(
                nextState.copy(phase = TurnPhase.POST_ACTION, lastPayment = payment)
                    .appendLog("${updatedPayer.name} دفع $amountEach جنيه لكل لاعب آخر ($reason).", 0xFFEF4444)
            )
        }

        return executeBankruptcy(working, payerId, creditorId = null, reason = reason)
    }

    /**
     * Automatic Bank Asset Liquidation:
     * 1) Return buildings at 75% refund (cheapest cities first)
     * 2) Mortgage unmortgaged properties at 50%
     * 3) Release remaining properties to bank if still short
     */
    private fun autoLiquidateForAmount(state: GameState, playerId: Int, targetCash: Int): GameState {
        var current = state

        // Step 1: return buildings at 75%
        while (current.players.first { it.id == playerId }.cash < targetCash) {
            val withBld = current.properties.values
                .filter { it.ownerId == playerId && it.buildingTier != BuildingTier.NONE }
                .sortedBy { BoardData.tileAt(it.tileIndex).price }
            val next = withBld.firstOrNull() ?: break
            current = returnBuildingToBank(current, playerId, next.tileIndex)
        }

        // Step 2: mortgage unmortgaged properties at 50%
        while (current.players.first { it.id == playerId }.cash < targetCash) {
            val unmortgaged = current.properties.values
                .filter { it.ownerId == playerId && !it.isMortgaged }
                .sortedBy { BoardData.tileAt(it.tileIndex).price }
            val next = unmortgaged.firstOrNull() ?: break
            current = mortgageProperty(current, playerId, next.tileIndex)
        }

        return current
    }

    private fun executeBankruptcy(
        state: GameState,
        playerId: Int,
        creditorId: Int?,
        reason: String
    ): GameState {
        val player = state.players.first { it.id == playerId }
        var nextState = state
        val remainingCash = player.cash.coerceAtLeast(0)
        if (creditorId != null && creditorId >= 0 && remainingCash > 0) {
            nextState = addCash(nextState, creditorId, remainingCash)
        }

        val updatedProps = nextState.properties.mapValues { (_, prop) ->
            if (prop.ownerId == playerId) PropertyState(tileIndex = prop.tileIndex) else prop
        }

        nextState = nextState.updatePlayer(playerId) {
            it.copy(cash = 0, isBankrupt = true, inJail = false, doubleNextRoll = false)
        }.copy(
            properties = updatedProps,
            clubMemberIds = nextState.clubMemberIds.filter { it != playerId },
            pendingAction = PendingAction.None,
            hasExtraTurn = false,
            consecutiveDoubles = 0,
            phase = TurnPhase.POST_ACTION
        ).appendLog("💸 أفلس ${player.name} بعد تصفية أملاكه ($reason) وخرج من اللعبة!", 0xFFEF4444)

        nextState = checkWinCondition(nextState)
        return if (nextState.phase == TurnPhase.GAME_OVER) nextState else advanceToNextPlayer(nextState)
    }

    fun dismissInfoNotice(state: GameState): GameState {
        if (state.pendingAction is PendingAction.InfoNotice) {
            return state.copy(pendingAction = PendingAction.None)
        }
        return state
    }

    // ==================== PAPER MONEY BREAKDOWN ("الدفع بالورق") ====================

    fun buildCashPayment(
        payerName: String,
        receiverName: String,
        amountDue: Int,
        reason: String
    ): CashPaymentBreakdown {
        val rounded = amountDue.coerceAtLeast(1)
        // Find a natural paper-bill combination (if a single slightly larger bill covers it, show change!)
        val singleCoveringBill = BILL_DENOMINATIONS.lastOrNull { it >= rounded }
        val (handed, change) = if (singleCoveringBill != null && singleCoveringBill > rounded && (singleCoveringBill - rounded) <= 50) {
            listOf(singleCoveringBill) to decomposeToBills(singleCoveringBill - rounded)
        } else {
            val exact = decomposeToBills(rounded)
            exact to emptyList()
        }

        return CashPaymentBreakdown(
            id = paymentCounter++,
            payerName = payerName,
            receiverName = receiverName,
            amountDue = rounded,
            billsHanded = handed,
            changeReturned = change,
            coveredByBankCard = false,
            reason = reason
        )
    }

    private fun decomposeToBills(amount: Int): List<Int> {
        var rem = amount
        val result = mutableListOf<Int>()
        for (denom in BILL_DENOMINATIONS) {
            while (rem >= denom) {
                result.add(denom)
                rem -= denom
            }
        }
        if (rem > 0) result.add(rem)
        return result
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

        if (active.size == 1) {
            val winner = active.first()
            val reason = "فاز ${winner.name} بصفته آخر لاعب متبقٍ في بنك الحظ!"
            return state.copy(
                winnerId = winner.id,
                phase = TurnPhase.GAME_OVER,
                pendingAction = PendingAction.GameOver(winner.id, reason)
            ).appendLog("🏆 $reason", 0xFFF59E0B)
        }

        if (state.settings.winCondition == WinCondition.RICHEST_NET_WORTH) {
            val target = state.settings.targetWealth
            val winner = active.firstOrNull { calculateNetWorth(state, it.id) >= target }
            if (winner != null) {
                val netWorth = calculateNetWorth(state, winner.id)
                val reason = "وصل ${winner.name} إلى صافي ثروة $netWorth جنيه (المستهدف $target جنيه)!"
                return state.copy(
                    winnerId = winner.id,
                    phase = TurnPhase.GAME_OVER,
                    pendingAction = PendingAction.GameOver(winner.id, reason)
                ).appendLog("🏆 $reason", 0xFFF59E0B)
            }
        }

        return state
    }

    fun calculateNetWorth(state: GameState, playerId: Int): Int {
        val player = state.players.firstOrNull { it.id == playerId } ?: return 0
        var total = player.cash
        state.properties.values.filter { it.ownerId == playerId }.forEach { prop ->
            val tile = BoardData.tileAt(prop.tileIndex)
            total += if (prop.isMortgaged) tile.mortgageValue() else tile.price
            if (prop.buildingTier != BuildingTier.NONE) {
                total += tile.buildCost(prop.buildingTier)
            }
        }
        return total
    }

    // ==================== AI LOGIC ====================

    fun shouldAiBuyProperty(state: GameState, tileIndex: Int): Boolean {
        val player = state.currentPlayer
        val tile = BoardData.tileAt(tileIndex)
        if (player.cash < tile.price) return false

        val isLuxor = tile.index == BoardData.LUXOR_INDEX
        val completesGroup = tile.colorGroup?.let { group ->
            val others = BoardData.tilesInGroup(group).filter { it.index != tile.index }
            others.isNotEmpty() && others.all { state.properties[it.index]?.ownerId == player.id }
        } == true

        val reserveNeeded = if (isLuxor || completesGroup) 80 else 180
        return (player.cash - tile.price) >= reserveNeeded
    }

    fun shouldAiBuyClubMembership(state: GameState): Boolean {
        val player = state.currentPlayer
        return state.clubMemberIds.size < BoardData.CLUB_MAX_MEMBERS &&
            player.cash >= BoardData.CLUB_MEMBERSHIP_PRICE + 250
    }

    fun computeAiValuation(state: GameState, aiPlayerId: Int, tileIndex: Int): Int {
        val tile = BoardData.tileAt(tileIndex)
        val group = tile.colorGroup
        val completesGroup = group != null && BoardData.tilesInGroup(group)
            .filter { it.index != tileIndex }
            .all { state.properties[it.index]?.ownerId == aiPlayerId }

        val multiplier = when {
            tileIndex == BoardData.LUXOR_INDEX -> 1.30
            completesGroup -> 1.35
            else -> 1.05
        }
        return (tile.price * multiplier).roundToInt()
    }

    fun computeAiAuctionBid(state: GameState, aiPlayerId: Int, tileIndex: Int): Int {
        val ai = state.players.firstOrNull { it.id == aiPlayerId } ?: return 0
        val maxSpend = ai.cash - 150
        if (maxSpend < 50) return 0
        val fairVal = computeAiValuation(state, aiPlayerId, tileIndex)
        val bid = minOf(maxSpend, (fairVal * 0.90).roundToInt())
        return (bid / 10) * 10 // clean round 10-EGP bid
    }

    fun performAiPostActionManagement(state: GameState): GameState {
        var current = state
        val player = current.currentPlayer

        // 1. Unmortgage profitable properties if flush with cash
        val mortgaged = current.properties.values.filter { it.ownerId == player.id && it.isMortgaged }
        for (prop in mortgaged) {
            val tile = BoardData.tileAt(prop.tileIndex)
            if (current.currentPlayer.cash >= tile.unmortgageCost() + 300) {
                current = unmortgageProperty(current, player.id, prop.tileIndex)
            }
        }

        // 2. Strategically build or upgrade (جراج -> استراحة -> سوق) on الأقصر or completed groups
        val buildable = current.properties.values
            .filter { it.ownerId == player.id && canBuildOn(current, player.id, it.tileIndex) }
            .sortedByDescending { BoardData.tileAt(it.tileIndex).price }

        for (prop in buildable) {
            val tile = BoardData.tileAt(prop.tileIndex)
            val nextTier = prop.buildingTier.next() ?: continue
            val cost = tile.upgradeCost(prop.buildingTier, nextTier)
            if (current.currentPlayer.cash - cost >= 200) {
                current = buildOrUpgradeCity(current, player.id, prop.tileIndex, nextTier)
                break
            }
        }

        return current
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
        return copy(logs = (listOf(entry) + logs).take(90))
    }
}
