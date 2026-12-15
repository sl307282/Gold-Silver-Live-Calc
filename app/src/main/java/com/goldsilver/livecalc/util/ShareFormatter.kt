package com.goldsilver.livecalc.util

import android.content.Context
import com.goldsilver.livecalc.R
import com.goldsilver.livecalc.calculator.WeightUnit
import com.goldsilver.livecalc.domain.emi.BudgetFitResult
import com.goldsilver.livecalc.domain.emi.ItemEmiResult
import com.goldsilver.livecalc.domain.loan.LoanCalculationResult
import com.goldsilver.livecalc.domain.loan.LoanCollateralForm
import com.goldsilver.livecalc.domain.loan.LoanRepaymentMode
import java.math.BigDecimal
import java.math.RoundingMode

data class LiveRatesShareSnapshot(
    val timestampMillis: Long,
    val currency: String,
    val goldUnit: ShareHearGoldUnit,
    val silverUnit: ShareHearSilverUnit,
    val gold24kRate: String,
    val gold22kRate: String,
    val gold18kRate: String,
    val silver999Rate: String
)

/**
 * Pure Kotlin template bundle for [ShareFormatter] and [ShareReceiptRenderer].
 * Android callers construct it via [fromContext] using the active localized [Context].
 */
data class ShareLocalizedTemplates(
    val calcTitleGold: String,
    val calcTitleSilver: String,
    val calcTextTitleGold: String,
    val calcTextTitleSilver: String,
    val dateLabel: String,
    val purityLabel: String,
    val weightLabel: String,
    val rateCustomLabel: String,
    val rateFmt: String,
    val mcFmt: String,
    val taxFmt: String,
    val metalValueLabel: String,
    val priceBreakdownLabel: String,
    val totalPayableLabel: String,
    val disclaimer: String,
    val footer: String,
    val footerPrefix: String,
    val brandName: String,
    val symbolAu: String,
    val symbolAg: String,
    val liveTitleText: String,
    val liveHeaderTitle: String,
    val liveLastUpdatedFmt: String,
    val liveSpotExclTaxFmt: String,
    val liveGoldHeader: String,
    val liveSilverHeader: String,
    val gold24kLabel: String,
    val gold22kLabel: String,
    val gold18kLabel: String,
    val silver999Label: String,
    val liveDisclaimerExclTaxFmt: String,
    val liveSharedVia: String,
    val billTitle: String,
    val billCardTitle: String,
    val billVerdictFmt: String,
    val billMetalPurityLabel: String,
    val billNetWeightLabel: String,
    val billBoardRateLabel: String,
    val billPureMetalLabel: String,
    val billImpliedMcFmt: String,
    val billImpliedMcTitle: String,
    val billStoneLabel: String,
    val billHuidLabel: String,
    val billEstimatedTaxFmt: String,
    val billQuotedTotalLabel: String,
    val billBreakdownTitle: String,
    val billItemizedTitle: String,
    val billTargetTitleFmt: String,
    val billFairPriceFmt: String,
    val billCounterOfferTitle: String,
    val billPotentialSavingsLabel: String,
    val billVerifiedPrefix: String,
    val billVerifiedFooter: String,
    val shagunTitleFmt: String,
    val shagunGeneratedFmt: String,
    val shagunOverview: String,
    val shagunTargetBudget: String,
    val shagunTotalGoldWeight: String,
    val shagunTotalSilverWeight: String,
    val shagunPureMetal: String,
    val shagunMakingHuid: String,
    val shagunStoneCost: String,
    val shagunTaxTotalFmt: String,
    val shagunGrandTotal: String,
    val shagunOldGoldOffset: String,
    val shagunBalanceToPay: String,
    val shagunOverBudgetFmt: String,
    val shagunRemainingBudgetFmt: String,
    val shagunItemsHeaderFmt: String,
    val shagunItemFallback: String,
    val shagunMcOnly: String,
    val shagunFooter: String,
    val gold24kShort: String,
    val gold22kShort: String,
    val gold18kShort: String,
    val silver999Short: String,
    val silver925Short: String,
    val loanTitle: String,
    val loanMetalLabel: String,
    val loanFormLabel: String,
    val loanFormOrnaments: String,
    val loanFormCoins: String,
    val loanGoldLabel: String,
    val loanSilverLabel: String,
    val loanPurityLabel: String,
    val loanWeightLabel: String,
    val loanCappedWeightFmt: String,
    val loanEligibleRateLabel: String,
    val loanAssessedValueLabel: String,
    val loanLtvAppliedLabel: String,
    val loanMaxEligibleLabel: String,
    val loanTenureLabel: String,
    val loanInterestLabel: String,
    val loanModeLabel: String,
    val loanModeBullet: String,
    val loanModeEmi: String,
    val loanMonthlyEmiLabel: String,
    val loanBulletPayableLabel: String,
    val loanTotalInterestLabel: String,
    val loanTotalRepaymentLabel: String,
    val loanTenureValueFmt: String,
    val loanInterestValueFmt: String,
    val loanFooter: String,
    val emiTitle: String,
    val emiItemPriceLabel: String,
    val emiDownPaymentLabel: String,
    val emiPrincipalLabel: String,
    val emiTenureLabel: String,
    val emiInterestRateLabel: String,
    val emiMonthlyEmiLabel: String,
    val emiTotalInterestLabel: String,
    val emiTotalPayableLabel: String,
    val emiFooter: String,
    val budgetTitle: String,
    val budgetTargetLineFmt: String,
    val budgetMonthlyFmt: String,
    val budgetTotalBudgetLabel: String,
    val budgetWeightFmt: String,
    val budgetBuysFmt: String,
    val budgetCoinFmt: String,
    val budgetFooter: String,
    val unitG: String,
    val unitMg: String,
    val unitKg: String,
    val unitTola: String,
    val unitOz: String,
    val taxShortLabel: String,
    val taxBreakdownLabel: String,
    val bullionGold24k: String,
    val bullionGold22k: String,
    val bullionGold18k: String,
    val bullionSilver999: String,
    val bullionSilver925: String,
    val bandNosePin: String,
    val bandRing: String,
    val bandPendant: String,
    val bandChain: String,
    val bandBangle: String,
    val bandNecklace: String
) {
    companion object {
        fun fromContext(
            context: Context,
            taxConfig: TaxConfig,
            formatters: LocaleFormatters
        ): ShareLocalizedTemplates {
            val taxShort = when (taxConfig.kind) {
                TaxKind.GST -> context.getString(R.string.tax_gst_short)
                TaxKind.VAT -> context.getString(R.string.tax_vat_label)
                TaxKind.OPTIONAL_TAX -> context.getString(R.string.tax_optional_label)
            }
            val pctText = formatters.formatNumber(taxConfig.defaultPercent, 0, 1)
            val taxBreakdown = when (taxConfig.kind) {
                TaxKind.GST -> context.getString(R.string.gst_percent_breakdown, pctText)
                TaxKind.VAT -> context.getString(R.string.tax_vat_breakdown_fmt, pctText)
                TaxKind.OPTIONAL_TAX -> context.getString(R.string.tax_optional_breakdown_fmt, pctText)
            }

            return ShareLocalizedTemplates(
                calcTitleGold = context.getString(R.string.share_calc_title_gold),
                calcTitleSilver = context.getString(R.string.share_calc_title_silver),
                calcTextTitleGold = context.getString(R.string.share_calc_text_title_gold),
                calcTextTitleSilver = context.getString(R.string.share_calc_text_title_silver),
                dateLabel = context.getString(R.string.share_calc_date_label),
                purityLabel = context.getString(R.string.share_calc_purity_label),
                weightLabel = context.getString(R.string.share_calc_weight_label),
                rateCustomLabel = context.getString(R.string.share_calc_rate_custom_label),
                rateFmt = context.getString(R.string.share_calc_rate_fmt),
                mcFmt = context.getString(R.string.share_calc_mc_fmt),
                taxFmt = context.getString(R.string.share_calc_tax_fmt),
                metalValueLabel = context.getString(R.string.metal_value),
                priceBreakdownLabel = context.getString(R.string.price_breakdown),
                totalPayableLabel = context.getString(R.string.total_payable),
                disclaimer = context.getString(R.string.share_calc_disclaimer),
                footer = context.getString(R.string.share_calc_footer),
                footerPrefix = context.getString(R.string.share_calc_footer_prefix),
                brandName = context.getString(R.string.share_rates_footer_brand),
                symbolAu = context.getString(R.string.share_calc_symbol_au),
                symbolAg = context.getString(R.string.share_calc_symbol_ag),
                liveTitleText = context.getString(R.string.share_live_title_text),
                liveHeaderTitle = context.getString(R.string.share_rates_card_title),
                liveLastUpdatedFmt = context.getString(R.string.share_rates_last_updated_fmt),
                liveSpotExclTaxFmt = context.getString(R.string.share_live_spot_excl_tax_fmt),
                liveGoldHeader = context.getString(R.string.share_live_gold_header),
                liveSilverHeader = context.getString(R.string.share_live_silver_header),
                gold24kLabel = context.getString(R.string.share_rates_gold_24k_label),
                gold22kLabel = context.getString(R.string.share_rates_gold_22k_label),
                gold18kLabel = context.getString(R.string.share_rates_gold_18k_label),
                silver999Label = context.getString(R.string.share_rates_silver_999_label),
                liveDisclaimerExclTaxFmt = context.getString(R.string.share_live_disclaimer_excl_tax_fmt),
                liveSharedVia = context.getString(R.string.share_live_shared_via),
                billTitle = context.getString(R.string.share_bill_title),
                billCardTitle = context.getString(R.string.share_bill_card_title),
                billVerdictFmt = context.getString(R.string.share_bill_verdict_fmt),
                billMetalPurityLabel = context.getString(R.string.verify_bill_purity_title),
                billNetWeightLabel = context.getString(R.string.verify_bill_net_weight_label),
                billBoardRateLabel = context.getString(R.string.verify_bill_board_rate_label, formatters.currencySymbol).substringBefore(" (").trim(),
                billPureMetalLabel = context.getString(R.string.shagun_pure_metal_value),
                billImpliedMcFmt = context.getString(R.string.verify_bill_implied_mc_row_fmt),
                billImpliedMcTitle = context.getString(R.string.verify_bill_implied_mc_label),
                billStoneLabel = context.getString(R.string.verify_bill_stone_row),
                billHuidLabel = context.getString(R.string.verify_bill_huid_row),
                billEstimatedTaxFmt = context.getString(R.string.share_calc_tax_fmt),
                billQuotedTotalLabel = context.getString(R.string.verify_bill_quoted_total_row),
                billBreakdownTitle = context.getString(R.string.share_bill_breakdown_title),
                billItemizedTitle = context.getString(R.string.share_bill_breakdown_title),
                billTargetTitleFmt = context.getString(R.string.share_bill_target_title_fmt),
                billFairPriceFmt = context.getString(R.string.verify_bill_fair_target_label),
                billCounterOfferTitle = context.getString(R.string.share_bill_counter_offer),
                billPotentialSavingsLabel = context.getString(R.string.verify_bill_potential_savings_label),
                billVerifiedPrefix = context.getString(R.string.share_bill_verified_prefix),
                billVerifiedFooter = context.getString(R.string.share_bill_verified_footer),
                shagunTitleFmt = context.getString(R.string.share_shagun_title_fmt),
                shagunGeneratedFmt = context.getString(R.string.share_shagun_generated_fmt),
                shagunOverview = context.getString(R.string.share_shagun_overview),
                shagunTargetBudget = context.getString(R.string.share_shagun_target_budget),
                shagunTotalGoldWeight = context.getString(R.string.shagun_total_gold_weight),
                shagunTotalSilverWeight = context.getString(R.string.shagun_total_silver_weight),
                shagunPureMetal = context.getString(R.string.shagun_pure_metal_value),
                shagunMakingHuid = context.getString(R.string.shagun_making_huid_value),
                shagunStoneCost = context.getString(R.string.shagun_stone_cost_label, formatters.currencySymbol).substringBefore(" (").trim(),
                shagunTaxTotalFmt = taxBreakdown,
                shagunGrandTotal = context.getString(R.string.shagun_grand_total),
                shagunOldGoldOffset = context.getString(R.string.shagun_old_gold_offset_title),
                shagunBalanceToPay = context.getString(R.string.shagun_net_cash_payable_fmt),
                shagunOverBudgetFmt = context.getString(R.string.shagun_over_budget_fmt),
                shagunRemainingBudgetFmt = context.getString(R.string.shagun_remaining_budget_fmt),
                shagunItemsHeaderFmt = context.getString(R.string.shagun_presets_label),
                shagunItemFallback = context.getString(R.string.shagun_item_name_placeholder),
                shagunMcOnly = context.getString(R.string.share_shagun_mc_only),
                shagunFooter = context.getString(R.string.share_shagun_footer),
                gold24kShort = context.getString(R.string.gold_24k_label),
                gold22kShort = context.getString(R.string.gold_22k_label),
                gold18kShort = context.getString(R.string.gold_18k_label),
                silver999Short = context.getString(R.string.silver_pure_999_label),
                silver925Short = context.getString(R.string.verify_bill_chip_silver_925),
                loanTitle = context.getString(R.string.share_loan_title),
                loanMetalLabel = context.getString(R.string.loan_label_metal),
                loanFormLabel = context.getString(R.string.loan_label_form),
                loanFormOrnaments = context.getString(R.string.loan_form_ornaments),
                loanFormCoins = context.getString(R.string.loan_form_coins),
                loanGoldLabel = context.getString(R.string.metal_gold),
                loanSilverLabel = context.getString(R.string.metal_silver),
                loanPurityLabel = context.getString(R.string.loan_label_purity),
                loanWeightLabel = context.getString(R.string.loan_breakdown_eligible_weight),
                loanCappedWeightFmt = context.getString(R.string.share_loan_capped_weight_fmt),
                loanEligibleRateLabel = context.getString(R.string.loan_rate_per_gram_label, "₹"),
                loanAssessedValueLabel = context.getString(R.string.loan_assessed_value_label),
                loanLtvAppliedLabel = context.getString(R.string.loan_ltv_tier_badge),
                loanMaxEligibleLabel = context.getString(R.string.loan_max_eligible_title),
                loanTenureLabel = context.getString(R.string.loan_tenure_label),
                loanInterestLabel = context.getString(R.string.loan_interest_label),
                loanModeLabel = context.getString(R.string.loan_section_repayment),
                loanModeBullet = context.getString(R.string.loan_mode_bullet),
                loanModeEmi = context.getString(R.string.loan_mode_emi),
                loanMonthlyEmiLabel = context.getString(R.string.loan_breakdown_emi),
                loanBulletPayableLabel = context.getString(R.string.loan_breakdown_maturity),
                loanTotalInterestLabel = context.getString(R.string.loan_breakdown_interest),
                loanTotalRepaymentLabel = context.getString(R.string.loan_breakdown_maturity),
                loanTenureValueFmt = context.getString(R.string.loan_tenure_value),
                loanInterestValueFmt = context.getString(R.string.loan_interest_value),
                loanFooter = context.getString(R.string.share_loan_footer),
                emiTitle = context.getString(R.string.share_emi_title),
                emiItemPriceLabel = context.getString(R.string.emi_row_item_price),
                emiDownPaymentLabel = context.getString(R.string.emi_row_down_payment),
                emiPrincipalLabel = context.getString(R.string.share_emi_principal),
                emiTenureLabel = context.getString(R.string.emi_tenure_label),
                emiInterestRateLabel = context.getString(R.string.emi_interest_label),
                emiMonthlyEmiLabel = context.getString(R.string.loan_breakdown_emi),
                emiTotalInterestLabel = context.getString(R.string.emi_row_total_interest),
                emiTotalPayableLabel = context.getString(R.string.emi_row_total_pay),
                emiFooter = context.getString(R.string.share_emi_footer),
                budgetTitle = context.getString(R.string.share_budget_title),
                budgetTargetLineFmt = context.getString(R.string.share_budget_target_line_fmt),
                budgetMonthlyFmt = context.getString(R.string.share_budget_monthly_fmt),
                budgetTotalBudgetLabel = context.getString(R.string.emi_budget_total_saved),
                budgetWeightFmt = context.getString(R.string.share_budget_weight_fmt),
                budgetBuysFmt = context.getString(R.string.share_budget_buys_fmt),
                budgetCoinFmt = context.getString(R.string.share_budget_coin_fmt),
                budgetFooter = context.getString(R.string.share_budget_footer),
                unitG = context.getString(R.string.unit_short_g),
                unitMg = context.getString(R.string.unit_short_mg),
                unitKg = context.getString(R.string.unit_short_kg),
                unitTola = context.getString(R.string.unit_short_tola),
                unitOz = context.getString(R.string.unit_short_oz),
                taxShortLabel = taxShort,
                taxBreakdownLabel = taxBreakdown,
                bullionGold24k = context.getString(R.string.gold_24k_label),
                bullionGold22k = context.getString(R.string.gold_22k_label),
                bullionGold18k = context.getString(R.string.gold_18k_label),
                bullionSilver999 = context.getString(R.string.silver_pure_999_label),
                bullionSilver925 = context.getString(R.string.verify_bill_chip_silver_925),
                bandNosePin = context.getString(R.string.emi_band_nose_pin),
                bandRing = context.getString(R.string.emi_band_ring),
                bandPendant = context.getString(R.string.emi_band_pendant),
                bandChain = context.getString(R.string.emi_band_chain),
                bandBangle = context.getString(R.string.emi_band_bangle),
                bandNecklace = context.getString(R.string.emi_band_necklace)
            )
        }
    }
}

