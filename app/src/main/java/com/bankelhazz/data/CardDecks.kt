package com.bankelhazz.data

import com.bankelhazz.model.CardActionType
import com.bankelhazz.model.CardDeckType
import com.bankelhazz.model.GameCard

/**
 * Authentic 12 حظك (Luck) and 12 محاكمة (Court) cards in crisp Arabic.
 * Drawn in strict FIFO order: top card is drawn, executed, and placed at the BOTTOM of the queue.
 */
object CardDecks {

    val luckCards: List<GameCard> = listOf(
        GameCard(
            id = "luck_1",
            deck = CardDeckType.LUCK,
            title = "بطاقة الأمان",
            description = "تحميك من دخول السجن مرة واحدة تلقائياً. ولا تُباع.",
            action = CardActionType.KEEP_SAFETY_CARD
        ),
        GameCard(
            id = "luck_2",
            deck = CardDeckType.LUCK,
            title = "البنك يدفع عنك",
            description = "أول دفعة مالية قادمة عليك يدفعها البنك عنك بالكامل.",
            action = CardActionType.KEEP_BANK_PAYS_CARD
        ),
        GameCard(
            id = "luck_3",
            deck = CardDeckType.LUCK,
            title = "هدية من البنك",
            description = "مبروك! اقبض 200 جنيه من البنك.",
            action = CardActionType.ADD_CASH,
            amount = 200
        ),
        GameCard(
            id = "luck_4",
            deck = CardDeckType.LUCK,
            title = "تقدم إلى البداية",
            description = "انتقل فوراً إلى البداية واقبض 250 جنيهاً.",
            action = CardActionType.MOVE_TO_START,
            amount = BoardData.START_SALARY,
            targetTileIndex = BoardData.START_INDEX
        ),
        GameCard(
            id = "luck_5",
            deck = CardDeckType.LUCK,
            title = "جائزة أفضل مشروع",
            description = "اقبض 150 جنيهاً من البنك.",
            action = CardActionType.ADD_CASH,
            amount = 150
        ),
        GameCard(
            id = "luck_6",
            deck = CardDeckType.LUCK,
            title = "أرباح استثمار",
            description = "اقبض 100 جنيه من البنك.",
            action = CardActionType.ADD_CASH,
            amount = 100
        ),
        GameCard(
            id = "luck_7",
            deck = CardDeckType.LUCK,
            title = "عيد ميلادك",
            description = "اجمع 30 جنيهاً من كل لاعب آخر.",
            action = CardActionType.COLLECT_FROM_EACH_PLAYER,
            amount = 30
        ),
        GameCard(
            id = "luck_8",
            deck = CardDeckType.LUCK,
            title = "استرداد ضريبة",
            description = "اقبض 75 جنيهاً من البنك.",
            action = CardActionType.ADD_CASH,
            amount = 75
        ),
        GameCard(
            id = "luck_9",
            deck = CardDeckType.LUCK,
            title = "زيارة القاهرة",
            description = "تقدّم إلى القاهرة (إذا مررت بالبداية اقبض 250 جنيهاً).",
            action = CardActionType.MOVE_TO_TILE,
            targetTileIndex = BoardData.CAIRO_INDEX,
            awardSalaryIfPassedStart = true
        ),
        GameCard(
            id = "luck_10",
            deck = CardDeckType.LUCK,
            title = "تقدّم 3 خطوات",
            description = "تقدّم 3 خطوات للأمام ونفّذ حكم الخانة.",
            action = CardActionType.MOVE_RELATIVE,
            amount = 3,
            awardSalaryIfPassedStart = true
        ),
        GameCard(
            id = "luck_11",
            deck = CardDeckType.LUCK,
            title = "رحلة إلى محطة البنزين",
            description = "انتقل لمحطة البنزين بدون دفع رسوم هذه المرة.",
            action = CardActionType.MOVE_TO_GAS_FREE,
            targetTileIndex = BoardData.GAS_STATION_INDEX,
            awardSalaryIfPassedStart = true
        ),
        GameCard(
            id = "luck_12",
            deck = CardDeckType.LUCK,
            title = "مكافأة تفوق",
            description = "اقبض 50 جنيهاً من البنك.",
            action = CardActionType.ADD_CASH,
            amount = 50
        )
    )

