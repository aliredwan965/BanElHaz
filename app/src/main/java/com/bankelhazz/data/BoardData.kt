package com.bankelhazz.data

import com.bankelhazz.model.ColorGroup
import com.bankelhazz.model.CountryFlag
import com.bankelhazz.model.Tile
import com.bankelhazz.model.TileType

/**
 * Complete 34-tile board definition for بنك الحظ (Bank El-Hazz).
 * CLOCKWISE order starting at Index 0 (Bottom-Left Corner: البداية)
 * moving UP the Left Column (القدس -> غزة -> ... -> بغداد),
 * across the Top Row (النادي -> ... -> الأتوبيس السريع),
 * DOWN the Right Column (الإسكندرية -> ... -> القاهرة -> السجن),
 * and LEFT along the Bottom Row (الخرطوم -> ... -> قطر).
 * All currency values are strictly in جنيه.
 */
object BoardData {
    const val BOARD_SIZE = 34

    const val START_SALARY = 250
    const val CLUB_MEMBERSHIP_PRICE = 150
    const val CLUB_MAX_MEMBERS = 2
    const val CLUB_NON_MEMBER_FEE = 20
    const val GAS_STATION_PRICE = 300
    const val GAS_STATION_FEE = 40

    val tiles: List<Tile> = listOf(
        // Index 0: Bottom-Left Corner
        Tile(
            index = 0,
            name = "البداية",
            type = TileType.START,
            subtitle = "+250 جنيه"
        ),

        // Left Column (Bottom to Top, indices 1–6)
        Tile(
            index = 1,
            name = "القدس",
            type = TileType.CITY,
            price = 300,
            colorGroup = ColorGroup.NAVY,
            flag = CountryFlag.PALESTINE
        ),
        Tile(
            index = 2,
            name = "غزة",
            type = TileType.CITY,
            price = 250,
            colorGroup = ColorGroup.NAVY,
            flag = CountryFlag.PALESTINE
        ),
        Tile(
            index = 3,
            name = "أسحب ورقة حظك أو محاكمة",
            type = TileType.CARD_CHOICE,
            subtitle = "حظك أو محاكمة"
        ),
        Tile(
            index = 4,
            name = "بيروت",
            type = TileType.CITY,
            price = 300,
            colorGroup = ColorGroup.RED,
            flag = CountryFlag.LEBANON
        ),
        Tile(
            index = 5,
            name = "الرياض",
            type = TileType.CITY,
            price = 250,
            colorGroup = ColorGroup.RED,
            flag = CountryFlag.SAUDI_ARABIA
        ),
        Tile(
            index = 6,
            name = "بغداد",
            type = TileType.CITY,
            price = 250,
            colorGroup = ColorGroup.RED,
            flag = CountryFlag.IRAQ
        ),

        // Index 7: Top-Left Corner — النادي
        Tile(
            index = 7,
            name = "النادي",
            type = TileType.CLUB,
            subtitle = "عضوية 150 / دخول 20"
        ),

        // Top Row (Left to Right, indices 8–16)
        Tile(
            index = 8,
            name = "بني غازي",
            type = TileType.CITY,
            price = 150,
            colorGroup = ColorGroup.BLUE,
            flag = CountryFlag.LIBYA
        ),
        Tile(
            index = 9,
            name = "عدن",
            type = TileType.CITY,
            price = 100,
            colorGroup = ColorGroup.BLUE,
            flag = CountryFlag.YEMEN
        ),
        Tile(
            index = 10,
            name = "محاكمة",
            type = TileType.COURT_CARD,
            subtitle = "اسحب بطاقة"
        ),
        Tile(
            index = 11,
            name = "البحرين",
            type = TileType.CITY,
            price = 90,
            colorGroup = ColorGroup.BLUE,
            flag = CountryFlag.BAHRAIN
        ),
        Tile(
            index = 12,
            name = "حظك",
            type = TileType.LUCK_CARD,
            subtitle = "اسحب بطاقة"
        ),
        Tile(
            index = 13,
            name = "الدار البيضاء",
            type = TileType.CITY,
            price = 250,
            colorGroup = ColorGroup.GREEN,
            flag = CountryFlag.MOROCCO
        ),
        Tile(
            index = 14,
            name = "محطة البنزين",
            type = TileType.GAS_UTILITY,
            price = GAS_STATION_PRICE,
            subtitle = "رسوم 40 جنيه"
        ),
        Tile(
            index = 15,
            name = "تونس",
            type = TileType.CITY,
            price = 200,
            colorGroup = ColorGroup.GREEN,
            flag = CountryFlag.TUNISIA
        ),
        Tile(
            index = 16,
            name = "الجزائر",
            type = TileType.CITY,
            price = 300,
            colorGroup = ColorGroup.GREEN,
            flag = CountryFlag.ALGERIA
        ),

        // Index 17: Top-Right Corner — الأتوبيس السريع
        Tile(
            index = 17,
            name = "الأتوبيس السريع",
            type = TileType.EXPRESS_BUS,
            subtitle = "ضعف النرد التالي"
        ),

        // Right Column (Top to Bottom, indices 18–23)
        Tile(
            index = 18,
            name = "الإسكندرية",
            type = TileType.CITY,
            price = 325,
            colorGroup = ColorGroup.PINK,
            flag = CountryFlag.EGYPT
        ),
        Tile(
            index = 19,
            name = "حلب",
            type = TileType.CITY,
            price = 300,
            colorGroup = ColorGroup.PINK,
            flag = CountryFlag.SYRIA
        ),
        Tile(
            index = 20,
            name = "محاكمة",
            type = TileType.COURT_CARD,
            subtitle = "اسحب بطاقة"
        ),
        Tile(
            index = 21,
            name = "أسوان",
            type = TileType.CITY,
            price = 300,
            colorGroup = ColorGroup.OLIVE,
            flag = CountryFlag.EGYPT
        ),
        Tile(
            index = 22,
            name = "دمشق",
            type = TileType.CITY,
            price = 350,
            colorGroup = ColorGroup.OLIVE,
            flag = CountryFlag.SYRIA
        ),
        Tile(
            index = 23,
            name = "القاهرة",
            type = TileType.CITY,
            price = 450,
            colorGroup = ColorGroup.OLIVE,
            flag = CountryFlag.EGYPT
        ),

        // Index 24: Bottom-Right Corner — السجن
        Tile(
            index = 24,
            name = "السجن",
            type = TileType.JAIL,
            subtitle = "تفويت دور واحد"
        ),

        // Bottom Row (Right to Left, indices 25–33)
        Tile(
            index = 25,
            name = "الخرطوم",
            type = TileType.CITY,
            price = 200,
            colorGroup = ColorGroup.BURGUNDY,
            flag = CountryFlag.SUDAN
        ),
        Tile(
            index = 26,
            name = "عمان",
            type = TileType.CITY,
            price = 250,
            colorGroup = ColorGroup.BURGUNDY,
            flag = CountryFlag.OMAN
        ),
        Tile(
            index = 27,
            name = "الأقصر",
            type = TileType.CITY,
            price = 200,
            colorGroup = ColorGroup.WHITE_LUXOR,
            flag = CountryFlag.EGYPT,
            subtitle = "بناء منفرد"
        ),
        Tile(
            index = 28,
            name = "بورسعيد",
            type = TileType.CITY,
            price = 250,
            colorGroup = ColorGroup.BURGUNDY,
            flag = CountryFlag.EGYPT
        ),
        Tile(
            index = 29,
            name = "حظك",
            type = TileType.LUCK_CARD,
            subtitle = "اسحب بطاقة"
        ),
        Tile(
            index = 30,
            name = "صنعاء",
            type = TileType.CITY,
            price = 250,
            colorGroup = ColorGroup.YELLOW,
            flag = CountryFlag.YEMEN
        ),
        Tile(
            index = 31,
            name = "محاكمة",
            type = TileType.COURT_CARD,
            subtitle = "اسحب بطاقة"
        ),
        Tile(
            index = 32,
            name = "الكويت",
            type = TileType.CITY,
            price = 250,
            colorGroup = ColorGroup.YELLOW,
            flag = CountryFlag.KUWAIT
        ),
        Tile(
            index = 33,
            name = "قطر",
            type = TileType.CITY,
            price = 150,
            colorGroup = ColorGroup.YELLOW,
            flag = CountryFlag.QATAR
        )
    )

    val START_INDEX: Int = indexByName("البداية")
    val JERUSALEM_INDEX: Int = indexByName("القدس")
    val CARD_CHOICE_INDEX: Int = indexByType(TileType.CARD_CHOICE)
    val CLUB_INDEX: Int = indexByName("النادي")
    val GAS_STATION_INDEX: Int = indexByName("محطة البنزين")
    val EXPRESS_BUS_INDEX: Int = indexByName("الأتوبيس السريع")
    val CAIRO_INDEX: Int = indexByName("القاهرة")
    val JAIL_INDEX: Int = indexByName("السجن")
    val LUXOR_INDEX: Int = indexByName("الأقصر")

    fun indexByName(name: String): Int = tiles.first { it.name == name }.index

    fun indexByType(type: TileType): Int = tiles.first { it.type == type }.index

    fun tileAt(index: Int): Tile {
        val normalized = ((index % BOARD_SIZE) + BOARD_SIZE) % BOARD_SIZE
        return tiles[normalized]
    }

    fun tilesInGroup(group: ColorGroup): List<Tile> = tiles.filter { it.colorGroup == group }
}