object ShareFormatter {

    fun goldUnitShortLabel(context: Context, unit: ShareHearGoldUnit): String = when (unit) {
        ShareHearGoldUnit.ONE_GRAM -> context.getString(R.string.unit_share_1g)
        ShareHearGoldUnit.TEN_GRAMS -> context.getString(R.string.unit_share_10g)
        ShareHearGoldUnit.ONE_TOLA -> context.getString(R.string.unit_share_1tola)
        ShareHearGoldUnit.ONE_OUNCE -> context.getString(R.string.unit_share_1oz)
    }

    fun silverUnitShortLabel(context: Context, unit: ShareHearSilverUnit): String = when (unit) {
        ShareHearSilverUnit.ONE_GRAM -> context.getString(R.string.unit_share_1g)
        ShareHearSilverUnit.TEN_GRAMS -> context.getString(R.string.unit_share_10g)
        ShareHearSilverUnit.HUNDRED_GRAMS -> context.getString(R.string.unit_share_100g)
        ShareHearSilverUnit.ONE_KG -> context.getString(R.string.unit_share_1kg)
    }

    fun formatCleanNumber(
        value: BigDecimal,
        formatters: LocaleFormatters? = null
    ): String {
        if (formatters != null) {
            return formatters.formatNumber(value, 0, 2)
        }
        val rounded = value.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros()
        return rounded.toPlainString()
    }

