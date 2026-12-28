package com.bankelhazz.data

import com.bankelhazz.model.ColorGroup
import com.bankelhazz.model.CountryFlag
import com.bankelhazz.model.Tile
import com.bankelhazz.model.TileType

/**
 * Complete 34-tile board definition for بنك الحظ (Bank El-Hazz).
 * Counter-clockwise order starting at Index 0 (Bottom-Left Corner: البداية).
 * All currency values are strictly in جنيه.
 */
object BoardData {
    const val BOARD_SIZE = 34
    const val START_INDEX = 0
    const val LUXOR_INDEX = 7
    const val JAIL_INDEX = 10
    const val CAIRO_INDEX = 11
    const val TRAIN_INDEX = 17
    const val GAS_STATION_INDEX = 20
    const val CLUB_INDEX = 27
    const val JERUSALEM_INDEX = 33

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

        // Bottom Row (Left to Right, indices 1–9)
        Tile(
            index = 1,
            name = "قطر",
            type = TileType.CITY,
            price = 150,
            colorGroup = ColorGroup.GULF_YEMEN,
            flag = CountryFlag.QATAR
        ),
        Tile(
            index = 2,
            name = "الكويت",
            type = TileType.CITY,
            price = 250,
            colorGroup = ColorGroup.GULF_YEMEN,
            flag = CountryFlag.KUWAIT
        ),
        Tile(
            index = 3,
            name = "محاكمة",
            type = TileType.COURT_CARD,
            subtitle = "اسحب بطاقة"
        ),
        Tile(
            index = 4,
            name = "صنعاء",
            type = TileType.CITY,
            price = 250,
            colorGroup = ColorGroup.GULF_YEMEN,
            flag = CountryFlag.YEMEN
        ),
        Tile(
            index = 5,
            name = "حظك",
            type = TileType.LUCK_CARD,
            subtitle = "اسحب بطاقة"
        ),
        Tile(
            index = 6,
            name = "بورسعيد",
            type = TileType.CITY,
            price = 250,
            colorGroup = ColorGroup.NILE_JORDAN,
            flag = CountryFlag.EGYPT
        ),
        Tile(
            index = 7,
            name = "الأقصر",
            type = TileType.CITY,
            price = 200,
            colorGroup = ColorGroup.LUXOR_SOLO,
            flag = CountryFlag.EGYPT,
            subtitle = "بناء منفرد"
        ),
        Tile(
            index = 8,
            name = "عمان",
            type = TileType.CITY,
            price = 250,
            colorGroup = ColorGroup.NILE_JORDAN,
            flag = CountryFlag.JORDAN
        ),
        Tile(
            index = 9,
            name = "الخرطوم",
            type = TileType.CITY,
            price = 200,
            colorGroup = ColorGroup.NILE_JORDAN,
            flag = CountryFlag.SUDAN
        ),

        // Index 10: Bottom-Right Corner
        Tile(
            index = 10,
            name = "السجن",
            type = TileType.JAIL,
            subtitle = "زيارة / سجن"
        ),

        // Right Column (Bottom to Top, indices 11–16)
        Tile(
            index = 11,
            name = "القاهرة",
            type = TileType.CITY,
            price = 450,
            colorGroup = ColorGroup.CAPITALS,
            flag = CountryFlag.EGYPT
        ),
        Tile(
            index = 12,
            name = "دمشق",
            type = TileType.CITY,
            price = 350,
            colorGroup = ColorGroup.CAPITALS,
            flag = CountryFlag.SYRIA
        ),
        Tile(
            index = 13,
            name = "أسوان",
            type = TileType.CITY,
            price = 300,
            colorGroup = ColorGroup.CAPITALS,
            flag = CountryFlag.EGYPT
        ),
        Tile(
            index = 14,
            name = "محاكمة",
            type = TileType.COURT_CARD,
            subtitle = "اسحب بطاقة"
        ),
        Tile(
            index = 15,
            name = "حلب",
            type = TileType.CITY,
            price = 300,
            colorGroup = ColorGroup.NORTH,
            flag = CountryFlag.SYRIA
        ),
        Tile(
            index = 16,
            name = "الإسكندرية",
            type = TileType.CITY,
            price = 325,
            colorGroup = ColorGroup.NORTH,
            flag = CountryFlag.EGYPT
        ),

