package com.goldsilver.livecalc.util

/**
 * User-configurable Gold rate display unit for "Share Today's Rates" and "Hear Today's Rate".
 */
enum class ShareHearGoldUnit(
    val prefValue: String,
    val multiplier: Double,
    val shortLabel: String,
    val dropdownLabel: String,
    val unitSuffix: String
) {
    ONE_GRAM(
        prefValue = "1 g",
        multiplier = 1.0,
        shortLabel = "1 g",
        dropdownLabel = "1 g",
        unitSuffix = "g"
    ),
    TEN_GRAMS(
        prefValue = "10 g",
        multiplier = 10.0,
        shortLabel = "10 g",
        dropdownLabel = "10 g",
        unitSuffix = "10g"
    ),
    ONE_TOLA(
        prefValue = "1 Tola",
        multiplier = 11.6638,
        shortLabel = "1 Tola",
        dropdownLabel = "1 Tola (11.664 g)",
        unitSuffix = "tola"
    ),
    ONE_OUNCE(
        prefValue = "1 oz",
        multiplier = 31.1035,
        shortLabel = "1 oz",
        dropdownLabel = "1 oz (31.1035 g)",
        unitSuffix = "oz"
    );

    companion object {
        fun fromPref(value: String?): ShareHearGoldUnit =
            entries.firstOrNull { it.prefValue == value } ?: TEN_GRAMS
    }
}

/**
 * User-configurable Silver rate display unit for "Share Today's Rates" and "Hear Today's Rate".
 */
enum class ShareHearSilverUnit(
    val prefValue: String,
    val multiplier: Double,
    val shortLabel: String,
    val dropdownLabel: String,
    val unitSuffix: String
) {
    ONE_GRAM(
        prefValue = "1 g",
        multiplier = 1.0,
        shortLabel = "1 g",
        dropdownLabel = "1 g",
        unitSuffix = "g"
    ),
    TEN_GRAMS(
        prefValue = "10 g",
        multiplier = 10.0,
        shortLabel = "10 g",
        dropdownLabel = "10 g",
        unitSuffix = "10g"
    ),
    HUNDRED_GRAMS(
        prefValue = "100 g",
        multiplier = 100.0,
        shortLabel = "100 g",
        dropdownLabel = "100 g",
        unitSuffix = "100g"
    ),
    ONE_KG(
        prefValue = "1 kg",
        multiplier = 1000.0,
        shortLabel = "1 kg",
        dropdownLabel = "1 kg",
        unitSuffix = "kg"
    );

    companion object {
        fun fromPref(value: String?): ShareHearSilverUnit =
            entries.firstOrNull { it.prefValue == value } ?: ONE_KG
    }
}
