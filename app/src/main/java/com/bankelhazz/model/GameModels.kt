package com.bankelhazz.model

import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

/**
 * Exact 9 authentic Bank El-Hazz color groups.
 */
@Serializable
enum class ColorGroup(
    val groupNumber: Int,
    val arabicName: String,
    val hexColor: Long,
    val useDarkText: Boolean = false,
    val isSoloGroup: Boolean = false
) {
    NAVY(1, "الكحلي", 0xFF1E3A8A),
    RED(2, "الأحمر", 0xFFDC2626),
    BLUE(3, "الأزرق", 0xFF2563EB),
    GREEN(4, "الأخضر", 0xFF15803D),
    PINK(5, "الوردي", 0xFFEC4899),
    OLIVE(6, "الزيتي", 0xFF556B2F),
    BURGUNDY(7, "النبيتي", 0xFF7F1D1D),
    WHITE_LUXOR(8, "الأبيض", 0xFFE5E7EB, useDarkText = true, isSoloGroup = true),
    YELLOW(9, "الأصفر", 0xFFEAB308, useDarkText = true)
}

@Serializable
enum class CountryFlag(val code: String, val arabicName: String) {
    QATAR("QA", "قطر"),
    KUWAIT("KW", "الكويت"),
    YEMEN("YE", "اليمن"),
    EGYPT("EG", "مصر"),
    JORDAN("JO", "الأردن"),
    OMAN("OM", "عُمان"),
    SUDAN("SD", "السودان"),
    SYRIA("SY", "سوريا"),
    ALGERIA("DZ", "الجزائر"),
    TUNISIA("TN", "تونس"),
    MOROCCO("MA", "المغرب"),
    BAHRAIN("BH", "البحرين"),
    LIBYA("LY", "ليبيا"),
    IRAQ("IQ", "العراق"),
    SAUDI_ARABIA("SA", "السعودية"),
    LEBANON("LB", "لبنان"),
    PALESTINE("PS", "فلسطين")
}

@Serializable
enum class TileType {
    START,
    CITY,
    JAIL,
    EXPRESS_BUS,
    GAS_UTILITY,
    CLUB,
    LUCK_CARD,
    COURT_CARD,
    CARD_CHOICE
}

@Serializable
enum class BuildingTier(val level: Int, val arabicName: String) {
    NONE(0, "بدون مباني"),
    GARAGE(1, "جراج"),
    REST_HOUSE(2, "استراحة"),
    MARKET(3, "سوق");

    fun next(): BuildingTier? = when (this) {
        NONE -> GARAGE
        GARAGE -> REST_HOUSE
        REST_HOUSE -> MARKET
        MARKET -> null
    }

    fun higherTiers(): List<BuildingTier> = entries.filter { it.level > this.level }
}

@Serializable
data class Tile(
    val index: Int,
    val name: String,
    val type: TileType,
    val price: Int = 0,
    val colorGroup: ColorGroup? = null,
    val flag: CountryFlag? = null,
    val subtitle: String = ""
) {
    val isPurchasable: Boolean
        get() = type == TileType.CITY || type == TileType.GAS_UTILITY

    val baseRent: Int
        get() = when (type) {
            TileType.CITY -> (price * 0.20).roundToInt()
            TileType.GAS_UTILITY -> 40
            else -> 0
        }

    fun fullGroupRent(): Int = when {
        type != TileType.CITY -> baseRent
        colorGroup?.isSoloGroup == true -> baseRent
        else -> (baseRent * 1.5).roundToInt()
    }

    fun mortgagedRent(): Int = (baseRent * 0.25).roundToInt().coerceAtLeast(1)

    fun rentForTier(tier: BuildingTier, ownsFullGroup: Boolean, isMortgaged: Boolean = false): Int {
        if (isMortgaged) return mortgagedRent()
        if (type != TileType.CITY) return baseRent
        return when (tier) {
            BuildingTier.NONE -> if (ownsFullGroup) fullGroupRent() else baseRent
            BuildingTier.GARAGE -> baseRent * 2
            BuildingTier.REST_HOUSE -> baseRent * 3
            BuildingTier.MARKET -> (baseRent * 4.5).roundToInt()
        }
    }

    fun buildCost(tier: BuildingTier): Int {
        if (type != TileType.CITY) return 0
        return when (tier) {
            BuildingTier.NONE -> 0
            BuildingTier.GARAGE -> (price * 0.50).roundToInt()
            BuildingTier.REST_HOUSE -> (price * 0.75).roundToInt()
            BuildingTier.MARKET -> price
        }
    }

    /**
     * Direct build or upgrade cost paying ONLY the price difference from currentTier to targetTier.
     */
    fun upgradeCost(fromTier: BuildingTier, toTier: BuildingTier): Int {
        if (type != TileType.CITY || toTier.level <= fromTier.level) return 0
        return (buildCost(toTier) - buildCost(fromTier)).coerceAtLeast(0)
    }

    /**
     * Returning a building to the bank refunds 75% of its build cost.
     */
    fun returnBuildingRefund(tier: BuildingTier): Int {
        if (tier == BuildingTier.NONE) return 0
        return (buildCost(tier) * 0.75).roundToInt()
    }

    fun mortgageValue(): Int = price / 2

    fun unmortgageCost(): Int = (mortgageValue() * 1.10).roundToInt()
}

