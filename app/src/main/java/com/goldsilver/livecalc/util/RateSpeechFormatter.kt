package com.goldsilver.livecalc.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToLong

enum class SpeechSpeed(val rate: Float, val shortLabel: String) {
    SLOW(0.85f, "0.85x"),
    NORMAL(1.0f, "1.0x"),
    FAST(1.15f, "1.15x")
}

data class SpokenMoneySpan(
    val start: Int,
    val end: Int,
    val integerPart: Long,
    val currencyCode: String
)

data class SpokenMeasureSpan(
    val start: Int,
    val end: Int,
    val number: Long,
    val unit: String
)

data class SpokenRateLine(
    val index: Int,
    val text: String,
    val moneySpans: List<SpokenMoneySpan> = emptyList(),
    val measureSpans: List<SpokenMeasureSpan> = emptyList()
)

data class SpokenRateScript(
    val languageTag: String,
    val targetTtsLocale: Locale,
    val lines: List<SpokenRateLine>,
    val englishFallbackLines: List<SpokenRateLine>
)

/**
 * Builds natural spoken scripts, Indian rupee phrasing (crore / lakh / thousand),
 * TtsSpan metadata (MoneyBuilder / MeasureBuilder), and TTS Locale mappings
 * for the 7 supported languages.
 */
object RateSpeechFormatter {

    val FALLBACK_TTS_LOCALE: Locale = Locale.forLanguageTag("en-IN")

    private fun indianLocale(language: String): Locale =
        Locale.Builder().setLanguage(language).setRegion("IN").build()

    fun normalizeLanguageCode(language: String): String =
        LocalizedContextProvider.normalizeTag(language)

    fun resolvePreferredTtsLocale(language: String): Locale {
        return when (normalizeLanguageCode(language)) {
            "hi" -> indianLocale("hi")
            "gu" -> indianLocale("gu")
            "mr" -> indianLocale("mr")
            "bn" -> indianLocale("bn")
            "pa" -> indianLocale("pa")
            "ar" -> Locale.forLanguageTag("ar-SA")
            else -> FALLBACK_TTS_LOCALE
        }
    }

    fun buildSpokenRateScript(
        gold24kPrice: Double,
        silver999Price: Double,
        timestampMillis: Long,
        currency: String = "INR",
        language: String = "en",
        gstIncluded: Boolean = false,
        goldUnit: ShareHearGoldUnit = ShareHearGoldUnit.TEN_GRAMS,
        silverUnit: ShareHearSilverUnit = ShareHearSilverUnit.ONE_KG
    ): SpokenRateScript {
        val langCode = normalizeLanguageCode(language)
        val cleanCurrency = CurrencyFormatter.normalizeDisplayCurrency(currency)
        val safeGold24k = if (gold24kPrice.isFinite() && gold24kPrice > 0.0) gold24kPrice else 0.0
        val safeSilver999 = if (silver999Price.isFinite() && silver999Price > 0.0) silver999Price else 0.0

        val gold24kUnitPrice = safeGold24k * goldUnit.multiplier
        val gold22kUnitPrice = (safeGold24k * 22.0 / 24.0) * goldUnit.multiplier
        val gold18kUnitPrice = (safeGold24k * 18.0 / 24.0) * goldUnit.multiplier
        val silverUnitPrice = safeSilver999 * silverUnit.multiplier

        val targetLocale = resolvePreferredTtsLocale(langCode)
        val lines = buildLocalizedLines(
            langCode = langCode,
            locale = targetLocale,
            timestampMillis = timestampMillis,
            currency = cleanCurrency,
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
                currency = cleanCurrency,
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
            "gu" -> "1 ગ્રામ"
            "mr" -> "1 ग्रॅम"
            "bn" -> "1 গ্রাম"
            "pa" -> "1 ਗ੍ਰਾਮ"
            "ar" -> "1 جرام"
            else -> "1 gram"
        }
        ShareHearGoldUnit.TEN_GRAMS -> when (langCode) {
            "hi" -> "10 ग्राम"
            "gu" -> "10 ગ્રામ"
            "mr" -> "10 ग्रॅम"
            "bn" -> "10 গ্রাম"
            "pa" -> "10 ਗ੍ਰਾਮ"
            "ar" -> "10 جرامات"
            else -> "10 grams"
        }
        ShareHearGoldUnit.ONE_TOLA -> when (langCode) {
            "hi" -> "1 तोला"
            "gu" -> "1 તોલો"
            "mr" -> "1 तोळा"
            "bn" -> "1 ভরি"
            "pa" -> "1 ਤੋਲਾ"
            "ar" -> "1 تولا"
            else -> "1 tola"
        }
        ShareHearGoldUnit.ONE_OUNCE -> when (langCode) {
            "hi" -> "1 औंस"
            "gu" -> "1 ઔંસ"
            "mr" -> "1 औंस"
            "bn" -> "1 আউন্স"
            "pa" -> "1 ਔਂਸ"
            "ar" -> "1 أونصة"
            else -> "1 ounce"
        }
    }

