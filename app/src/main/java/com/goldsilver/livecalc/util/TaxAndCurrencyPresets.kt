package com.goldsilver.livecalc.util

import androidx.compose.runtime.Immutable
import java.math.BigDecimal
import java.util.Locale

enum class TaxKind {
    GST,
    VAT,
    OPTIONAL_TAX
}

/**
 * Pure currency-aware tax defaults and regional compliance metadata.
 * - INR -> GST (3%), BIS HUID on by default
 * - AED -> VAT (5%), HUID off by default, India-specific badges shown on local regulatory tools
 * - USD -> Optional Tax (0%), HUID off by default, India-specific badges shown on local regulatory tools
 */
@Immutable
data class TaxConfig(
    val currencyCode: String,
    val kind: TaxKind,
    val defaultPercent: BigDecimal,
    val defaultHuidEnabled: Boolean,
    val showIndiaSpecificBadges: Boolean
) {
    val defaultPercentText: String
        get() = defaultPercent.stripTrailingZeros().toPlainString()

    companion object {
        fun forCurrency(currencyCode: String): TaxConfig {
            return when (currencyCode.trim().uppercase(Locale.US)) {
                "AED" -> TaxConfig(
                    currencyCode = "AED",
                    kind = TaxKind.VAT,
                    defaultPercent = BigDecimal("5"),
                    defaultHuidEnabled = false,
                    showIndiaSpecificBadges = true
                )
                "USD" -> TaxConfig(
                    currencyCode = "USD",
                    kind = TaxKind.OPTIONAL_TAX,
                    defaultPercent = BigDecimal.ZERO,
                    defaultHuidEnabled = false,
                    showIndiaSpecificBadges = true
                )
                else -> TaxConfig(
                    currencyCode = "INR",
                    kind = TaxKind.GST,
                    defaultPercent = BigDecimal("3"),
                    defaultHuidEnabled = true,
                    showIndiaSpecificBadges = false
                )
            }
        }
    }
}

/**
 * Currency-calibrated default budgets and quick-fill chip amounts so switch-over to AED/USD
 * presents sensible ticket sizes rather than INR-scale numbers.
 */
@Immutable
data class CurrencyPresets(
    val plannerDefaultBudget: BigDecimal,
    val plannerQuickAddChips: List<BigDecimal>,
    val emiDefaultMonthlyBudget: BigDecimal,
    val emiQuickBudgetChips: List<BigDecimal>,
    val shagunDefaultBudget: BigDecimal,
    val shagunBrideBudget: BigDecimal,
    val shagunGroomBudget: BigDecimal,
    val shagunFestiveBudget: BigDecimal,
    val defaultHuidPerPiece: BigDecimal
) {
    companion object {
        fun forCurrency(currencyCode: String): CurrencyPresets {
            return when (currencyCode.trim().uppercase(Locale.US)) {
                "AED" -> CurrencyPresets(
                    plannerDefaultBudget = BigDecimal("5000"),
                    plannerQuickAddChips = listOf(BigDecimal("500"), BigDecimal("1000")),
                    emiDefaultMonthlyBudget = BigDecimal("500"),
                    emiQuickBudgetChips = listOf(
                        BigDecimal("200"),
                        BigDecimal("500"),
                        BigDecimal("1000"),
                        BigDecimal("2500")
                    ),
                    shagunDefaultBudget = BigDecimal("20000"),
                    shagunBrideBudget = BigDecimal("20000"),
                    shagunGroomBudget = BigDecimal("12000"),
                    shagunFestiveBudget = BigDecimal("6000"),
                    defaultHuidPerPiece = BigDecimal.ZERO
                )
                "USD" -> CurrencyPresets(
                    plannerDefaultBudget = BigDecimal("1500"),
                    plannerQuickAddChips = listOf(BigDecimal("250"), BigDecimal("500")),
                    emiDefaultMonthlyBudget = BigDecimal("150"),
                    emiQuickBudgetChips = listOf(
                        BigDecimal("100"),
                        BigDecimal("150"),
                        BigDecimal("300"),
                        BigDecimal("500")
                    ),
                    shagunDefaultBudget = BigDecimal("5000"),
                    shagunBrideBudget = BigDecimal("5000"),
                    shagunGroomBudget = BigDecimal("3000"),
                    shagunFestiveBudget = BigDecimal("1500"),
                    defaultHuidPerPiece = BigDecimal.ZERO
                )
                else -> CurrencyPresets(
                    plannerDefaultBudget = BigDecimal("100000"),
                    plannerQuickAddChips = listOf(BigDecimal("10000"), BigDecimal("20000")),
                    emiDefaultMonthlyBudget = BigDecimal("5000"),
                    emiQuickBudgetChips = listOf(
                        BigDecimal("2000"),
                        BigDecimal("5000"),
                        BigDecimal("10000"),
                        BigDecimal("25000")
                    ),
                    shagunDefaultBudget = BigDecimal("500000"),
                    shagunBrideBudget = BigDecimal("500000"),
                    shagunGroomBudget = BigDecimal("300000"),
                    shagunFestiveBudget = BigDecimal("150000"),
                    defaultHuidPerPiece = BigDecimal("53.10")
                )
            }
        }
    }
}
