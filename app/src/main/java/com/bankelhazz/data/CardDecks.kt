package com.bankelhazz.data

import com.bankelhazz.model.CardActionType
import com.bankelhazz.model.CardDeckType
import com.bankelhazz.model.GameCard

/**
 * Complete 12 حظك (Luck) cards and 12 محاكمة (Court) cards in Arabic.
 */
object CardDecks {

    val luckCards: List<GameCard> = listOf(
        GameCard(
            id = "luck_1",
            deck = CardDeckType.LUCK,
            title = "هدية من البنك",
            description = "مبروك! ربحت 200 جنيه من البنك.",
            action = CardActionType.ADD_CASH,
            amount = 200
        ),
        GameCard(
            id = "luck_2",
            deck = CardDeckType.LUCK,
            title = "تقدم إلى البداية",
            description = "انتقل فوراً إلى خانة البداية واستلم 200 جنيه.",
            action = CardActionType.MOVE_TO_START,
            amount = 200,
            targetTileIndex = BoardData.START_INDEX
        ),
        GameCard(
            id = "luck_3",
            deck = CardDeckType.LUCK,
            title = "جائزة مسابقة",
            description = "فزت بأفضل مشروع، اقبض 150 جنيهاً.",
            action = CardActionType.ADD_CASH,
            amount = 150
        ),
        GameCard(
            id = "luck_4",
            deck = CardDeckType.LUCK,
            title = "أرباح تجارية",
            description = "ارتفعت قيمة استثماراتك، استلم 100 جنيه من البنك.",
            action = CardActionType.ADD_CASH,
            amount = 100
        ),
        GameCard(
            id = "luck_5",
            deck = CardDeckType.LUCK,
            title = "رحلة إلى القاهرة",
            description = "تقدم إلى مدينة القاهرة (يمكنك الشراء أو دفع الإيجار).",
            action = CardActionType.MOVE_TO_TILE,
            targetTileIndex = BoardData.CAIRO_INDEX,
            awardSalaryIfPassedStart = true
        ),
        GameCard(
            id = "luck_6",
            deck = CardDeckType.LUCK,
            title = "تقدم خطوتين",
            description = "تحرك خطوتين للأمام ونفّذ حكم الخانة الجديدة.",
            action = CardActionType.MOVE_RELATIVE,
            amount = 2,
            awardSalaryIfPassedStart = true
        ),
        GameCard(
            id = "luck_7",
            deck = CardDeckType.LUCK,
            title = "إرجاع للخلف",
            description = "ارجع 3 خطوات للخلف ونفّذ حكم الخانة.",
            action = CardActionType.MOVE_RELATIVE,
            amount = -3,
            awardSalaryIfPassedStart = false
        ),
        GameCard(
            id = "luck_8",
            deck = CardDeckType.LUCK,
            title = "زيارة القدس",
            description = "انتقل فوراً إلى القدس (إذا مررت بالبداية استلم الراتب).",
            action = CardActionType.MOVE_TO_TILE,
            targetTileIndex = BoardData.JERUSALEM_INDEX,
            awardSalaryIfPassedStart = true
        ),
        GameCard(
            id = "luck_9",
            deck = CardDeckType.LUCK,
            title = "دعم من كل لاعب",
            description = "عيد ميلادك! اجمع 25 جنيهاً من كل لاعب.",
            action = CardActionType.COLLECT_FROM_EACH_PLAYER,
            amount = 25
        ),
        GameCard(
            id = "luck_10",
            deck = CardDeckType.LUCK,
            title = "وقود مجاني",
            description = "انتقل إلى محطة البنزين (لا تدفع رسوم هذه المرة).",
            action = CardActionType.MOVE_TO_GAS_FREE,
            targetTileIndex = BoardData.GAS_STATION_INDEX,
            awardSalaryIfPassedStart = true
        ),
        GameCard(
            id = "luck_11",
            deck = CardDeckType.LUCK,
            title = "تخليص سجين",
            description = "بطاقة عفو من السجن — استخدمها للخروج مجاناً أو احتفظ بها.",
            action = CardActionType.KEEP_JAIL_PARDON
        ),
        GameCard(
            id = "luck_12",
            deck = CardDeckType.LUCK,
            title = "استثمار ناجح",
            description = "استلم 50 جنيهاً مكافأة فورية من البنك.",
            action = CardActionType.ADD_CASH,
            amount = 50
        )
    )