    fun unitLabel(unit: WeightUnit, templates: ShareLocalizedTemplates): String = when (unit) {
        WeightUnit.GRAM -> templates.unitG
        WeightUnit.MILLIGRAM -> templates.unitMg
        WeightUnit.KILOGRAM -> templates.unitKg
        WeightUnit.TOLA -> templates.unitTola
        WeightUnit.OUNCE -> templates.unitOz
    }

    fun formatWeight(
        weightInput: BigDecimal,
        unit: WeightUnit,
        weightInGrams: BigDecimal,
        formatters: LocaleFormatters,
        templates: ShareLocalizedTemplates
    ): String {
        val primary = formatters.formatWeight(weightInput, unitLabel(unit, templates), 0, 2)
        if (unit == WeightUnit.GRAM) return primary
        val grams = formatters.formatWeight(weightInGrams, templates.unitG, 0, 2)
        return "$primary ($grams)"
    }

    fun buildLiveRatesSnapshot(
        gold24kPerGram: BigDecimal,
        silver999PerGram: BigDecimal,
        timestampMillis: Long,
        currency: String,
        goldUnit: ShareHearGoldUnit,
        silverUnit: ShareHearSilverUnit,
        goldUnitLabel: String,
        silverUnitLabel: String,
        formatters: LocaleFormatters
    ): LiveRatesShareSnapshot {
        val gold24kScaled = gold24kPerGram.multiply(BigDecimal.valueOf(goldUnit.multiplier))
        val gold22kScaled = gold24kPerGram
            .multiply(BigDecimal("22"))
            .divide(BigDecimal("24"), 6, RoundingMode.HALF_UP)
            .multiply(BigDecimal.valueOf(goldUnit.multiplier))
        val gold18kScaled = gold24kPerGram
            .multiply(BigDecimal("18"))
            .divide(BigDecimal("24"), 6, RoundingMode.HALF_UP)
            .multiply(BigDecimal.valueOf(goldUnit.multiplier))
        val silver999Scaled = silver999PerGram.multiply(BigDecimal.valueOf(silverUnit.multiplier))

        return LiveRatesShareSnapshot(
            timestampMillis = timestampMillis,
            currency = currency,
            goldUnit = goldUnit,
            silverUnit = silverUnit,
            gold24kRate = formatters.formatRatePerUnit(gold24kScaled, goldUnitLabel, 2),
            gold22kRate = formatters.formatRatePerUnit(gold22kScaled, goldUnitLabel, 2),
            gold18kRate = formatters.formatRatePerUnit(gold18kScaled, goldUnitLabel, 2),
            silver999Rate = formatters.formatRatePerUnit(silver999Scaled, silverUnitLabel, 2)
        )
    }

