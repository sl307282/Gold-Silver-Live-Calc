package com.goldsilver.livecalc.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

enum class SpeechSpeed(val rate: Float, val shortLabel: String) {
    SLOW(0.85f, "0.85x"),
    NORMAL(1.0f, "1.0x"),
    FAST(1.15f, "1.15x")
}

data class SpokenRateLine(
    val index: Int,
    val text: String
)

data class SpokenRateScript(
    val languageTag: String,
    val targetTtsLocale: Locale,
    val lines: List<SpokenRateLine>,
    val englishFallbackLines: List<SpokenRateLine>
)

/**
 * Builds natural spoken scripts, Indian rupee phrasing (crore / lakh / thousand),
 * and smart TTS Locale mappings for "Hear Today's Rate".
 */
object RateSpeechFormatter {

    val FALLBACK_TTS_LOCALE: Locale = Locale.forLanguageTag("en-IN")

    private fun indianLocale(language: String): Locale =
        Locale.Builder().setLanguage(language).setRegion("IN").build()

    fun normalizeLanguageCode(language: String): String {
        val raw = language.trim().lowercase(Locale.US)
        val base = raw.substringBefore('-').substringBefore('_')
        return when (base) {
            "hindi", "hi" -> "hi"
            "gujarati", "gu" -> "gu"
            "tamil", "ta" -> "ta"
            "telugu", "te" -> "te"
            "marathi", "mr" -> "mr"
            "bengali", "bn" -> "bn"
            "kannada", "kn" -> "kn"
            "malayalam", "ml" -> "ml"
            "punjabi", "pa" -> "pa"
            "spanish", "es" -> "es"
            "arabic", "ar" -> "ar"
            "french", "fr" -> "fr"
            "portuguese", "pt" -> "pt"
            "indonesian", "id", "in" -> "id"
            else -> "en"
        }
    }

    fun resolvePreferredTtsLocale(language: String): Locale {
        return when (normalizeLanguageCode(language)) {
            "hi" -> indianLocale("hi")
            "gu" -> indianLocale("gu")
            "ta" -> indianLocale("ta")
            "te" -> indianLocale("te")
            "mr" -> indianLocale("mr")
            "bn" -> indianLocale("bn")
            "kn" -> indianLocale("kn")
            "ml" -> indianLocale("ml")
            "pa" -> indianLocale("pa")
            "es" -> Locale.forLanguageTag("es-ES")
            "ar" -> Locale.forLanguageTag("ar-SA")
            "fr" -> Locale.forLanguageTag("fr-FR")
            "pt" -> Locale.forLanguageTag("pt-BR")
            "id" -> Locale.forLanguageTag("id-ID")
            else -> FALLBACK_TTS_LOCALE
        }
    }

    fun buildSpokenRateScript(
        gold24kPrice: Double,
        silver999Price: Double,
        timestampMillis: Long,
        currency: String = "INR",
        language: String = "English",
        gstIncluded: Boolean = false,
        goldUnit: ShareHearGoldUnit = ShareHearGoldUnit.TEN_GRAMS,
        silverUnit: ShareHearSilverUnit = ShareHearSilverUnit.ONE_KG
    ): SpokenRateScript {
        val langCode = normalizeLanguageCode(language)
        val safeGold24k = if (gold24kPrice.isFinite() && gold24kPrice > 0.0) gold24kPrice else 0.0
        val safeSilver999 = if (silver999Price.isFinite() && silver999Price > 0.0) silver999Price else 0.0

        val gold24kUnitPrice = safeGold24k * goldUnit.multiplier
        val gold22kUnitPrice = (safeGold24k * 22.0 / 24.0) * goldUnit.multiplier
        val gold18kUnitPrice = (safeGold24k * 18.0 / 24.0) * goldUnit.multiplier
        val silverUnitPrice = safeSilver999 * silverUnit.multiplier

        val targetLocale = resolvePreferredTtsLocale(language)
        val lines = buildLocalizedLines(
            langCode = langCode,
            locale = targetLocale,
            timestampMillis = timestampMillis,
            currency = currency,
            gold24kAmount = gold24kUnitPrice,
            gold22kAmount = gold22kUnitPrice,
            gold18kAmount = gold18kUnitPrice,
            silverAmount = silverUnitPrice,
            goldUnit = goldUnit,
            silverUnit = silverUnit,
            gstIncluded = gstIncluded
        )

        val englishFallbackLines = if (langCode == "en") {
            lines
        } else {
            buildLocalizedLines(
                langCode = "en",
                locale = FALLBACK_TTS_LOCALE,
                timestampMillis = timestampMillis,
                currency = currency,
                gold24kAmount = gold24kUnitPrice,
                gold22kAmount = gold22kUnitPrice,
                gold18kAmount = gold18kUnitPrice,
                silverAmount = silverUnitPrice,
                goldUnit = goldUnit,
                silverUnit = silverUnit,
                gstIncluded = gstIncluded
            )
        }

        return SpokenRateScript(
            languageTag = langCode,
            targetTtsLocale = targetLocale,
            lines = lines,
            englishFallbackLines = englishFallbackLines
        )
    }