    private fun spokenSilverUnitPhrase(unit: ShareHearSilverUnit, langCode: String): String = when (unit) {
        ShareHearSilverUnit.ONE_GRAM -> when (langCode) {
            "hi" -> "1 ग्राम"
            "gu" -> "1 ગ્રામ"
            "mr" -> "1 ग्रॅम"
            "bn" -> "1 গ্রাম"
            "pa" -> "1 ਗ੍ਰਾਮ"
            "ar" -> "1 جرام"
            else -> "1 gram"
        }
        ShareHearSilverUnit.TEN_GRAMS -> when (langCode) {
            "hi" -> "10 ग्राम"
            "gu" -> "10 ગ્રામ"
            "mr" -> "10 ग्रॅम"
            "bn" -> "10 গ্রাম"
            "pa" -> "10 ਗ੍ਰਾਮ"
            "ar" -> "10 جرامات"
            else -> "10 grams"
        }
        ShareHearSilverUnit.HUNDRED_GRAMS -> when (langCode) {
            "hi" -> "100 ग्राम"
            "gu" -> "100 ગ્રામ"
            "mr" -> "100 ग्रॅम"
            "bn" -> "100 গ্রাম"
            "pa" -> "100 ਗ੍ਰਾਮ"
            "ar" -> "100 جرام"
            else -> "100 grams"
        }
        ShareHearSilverUnit.ONE_KG -> when (langCode) {
            "hi" -> "1 किलोग्राम"
            "gu" -> "1 કિલોગ્રામ"
            "mr" -> "1 किलोग्रॅम"
            "bn" -> "1 কিলোগ্রাম"
            "pa" -> "1 ਕਿਲੋਗ੍ਰਾਮ"
            "ar" -> "1 كيلوجرام"
            else -> "1 kilogram"
        }
    }

    private fun goldMeasureMeta(unit: ShareHearGoldUnit): Pair<Long, String> = when (unit) {
        ShareHearGoldUnit.ONE_GRAM -> 1L to "gram"
        ShareHearGoldUnit.TEN_GRAMS -> 10L to "gram"
        ShareHearGoldUnit.ONE_TOLA -> 1L to "tola"
        ShareHearGoldUnit.ONE_OUNCE -> 1L to "ounce"
    }

    private fun silverMeasureMeta(unit: ShareHearSilverUnit): Pair<Long, String> = when (unit) {
        ShareHearSilverUnit.ONE_GRAM -> 1L to "gram"
        ShareHearSilverUnit.TEN_GRAMS -> 10L to "gram"
        ShareHearSilverUnit.HUNDRED_GRAMS -> 100L to "gram"
        ShareHearSilverUnit.ONE_KG -> 1L to "kilogram"
    }