    fun buildLiveRatesShareText(
        context: Context,
        snapshot: LiveRatesShareSnapshot,
        formatters: LocaleFormatters
    ): String {
        val taxConfig = TaxConfig.forCurrency(snapshot.currency)
        val templates = ShareLocalizedTemplates.fromContext(context, taxConfig, formatters)
        return buildLiveRatesShareText(snapshot, formatters, templates)
    }

    fun buildLiveRatesShareText(
        snapshot: LiveRatesShareSnapshot,
        formatters: LocaleFormatters,
        templates: ShareLocalizedTemplates
    ): String {
        val dateText = formatters.formatDateTimeMedium(snapshot.timestampMillis)
        return buildString {
            appendLine(templates.liveTitleText)
            appendLine(String.format(formatters.baseLocale, templates.liveLastUpdatedFmt, dateText))
            appendLine(String.format(formatters.baseLocale, templates.liveSpotExclTaxFmt, templates.taxShortLabel))
            appendLine()
            appendLine("*${templates.liveGoldHeader}*")
            appendLine("• ${templates.gold24kLabel}: ${snapshot.gold24kRate}")
            appendLine("• ${templates.gold22kLabel}: ${snapshot.gold22kRate}")
            appendLine("• ${templates.gold18kLabel}: ${snapshot.gold18kRate}")
            appendLine()
            appendLine("*${templates.liveSilverHeader}*")
            appendLine("• ${templates.silver999Label}: ${snapshot.silver999Rate}")
            appendLine()
            appendLine("_${String.format(formatters.baseLocale, templates.liveDisclaimerExclTaxFmt, templates.taxShortLabel)}_")
            append(templates.liveSharedVia)
        }
    }

