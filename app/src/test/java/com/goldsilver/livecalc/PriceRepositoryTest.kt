package com.goldsilver.livecalc

import com.goldsilver.livecalc.data.local.entities.RateEntity
import com.goldsilver.livecalc.data.repository.PriceRepository
import com.goldsilver.livecalc.data.repository.RawMarketRates
import com.goldsilver.livecalc.util.TaxConfig
import com.goldsilver.livecalc.util.TaxKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class PriceRepositoryTest {

    @Test
    fun deriveDisplayPrices_returnsExactBigDecimalRatesAcrossAllThreeCurrenciesWithoutNetwork() {
        val raw = RawMarketRates(
            inrRate = RateEntity(
                timestamp = 1700000000000L,
                currency = "INR",
                goldPrice24k = 13777.65,
                goldPrice22k = 12629.51,
                goldPrice18k = 10333.24,
                goldPrice14k = 8036.96,
                silverPrice = 190.29
            ),
            aedRate = RateEntity(
                timestamp = 1700000000000L,
                currency = "AED",
                goldPrice24k = 457.61,
                goldPrice22k = 419.48,
                goldPrice18k = 343.21,
                goldPrice14k = 266.94,
                silverPrice = 5.80
            ),
            usdRate = RateEntity(
                timestamp = 1700000000000L,
                currency = "USD",
                goldPrice24k = 124.61,
                goldPrice22k = 114.23,
                goldPrice18k = 93.46,
                goldPrice14k = 72.69,
                silverPrice = 1.58
            )
        )

        val inr = PriceRepository.deriveDisplayPrices(raw, "INR")
        assertEquals("INR", inr.currencyCode)
        assertEquals(BigDecimal("13777.65"), inr.gold24kPerGram)
        assertEquals(BigDecimal("190.29"), inr.silver999PerGram)
        assertFalse(inr.isFromFallback)

        val aed = PriceRepository.deriveDisplayPrices(raw, "AED")
        assertEquals("AED", aed.currencyCode)
        assertEquals(BigDecimal("457.61"), aed.gold24kPerGram)
        assertEquals(BigDecimal("5.80"), aed.silver999PerGram)
        assertFalse(aed.isFromFallback)

        val usd = PriceRepository.deriveDisplayPrices(raw, "USD")
        assertEquals("USD", usd.currencyCode)
        assertEquals(BigDecimal("124.61"), usd.gold24kPerGram)
        assertEquals(BigDecimal("1.58"), usd.silver999PerGram)
        assertFalse(usd.isFromFallback)

        // Unknown / removed currency safely normalizes to INR
        val eurFallback = PriceRepository.deriveDisplayPrices(raw, "EUR")
        assertEquals("INR", eurFallback.currencyCode)
        assertEquals(BigDecimal("13777.65"), eurFallback.gold24kPerGram)
    }

    @Test
    fun deriveDisplayPrices_convertsFromSingleCachedCurrencyWithoutFallbackFlag() {
        val raw = RawMarketRates(
            usdRate = RateEntity(
                timestamp = 1700000000000L,
                currency = "USD",
                goldPrice24k = 124.61,
                goldPrice22k = 114.23,
                goldPrice18k = 93.46,
                goldPrice14k = 72.69,
                silverPrice = 1.58
            )
        )
        val aed = PriceRepository.deriveDisplayPrices(raw, "AED")
        assertEquals("AED", aed.currencyCode)
        assertTrue(aed.gold24kPerGram > BigDecimal.ZERO)
        assertFalse(aed.isFromFallback)
    }

    @Test
    fun deriveInrFromUsdSpot_appliesIndianCustomDutyMultipliers() {
        val goldInr = PriceRepository.deriveInrFromUsdSpot(
            usdPerGram = BigDecimal("100.00"),
            usdToInrFx = BigDecimal("85.00"),
            isGold = true
        )
        assertEquals(BigDecimal("9885.50"), goldInr)

        val silverInr = PriceRepository.deriveInrFromUsdSpot(
            usdPerGram = BigDecimal("1.00"),
            usdToInrFx = BigDecimal("85.00"),
            isGold = false
        )
        assertEquals(BigDecimal("107.70"), silverInr)
    }

    @Test
    fun taxConfig_matchesCurrencyDefaultsAndBadges() {
        val inrTax = TaxConfig.forCurrency("INR")
        assertEquals(TaxKind.GST, inrTax.kind)
        assertEquals(BigDecimal("3"), inrTax.defaultPercent)
        assertTrue(inrTax.defaultHuidEnabled)
        assertFalse(inrTax.showIndiaSpecificBadges)

        val aedTax = TaxConfig.forCurrency("AED")
        assertEquals(TaxKind.VAT, aedTax.kind)
        assertEquals(BigDecimal("5"), aedTax.defaultPercent)
        assertFalse(aedTax.defaultHuidEnabled)
        assertTrue(aedTax.showIndiaSpecificBadges)

        val usdTax = TaxConfig.forCurrency("USD")
        assertEquals(TaxKind.OPTIONAL_TAX, usdTax.kind)
        assertEquals(BigDecimal.ZERO, usdTax.defaultPercent)
        assertFalse(usdTax.defaultHuidEnabled)
        assertTrue(usdTax.showIndiaSpecificBadges)
    }
}