    private fun spokenTaxWord(currency: String, langCode: String): String = when (TaxConfig.forCurrency(currency).kind) {
        TaxKind.GST -> when (langCode) {
            "hi" -> "जीएसटी"
            "ar" -> "الضريبة"
            else -> "GST"
        }
        TaxKind.VAT -> when (langCode) {
            "hi" -> "वैट"
            "gu" -> "વેટ"
            "mr" -> "व्हॅट"
            "bn" -> "ভ্যাট"
            "pa" -> "ਵੈਟ"
            "ar" -> "ضريبة القيمة المضافة"
            else -> "VAT"
        }
        TaxKind.OPTIONAL_TAX -> when (langCode) {
            "hi" -> "टैक्स"
            "gu" -> "ટેક્સ"
            "mr" -> "कर"
            "bn" -> "ট্যাক্স"
            "pa" -> "ਟੈਕਸ"
            "ar" -> "الضريبة"
            else -> "tax"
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
        val dateLocale = if (langCode == "en") Locale.ENGLISH else locale
        val zonedDate = Instant.ofEpochMilli(timestampMillis).atZone(ZoneId.systemDefault())
        val dateOnlyText = DateTimeFormatter.ofPattern("d MMMM yyyy", dateLocale).format(zonedDate)

        val g24 = formatSpokenAmount(gold24kAmount, currency, langCode)
        val g22 = formatSpokenAmount(gold22kAmount, currency, langCode)
        val g18 = formatSpokenAmount(gold18kAmount, currency, langCode)
        val silverAmt = formatSpokenAmount(silverAmount, currency, langCode)
        val goldUnitSpoken = spokenGoldUnitPhrase(goldUnit, langCode)
        val silverUnitSpoken = spokenSilverUnitPhrase(silverUnit, langCode)
        val taxWord = spokenTaxWord(currency, langCode)

        val g24Whole = safeWhole(gold24kAmount)
        val g22Whole = safeWhole(gold22kAmount)
        val g18Whole = safeWhole(gold18kAmount)
        val sWhole = safeWhole(silverAmount)
        val goldMeasure = goldMeasureMeta(goldUnit)
        val silverMeasure = silverMeasureMeta(silverUnit)

        val raw = when (langCode) {
            "hi" -> {
                val closing = if (gstIncluded) {
                    "दरों में $taxWord शामिल है, मेकिंग चार्ज अतिरिक्त हैं।"
                } else {
                    "दरों में $taxWord और मेकिंग चार्ज शामिल नहीं हैं।"
                }
                listOf(
                    "नमस्ते। $dateOnlyText तक के सोना और चांदी के भाव।",
                    "24 कैरेट सोना, $goldUnitSpoken: $g24।",
                    "22 कैरेट सोना, $goldUnitSpoken: $g22।",
                    "18 कैरेट सोना, $goldUnitSpoken: $g18।",
                    "चांदी 999, $silverUnitSpoken: $silverAmt। $closing"
                )
            }
            "gu" -> {
                val closing = if (gstIncluded) {
                    "ભાવમાં $taxWord સામેલ છે અને ઘડામણ અલગ છે."
                } else {
                    "ભાવમાં $taxWord અને ઘડામણ સામેલ નથી."
                }
                listOf(
                    "નમસ્તે. $dateOnlyText ના રોજ સોના અને ચાંદીના ભાવ.",
                    "24K સોનું, $goldUnitSpoken: $g24.",
                    "22K સોનું, $goldUnitSpoken: $g22.",
                    "18K સોનું, $goldUnitSpoken: $g18.",
                    "ચાંદી 999, $silverUnitSpoken: $silverAmt. $closing"
                )
            }
            "mr" -> {
                val closing = if (gstIncluded) {
                    "दरात $taxWord समाविष्ट आहे आणि मजुरी स्वतंत्र आहे."
                } else {
                    "दरात $taxWord आणि मजुरी समाविष्ट नाही."
                }
                listOf(
                    "नमस्कार. $dateOnlyText पर्यंतचे सोने आणि चांदीचे दर.",
                    "24K सोने, $goldUnitSpoken: $g24.",
                    "22K सोने, $goldUnitSpoken: $g22.",
                    "18K सोने, $goldUnitSpoken: $g18.",
                    "चांदी 999, $silverUnitSpoken: $silverAmt. $closing"
                )
            }
            "bn" -> {
                val closing = if (gstIncluded) {
                    "দামে $taxWord অন্তর্ভুক্ত এবং গয়নার মজুরি আলাদা।"
                } else {
                    "দামে $taxWord এবং গয়নার মজুরি অন্তর্ভুক্ত নয়।"
                }
                listOf(
                    "নমস্কার। $dateOnlyText তারিখের সোনা ও রুপোর দর।",
                    "24K সোনা, $goldUnitSpoken: $g24।",
                    "22K সোনা, $goldUnitSpoken: $g22।",
                    "18K সোনা, $goldUnitSpoken: $g18।",
                    "রুপো 999, $silverUnitSpoken: $silverAmt। $closing"
                )
            }
            "pa" -> {
                val closing = if (gstIncluded) {
                    "ਰੇਟਾਂ ਵਿੱਚ $taxWord ਸ਼ਾਮਲ ਹੈ ਅਤੇ ਘੜਾਈ ਵੱਖਰੀ ਹੈ।"
                } else {
                    "ਰੇਟਾਂ ਵਿੱਚ $taxWord ਅਤੇ ਘੜਾਈ ਸ਼ਾਮਲ ਨਹੀਂ ਹਨ।"
                }
                listOf(
                    "ਸਤ ਸ੍ਰੀ ਅਕਾਲ। $dateOnlyText ਤੱਕ ਸੋਨੇ ਅਤੇ ਚਾਂਦੀ ਦੇ ਤਾਜ਼ਾ ਰੇਟ।",
                    "24K ਸੋਨਾ, $goldUnitSpoken: $g24।",
                    "22K ਸੋਨਾ, $goldUnitSpoken: $g22।",
                    "18K ਸੋਨਾ, $goldUnitSpoken: $g18।",
                    "ਚਾਂਦੀ 999, $silverUnitSpoken: $silverAmt। $closing"
                )
            }
            "ar" -> {
                val closing = if (gstIncluded) {
                    "الأسعار تشمل $taxWord ولا تشمل مصنعية الصياغة."
                } else {
                    "الأسعار لا تشمل $taxWord ومصنعية الصياغة."
                }
                listOf(
                    "مرحباً. أسعار الذهب والفضة بتاريخ $dateOnlyText.",
                    "ذهب عيار 24، $goldUnitSpoken: $g24.",
                    "ذهب عيار 22، $goldUnitSpoken: $g22.",
                    "ذهب عيار 18، $goldUnitSpoken: $g18.",
                    "فضة 999، $silverUnitSpoken: $silverAmt. $closing"
                )
            }
            else -> {
                val closing = if (gstIncluded) {
                    "Rates include $taxWord and exclude making charges."
                } else {
                    "Rates exclude $taxWord and making charges."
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

        val amountPerLine = listOf<Triple<String, Long, Pair<String, Pair<Long, String>>>?>(
            null,
            Triple(g24, g24Whole, goldUnitSpoken to goldMeasure),
            Triple(g22, g22Whole, goldUnitSpoken to goldMeasure),
            Triple(g18, g18Whole, goldUnitSpoken to goldMeasure),
            Triple(silverAmt, sWhole, silverUnitSpoken to silverMeasure)
        )

        return raw.mapIndexed { idx, line ->
            val meta = amountPerLine.getOrNull(idx)
            if (meta == null) {
                SpokenRateLine(index = idx, text = line)
            } else {
                val (spokenAmt, wholeAmt, unitPair) = meta
                val (unitPhrase, measurePair) = unitPair
                val moneySpans = buildList {
                    val mStart = line.indexOf(spokenAmt)
                    if (mStart >= 0) {
                        add(SpokenMoneySpan(mStart, mStart + spokenAmt.length, wholeAmt, currency))
                    }
                }
                val measureSpans = buildList {
                    val uStart = line.indexOf(unitPhrase)
                    if (uStart >= 0) {
                        add(SpokenMeasureSpan(uStart, uStart + unitPhrase.length, measurePair.first, measurePair.second))
                    }
                }
                SpokenRateLine(
                    index = idx,
                    text = line,
                    moneySpans = moneySpans,
                    measureSpans = measureSpans
                )
            }
        }
    }

    private fun safeWhole(amount: Double): Long {
        if (!amount.isFinite() || amount <= 0.0) return 0L
        return BigDecimal.valueOf(amount).setScale(0, RoundingMode.HALF_UP).toLong()
    }

    /**
     * Converts a monetary amount into natural spoken phrasing:
     * - For INR: breaks values into crore / lakh / thousand / ones + rupees
     * - For AED / USD: uses rounded whole units + localized currency word.
     */
    fun formatSpokenAmount(
        amount: Double,
        currency: String = "INR",
        langCode: String = "en"
    ): String {
        val cleanCurrency = CurrencyFormatter.normalizeDisplayCurrency(currency)
        val safeAmount = if (amount.isFinite() && amount > 0.0) amount else 0.0
        val whole = safeAmount.roundToLong()

        if (cleanCurrency != "INR") {
            val formattedNum = LocaleFormatters.forTagAndCurrency(langCode, cleanCurrency)
                .formatNumber(BigDecimal.valueOf(whole), minDecimals = 0, maxDecimals = 0, isolateRtl = false)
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
                "gu" -> "0 રૂપિયા"
                "mr" -> "0 रुपये"
                "bn" -> "0 টাকা"
                "pa" -> "0 ਰੁਪਏ"
                "ar" -> "0 روبية"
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
            "gu" -> RupeeWords("કરોડ", "લાખ", "હજાર", "રૂપિયો", "રૂપિયા")
            "mr" -> RupeeWords("कोटी", "लाख", "हजार", "रुपया", "रुपये")
            "bn" -> RupeeWords("কোটি", "লাখ", "হাজার", "টাকা", "টাকা")
            "pa" -> RupeeWords("ਕਰੋੜ", "ਲੱਖ", "ਹਜ਼ਾਰ", "ਰੁਪਿਆ", "ਰੁਪਏ")
            "ar" -> RupeeWords("كرور", "لاخ", "ألف", "روبية", "روبية")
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
                "gu" -> "ડોલર"
                "mr" -> "डॉलर"
                "bn" -> "ডলার"
                "pa" -> "ਡਾਲਰ"
                "ar" -> if (isSingular) "دولار" else "دولارات"
                else -> if (isSingular) "dollar" else "dollars"
            }
            "AED" -> when (langCode) {
                "hi" -> "दिरहम"
                "gu" -> "દિરહામ"
                "mr" -> "दिरहम"
                "bn" -> "দিরহাম"
                "pa" -> "ਦਿਰਹਾਮ"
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