    fun buildShareText(
        context: Context,
        result: CalculationResult,
        formatters: LocaleFormatters
    ): String {
        val taxConfig = TaxConfig.forCurrency(result.currency)
        val templates = ShareLocalizedTemplates.fromContext(context, taxConfig, formatters)
        return buildShareText(result, formatters, templates)
    }

    fun buildShareText(
        result: CalculationResult,
        formatters: LocaleFormatters,
        templates: ShareLocalizedTemplates
    ): String {
        val dateText = formatters.formatDateTimeMedium(result.timestampMillis)
        val title = if (result.metal == MetalType.GOLD) {
            templates.calcTextTitleGold
        } else {
            templates.calcTextTitleSilver
        }
        val purityText = when (result.metal) {
            MetalType.GOLD -> result.purityCode
            MetalType.SILVER -> MetalCalculator.silverPurityDisplayLabel(result.purityCode)
        }
        val weightText = formatWeight(result.weight, result.unit, result.weightInGrams, formatters, templates)
        val rateLabel = if (result.isCustomRate) {
            templates.rateCustomLabel
        } else {
            String.format(formatters.baseLocale, templates.rateFmt, result.purityCode)
        }
        val makingLabel = if (result.isMakingPercentage) {
            String.format(formatters.baseLocale, templates.mcFmt, formatters.formatPercent(result.makingChargeInput, 2))
        } else {
            val ratePerUnit = formatters.formatRatePerUnit(result.makingChargeInput, unitLabel(result.unit, templates), 2)
            String.format(formatters.baseLocale, templates.mcFmt, ratePerUnit)
        }
        val taxPct = formatters.formatPercent(result.gstPercent, 1)
        val taxLabel = String.format(formatters.baseLocale, templates.taxFmt, templates.taxShortLabel, taxPct)

        return buildString {
            appendLine(title)
            appendLine("${templates.dateLabel}: $dateText")
            appendLine("${templates.purityLabel}: $purityText")
            appendLine("${templates.weightLabel}: $weightText")
            appendLine("$rateLabel: ${formatters.formatRatePerUnit(result.ratePerGram, templates.unitG, 2)}")
            appendLine()
            appendLine("*${templates.priceBreakdownLabel}*")
            appendLine("• ${templates.metalValueLabel}: ${result.formattedMetalValue}")
            appendLine("• $makingLabel: ${result.formattedMakingCharges}")
            appendLine("• $taxLabel: ${result.formattedGstAmount}")
            appendLine()
            appendLine("*${templates.totalPayableLabel}: ${result.formattedTotalPayable}*")
            appendLine("_${templates.disclaimer}_")
            append(templates.footer)
        }
    }

    fun buildBillAuditShareText(
        context: Context,
        audit: BillAuditResult,
        counterOffer: CounterOfferResult?,
        verdictTitle: String,
        purityLabel: String,
        currency: String,
        formatters: LocaleFormatters
    ): String {
        val taxConfig = TaxConfig.forCurrency(currency)
        val templates = ShareLocalizedTemplates.fromContext(context, taxConfig, formatters)
        return buildBillAuditShareText(audit, counterOffer, verdictTitle, purityLabel, formatters, templates)
    }