    val courtCards: List<GameCard> = listOf(
        GameCard(
            id = "court_1",
            deck = CardDeckType.COURT,
            title = "ادخل السجن فوراً",
            description = "انتقل إلى السجن مباشرة (لا تقبض راتب البداية — إلا إذا معك بطاقة الأمان).",
            action = CardActionType.GO_TO_JAIL,
            targetTileIndex = BoardData.JAIL_INDEX
        ),
        GameCard(
            id = "court_2",
            deck = CardDeckType.COURT,
            title = "مخالفة سرعة",
            description = "ادفع 50 جنيهاً للبنك.",
            action = CardActionType.PAY_BANK,
            amount = 50
        ),
        GameCard(
            id = "court_3",
            deck = CardDeckType.COURT,
            title = "ضريبة عقارية",
            description = "ادفع 25 جنيهاً عن كل مدينة تمتلكها.",
            action = CardActionType.PAY_PER_CITY,
            amount = 25
        ),
        GameCard(
            id = "court_4",
            deck = CardDeckType.COURT,
            title = "مصاريف صيانة",
            description = "ادفع 40 جنيهاً عن كل مبنى تمتلكه (جراج/استراحة/سوق).",
            action = CardActionType.PAY_PER_BUILDING,
            amount = 40
        ),
        GameCard(
            id = "court_5",
            deck = CardDeckType.COURT,
            title = "تعويض للاعبين",
            description = "خسرت قضية، ادفع 25 جنيهاً لكل لاعب آخر.",
            action = CardActionType.PAY_EACH_PLAYER,
            amount = 25
        ),
        GameCard(
            id = "court_6",
            deck = CardDeckType.COURT,
            title = "رسوم قضائية",
            description = "ادفع 75 جنيهاً للبنك.",
            action = CardActionType.PAY_BANK,
            amount = 75
        ),
        GameCard(
            id = "court_7",
            deck = CardDeckType.COURT,
            title = "مخالفة تأمين",
            description = "ادفع 60 جنيهاً للبنك.",
            action = CardActionType.PAY_BANK,
            amount = 60
        ),
        GameCard(
            id = "court_8",
            deck = CardDeckType.COURT,
            title = "فاتورة غرامة",
            description = "ادفع 100 جنيه للبنك.",
            action = CardActionType.PAY_BANK,
            amount = 100
        ),
        GameCard(
            id = "court_9",
            deck = CardDeckType.COURT,
            title = "ارجع 3 خطوات",
            description = "ارجع 3 خطوات للخلف ونفّذ حكم الخانة.",
            action = CardActionType.MOVE_RELATIVE,
            amount = -3,
            awardSalaryIfPassedStart = false
        ),
        GameCard(
            id = "court_10",
            deck = CardDeckType.COURT,
            title = "غرامة نادي/خدمات",
            description = "ادفع 30 جنيهاً للبنك.",
            action = CardActionType.PAY_BANK,
            amount = 30
        ),
        GameCard(
            id = "court_11",
            deck = CardDeckType.COURT,
            title = "براءة ورد اعتبار",
            description = "كسبت القضية! اقبض 100 جنيه من البنك.",
            action = CardActionType.ADD_CASH,
            amount = 100
        ),
        GameCard(
            id = "court_12",
            deck = CardDeckType.COURT,
            title = "بطاقة الأمان (براءة)",
            description = "احتفظ بهذه البطاقة لتحميك من السجن مرة واحدة تلقائياً.",
            action = CardActionType.KEEP_SAFETY_CARD
        )
    )

    private val allById: Map<String, GameCard> = (luckCards + courtCards).associateBy { it.id }

    fun byId(id: String): GameCard? = allById[id]

    fun shuffledLuckIds(): List<String> = luckCards.map { it.id }.shuffled()

    fun shuffledCourtIds(): List<String> = courtCards.map { it.id }.shuffled()
}