    val courtCards: List<GameCard> = listOf(
        GameCard(
            id = "court_1",
            deck = CardDeckType.COURT,
            title = "غرامة مخالفة",
            description = "مخالفة سرعة، ادفع 50 جنيهاً للبنك.",
            action = CardActionType.PAY_BANK,
            amount = 50
        ),
        GameCard(
            id = "court_2",
            deck = CardDeckType.COURT,
            title = "ادخل السجن فوراً",
            description = "اذهب إلى السجن مباشرة دون استلام راتب البداية.",
            action = CardActionType.GO_TO_JAIL,
            targetTileIndex = BoardData.JAIL_INDEX
        ),
        GameCard(
            id = "court_3",
            deck = CardDeckType.COURT,
            title = "ضريبة عقارية",
            description = "ادفع 25 جنيهاً للبنك عن كل مدينة تمتلكها.",
            action = CardActionType.PAY_PER_PROPERTY,
            amount = 25
        ),
        GameCard(
            id = "court_4",
            deck = CardDeckType.COURT,
            title = "فاتورة صيانة",
            description = "صيانة محلاتك وأملاكك، ادفع 100 جنيه للبنك.",
            action = CardActionType.PAY_BANK,
            amount = 100
        ),
        GameCard(
            id = "court_5",
            deck = CardDeckType.COURT,
            title = "تعويض للاعبين",
            description = "خسرت قضية، ادفع 30 جنيهاً لكل لاعب آخر.",
            action = CardActionType.PAY_EACH_PLAYER,
            amount = 30
        ),
        GameCard(
            id = "court_6",
            deck = CardDeckType.COURT,
            title = "رسوم محكمة",
            description = "ادفع 75 جنيهاً مصاريف قضائية للبنك.",
            action = CardActionType.PAY_BANK,
            amount = 75
        ),
        GameCard(
            id = "court_7",
            deck = CardDeckType.COURT,
            title = "مخالفة تأمين",
            description = "انتهى تأمين سيارتك، ادفع 60 جنيهاً للبنك.",
            action = CardActionType.PAY_BANK,
            amount = 60
        ),
        GameCard(
            id = "court_8",
            deck = CardDeckType.COURT,
            title = "توقف عن اللعب",
            description = "بسبب التحقيق، تفوت دورك القادم.",
            action = CardActionType.SKIP_NEXT_TURN
        ),
        GameCard(
            id = "court_9",
            deck = CardDeckType.COURT,
            title = "رد اعتبار",
            description = "كسبت قضية تعويض! اقبض 100 جنيه من البنك.",
            action = CardActionType.ADD_CASH,
            amount = 100
        ),
        GameCard(
            id = "court_10",
            deck = CardDeckType.COURT,
            title = "غرامة إقامة",
            description = "ادفع 50 جنيهاً ضريبة سياحة وخدمات للبنك.",
            action = CardActionType.PAY_BANK,
            amount = 50
        ),
        GameCard(
            id = "court_11",
            deck = CardDeckType.COURT,
            title = "إعادة محاكمة",
            description = "ارجع إلى أقرب خانة محاكمة خلفك.",
            action = CardActionType.MOVE_BACK_NEAREST_COURT
        ),
        GameCard(
            id = "court_12",
            deck = CardDeckType.COURT,
            title = "براءة وعفو",
            description = "حكم براءة — احتفظ بهذه البطاقة للخروج من السجن مجاناً وقت الحاجة.",
            action = CardActionType.KEEP_JAIL_PARDON
        )
    )

    private val allById: Map<String, GameCard> = (luckCards + courtCards).associateBy { it.id }

    fun byId(id: String): GameCard? = allById[id]

    fun shuffledLuckIds(): List<String> = luckCards.map { it.id }.shuffled()

    fun shuffledCourtIds(): List<String> = courtCards.map { it.id }.shuffled()
}