    private fun spokenGoldUnitPhrase(unit: ShareHearGoldUnit, langCode: String): String = when (unit) {
        ShareHearGoldUnit.ONE_GRAM -> when (langCode) {
            "hi" -> "1 ग्राम"
            "es" -> "1 gramo"
            "ar" -> "1 جرام"
            "fr" -> "1 gramme"
            "pt" -> "1 grama"
            "id" -> "1 gram"
            else -> "1 gram"
        }
        ShareHearGoldUnit.TEN_GRAMS -> when (langCode) {
            "hi" -> "10 ग्राम"
            "es" -> "10 gramos"
            "ar" -> "10 جرامات"
            "fr" -> "10 grammes"
            "pt" -> "10 gramas"
            "id" -> "10 gram"
            else -> "10 grams"
        }
        ShareHearGoldUnit.ONE_TOLA -> when (langCode) {
            "hi" -> "1 तोला"
            "ar" -> "1 تولا"
            else -> "1 tola"
        }
        ShareHearGoldUnit.ONE_OUNCE -> when (langCode) {
            "hi" -> "1 औंस"
            "es" -> "1 onza"
            "ar" -> "1 أونصة"
            "fr" -> "1 once"
            "pt" -> "1 onça"
            "id" -> "1 ons"
            else -> "1 ounce"
        }
    }

    private fun spokenSilverUnitPhrase(unit: ShareHearSilverUnit, langCode: String): String = when (unit) {
        ShareHearSilverUnit.ONE_GRAM -> when (langCode) {
            "hi" -> "1 ग्राम"
            "es" -> "1 gramo"
            "ar" -> "1 جرام"
            "fr" -> "1 gramme"
            "pt" -> "1 grama"
            "id" -> "1 gram"
            else -> "1 gram"
        }
        ShareHearSilverUnit.TEN_GRAMS -> when (langCode) {
            "hi" -> "10 ग्राम"
            "es" -> "10 gramos"
            "ar" -> "10 جرامات"
            "fr" -> "10 grammes"
            "pt" -> "10 gramas"
            "id" -> "10 gram"
            else -> "10 grams"
        }
        ShareHearSilverUnit.HUNDRED_GRAMS -> when (langCode) {
            "hi" -> "100 ग्राम"
            "es" -> "100 gramos"
            "ar" -> "100 جرام"
            "fr" -> "100 grammes"
            "pt" -> "100 gramas"
            "id" -> "100 gram"
            else -> "100 grams"
        }
        ShareHearSilverUnit.ONE_KG -> when (langCode) {
            "hi" -> "1 किलोग्राम"
            "es" -> "1 kilogramo"
            "ar" -> "1 كيلوجرام"
            "fr" -> "1 kilogramme"
            "pt" -> "1 quilograma"
            "id" -> "1 kilogram"
            else -> "1 kilogram"
        }
    }

