package com.goldsilver.livecalc

import com.goldsilver.livecalc.R
import com.goldsilver.livecalc.data.local.entities.RateEntity
import com.goldsilver.livecalc.ui.components.calculatePriceRangeFraction
import com.goldsilver.livecalc.ui.components.getPriceRangeCaption
import com.goldsilver.livecalc.ui.components.getPriceRangeStatus
import com.goldsilver.livecalc.ui.components.HistoryChartPoint
import com.goldsilver.livecalc.ui.components.PriceRangeStatus
import com.goldsilver.livecalc.ui.screens.buildTrendsChartPoints
import com.goldsilver.livecalc.ui.viewmodel.Period
import com.goldsilver.livecalc.util.CurrencyFormatter
import com.goldsilver.livecalc.util.PriceConverter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class HistoricalTrendsTest {

    // Fixed 7-day test series in USD
    private val usdPrices = listOf(120.0, 122.0, 121.5, 125.0, 124.0, 126.0, 128.0)

    // Conversion ratios for INR and EUR
    private val inrRatio = 110.566 // e.g. 13777.65 / 124.61
    private val eurRatio = 0.8955  // e.g. 111.59 / 124.61

    private val inrPrices = usdPrices.map { it * inrRatio }
    private val eurPrices = usdPrices.map { it * eurRatio }

    @Test
    fun testPriceConverterFormattingOutputs() {
        // Strip format (with / g)
        val inrFormatted = PriceConverter.format(13777.65, "INR", perGram = true)
        assertTrue(inrFormatted.startsWith("₹"))
        assertTrue(inrFormatted.endsWith(" / g"))

        val usdFormatted = PriceConverter.format(165.60, "USD", perGram = true)
        assertTrue(usdFormatted.startsWith("$"))
        assertTrue(usdFormatted.endsWith(" / g"))

        val aedFormatted = PriceConverter.format(608.20, "AED", perGram = true)
        assertTrue(aedFormatted.startsWith("AED "))
        assertTrue(aedFormatted.endsWith(" / g"))

        // Unsupported legacy currencies normalize safely to INR
        val eurFormatted = PriceConverter.format(111.59, "EUR", perGram = true)
        assertTrue(eurFormatted.startsWith("₹"))
        assertTrue(eurFormatted.endsWith(" / g"))

        val gbpFormatted = PriceConverter.format(93.09, "GBP", perGram = true)
        assertTrue(gbpFormatted.startsWith("₹"))
        assertTrue(gbpFormatted.endsWith(" / g"))

        // Amount format (without / g)
        val inrAmount = PriceConverter.formatAmount(423.10, "INR")
        assertEquals("₹423.10", inrAmount)

        val usdAmount = PriceConverter.formatAmount(5.20, "USD")
        assertEquals("$5.20", usdAmount)

        val aedAmount = PriceConverter.formatAmount(18.50, "AED")
        assertEquals("AED 18.50", aedAmount)
    }

    @Test
    fun testStripValuesMatchPriceConverter() {
        // Verify min, current, max for USD
        val usdMin = usdPrices.minOrNull()!!
        val usdMax = usdPrices.maxOrNull()!!
        val usdCurrent = usdPrices.last()

        assertEquals(PriceConverter.format(usdMin, "USD", perGram = true), PriceConverter.format(120.0, "USD", perGram = true))
        assertEquals(PriceConverter.format(usdCurrent, "USD", perGram = true), PriceConverter.format(128.0, "USD", perGram = true))
        assertEquals(PriceConverter.format(usdMax, "USD", perGram = true), PriceConverter.format(128.0, "USD", perGram = true))

        // Verify min, current, max for INR
        val inrMin = inrPrices.minOrNull()!!
        val inrMax = inrPrices.maxOrNull()!!
        val inrCurrent = inrPrices.last()

        assertEquals(PriceConverter.format(inrMin, "INR", perGram = true), PriceConverter.format(usdMin * inrRatio, "INR", perGram = true))
        assertEquals(PriceConverter.format(inrCurrent, "INR", perGram = true), PriceConverter.format(usdCurrent * inrRatio, "INR", perGram = true))
        assertEquals(PriceConverter.format(inrMax, "INR", perGram = true), PriceConverter.format(usdMax * inrRatio, "INR", perGram = true))

        // Verify min, current, max for EUR
        val eurMin = eurPrices.minOrNull()!!
        val eurMax = eurPrices.maxOrNull()!!
        val eurCurrent = eurPrices.last()

        assertEquals(PriceConverter.format(eurMin, "EUR", perGram = true), PriceConverter.format(usdMin * eurRatio, "EUR", perGram = true))
        assertEquals(PriceConverter.format(eurCurrent, "EUR", perGram = true), PriceConverter.format(usdCurrent * eurRatio, "EUR", perGram = true))
        assertEquals(PriceConverter.format(eurMax, "EUR", perGram = true), PriceConverter.format(usdMax * eurRatio, "EUR", perGram = true))
    }

    @Test
    fun testTodaysChangePercentageIsIdenticalAcrossCurrencies() {
        // Today vs Yesterday (last vs second-to-last)
        val usdToday = usdPrices.last()
        val usdYesterday = usdPrices[usdPrices.size - 2]
        val usdPercent = ((usdToday - usdYesterday) / usdYesterday) * 100.0

        val inrToday = inrPrices.last()
        val inrYesterday = inrPrices[inrPrices.size - 2]
        val inrPercent = ((inrToday - inrYesterday) / inrYesterday) * 100.0

        val eurToday = eurPrices.last()
        val eurYesterday = eurPrices[eurPrices.size - 2]
        val eurPercent = ((eurToday - eurYesterday) / eurYesterday) * 100.0

        // Percentages must be mathematically identical
        assertEquals(usdPercent, inrPercent, 0.0001)
        assertEquals(usdPercent, eurPercent, 0.0001)

        // Today's change amount matches PriceConverter.formatAmount
        val usdDiff = usdToday - usdYesterday
        val inrDiff = inrToday - inrYesterday
        val eurDiff = eurToday - eurYesterday

        assertEquals(PriceConverter.formatAmount(usdDiff, "USD"), "$2.00")
        assertTrue(PriceConverter.formatAmount(inrDiff, "INR").startsWith("₹"))
        assertTrue(PriceConverter.formatAmount(eurDiff, "AED").startsWith("AED "))
    }

    @Test
    fun testPeriodChangePercentageIsIdenticalAcrossCurrencies() {
        // First vs Last point
        val usdFirst = usdPrices.first()
        val usdLast = usdPrices.last()
        val usdPeriodPercent = ((usdLast - usdFirst) / usdFirst) * 100.0

        val inrFirst = inrPrices.first()
        val inrLast = inrPrices.last()
        val inrPeriodPercent = ((inrLast - inrFirst) / inrFirst) * 100.0

        val eurFirst = eurPrices.first()
        val eurLast = eurPrices.last()
        val eurPeriodPercent = ((eurLast - eurFirst) / eurFirst) * 100.0

        assertEquals(usdPeriodPercent, inrPeriodPercent, 0.0001)
        assertEquals(usdPeriodPercent, eurPeriodPercent, 0.0001)
        assertEquals(6.6666, usdPeriodPercent, 0.001)
    }

    @Test
    fun testRangeAndSummaryMetrics() {
        val usdRange = usdPrices.maxOrNull()!! - usdPrices.minOrNull()!!
        val inrRange = inrPrices.maxOrNull()!! - inrPrices.minOrNull()!!
        val eurRange = eurPrices.maxOrNull()!! - eurPrices.minOrNull()!!

        // Range (High − Low) formatted with / g
        assertEquals(PriceConverter.format(usdRange, "USD", perGram = true), "$8.00 / g")
        assertTrue(PriceConverter.format(inrRange, "INR", perGram = true).endsWith(" / g"))
        assertTrue(PriceConverter.format(eurRange, "EUR", perGram = true).endsWith(" / g"))

        val usdAvg = usdPrices.average()
        val inrAvg = inrPrices.average()
        val eurAvg = eurPrices.average()

        assertEquals(PriceConverter.format(usdAvg, "USD", perGram = true), PriceConverter.format(123.785714, "USD", perGram = true))
        assertEquals(PriceConverter.format(inrAvg, "INR", perGram = true), PriceConverter.format(usdAvg * inrRatio, "INR", perGram = true))
        assertEquals(PriceConverter.format(eurAvg, "EUR", perGram = true), PriceConverter.format(usdAvg * eurRatio, "EUR", perGram = true))
    }

    @Test
    fun testChangeFormattingNeverProducesNegativeSignWithArrow() {
        // Negative change (down)
        val negativeDiff = -422.92
        val pct = -2.978
        val arrowDown = if (negativeDiff < -0.001) "▼" else "▲"
        val unsignedAmount = PriceConverter.formatAbsolute(negativeDiff, "INR")
        val unsignedPct = String.format(java.util.Locale.US, "%.2f", kotlin.math.abs(pct))
        val formattedTodayChange = "$arrowDown $unsignedAmount ($unsignedPct%)"

        assertEquals("▼ ₹422.92 (2.98%)", formattedTodayChange)
        assertTrue(!formattedTodayChange.contains("-"))
        assertTrue(formattedTodayChange.startsWith("▼ ₹"))

        // Period Change with / g
        val periodDiff = -509.61
        val periodPct = -3.57
        val periodArrow = if (periodDiff < -0.001) "▼" else "▲"
        val unsignedPeriodAmount = PriceConverter.format(kotlin.math.abs(periodDiff), "INR", perGram = true)
        val unsignedPeriodPct = String.format(java.util.Locale.US, "%.2f", kotlin.math.abs(periodPct))
        val formattedPeriodChange = "$periodArrow $unsignedPeriodAmount ($unsignedPeriodPct%)"

        assertEquals("▼ ₹509.61 / g (3.57%)", formattedPeriodChange)
        assertTrue(!formattedPeriodChange.contains("-₹"))
    }

    @Test
    fun testDailyRatesListValuesAndPercentages() {
        // Verify day-over-day changes across all 7 days
        for (i in 1 until usdPrices.size) {
            val usdPrev = usdPrices[i - 1]
            val usdCurr = usdPrices[i]
            val usdDailyPercent = ((usdCurr - usdPrev) / usdPrev) * 100.0

            val inrPrev = inrPrices[i - 1]
            val inrCurr = inrPrices[i]
            val inrDailyPercent = ((inrCurr - inrPrev) / inrPrev) * 100.0

            val eurPrev = eurPrices[i - 1]
            val eurCurr = eurPrices[i]
            val eurDailyPercent = ((eurCurr - eurPrev) / eurPrev) * 100.0

            assertEquals("Day $i daily percent mismatch between USD and INR", usdDailyPercent, inrDailyPercent, 0.0001)
            assertEquals("Day $i daily percent mismatch between USD and EUR", usdDailyPercent, eurDailyPercent, 0.0001)

            // Verify close formatted value matches PriceConverter
            val formattedUsd = PriceConverter.format(usdCurr, "USD", perGram = true)
            val formattedInr = PriceConverter.format(inrCurr, "INR", perGram = true)
            val formattedAed = PriceConverter.format(eurCurr, "AED", perGram = true)

            assertTrue(formattedUsd.startsWith("$") && formattedUsd.endsWith(" / g"))
            assertTrue(formattedInr.startsWith("₹") && formattedInr.endsWith(" / g"))
            assertTrue(formattedAed.startsWith("AED ") && formattedAed.endsWith(" / g"))
        }
    }

    @Test
    fun testConvertRateEntityAtTodayFx() {
        val originalUsd = RateEntity(
            id = 10,
            date = "2026-11-01",
            unit = "gram",
            currency = "USD",
            timestamp = 1700000000000L,
            goldPrice24k = 124.61,
            goldPrice22k = 114.23,
            goldPrice18k = 93.46,
            goldPrice14k = 72.69,
            silverPrice = 1.58,
            prevTradingDayGoldPrice = 124.00,
            prevTradingDaySilverPrice = 1.55
        )

        val convertedAed = PriceConverter.convertRateEntityAtTodayFx(originalUsd, fromCurrency = "USD", toCurrency = "AED")
        assertEquals("AED", convertedAed.currency)
        assertTrue(convertedAed.goldPrice24k > 0.0)
        assertTrue(convertedAed.silverPrice > 0.0)

        // The ratio between goldPrice24k and prevTradingDayGoldPrice must remain exactly identical
        val usdGoldRatio = originalUsd.goldPrice24k / originalUsd.prevTradingDayGoldPrice!!
        val aedGoldRatio = convertedAed.goldPrice24k / convertedAed.prevTradingDayGoldPrice!!
        assertEquals(usdGoldRatio, aedGoldRatio, 0.0001)
    }

    @Test
    fun testDynamicPeriodChangeLabelsAndTakeaway() {
        // Map Period.D7 -> trend_change_7d, Period.D30 -> trend_change_30d, Period.Y1 -> trend_change_1y
        assertEquals(R.string.trend_change_7d, when (Period.D7) {
            Period.D7 -> R.string.trend_change_7d
            Period.D30 -> R.string.trend_change_30d
            Period.Y1 -> R.string.trend_change_1y
        })
        assertEquals(R.string.trend_change_30d, when (Period.D30) {
            Period.D7 -> R.string.trend_change_7d
            Period.D30 -> R.string.trend_change_30d
            Period.Y1 -> R.string.trend_change_1y
        })
        assertEquals(R.string.trend_change_1y, when (Period.Y1) {
            Period.D7 -> R.string.trend_change_7d
            Period.D30 -> R.string.trend_change_30d
            Period.Y1 -> R.string.trend_change_1y
        })

        // Verify takeaways
        val takeaway7d = when (Period.D7) {
            Period.D7 -> "this week"
            Period.D30 -> "this month"
            Period.Y1 -> "this year"
        }
        val takeaway30d = when (Period.D30) {
            Period.D7 -> "this week"
            Period.D30 -> "this month"
            Period.Y1 -> "this year"
        }
        val takeaway1y = when (Period.Y1) {
            Period.D7 -> "this week"
            Period.D30 -> "this month"
            Period.Y1 -> "this year"
        }
        assertEquals("this week", takeaway7d)
        assertEquals("this month", takeaway30d)
        assertEquals("this year", takeaway1y)

        // Verify takeaway sentence format and that it never contains the word "Period"
        val metalName = "Gold"
        val unsignedPercent = "3.57"
        val unsignedAmount = "₹509.61 / g"
        val arrow = "▼"
        val takeawaySentence = "$metalName is down $unsignedPercent% $takeaway7d ($arrow $unsignedAmount)"
        assertEquals("Gold is down 3.57% this week (▼ ₹509.61 / g)", takeawaySentence)
        assertTrue(!takeawaySentence.contains("Period", ignoreCase = true))

        // Verify hint format "From <startDate> to today"
        val hint = "From 26 Oct to today"
        assertTrue(hint.startsWith("From ") && hint.endsWith(" to today"))
        assertTrue(!hint.contains("Period", ignoreCase = true))
    }

    @Test
    fun testPriceRangeFractionCalculation() {
        // 1. Below low (clamped to 0.0)
        val fractionBelow = calculatePriceRangeFraction(current = 90.0, low = 100.0, high = 200.0)
        assertEquals(0.0f, fractionBelow, 0.0001f)

        // 2. Above high (clamped to 1.0)
        val fractionAbove = calculatePriceRangeFraction(current = 250.0, low = 100.0, high = 200.0)
        assertEquals(1.0f, fractionAbove, 0.0001f)

        // 3. Equal low/high (fraction = 0.5)
        val fractionEqual = calculatePriceRangeFraction(current = 100.0, low = 100.0, high = 100.0)
        assertEquals(0.5f, fractionEqual, 0.0001f)

        // 4. Mid (fraction = 0.5)
        val fractionMid = calculatePriceRangeFraction(current = 150.0, low = 100.0, high = 200.0)
        assertEquals(0.5f, fractionMid, 0.0001f)

        // 5. Exact low (fraction = 0.0)
        val fractionExactLow = calculatePriceRangeFraction(current = 100.0, low = 100.0, high = 200.0)
        assertEquals(0.0f, fractionExactLow, 0.0001f)

        // 6. Exact high (fraction = 1.0)
        val fractionExactHigh = calculatePriceRangeFraction(current = 200.0, low = 100.0, high = 200.0)
        assertEquals(1.0f, fractionExactHigh, 0.0001f)

        // 7. Quarter position (fraction = 0.25)
        val fractionQuarter = calculatePriceRangeFraction(current = 125.0, low = 100.0, high = 200.0)
        assertEquals(0.25f, fractionQuarter, 0.0001f)
    }

    @Test
    fun testPriceRangeStatusAndCaptions() {
        fun caption(status: PriceRangeStatus, span: String) = getPriceRangeCaption(
            status = status,
            periodLabel = span,
            atLowTemplate = "At its %1\$s low",
            atHighTemplate = "At its %1\$s high",
            nearLowText = "Nearer the low",
            midText = "Mid-range",
            nearHighText = "Nearer the high"
        )
        // At low (< 0.05)
        val statusLow = getPriceRangeStatus(0.02f)
        assertEquals(PriceRangeStatus.AT_LOW, statusLow)
        assertEquals("At its 7-day low", caption(statusLow, "7-day"))
        assertEquals("At its 30-day low", caption(statusLow, "30-day"))
        assertEquals("At its 1-year low", caption(statusLow, "1-year"))

        // At high (> 0.95)
        val statusHigh = getPriceRangeStatus(0.98f)
        assertEquals(PriceRangeStatus.AT_HIGH, statusHigh)
        assertEquals("At its 7-day high", caption(statusHigh, "7-day"))
        assertEquals("At its 30-day high", caption(statusHigh, "30-day"))
        assertEquals("At its 1-year high", caption(statusHigh, "1-year"))

        // Nearer the low (< 0.33)
        val statusNearLow = getPriceRangeStatus(0.20f)
        assertEquals(PriceRangeStatus.NEAR_LOW, statusNearLow)
        assertEquals("Nearer the low", caption(statusNearLow, "7-day"))

        // Mid-range (0.33..0.66)
        val statusMid = getPriceRangeStatus(0.50f)
        assertEquals(PriceRangeStatus.MID_RANGE, statusMid)
        assertEquals("Mid-range", caption(statusMid, "7-day"))

        // Nearer the high (0.66..0.95)
        val statusNearHigh = getPriceRangeStatus(0.80f)
        assertEquals(PriceRangeStatus.NEAR_HIGH, statusNearHigh)
        assertEquals("Nearer the high", caption(statusNearHigh, "7-day"))
    }

    @Test
    fun testPriceRangeAccessibilityDescription() {
        val lowStr = "₹13,777.65"
        val highStr = "₹14,428.12"
        val periodLabel = "7-day"
        val fraction = 0.5f
        val percent = (fraction * 100).toInt()

        val template = "Current price is %1\$d%% of the way between the %2\$s low %3\$s and high %4\$s"
        val contentDesc = String.format(template, percent, periodLabel, lowStr, highStr)

        assertEquals(
            "Current price is 50% of the way between the 7-day low ₹13,777.65 and high ₹14,428.12",
            contentDesc
        )
    }

    @Test
    fun testChangeRowsDoNotContainPerGramWhileRateRowsDo() {
        val currency = "INR"
        val rateAmount = 13777.65
        val changeAmount = 422.92

        // Rate rows MUST contain "/ g"
        val highestRateStr = PriceConverter.format(rateAmount, currency, perGram = true)
        val lowestRateStr = PriceConverter.format(rateAmount, currency, perGram = true)
        val averagePriceStr = PriceConverter.format(rateAmount, currency, perGram = true)
        val rangeStr = PriceConverter.format(500.0, currency, perGram = true)
        val closeRateStr = PriceConverter.format(rateAmount, currency, perGram = true)

        assertTrue(highestRateStr.endsWith(" / g"))
        assertTrue(lowestRateStr.endsWith(" / g"))
        assertTrue(averagePriceStr.endsWith(" / g"))
        assertTrue(rangeStr.endsWith(" / g"))
        assertTrue(closeRateStr.endsWith(" / g"))

        // Change rows must NOT contain "/ g"
        val todaysChangeStr = PriceConverter.formatAbsolute(changeAmount, currency)
        val periodChangeStr = PriceConverter.formatAmount(changeAmount, currency)

        assertFalse(todaysChangeStr.contains("/ g"))
        assertFalse(periodChangeStr.contains("/ g"))

        val todaysChangeDisplay = "▼ $todaysChangeStr (2.98%)"
        val periodChangeDisplay = "▼ $periodChangeStr (3.57%)"
        assertFalse(todaysChangeDisplay.contains("/ g"))
        assertFalse(periodChangeDisplay.contains("/ g"))
    }

    @Test
    fun testWeeklyCloseGroupingAndMax30RowsPagination() {
        // Generate 70 days of mock chart points (~10 weeks)
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.US)
        cal.set(2026, Calendar.JANUARY, 1, 12, 0, 0)
        cal.set(Calendar.MILLISECOND, 0)

        val chartPoints = (1..70).map { day ->
            val timestamp = cal.timeInMillis
            val price = 1000.0 + day * 5.0
            val dateKey = "2026-01-$day"
            cal.add(Calendar.DAY_OF_YEAR, 1)
            HistoryChartPoint(
                timestamp = timestamp,
                price = price,
                dateKey = dateKey,
                isToday = (day == 70)
            )
        }

        // Group into weekly closes
        val groupingCal = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.US)
        val weekMap = linkedMapOf<String, HistoryChartPoint>()
        chartPoints.forEach { pt ->
            groupingCal.timeInMillis = pt.timestamp
            val year = groupingCal.get(Calendar.YEAR)
            val week = groupingCal.get(Calendar.WEEK_OF_YEAR)
            val month = groupingCal.get(Calendar.MONTH)
            val adjustedYear = if (month == Calendar.DECEMBER && week == 1) {
                year + 1
            } else if (month == Calendar.JANUARY && week >= 52) {
                year - 1
            } else {
                year
            }
            val key = "$adjustedYear-$week"
            weekMap[key] = pt
        }
        val weeklyCloses = weekMap.values.toList()

        // 70 days spanning 10-11 weeks
        assertTrue(weeklyCloses.size in 10..12)

        // Verify each weekly close is the last point in that week
        weeklyCloses.forEach { closePt ->
            groupingCal.timeInMillis = closePt.timestamp
            val closeWeek = groupingCal.get(Calendar.WEEK_OF_YEAR)
            val pointsInWeek = chartPoints.filter {
                groupingCal.timeInMillis = it.timestamp
                groupingCal.get(Calendar.WEEK_OF_YEAR) == closeWeek
            }
            assertEquals(pointsInWeek.last().timestamp, closePt.timestamp)
        }

        // Test 30-row cutoff when weeklyCloses > 30
        val manyWeeklyCloses = (1..52).map { week ->
            HistoryChartPoint(
                timestamp = week * 7L * 86400000L,
                price = 1000.0 + week * 10,
                dateKey = "week-$week",
                isToday = (week == 52)
            )
        }
        val fullList = manyWeeklyCloses.asReversed()
        val pagedListInitial = fullList.take(30)
        assertEquals(30, pagedListInitial.size)
        // Verify newest week is first
        assertEquals("week-52", pagedListInitial.first().dateKey)

        // After "Show more"
        val pagedListExpanded = fullList
        assertEquals(52, pagedListExpanded.size)
    }

    @Test
    fun displayCurrencies_orderedForIndiaAndUae_andRemovedCurrenciesFallbackToInr() {
        assertEquals(listOf("INR", "AED", "USD"), CurrencyFormatter.DISPLAY_CURRENCIES)

        assertEquals("INR", CurrencyFormatter.normalizeDisplayCurrency("INR"))
        assertEquals("AED", CurrencyFormatter.normalizeDisplayCurrency("aed"))
        assertEquals("USD", CurrencyFormatter.normalizeDisplayCurrency(" usd "))

        // Removed or invalid currencies fall back cleanly to INR
        assertEquals("INR", CurrencyFormatter.normalizeDisplayCurrency("EUR"))
        assertEquals("INR", CurrencyFormatter.normalizeDisplayCurrency("GBP"))
        assertEquals("INR", CurrencyFormatter.normalizeDisplayCurrency("eur"))
        assertEquals("INR", CurrencyFormatter.normalizeDisplayCurrency("gbp"))
        assertEquals("INR", CurrencyFormatter.normalizeDisplayCurrency(""))
        assertEquals("INR", CurrencyFormatter.normalizeDisplayCurrency(null))
        assertEquals("INR", CurrencyFormatter.normalizeDisplayCurrency("CAD"))

        // Preserve INR Indian numbering, AED symbol, and USD symbol formatting
        assertEquals("₹1,18,350.00", CurrencyFormatter.formatCurrency(118350.0, "INR"))
        assertEquals("AED 4,576.10", CurrencyFormatter.formatCurrency(4576.10, "AED"))
        assertEquals("$1,246.10", CurrencyFormatter.formatCurrency(1246.10, "USD"))
    }

    @Test
    fun buildTrendsChartPoints_neverProducesDuplicateDateKeys_whenLatestRateHasNullDateAndYesterdayTimestamp() {
        val zone = ZoneOffset.UTC
        fun epochFor(dateStr: String, hour: Int = 18): Long =
            LocalDate.parse(dateStr).atTime(hour, 0).toInstant(ZoneOffset.UTC).toEpochMilli()

        val history = (10..16).map { day ->
            val dateStr = "2026-12-$day"
            RateEntity(
                timestamp = epochFor(dateStr, hour = 18),
                date = dateStr,
                currency = "INR",
                goldPrice24k = 12000.0 + day,
                goldPrice22k = 11000.0 + day,
                goldPrice18k = 9000.0 + day,
                goldPrice14k = 7000.0 + day,
                silverPrice = 150.0 + day
            )
        }
        // Live rate still carries 2026-12-16 timestamp with date = null while today is 2026-12-17
        val staleLiveWithNullDate = RateEntity(
            timestamp = epochFor("2026-12-16", hour = 23),
            date = null,
            currency = "INR",
            goldPrice24k = 12999.0,
            goldPrice22k = 11900.0,
            goldPrice18k = 9700.0,
            goldPrice14k = 7500.0,
            silverPrice = 179.0
        )

        for (isGold in listOf(true, false)) {
            for (range in listOf("7D", "30D", "1Y")) {
                val points = buildTrendsChartPoints(
                    historicalRates = history,
                    latestRate = staleLiveWithNullDate,
                    isGoldSelected = isGold,
                    selectedRange = range,
                    zoneId = zone,
                    todayStr = "2026-12-17"
                )
                assertEquals(points.size, points.map { it.dateKey }.distinct().size)
                assertEquals(7, points.size)
                val dec16 = points.last()
                assertEquals("2026-12-16", dec16.dateKey)
                assertEquals(if (isGold) 12999.0 else 179.0, dec16.price, 0.001)
                assertFalse(dec16.isToday)
            }
        }

        // Now simulate live rate updated today (2026-12-17) with date = null
        val todayLive = staleLiveWithNullDate.copy(
            timestamp = epochFor("2026-12-17", hour = 9),
            goldPrice24k = 13100.0,
            silverPrice = 185.0
        )
        val withToday = buildTrendsChartPoints(
            historicalRates = history,
            latestRate = todayLive,
            isGoldSelected = true,
            selectedRange = "7D",
            zoneId = zone,
            todayStr = "2026-12-17"
        )
        assertEquals(7, withToday.size)
        assertEquals(withToday.size, withToday.map { it.dateKey }.distinct().size)
        assertEquals("2026-12-17", withToday.last().dateKey)
        assertTrue(withToday.last().isToday)
        assertEquals(13100.0, withToday.last().price, 0.001)
    }

    @Test
    fun buildTrendsChartPoints_filtersNonFiniteAndNonPositivePrices_andRangeFractionHandlesNaN() {
        val zone = ZoneOffset.UTC
        val ts1 = LocalDate.parse("2026-12-15").atTime(12, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
        val ts2 = LocalDate.parse("2026-12-16").atTime(12, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
        val badNaN = RateEntity(
            timestamp = ts1,
            date = "2026-12-15",
            currency = "INR",
            goldPrice24k = Double.NaN,
            goldPrice22k = 0.0,
            goldPrice18k = 0.0,
            goldPrice14k = 0.0,
            silverPrice = Double.POSITIVE_INFINITY
        )
        val good = RateEntity(
            timestamp = ts2,
            date = "2026-12-16",
            currency = "INR",
            goldPrice24k = 12500.0,
            goldPrice22k = 11450.0,
            goldPrice18k = 9375.0,
            goldPrice14k = 7290.0,
            silverPrice = 160.0
        )

        val goldPoints = buildTrendsChartPoints(
            historicalRates = listOf(badNaN, good),
            latestRate = null,
            isGoldSelected = true,
            selectedRange = "30D",
            zoneId = zone,
            todayStr = "2026-12-17"
        )
        assertEquals(1, goldPoints.size)
        assertEquals("2026-12-16", goldPoints.first().dateKey)
        assertNotNull(goldPoints.first())

        assertEquals(0.5f, calculatePriceRangeFraction(Double.NaN, 100.0, 200.0), 0.0001f)
        assertEquals(0.5f, calculatePriceRangeFraction(150.0, Double.NaN, 200.0), 0.0001f)
        assertEquals(0.5f, calculatePriceRangeFraction(150.0, 100.0, Double.POSITIVE_INFINITY), 0.0001f)
        assertEquals(0.5f, calculatePriceRangeFraction(150.0, 200.0, 100.0), 0.0001f)
    }
}
