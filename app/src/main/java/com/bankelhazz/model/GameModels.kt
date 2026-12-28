package com.bankelhazz.model

import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

@Serializable
enum class ColorGroup(
    val groupNumber: Int,
    val arabicName: String,
    val hexColor: Long,
    val isSoloGroup: Boolean = false
) {
    PALESTINE(1, "فلسطين", 0xFF10B981),
    LEVANT_GULF(2, "الشام والخليج", 0xFF8B5CF6),
    RED_SEA_GULF(3, "البحر الأحمر والخليج", 0xFFF97316),
    MAGHREB(4, "المغرب العربي", 0xFF06B6D4),
    NORTH(5, "الشمال", 0xFF2563EB),
    CAPITALS(6, "العواصم", 0xFFDC2626),
    NILE_JORDAN(7, "النيل والأردن", 0xFFEC4899),
    LUXOR_SOLO(8, "الأقصر الذهبية", 0xFFEAB308, isSoloGroup = true),
    GULF_YEMEN(9, "الخليج واليمن", 0xFF92400E)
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
    TRAIN_UTILITY,
    GAS_UTILITY,
    CLUB,
    LUCK_CARD,
    COURT_CARD,
    CARD_CHOICE
}

@Serializable
enum class BuildingTier(val level: Int, val arabicName: String) {
    NONE(0, "بدون مباني"),
    GARAGE(1, "كراج"),
    REST_HOUSE(2, "استراحة"),
    MARKET(3, "سوق");

    fun next(): BuildingTier? = when (this) {
        NONE -> GARAGE
        GARAGE -> REST_HOUSE
        REST_HOUSE -> MARKET
        MARKET -> null
    }

    fun previous(): BuildingTier? = when (this) {
        NONE -> null
        GARAGE -> NONE
        REST_HOUSE -> GARAGE
        MARKET -> REST_HOUSE
    }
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
        get() = type == TileType.CITY || type == TileType.TRAIN_UTILITY || type == TileType.GAS_UTILITY

    val baseRent: Int
        get() = when (type) {
            TileType.CITY -> (price * 0.20).roundToInt()
            TileType.TRAIN_UTILITY -> 50
            TileType.GAS_UTILITY -> 10 // per dice pip
            else -> 0
        }

    fun fullGroupRent(): Int = when {
        type != TileType.CITY -> baseRent
        colorGroup?.isSoloGroup == true -> baseRent
        else -> (baseRent * 1.5).roundToInt()
    }

    fun rentForTier(tier: BuildingTier, ownsFullGroup: Boolean): Int {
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

    fun sellBuildingRefund(tier: BuildingTier): Int = (buildCost(tier) * 0.50).roundToInt()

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
    val tokenStyle: TokenStyle,
    val cash: Int,
    val position: Int = 0,
    val inJail: Boolean = false,
    val jailTurnsRemaining: Int = 0,
    val jailPardonCards: Int = 0,
    val skipNextTurn: Boolean = false,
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
    KEEP_JAIL_PARDON,
    GO_TO_JAIL,
    PAY_PER_PROPERTY,
    SKIP_NEXT_TURN,
    MOVE_BACK_NEAREST_COURT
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
    TARGET_WEALTH("الوصول إلى المستهدف"),
    LAST_STANDING("آخر لاعب غير مفلس")
}

@Serializable
data class GameSettings(
    val startingCash: Int = 1500,
    val diceMode: DiceMode = DiceMode.TWO_DICE,
    val winCondition: WinCondition = WinCondition.TARGET_WEALTH,
    val targetWealth: Int = 2000,
    val clubFinesPotEnabled: Boolean = true,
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

@Serializable
enum class TurnPhase {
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
    data class CardDrawn(val card: GameCard) : PendingAction()

    @Serializable
    data object ChooseCardDeck : PendingAction()

    @Serializable
    data object JailOptions : PendingAction()

    @Serializable
    data class DebtResolution(
        val amountOwed: Int,
        val creditorId: Int? = null,
        val reason: String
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
    val isAi: Boolean = (type == PlayerType.AI)
)

@Serializable
data class GameState(
    val players: List<Player>,
    val properties: Map<Int, PropertyState>,
    val currentPlayerIndex: Int = 0,
    val turnNumber: Int = 1,
    val turnCounter: Int = 0,
    val phase: TurnPhase = TurnPhase.WAITING_FOR_ROLL,
    val lastDiceValues: List<Int> = listOf(1, 1),
    val consecutiveDoubles: Int = 0,
    val hasExtraTurn: Boolean = false,
    val clubFinesPot: Int = 0,
    val luckDeckQueue: List<String> = emptyList(),
    val courtDeckQueue: List<String> = emptyList(),
    val settings: GameSettings = GameSettings(),
    val pendingAction: PendingAction = PendingAction.None,
    val logs: List<LogEntry> = emptyList(),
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