    private fun buildLocalizedLines(
        langCode: String,
        locale: Locale,
        timestampMillis: Long,
        currency: String,
        gold24kAmount: Double,
        gold22kAmount: Double,
        gold18kAmount: Double,
        silverAmount: Double,
        goldUnit: ShareHearGoldUnit,
        silverUnit: ShareHearSilverUnit,
        gstIncluded: Boolean
    ): List<SpokenRateLine> {
        val dateLocale = when (langCode) {
            "en" -> Locale.ENGLISH
            "id" -> Locale.forLanguageTag("id-ID")
            else -> locale
        }
        val dateOnlyText = SimpleDateFormat("d MMMM yyyy", dateLocale)
            .format(Date(timestampMillis))

        val g24 = formatSpokenAmount(gold24kAmount, currency, langCode)
        val g22 = formatSpokenAmount(gold22kAmount, currency, langCode)
        val g18 = formatSpokenAmount(gold18kAmount, currency, langCode)
        val silverAmt = formatSpokenAmount(silverAmount, currency, langCode)
        val goldUnitSpoken = spokenGoldUnitPhrase(goldUnit, langCode)
        val silverUnitSpoken = spokenSilverUnitPhrase(silverUnit, langCode)

        val raw = when (langCode) {
            "hi" -> {
                val closing = if (gstIncluded) {
                    "दरों में जीएसटी शामिल है, मेकिंग चार्ज अतिरिक्त हैं।"
                } else {
                    "दरों में जीएसटी और मेकिंग चार्ज शामिल नहीं हैं।"
                }
                listOf(
                    "नमस्ते। $dateOnlyText तक के सोना और चांदी के भाव।",
                    "24 कैरेट सोना, $goldUnitSpoken: $g24।",
                    "22 कैरेट सोना, $goldUnitSpoken: $g22।",
                    "18 कैरेट सोना, $goldUnitSpoken: $g18।",
                    "चांदी 999, $silverUnitSpoken: $silverAmt। $closing"
                )
            }
            "es" -> {
                val closing = if (gstIncluded) {
                    "Las tarifas incluyen impuestos y excluyen cargos de elaboración."
                } else {
                    "Las tarifas excluyen impuestos y cargos de elaboración."
                }
                listOf(
                    "Hola. Tarifas de oro y plata al $dateOnlyText.",
                    "Oro de 24 quilates, $goldUnitSpoken: $g24.",
                    "Oro de 22 quilates, $goldUnitSpoken: $g22.",
                    "Oro de 18 quilates, $goldUnitSpoken: $g18.",
                    "Plata 999, $silverUnitSpoken: $silverAmt. $closing"
                )
            }
            "ar" -> {
                val closing = if (gstIncluded) {
                    "الأسعار تشمل الضريبة ولا تشمل مصنعية الصياغة."
                } else {
                    "الأسعار لا تشمل الضريبة ومصنعية الصياغة."
                }
                listOf(
                    "مرحباً. أسعار الذهب والفضة بتاريخ $dateOnlyText.",
                    "ذهب عيار 24، $goldUnitSpoken: $g24.",
                    "ذهب عيار 22، $goldUnitSpoken: $g22.",
                    "ذهب عيار 18، $goldUnitSpoken: $g18.",
                    "فضة 999، $silverUnitSpoken: $silverAmt. $closing"
                )
            }
            "fr" -> {
                val closing = if (gstIncluded) {
                    "Les tarifs incluent les taxes et excluent les frais de fabrication."
                } else {
                    "Les tarifs excluent les taxes et frais de fabrication."
                }
                listOf(
                    "Bonjour. Cours de l'or et de l'argent au $dateOnlyText.",
                    "Or 24 carats, $goldUnitSpoken : $g24.",
                    "Or 22 carats, $goldUnitSpoken : $g22.",
                    "Or 18 carats, $goldUnitSpoken : $g18.",
                    "Argent 999, $silverUnitSpoken : $silverAmt. $closing"
                )
            }
            "pt" -> {
                val closing = if (gstIncluded) {
                    "As cotações incluem impostos e excluem custos de fabricação."
                } else {
                    "As cotações excluem impostos e custos de fabricação."
                }
                listOf(
                    "Olá. Cotações de ouro e prata em $dateOnlyText.",
                    "Ouro 24 quilates, $goldUnitSpoken: $g24.",
                    "Ouro 22 quilates, $goldUnitSpoken: $g22.",
                    "Ouro 18 quilates, $goldUnitSpoken: $g18.",
                    "Prata 999, $silverUnitSpoken: $silverAmt. $closing"
                )
            }
            "id" -> {
                val closing = if (gstIncluded) {
                    "Harga sudah termasuk pajak dan belum termasuk ongkos pembuatan."
                } else {
                    "Harga belum termasuk pajak dan ongkos pembuatan."
                }
                listOf(
                    "Halo. Harga emas dan perak per $dateOnlyText.",
                    "Emas 24 karat, $goldUnitSpoken: $g24.",
                    "Emas 22 karat, $goldUnitSpoken: $g22.",
                    "Emas 18 karat, $goldUnitSpoken: $g18.",
                    "Perak 999, $silverUnitSpoken: $silverAmt. $closing"
                )
            }
            else -> {
                val closing = if (gstIncluded) {
                    "Rates include GST and exclude making charges."
                } else {
                    "Rates exclude GST and making charges."
                }
                listOf(
                    "Namaste. Gold and silver rates as of $dateOnlyText.",
                    "24 karat gold, $goldUnitSpoken: $g24.",
                    "22 karat gold, $goldUnitSpoken: $g22.",
                    "18 karat gold, $goldUnitSpoken: $g18.",
                    "Silver 999, $silverUnitSpoken: $silverAmt. $closing"
                )
            }
        }

        return raw.mapIndexed { idx, line -> SpokenRateLine(index = idx, text = line) }
    }