@Serializable
data class PropertyState(
    val tileIndex: Int,
    val ownerId: Int? = null,
    val buildingTier: BuildingTier = BuildingTier.NONE,
    val isMortgaged: Boolean = false
)

@Serializable
enum class PlayerType(val arabicName: String) {
    HUMAN("بشري"),
    AI("ذكاء اصطناعي")
}

@Serializable
enum class AvatarStyle(val arabicName: String, val badgeEmoji: String) {
    ENTREPRENEUR("رجل الأعمال", "🎩"),
    ROBOT_AI("نبيه الذكي", "🤖"),
    INVESTOR("المستثمرة", "👑"),
    CAPTAIN("القبطان", "⚓"),
    ARCHITECT("المعماري", "🏛️"),
    DIPLOMAT("الدبلوماسي", "⭐")
}

@Serializable
enum class TokenStyle(val arabicName: String, val hexColor: Long, val symbol: String) {
    GOLD_CROWN("السيارة الذهبية", 0xFFF59E0B, "♛"),
    CYAN_COMPASS("السيارة الفيروزية", 0xFF06B6D4, "◉"),
    RUBY_DIAMOND("السيارة المرجانية", 0xFFEF4444, "◆"),
    EMERALD_STAR("السيارة الزمردية", 0xFF10B981, "★"),
    SAPPHIRE_SHIELD("السيارة الزرقاء", 0xFF3B82F6, "▲"),
    AMETHYST_CREST("السيارة البنفسجية", 0xFFA855F7, "✦")
}

@Serializable
data class Player(
    val id: Int,
    val name: String,
    val type: PlayerType,
    val isAi: Boolean = (type == PlayerType.AI),
    val avatar: AvatarStyle = if (type == PlayerType.AI) AvatarStyle.ROBOT_AI else AvatarStyle.ENTREPRENEUR,
    val tokenStyle: TokenStyle,
    val cash: Int,
    val position: Int = 0,
    val inJail: Boolean = false,
    val jailTurnsRemaining: Int = 0,
    val safetyCards: Int = 0,          // بطاقة الأمان (auto prevents jail, non-tradable)
    val bankPaysNextCards: Int = 0,    // البنك يدفع عنك (auto covers next mandatory payment)
    val doubleNextRoll: Boolean = false, // الأتوبيس السريع (doubles next dice roll)
    val isBankrupt: Boolean = false,
    val freeGasVisit: Boolean = false
) {
    val isBot: Boolean
        get() = isAi || type == PlayerType.AI
}

@Serializable
enum class CardDeckType(val arabicName: String) {
    LUCK("حظك"),
    COURT("محاكمة")
}

@Serializable
enum class CardActionType {
    ADD_CASH,
    PAY_BANK,
    MOVE_TO_START,
    MOVE_TO_TILE,
    MOVE_RELATIVE,
    COLLECT_FROM_EACH_PLAYER,
    PAY_EACH_PLAYER,
    MOVE_TO_GAS_FREE,
    KEEP_SAFETY_CARD,
    KEEP_BANK_PAYS_CARD,
    GO_TO_JAIL,
    PAY_PER_CITY,
    PAY_PER_BUILDING
}

@Serializable
data class GameCard(
    val id: String,
    val deck: CardDeckType,
    val title: String,
    val description: String,
    val action: CardActionType,
    val amount: Int = 0,
    val targetTileIndex: Int? = null,
    val awardSalaryIfPassedStart: Boolean = false
)