    fun buildBillAuditShareText(
        audit: BillAuditResult,
        counterOffer: CounterOfferResult?,
        verdictTitle: String,
        purityLabel: String,
        formatters: LocaleFormatters,
        templates: ShareLocalizedTemplates
    ): String {
        val mcPct = formatters.formatPercent(audit.mcPercent, 1)
        val mcPerGram = formatters.formatCurrency(audit.mcPerGram, 2)
        val weightStr = formatters.formatWeight(audit.weightGrams, templates.unitG, 0, 2)
        val boardRateStr = formatters.formatRatePerUnit(audit.boardRatePerGram, templates.unitG, 2)

        return buildString {
            appendLine(templates.billTitle)
            appendLine(String.format(formatters.baseLocale, templates.billVerdictFmt, verdictTitle, mcPct, mcPerGram, templates.unitG))
            appendLine("${templates.billMetalPurityLabel}: $purityLabel")
            appendLine("${templates.billNetWeightLabel}: $weightStr")
            appendLine("${templates.billBoardRateLabel}: $boardRateStr")
            appendLine()
            appendLine("*${templates.billBreakdownTitle}*")
            appendLine("• ${templates.billPureMetalLabel}: ${formatters.formatCurrency(audit.vMetal, 2)}")
            appendLine("• ${String.format(formatters.baseLocale, templates.billImpliedMcFmt, formatters.formatNumber(audit.mcPercent, 1, 1))}: ${formatters.formatCurrency(audit.mcAmount, 2)}")
            if (audit.stoneValue > BigDecimal.ZERO) {
                appendLine("• ${templates.billStoneLabel}: ${formatters.formatCurrency(audit.stoneValue, 2)}")
            }
            if (audit.huidFee > BigDecimal.ZERO) {
                appendLine("• ${templates.billHuidLabel}: ${formatters.formatCurrency(audit.huidFee, 2)}")
            }
            if (audit.gstIncluded) {
                appendLine("• ${templates.taxBreakdownLabel}: ${formatters.formatCurrency(audit.estimatedGst, 2)}")
            }
            appendLine("*${templates.billQuotedTotalLabel}: ${formatters.formatCurrency(audit.quotedFinalBill, 2)}*")
            if (counterOffer != null) {
                appendLine()
                val targetPct = formatters.formatPercent(counterOffer.targetMcPercent, 1)
                appendLine("*${String.format(formatters.baseLocale, templates.billTargetTitleFmt, targetPct)}*")
                appendLine("• ${templates.billFairPriceFmt}: ${formatters.formatCurrency(counterOffer.fairBill, 2)}")
                if (counterOffer.potentialSavings > BigDecimal("0.01")) {
                    appendLine("• ${templates.billPotentialSavingsLabel}: ${formatters.formatCurrency(counterOffer.potentialSavings, 2)}")
                }
            }
            appendLine()
            append(templates.billVerifiedFooter)
        }
    }

    fun buildShagunPlanShareText(
        context: Context,
        summary: ShagunPlanSummary,
        currency: String,
        formatters: LocaleFormatters
    ): String {
        val taxConfig = TaxConfig.forCurrency(currency)
        val templates = ShareLocalizedTemplates.fromContext(context, taxConfig, formatters)
        return buildShagunPlanShareText(summary, formatters, templates)
    }