    /**
     * Converts a monetary amount into natural spoken phrasing:
     * - For INR: breaks values into crore / lakh / thousand / ones + rupees
     *   e.g. 135166 -> "1 lakh 35 thousand 166 rupees" (en) or "1 लाख 35 हज़ार 166 रुपये" (hi)
     * - For other currencies: uses rounded whole units + currency word.
     */
    fun formatSpokenAmount(
        amount: Double,
        currency: String = "INR",
        langCode: String = "en"
    ): String {
        val cleanCurrency = currency.trim().uppercase(Locale.US)
        val safeAmount = if (amount.isFinite() && amount > 0.0) amount else 0.0
        val whole = safeAmount.roundToLong()

        if (cleanCurrency != "INR") {
            val formattedNum = CurrencyFormatter.formatAmount(whole.toDouble(), cleanCurrency, decimalPlaces = 0)
            val unitWord = nonInrCurrencyWord(cleanCurrency, whole == 1L, langCode)
            return "$formattedNum $unitWord"
        }

        return formatIndianRupeesParts(whole, langCode)
    }

    private fun formatIndianRupeesParts(wholeRupees: Long, langCode: String): String {
        val n = wholeRupees.coerceAtLeast(0L)
        if (n == 0L) {
            return when (langCode) {
                "hi" -> "0 रुपये"
                "es" -> "0 rupias"
                "ar" -> "0 روبية"
                "fr" -> "0 roupie"
                "pt" -> "0 rupias"
                "id" -> "0 rupee"
                else -> "0 rupees"
            }
        }

        val crores = n / 10_000_000L
        val remAfterCrore = n % 10_000_000L
        val lakhs = remAfterCrore / 100_000L
        val remAfterLakh = remAfterCrore % 100_000L
        val thousands = remAfterLakh / 1_000L
        val ones = remAfterLakh % 1_000L

        val (croreWord, lakhWord, thousandWord, rupeeSingular, rupeePlural) = when (langCode) {
            "hi" -> RupeeWords("करोड़", "लाख", "हज़ार", "रुपया", "रुपये")
            "es" -> RupeeWords("crore", "lakh", "mil", "rupia", "rupias")
            "ar" -> RupeeWords("كرور", "لاخ", "ألف", "روبية", "روبية")
            "fr" -> RupeeWords("crore", "lakh", "mille", "roupie", "roupies")
            "pt" -> RupeeWords("crore", "lakh", "mil", "rupia", "rupias")
            "id" -> RupeeWords("crore", "lakh", "ribu", "rupee", "rupee")
            else -> RupeeWords("crore", "lakh", "thousand", "rupee", "rupees")
        }

        val parts = mutableListOf<String>()
        if (crores > 0L) parts.add("$crores $croreWord")
        if (lakhs > 0L) parts.add("$lakhs $lakhWord")
        if (thousands > 0L) parts.add("$thousands $thousandWord")
        if (ones > 0L) parts.add(ones.toString())

        val currencyWord = if (n == 1L) rupeeSingular else rupeePlural
        return "${parts.joinToString(" ")} $currencyWord"
    }

    private fun nonInrCurrencyWord(currency: String, isSingular: Boolean, langCode: String): String {
        return when (currency) {
            "USD" -> when (langCode) {
                "hi" -> "डॉलर"
                "es" -> if (isSingular) "dólar" else "dólares"
                "ar" -> if (isSingular) "دولار" else "دولارات"
                "fr" -> if (isSingular) "dollar" else "dollars"
                "pt" -> if (isSingular) "dólar" else "dólares"
                "id" -> "dolar"
                else -> if (isSingular) "dollar" else "dollars"
            }
            "EUR" -> when (langCode) {
                "hi" -> "यूरो"
                "ar" -> "يورو"
                "id" -> "euro"
                else -> if (isSingular) "euro" else "euros"
            }
            "GBP" -> when (langCode) {
                "hi" -> "पाउंड"
                "es" -> if (isSingular) "libra" else "libras"
                "ar" -> "جنيه إسترليني"
                "fr" -> if (isSingular) "livre" else "livres"
                "pt" -> if (isSingular) "libra" else "libras"
                "id" -> "pound"
                else -> if (isSingular) "pound" else "pounds"
            }
            "AED" -> when (langCode) {
                "hi" -> "दिरहम"
                "ar" -> if (isSingular) "درهم" else "دراهم"
                else -> if (isSingular) "dirham" else "dirhams"
            }
            else -> currency
        }
    }

    private data class RupeeWords(
        val crore: String,
        val lakh: String,
        val thousand: String,
        val singular: String,
        val plural: String
    )
}