@Serializable
enum class DiceMode(val arabicName: String, val diceCount: Int) {
    ONE_DIE("نرد واحد", 1),
    TWO_DICE("نردين", 2)
}

@Serializable
enum class WinCondition(val arabicName: String) {
    LAST_STANDING("آخر لاعب غير مفلس"),
    RICHEST_NET_WORTH("أعلى صافي ثروة (المستهدف)")
}

@Serializable
data class GameSettings(
    val startingCash: Int = 1200,
    val diceMode: DiceMode = DiceMode.TWO_DICE,
    val winCondition: WinCondition = WinCondition.LAST_STANDING,
    val targetWealth: Int = 3000,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true
)

@Serializable
data class LogEntry(
    val id: Long,
    val turnNumber: Int,
    val message: String,
    val accentHex: Long = 0xFFF59E0B
)

/**
 * Authentic Egyptian paper-money payment breakdown ("الدفع بالورق") displayed briefly on payments.
 */
@Serializable
data class CashPaymentBreakdown(
    val id: Long,
    val payerName: String,
    val receiverName: String,
    val amountDue: Int,
    val billsHanded: List<Int>,
    val changeReturned: List<Int>,
    val coveredByBankCard: Boolean = false,
    val reason: String = ""
)

@Serializable
enum class TurnPhase {
    STARTING_WHEEL,
    WAITING_FOR_ROLL,
    MOVING,
    RESOLVING_TILE,
    POST_ACTION,
    GAME_OVER
}

@Serializable
sealed class PendingAction {
    @Serializable
    data object None : PendingAction()

    @Serializable
    data class BuyProperty(val tileIndex: Int) : PendingAction()

    @Serializable
    data object ClubMembershipOffer : PendingAction()

    @Serializable
    data class CardDrawn(val card: GameCard) : PendingAction()

    @Serializable
    data object ChooseCardDeck : PendingAction()

    @Serializable
    data class DirectSaleOffer(
        val tileIndex: Int,
        val sellerId: Int,
        val buyerId: Int,
        val price: Int
    ) : PendingAction()

    @Serializable
    data class SecretAuction(
        val tileIndex: Int,
        val sellerId: Int,
        val pendingHumanBidderIds: List<Int> = emptyList(),
        val submittedBids: Map<Int, Int> = emptyMap(),
        val biddingComplete: Boolean = false
    ) : PendingAction()

    @Serializable
    data class InfoNotice(
        val title: String,
        val message: String,
        val accentHex: Long = 0xFFF59E0B
    ) : PendingAction()

    @Serializable
    data class GameOver(
        val winnerId: Int,
        val reason: String
    ) : PendingAction()
}

@Serializable
data class PlayerSetupConfig(
    val name: String,
    val type: PlayerType,
    val tokenStyle: TokenStyle,
    val avatar: AvatarStyle = if (type == PlayerType.AI) AvatarStyle.ROBOT_AI else AvatarStyle.ENTREPRENEUR,
    val isAi: Boolean = (type == PlayerType.AI)
)

@Serializable
data class GameState(
    val players: List<Player>,
    val properties: Map<Int, PropertyState>,
    val currentPlayerIndex: Int = 0,
    val turnNumber: Int = 1,
    val turnCounter: Int = 0,
    val phase: TurnPhase = TurnPhase.STARTING_WHEEL,
    val lastDiceValues: List<Int> = listOf(1, 1),
    val consecutiveDoubles: Int = 0,
    val hasExtraTurn: Boolean = false,
    val clubMemberIds: List<Int> = emptyList(),
    val luckDeckQueue: List<String> = emptyList(),
    val courtDeckQueue: List<String> = emptyList(),
    val settings: GameSettings = GameSettings(),
    val pendingAction: PendingAction = PendingAction.None,
    val logs: List<LogEntry> = emptyList(),
    val lastPayment: CashPaymentBreakdown? = null,
    val highlightedTileIndex: Int? = null,
    val winnerId: Int? = null
) {
    val currentPlayer: Player
        get() = players[currentPlayerIndex]

    val activePlayers: List<Player>
        get() = players.filter { !it.isBankrupt }

    val lastDiceTotal: Int
        get() = lastDiceValues.sum()
}