    fun buildShagunPlanShareText(
        summary: ShagunPlanSummary,
        formatters: LocaleFormatters,
        templates: ShareLocalizedTemplates
    ): String {
        val dateText = formatters.formatDateTimeMedium(System.currentTimeMillis())
        return buildString {
            appendLine("*${String.format(formatters.baseLocale, templates.shagunTitleFmt, summary.planName)}*")
            appendLine(String.format(formatters.baseLocale, templates.shagunGeneratedFmt, dateText))
            appendLine()
            appendLine("*${templates.shagunOverview}*")
            appendLine("• ${templates.shagunTargetBudget}: ${formatters.formatCurrency(summary.targetBudget, 2)}")
            if (summary.totalGoldWeightGrams > BigDecimal.ZERO) {
                appendLine("• ${templates.shagunTotalGoldWeight}: ${formatters.formatWeight(summary.totalGoldWeightGrams, templates.unitG, 0, 2)}")
            }
            if (summary.totalSilverWeightGrams > BigDecimal.ZERO) {
                appendLine("• ${templates.shagunTotalSilverWeight}: ${formatters.formatWeight(summary.totalSilverWeightGrams, templates.unitG, 0, 2)}")
            }
            appendLine("• ${templates.shagunPureMetal}: ${formatters.formatCurrency(summary.totalPureMetalValue, 2)}")
            appendLine("• ${templates.shagunMakingHuid}: ${formatters.formatCurrency(summary.totalMakingAndHuid, 2)}")
            if (summary.totalStoneCost > BigDecimal.ZERO) {
                appendLine("• ${templates.shagunStoneCost}: ${formatters.formatCurrency(summary.totalStoneCost, 2)}")
            }
            appendLine("• ${templates.taxBreakdownLabel}: ${formatters.formatCurrency(summary.totalGstAmount, 2)}")
            appendLine("*${templates.shagunGrandTotal}: ${formatters.formatCurrency(summary.grandEstimatedTotal, 2)}*")
            if (summary.isOldGoldOffsetApplied) {
                appendLine("• ${templates.shagunOldGoldOffset}: -${formatters.formatCurrency(summary.oldGoldExchangeValue, 2)}")
                appendLine("*${String.format(formatters.baseLocale, templates.shagunBalanceToPay, formatters.formatCurrency(summary.netEstimatedPayable, 2))}*")
            }
            if (summary.isOverBudget) {
                appendLine(String.format(formatters.baseLocale, templates.shagunOverBudgetFmt, formatters.formatCurrency(summary.overBudgetBy, 2)))
            } else {
                appendLine(String.format(formatters.baseLocale, templates.shagunRemainingBudgetFmt, formatters.formatCurrency(summary.remainingBudget, 2)))
            }
            appendLine()
            appendLine("*${templates.shagunItemsHeaderFmt} (${summary.itemResults.size})*")
            summary.itemResults.forEachIndexed { idx, item ->
                val name = item.name.ifEmpty { "${templates.shagunItemFallback} ${idx + 1}" }
                val purity = when (item.purity) {
                    ShagunPurity.GOLD_24K -> templates.gold24kShort
                    ShagunPurity.GOLD_22K -> templates.gold22kShort
                    ShagunPurity.GOLD_18K -> templates.gold18kShort
                    ShagunPurity.SILVER_999 -> templates.silver999Short
                    ShagunPurity.SILVER_925 -> templates.silver925Short
                }
                val qty = if (item.quantity > 1) " ×${item.quantity}" else ""
                val mc = if (item.isMakingPercent) {
                    formatters.formatPercent(item.makingInput, 1)
                } else {
                    formatters.formatRatePerUnit(item.makingInput, templates.unitG, 2)
                }
                val weight = formatters.formatWeight(item.totalWeightGrams, templates.unitG, 0, 2)
                appendLine("${idx + 1}. $name$qty ($purity • $weight • ${templates.shagunMcOnly} $mc) = ${formatters.formatCurrency(item.finalItemCost, 2)}")
            }
            appendLine()
            append(templates.shagunFooter)
        }
    }

    fun buildLoanEstimateShareText(
        context: Context,
        estimate: LoanCalculationResult,
        formatters: LocaleFormatters
    ): String {
        val taxConfig = TaxConfig.forCurrency("INR")
        val templates = ShareLocalizedTemplates.fromContext(context, taxConfig, formatters)
        return buildLoanEstimateShareText(estimate, formatters, templates)
    }

    fun buildLoanEstimateShareText(
        estimate: LoanCalculationResult,
        formatters: LocaleFormatters,
        templates: ShareLocalizedTemplates
    ): String {
        val metalStr = if (estimate.metal == MetalType.GOLD) templates.loanGoldLabel else templates.loanSilverLabel
        val formStr = if (estimate.form == LoanCollateralForm.ORNAMENTS) templates.loanFormOrnaments else templates.loanFormCoins
        val weightStr = formatters.formatWeight(estimate.eligibleWeightGrams, templates.unitG, 0, 2)
        val weightLine = if (estimate.isWeightCapped) {
            val maxCap = formatters.formatWeight(estimate.maxAllowedWeightGrams, templates.unitG, 0, 0)
            String.format(formatters.baseLocale, templates.loanCappedWeightFmt, weightStr, maxCap)
        } else {
            weightStr
        }
        val isBullet = estimate.repaymentMode == LoanRepaymentMode.BULLET_REPAYMENT
        val modeStr = if (isBullet) templates.loanModeBullet else templates.loanModeEmi
        val ltvLabel = String.format(
            formatters.baseLocale,
            templates.loanLtvAppliedLabel,
            estimate.ltvTier.ltvPercent,
            estimate.ltvTier.tierNumber
        )

        return buildString {
            appendLine(templates.loanTitle)
            appendLine("${templates.loanMetalLabel}: $metalStr ($formStr)")
            appendLine("${templates.loanPurityLabel}: ${estimate.purityCode}")
            appendLine("${templates.loanWeightLabel}: $weightLine")
            appendLine("${templates.loanEligibleRateLabel}: ${formatters.formatRatePerUnit(estimate.ratePerGram, templates.unitG, 2)}")
            appendLine("${templates.loanAssessedValueLabel}: ${formatters.formatCurrency(estimate.collateralValue, 2)}")
            appendLine("$ltvLabel: *${formatters.formatCurrency(estimate.maxEligiblePrincipal, 2)}*")
            appendLine()
            appendLine("${templates.loanModeLabel}: $modeStr")
            appendLine("${templates.loanTenureLabel}: ${String.format(formatters.baseLocale, templates.loanTenureValueFmt, estimate.tenureMonths)}")
            appendLine("${templates.loanInterestLabel}: ${String.format(formatters.baseLocale, templates.loanInterestValueFmt, formatters.formatNumber(estimate.annualInterestPercent, 1, 2))}")
            if (isBullet) {
                appendLine("• ${templates.loanBulletPayableLabel}: *${formatters.formatCurrency(estimate.totalPayable, 2)}*")
                appendLine("• ${templates.loanTotalInterestLabel}: ${formatters.formatCurrency(estimate.totalInterest, 2)}")
            } else {
                appendLine("• ${templates.loanMonthlyEmiLabel}: *${formatters.formatCurrency(estimate.monthlyEmi, 2)}*")
                appendLine("• ${templates.loanTotalInterestLabel}: ${formatters.formatCurrency(estimate.totalInterest, 2)}")
                appendLine("• ${templates.loanTotalRepaymentLabel}: ${formatters.formatCurrency(estimate.totalPayable, 2)}")
            }
            appendLine()
            append(templates.loanFooter)
        }
    }

