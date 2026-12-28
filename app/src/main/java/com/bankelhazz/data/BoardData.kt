package com.bankelhazz.data

import com.bankelhazz.model.ColorGroup
import com.bankelhazz.model.CountryFlag
import com.bankelhazz.model.Tile
import com.bankelhazz.model.TileType

/**
 * Complete 34-tile board definition for بنك الحظ (Bank El-Hazz).
 * CLOCKWISE order starting at Index 0 (Bottom-Left Corner: البداية)
 * moving UP the Left Column (القدس -> غزة -> ... -> بغداد),
 * across the Top Row (نادي الحظ -> ... -> قطار الشرق السريع),
 * DOWN the Right Column (الإسكندرية -> ... -> القاهرة -> السجن),
 * and LEFT along the Bottom Row (الخرطوم -> ... -> قطر).
 * All currency values are strictly in جنيه.
 */
object BoardData {
    const val BOARD_SIZE = 34

    const val START_SALARY = 200
    const val JAIL_FINE = 50
    const val TRAIN_OWNER_FEE = 50
    const val TRAIN_UNOWNED_FEE = 25
    const val GAS_PER_PIP_FEE = 10

    val tiles: List<Tile> = listOf(
        // Index 0: Bottom-Left Corner
        Tile(
            index = 0,
            name = "البداية",
            type = TileType.START,
            subtitle = "+200 جنيه"
        ),

        // Left Column (Bottom to Top, indices 1–6)
        Tile(
            index = 1,
            name = "القدس",
            type = TileType.CITY,
            price = 300,
            colorGroup = ColorGroup.PALESTINE,
            flag = CountryFlag.PALESTINE
        ),
        Tile(
            index = 2,
            name = "غزة",
            type = TileType.CITY,
            price = 250,
            colorGroup = ColorGroup.PALESTINE,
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
            colorGroup = ColorGroup.LEVANT_GULF,
            flag = CountryFlag.LEBANON
        ),
        Tile(
            index = 5,
            name = "الرياض",
            type = TileType.CITY,
            price = 250,
            colorGroup = ColorGroup.LEVANT_GULF,
            flag = CountryFlag.SAUDI_ARABIA
        ),
        Tile(
            index = 6,
            name = "بغداد",
            type = TileType.CITY,
            price = 250,
            colorGroup = ColorGroup.LEVANT_GULF,
            flag = CountryFlag.IRAQ
        ),

        // Index 7: Top-Left Corner
        Tile(
            index = 7,
            name = "نادي الحظ",
            type = TileType.CLUB,
            subtitle = "استراحة آمنة"
        ),

        // Top Row (Left to Right, indices 8–16)
        Tile(
            index = 8,
            name = "بني غازي",
            type = TileType.CITY,
            price = 150,
            colorGroup = ColorGroup.RED_SEA_GULF,
            flag = CountryFlag.LIBYA
        ),
        Tile(
            index = 9,
            name = "عدن",
            type = TileType.CITY,
            price = 100,
            colorGroup = ColorGroup.RED_SEA_GULF,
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
            colorGroup = ColorGroup.RED_SEA_GULF,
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
            colorGroup = ColorGroup.MAGHREB,
            flag = CountryFlag.MOROCCO
        ),
        Tile(
            index = 14,
            name = "محطة البنزين",
            type = TileType.GAS_UTILITY,
            price = 200,
            subtitle = "النرد × 10"
        ),
        Tile(
            index = 15,
            name = "تونس",
            type = TileType.CITY,
            price = 200,
            colorGroup = ColorGroup.MAGHREB,
            flag = CountryFlag.TUNISIA
        ),
        Tile(
            index = 16,
            name = "الجزائر",
            type = TileType.CITY,
            price = 300,
            colorGroup = ColorGroup.MAGHREB,
            flag = CountryFlag.ALGERIA
        ),

        // Index 17: Top-Right Corner
        Tile(
            index = 17,
            name = "قطار الشرق السريع",
            type = TileType.TRAIN_UTILITY,
            price = 200,
            subtitle = "تذكرة 50 جنيه"
        ),

        // Right Column (Top to Bottom, indices 18–23)
        Tile(
            index = 18,
            name = "الإسكندرية",
            type = TileType.CITY,
            price = 325,
            colorGroup = ColorGroup.NORTH,
            flag = CountryFlag.EGYPT
        ),
        Tile(
            index = 19,
            name = "حلب",
            type = TileType.CITY,
            price = 300,
            colorGroup = ColorGroup.NORTH,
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
            colorGroup = ColorGroup.CAPITALS,
            flag = CountryFlag.EGYPT
        ),
        Tile(
            index = 22,
            name = "دمشق",
            type = TileType.CITY,
            price = 350,
            colorGroup = ColorGroup.CAPITALS,
            flag = CountryFlag.SYRIA
        ),
        Tile(
            index = 23,
            name = "القاهرة",
            type = TileType.CITY,
            price = 450,
            colorGroup = ColorGroup.CAPITALS,
            flag = CountryFlag.EGYPT
        ),

        // Index 24: Bottom-Right Corner
        Tile(
            index = 24,
            name = "السجن",
            type = TileType.JAIL,
            subtitle = "زيارة / سجن"
        ),

        // Bottom Row (Right to Left, indices 25–33)
        Tile(
            index = 25,
            name = "الخرطوم",
            type = TileType.CITY,
            price = 200,
            colorGroup = ColorGroup.NILE_JORDAN,
            flag = CountryFlag.SUDAN
        ),
        Tile(
            index = 26,
            name = "عمان",
            type = TileType.CITY,
            price = 250,
            colorGroup = ColorGroup.NILE_JORDAN,
            flag = CountryFlag.OMAN
        ),
        Tile(
            index = 27,
            name = "الأقصر",
            type = TileType.CITY,
            price = 200,
            colorGroup = ColorGroup.LUXOR_SOLO,
            flag = CountryFlag.EGYPT,
            subtitle = "بناء منفرد"
        ),
        Tile(
            index = 28,
            name = "بورسعيد",
            type = TileType.CITY,
            price = 250,
            colorGroup = ColorGroup.NILE_JORDAN,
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
            colorGroup = ColorGroup.GULF_YEMEN,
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
            colorGroup = ColorGroup.GULF_YEMEN,
            flag = CountryFlag.KUWAIT
        ),
        Tile(
            index = 33,
            name = "قطر",
            type = TileType.CITY,
            price = 150,
            colorGroup = ColorGroup.GULF_YEMEN,
            flag = CountryFlag.QATAR
        )
    )