        // Index 17: Top-Right Corner
        Tile(
            index = 17,
            name = "قطار الشرق السريع",
            type = TileType.TRAIN_UTILITY,
            price = 200,
            subtitle = "تذكرة 50 جنيه"
        ),

        // Top Row (Right to Left, indices 18–26)
        Tile(
            index = 18,
            name = "الجزائر",
            type = TileType.CITY,
            price = 300,
            colorGroup = ColorGroup.MAGHREB,
            flag = CountryFlag.ALGERIA
        ),
        Tile(
            index = 19,
            name = "تونس",
            type = TileType.CITY,
            price = 200,
            colorGroup = ColorGroup.MAGHREB,
            flag = CountryFlag.TUNISIA
        ),
        Tile(
            index = 20,
            name = "محطة البنزين",
            type = TileType.GAS_UTILITY,
            price = 200,
            subtitle = "النرد × 10"
        ),
        Tile(
            index = 21,
            name = "الدار البيضاء",
            type = TileType.CITY,
            price = 250,
            colorGroup = ColorGroup.MAGHREB,
            flag = CountryFlag.MOROCCO
        ),
        Tile(
            index = 22,
            name = "حظك",
            type = TileType.LUCK_CARD,
            subtitle = "اسحب بطاقة"
        ),
        Tile(
            index = 23,
            name = "البحرين",
            type = TileType.CITY,
            price = 90,
            colorGroup = ColorGroup.RED_SEA_GULF,
            flag = CountryFlag.BAHRAIN
        ),
        Tile(
            index = 24,
            name = "محاكمة",
            type = TileType.COURT_CARD,
            subtitle = "اسحب بطاقة"
        ),
        Tile(
            index = 25,
            name = "عدن",
            type = TileType.CITY,
            price = 100,
            colorGroup = ColorGroup.RED_SEA_GULF,
            flag = CountryFlag.YEMEN
        ),
        Tile(
            index = 26,
            name = "بني غازي",
            type = TileType.CITY,
            price = 150,
            colorGroup = ColorGroup.RED_SEA_GULF,
            flag = CountryFlag.LIBYA
        ),

        // Index 27: Top-Left Corner
        Tile(
            index = 27,
            name = "نادي الحظ",
            type = TileType.CLUB,
            subtitle = "استراحة آمنة"
        ),

        // Left Column (Top to Bottom, indices 28–33)
        Tile(
            index = 28,
            name = "بغداد",
            type = TileType.CITY,
            price = 250,
            colorGroup = ColorGroup.LEVANT_GULF,
            flag = CountryFlag.IRAQ
        ),
        Tile(
            index = 29,
            name = "الرياض",
            type = TileType.CITY,
            price = 250,
            colorGroup = ColorGroup.LEVANT_GULF,
            flag = CountryFlag.SAUDI_ARABIA
        ),
        Tile(
            index = 30,
            name = "بيروت",
            type = TileType.CITY,
            price = 300,
            colorGroup = ColorGroup.LEVANT_GULF,
            flag = CountryFlag.LEBANON
        ),
        Tile(
            index = 31,
            name = "حظك أو محاكمة",
            type = TileType.CARD_CHOICE,
            subtitle = "اختر بطاقة"
        ),
        Tile(
            index = 32,
            name = "غزة",
            type = TileType.CITY,
            price = 250,
            colorGroup = ColorGroup.PALESTINE,
            flag = CountryFlag.PALESTINE
        ),
        Tile(
            index = 33,
            name = "القدس",
            type = TileType.CITY,
            price = 300,
            colorGroup = ColorGroup.PALESTINE,
            flag = CountryFlag.PALESTINE
        )
    )

    val courtTileIndices: List<Int> = tiles.filter { it.type == TileType.COURT_CARD }.map { it.index }

    fun tileAt(index: Int): Tile {
        val normalized = ((index % BOARD_SIZE) + BOARD_SIZE) % BOARD_SIZE
        return tiles[normalized]
    }

    fun tilesInGroup(group: ColorGroup): List<Tile> = tiles.filter { it.colorGroup == group }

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