    fun buildJewelleryEmiShareText(
        context: Context,
        result: ItemEmiResult,
        currency: String,
        formatters: LocaleFormatters
    ): String {
        val taxConfig = TaxConfig.forCurrency(currency)
        val templates = ShareLocalizedTemplates.fromContext(context, taxConfig, formatters)
        return buildJewelleryEmiShareText(result, formatters, templates)
    }

    fun buildJewelleryEmiShareText(
        result: ItemEmiResult,
        formatters: LocaleFormatters,
        templates: ShareLocalizedTemplates
    ): String {
        val tenureText = String.format(formatters.baseLocale, templates.loanTenureValueFmt, result.tenureMonths)
        val rateText = formatters.formatPercent(result.annualInterestPercent, 1)
        return buildString {
            appendLine(templates.emiTitle)
            appendLine("• ${templates.emiItemPriceLabel}: ${formatters.formatCurrency(result.itemPrice, 2)}")
            if (result.downPaymentAmount > BigDecimal.ZERO) {
                appendLine("• ${templates.emiDownPaymentLabel}: ${formatters.formatCurrency(result.downPaymentAmount, 2)}")
            }
            appendLine("• ${templates.emiPrincipalLabel}: ${formatters.formatCurrency(result.principalAmount, 2)}")
            appendLine("• ${templates.emiTenureLabel}: $tenureText @ $rateText")
            appendLine("• ${templates.emiMonthlyEmiLabel}: *${formatters.formatCurrency(result.monthlyEmi, 2)}*")
            appendLine("• ${templates.emiTotalInterestLabel}: ${formatters.formatCurrency(result.totalInterest, 2)}")
            appendLine("• ${templates.emiTotalPayableLabel}: *${formatters.formatCurrency(result.totalCost, 2)}*")
            appendLine()
            append(templates.emiFooter)
        }
    }

    fun buildBudgetFitShareText(
        context: Context,
        result: BudgetFitResult,
        currency: String,
        formatters: LocaleFormatters
    ): String {
        val taxConfig = TaxConfig.forCurrency(currency)
        val templates = ShareLocalizedTemplates.fromContext(context, taxConfig, formatters)
        return buildBudgetFitShareText(result, formatters, templates)
    }

    fun buildBudgetFitShareText(
        result: BudgetFitResult,
        formatters: LocaleFormatters,
        templates: ShareLocalizedTemplates
    ): String {
        val purityLabel = when {
            result.metal == MetalType.GOLD && result.purityCode == "24K" -> templates.bullionGold24k
            result.metal == MetalType.GOLD && result.purityCode == "22K" -> templates.bullionGold22k
            result.metal == MetalType.GOLD && result.purityCode == "18K" -> templates.bullionGold18k
            result.metal == MetalType.SILVER && result.purityCode == "999" -> templates.bullionSilver999
            result.metal == MetalType.SILVER && result.purityCode == "925" -> templates.bullionSilver925
            else -> "${if (result.metal == MetalType.GOLD) templates.loanGoldLabel else templates.loanSilverLabel} ${result.purityCode}"
        }
        val matchedBands = result.bandMatches
            .filter { it.isMatch }
            .map { match ->
                when (match.band.id) {
                    "nose_pin" -> templates.bandNosePin
                    "ring" -> templates.bandRing
                    "pendant" -> templates.bandPendant
                    "chain" -> templates.bandChain
                    "bangle" -> templates.bandBangle
                    "necklace" -> templates.bandNecklace
                    else -> match.band.label
                }
            }
        val buysText = if (matchedBands.isNotEmpty()) {
            matchedBands.joinToString(", ")
        } else {
            templates.bandNosePin
        }
        val makingPct = formatters.formatPercent(result.makingPercent, 1)
        val monthlyStr = formatters.formatCurrency(result.monthlyBudget, 0)
        val monthsStr = String.format(formatters.baseLocale, templates.loanTenureValueFmt, result.months)
        val weightStr = formatters.formatWeight(result.estimatedGrams, templates.unitG, 0, 2)
        val coinWeightStr = formatters.formatWeight(result.coin24kGrams, templates.unitG, 0, 2)

        return buildString {
            appendLine(templates.budgetTitle)
            appendLine(String.format(formatters.baseLocale, templates.budgetTargetLineFmt, purityLabel, makingPct, templates.taxBreakdownLabel))
            appendLine(String.format(formatters.baseLocale, templates.budgetMonthlyFmt, monthlyStr, monthsStr))
            appendLine("${templates.budgetTotalBudgetLabel.substringBefore(":")}: *${formatters.formatCurrency(result.totalBudget, 2)}*")
            appendLine(String.format(formatters.baseLocale, templates.budgetWeightFmt, weightStr, purityLabel))
            appendLine(String.format(formatters.baseLocale, templates.budgetBuysFmt, buysText))
            appendLine(String.format(formatters.baseLocale, templates.budgetCoinFmt, templates.taxBreakdownLabel, coinWeightStr))
            appendLine()
            append(templates.budgetFooter)
        }
    }
}