    // Dynamic index lookups by tile name / type so card and engine logic never drifts
    val START_INDEX: Int = indexByName("البداية")              // 0
    val JERUSALEM_INDEX: Int = indexByName("القدس")            // 1
    val CARD_CHOICE_INDEX: Int = indexByType(TileType.CARD_CHOICE) // 3
    val CLUB_INDEX: Int = indexByName("نادي الحظ")             // 7
    val GAS_STATION_INDEX: Int = indexByName("محطة البنزين")   // 14
    val TRAIN_INDEX: Int = indexByName("قطار الشرق السريع")    // 17
    val CAIRO_INDEX: Int = indexByName("القاهرة")              // 23
    val JAIL_INDEX: Int = indexByName("السجن")                 // 24
    val LUXOR_INDEX: Int = indexByName("الأقصر")               // 27

    val courtTileIndices: List<Int> = tiles.filter { it.type == TileType.COURT_CARD }.map { it.index }

    fun indexByName(name: String): Int =
        tiles.first { it.name == name }.index

    fun indexByType(type: TileType): Int =
        tiles.first { it.type == type }.index

    fun tileAt(index: Int): Tile {
        val normalized = ((index % BOARD_SIZE) + BOARD_SIZE) % BOARD_SIZE
        return tiles[normalized]
    }

    fun tilesInGroup(group: ColorGroup): List<Tile> = tiles.filter { it.colorGroup == group }

    /**
     * Moves backward (decreasing index clockwise-reversed) to find the nearest محاكمة tile.
     */
    fun nearestCourtBehind(fromIndex: Int): Int {
        for (step in 1 until BOARD_SIZE) {
            val candidate = ((fromIndex - step) % BOARD_SIZE + BOARD_SIZE) % BOARD_SIZE
            if (tiles[candidate].type == TileType.COURT_CARD) {
                return candidate
            }
        }
        return courtTileIndices.first()
    }
}
