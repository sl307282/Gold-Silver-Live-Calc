package com.goldsilver.livecalc.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.goldsilver.livecalc.ui.components.AmountInWords
import com.goldsilver.livecalc.ui.components.AmountTextField
import com.goldsilver.livecalc.R
import com.goldsilver.livecalc.ui.theme.isSystemDarkThemeGlobal
import com.goldsilver.livecalc.util.DealComparisonResult
import com.goldsilver.livecalc.util.DealFinderEngine
import com.goldsilver.livecalc.util.LocaleFormatters
import com.goldsilver.livecalc.util.MetalType
import com.goldsilver.livecalc.util.SameBudgetComparison
import com.goldsilver.livecalc.util.ShopQuoteResult
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs

private val ResCardShape = RoundedCornerShape(16.dp)
private val ResInnerShape = RoundedCornerShape(12.dp)
private val ResFieldShape = RoundedCornerShape(12.dp)
private val ResPillShape = RoundedCornerShape(50)

@Composable
internal fun localizedDealShopName(quote: ShopQuoteResult): String =
    if (quote.hasCustomName) quote.customName else stringResource(R.string.deal_shop_label_fmt, quote.displayIndex)

@Composable
internal fun localizedJoinedShopNames(shops: List<ShopQuoteResult>): String {
    val names = shops.map { quote ->
        val raw = localizedDealShopName(quote)
        if (!quote.hasCustomName) raw.replace(' ', '\u00A0') else raw
    }
    return when (names.size) {
        0 -> ""
        1 -> names[0]
        2 -> "${names[0]} & ${names[1]}"
        else -> "${names.dropLast(1).joinToString(", ")} & ${names.last()}"
    }
}

@Composable
private fun formatCategoryWinnerShopNames(shops: List<ShopQuoteResult>): String {
    val joined = localizedJoinedShopNames(shops)
    return if (shops.size > 1) "$joined ${stringResource(R.string.deal_tied_suffix)}" else joined
}

@Composable
internal fun localizedDealMetalName(metal: MetalType): String = when (metal) {
    MetalType.GOLD -> stringResource(R.string.metal_gold)
    MetalType.SILVER -> stringResource(R.string.metal_silver)
}

internal fun formatCurrencyDouble(
    formatters: LocaleFormatters,
    value: Double,
    decimals: Int = 2
): String {
    val safe = if (value.isFinite()) value else 0.0
    val bd = BigDecimal.valueOf(safe).setScale(decimals, RoundingMode.HALF_UP)
    return formatters.formatCurrency(bd, decimals = decimals)
}

internal fun formatNumberDouble(
    formatters: LocaleFormatters,
    value: Double,
    minDecimals: Int = 0,
    maxDecimals: Int = 2
): String {
    val safe = if (value.isFinite()) value else 0.0
    return formatters.formatNumber(safe, minDecimals = minDecimals, maxDecimals = maxDecimals)
}

@Composable
internal fun DealResultsSection(
    comparison: DealComparisonResult,
    budgetInput: String,
    isBudgetCustom: Boolean,
    sameBudgetComparison: SameBudgetComparison,
    onBudgetInputChange: (String) -> Unit,
    onResetBudget: () -> Unit,
    onDoneKeyboard: () -> Unit,
    formatters: LocaleFormatters,
    currencySymbol: String,
    cardSurface: Color,
    recessedSurface: Color,
    goldAccent: Color,
    emeraldAccent: Color,
    primaryText: Color,
    secondaryText: Color,
    mutedText: Color,
    subtleBorder: Color
) {
    if (!comparison.isComparisonReady || comparison.overallBestDealShops.isEmpty()) {
        val isSingleShop = comparison.quotes.size < DealFinderEngine.MIN_SHOPS
        val firstShopQuote = comparison.quotes.firstOrNull()
        val hasMissingMaking = comparison.quotes.any { !it.isMakingChargeEntered }
        val messageRes = when {
            isSingleShop -> R.string.deal_comparison_placeholder
            hasMissingMaking -> R.string.deal_comparison_enter_all_making
            else -> R.string.deal_validation_incomplete
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(ResCardShape)
                .background(cardSurface)
                .border(BorderStroke(1.dp, subtleBorder), ResCardShape)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = stringResource(R.string.deal_comparison_summary_title),
                color = mutedText,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
            Text(
                text = stringResource(messageRes),
                color = primaryText,
                fontSize = 14.sp,
                fontWeight = if (isSingleShop) FontWeight.SemiBold else FontWeight.Medium,
                lineHeight = 19.sp
            )
            if (isSingleShop && firstShopQuote != null && !firstShopQuote.isMakingChargeEntered) {
                Text(
                    text = stringResource(
                        R.string.deal_add_shop_enter_making_first_fmt,
                        localizedDealShopName(firstShopQuote)
                    ),
                    color = goldAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        return
    }

    if (comparison.validQuotes.size < DealFinderEngine.MIN_SHOPS || comparison.overallBestDealShops.isEmpty()) return

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. OVERALL BEST DEAL / JOINT WINNERS (Always #1 Prominent Green Winner Card)
        OverallBestDealWinnerCard(
            comparison = comparison,
            formatters = formatters,
            goldAccent = goldAccent,
            emeraldAccent = emeraldAccent,
            primaryText = primaryText,
            secondaryText = secondaryText,
            mutedText = mutedText
        )

        // 2. LOWEST BILL vs OVERALL BEST DEAL
        LowestVsBestDealCard(
            comparison = comparison,
            formatters = formatters,
            cardSurface = cardSurface,
            recessedSurface = recessedSurface,
            goldAccent = goldAccent,
            emeraldAccent = emeraldAccent,
            primaryText = primaryText,
            secondaryText = secondaryText,
            mutedText = mutedText,
            subtleBorder = subtleBorder
        )

        // 3. Same Budget Comparison & Savings Analysis
        SameBudgetAnalysisCard(
            comparison = comparison,
            budgetInput = budgetInput,
            isBudgetCustom = isBudgetCustom,
            sameBudgetComparison = sameBudgetComparison,
            onBudgetInputChange = onBudgetInputChange,
            onResetBudget = onResetBudget,
            onDoneKeyboard = onDoneKeyboard,
            formatters = formatters,
            currencySymbol = currencySymbol,
            cardSurface = cardSurface,
            recessedSurface = recessedSurface,
            goldAccent = goldAccent,
            emeraldAccent = emeraldAccent,
            primaryText = primaryText,
            secondaryText = secondaryText,
            mutedText = mutedText,
            subtleBorder = subtleBorder
        )

        // 4. Category Winners & Purchase Checklist
        CategoryWinnersAndChecklistCard(
            comparison = comparison,
            formatters = formatters,
            cardSurface = cardSurface,
            recessedSurface = recessedSurface,
            goldAccent = goldAccent,
            emeraldAccent = emeraldAccent,
            primaryText = primaryText,
            secondaryText = secondaryText,
            mutedText = mutedText,
            subtleBorder = subtleBorder
        )
    }
}

@Composable
private fun OverallBestDealWinnerCard(
    comparison: DealComparisonResult,
    formatters: LocaleFormatters,
    goldAccent: Color,
    emeraldAccent: Color,
    primaryText: Color,
    secondaryText: Color,
    mutedText: Color
) {
    val winners = comparison.overallBestDealShops
    val primaryWinner = winners.firstOrNull() ?: return
    val runnerUp = comparison.secondBestDealShop
    val isTie = winners.size > 1

    val winnerBg = if (isSystemDarkThemeGlobal) Color(0xFF14281E) else Color(0xFFECFDF5)
    val winnerBorder = if (isSystemDarkThemeGlobal) Color(0xFF2E7D5B) else emeraldAccent
    val winnerGreenTitle = if (isSystemDarkThemeGlobal) Color(0xFF34D399) else Color(0xFF15803D)
    val dividerColor = if (isSystemDarkThemeGlobal) Color(0xFF2E7D5B).copy(alpha = 0.5f) else emeraldAccent.copy(alpha = 0.28f)
    val heroTextColor = if (isSystemDarkThemeGlobal) Color.White else primaryText
    val metalWord = localizedDealMetalName(primaryWinner.metal).lowercase()

    val bestPrice = primaryWinner.effectivePurePricePerGram
    val runnerUpPrice = runnerUp?.effectivePurePricePerGram ?: 0.0
    val priceDiffPerGram = if (runnerUp != null) (runnerUpPrice - bestPrice).coerceAtLeast(0.0) else 0.0
    val betterValuePercent = if (runnerUp != null && runnerUpPrice > 0.0) {
        (priceDiffPerGram / runnerUpPrice) * 100.0
    } else {
        0.0
    }
    val allWinnersSamePayable = winners.all {
        abs(it.finalBill - primaryWinner.finalBill) <= DealFinderEngine.EPSILON &&
            abs(it.pureEquivalentWeight - primaryWinner.pureEquivalentWeight) <= DealFinderEngine.EPSILON
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ResCardShape)
            .background(winnerBg)
            .border(BorderStroke(1.5.dp, winnerBorder), ResCardShape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top Badge Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(ResPillShape)
                    .background(emeraldAccent.copy(alpha = 0.16f))
                    .border(BorderStroke(1.dp, emeraldAccent.copy(alpha = 0.45f)), ResPillShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = goldAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = stringResource(
                            if (isTie) R.string.deal_overall_best_tie_header
                            else R.string.deal_overall_best_header
                        ),
                        color = winnerGreenTitle,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                }
            }

            Box(
                modifier = Modifier
                    .clip(ResPillShape)
                    .background(emeraldAccent.copy(alpha = 0.16f))
                    .border(BorderStroke(1.dp, emeraldAccent.copy(alpha = 0.40f)), ResPillShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = stringResource(
                        if (isTie) R.string.deal_joint_winners_plural
                        else R.string.deal_winner_pill
                    ),
                    color = winnerGreenTitle,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }
        }

        // Winning Shop Name(s) (Uppercase Emerald Green)
        val joinedNames = localizedJoinedShopNames(winners)
        Text(
            text = joinedNames.uppercase(),
            color = winnerGreenTitle,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            maxLines = if (isTie) 2 else 1,
            overflow = TextOverflow.Ellipsis
        )

        // Headline Callout
        if (isTie || runnerUp != null) {
            Text(
                text = if (isTie) {
                    stringResource(R.string.deal_winner_tie_headline)
                } else {
                    stringResource(
                        R.string.deal_winner_pct_better_fmt,
                        formatNumberDouble(formatters, betterValuePercent, 2, 2)
                    )
                },
                color = heroTextColor,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
            )
        }

        // Effective Pure Metal Price Hero Metric
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "${formatCurrencyDouble(formatters, primaryWinner.effectivePurePricePerGram, 2)}/g",
                color = heroTextColor,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
            )
            Text(
                text = stringResource(R.string.deal_effective_pure_equiv_sub, metalWord),
                color = mutedText,
                fontSize = 12.sp
            )
        }

        HorizontalDivider(thickness = 1.dp, color = dividerColor)

        // Key Summary Lines
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (!isTie || allWinnersSamePayable) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = secondaryText, fontWeight = FontWeight.Medium)) {
                            append(stringResource(R.string.deal_final_payable_colon_label))
                            append(" ")
                        }
                        withStyle(SpanStyle(color = heroTextColor, fontWeight = FontWeight.Bold)) {
                            append(formatCurrencyDouble(formatters, primaryWinner.finalBill, 2))
                        }
                    },
                    fontSize = 13.5.sp,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                )

                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = secondaryText, fontWeight = FontWeight.Medium)) {
                            append(stringResource(R.string.deal_pure_equiv_colon_fmt, metalWord))
                            append(" ")
                        }
                        withStyle(SpanStyle(color = heroTextColor, fontWeight = FontWeight.Bold)) {
                            append("${formatNumberDouble(formatters, primaryWinner.pureEquivalentWeight, 3, 3)} g")
                        }
                    },
                    fontSize = 13.5.sp,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                )
            } else {
                winners.forEach { tiedWinner ->
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = secondaryText, fontWeight = FontWeight.SemiBold)) {
                                append("${localizedDealShopName(tiedWinner)}: ")
                            }
                            withStyle(SpanStyle(color = heroTextColor, fontWeight = FontWeight.Bold)) {
                                append(formatCurrencyDouble(formatters, tiedWinner.finalBill, 2))
                            }
                            withStyle(SpanStyle(color = secondaryText, fontWeight = FontWeight.Medium)) {
                                append(" (${formatNumberDouble(formatters, tiedWinner.pureEquivalentWeight, 3, 3)} g)")
                            }
                        },
                        fontSize = 13.sp,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                    )
                }
            }
        }

        // Bottom Green Star / Identical Summary Line
        val highlightText: String? = when {
            comparison.areAllValidShopsIdentical -> {
                if (comparison.validQuotes.size == 2) {
                    stringResource(R.string.deal_identical_both_shops)
                } else {
                    stringResource(R.string.deal_identical_n_shops_fmt, comparison.validQuotes.size)
                }
            }
            isTie && runnerUp != null -> {
                "★ ${stringResource(
                    R.string.deal_tied_lowest_effective_vs_fmt,
                    joinedNames,
                    formatCurrencyDouble(formatters, priceDiffPerGram, 2),
                    localizedDealShopName(runnerUp)
                )}"
            }
            isTie -> {
                "★ ${stringResource(R.string.deal_tied_lowest_effective_fmt, joinedNames)}"
            }
            runnerUp != null -> {
                "★ ${stringResource(
                    R.string.deal_winner_star_lower_fmt,
                    formatCurrencyDouble(formatters, priceDiffPerGram, 2),
                    localizedDealShopName(runnerUp)
                )}"
            }
            else -> null
        }

        if (highlightText != null) {
            Text(
                text = highlightText,
                color = winnerGreenTitle,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 18.sp,
                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
            )
        }
    }
}

@Composable
private fun LowestVsBestDealCard(
    comparison: DealComparisonResult,
    formatters: LocaleFormatters,
    cardSurface: Color,
    recessedSurface: Color,
    goldAccent: Color,
    emeraldAccent: Color,
    primaryText: Color,
    secondaryText: Color,
    mutedText: Color,
    subtleBorder: Color
) {
    val lowestShops = comparison.lowestBillShops
    val bestShops = comparison.overallBestDealShops
    if (lowestShops.isEmpty() || bestShops.isEmpty()) return

    val isLowestTie = lowestShops.size > 1
    val isBestTie = bestShops.size > 1
    val lowestNames = localizedJoinedShopNames(lowestShops)
    val bestNames = localizedJoinedShopNames(bestShops)
    val metalWord = localizedDealMetalName(comparison.metal).lowercase()

    val minBestBill = bestShops.minOf { it.finalBill }
    val maxBestBill = bestShops.maxOf { it.finalBill }
    val bestBillDisplay = if (abs(maxBestBill - minBestBill) <= DealFinderEngine.EPSILON) {
        formatCurrencyDouble(formatters, minBestBill, 2)
    } else {
        "${formatCurrencyDouble(formatters, minBestBill, 2)} – ${formatCurrencyDouble(formatters, maxBestBill, 2)}"
    }

    val explanationText = when {
        comparison.areAllValidShopsIdentical -> {
            if (comparison.validQuotes.size == 2) {
                stringResource(R.string.deal_identical_both_shops)
            } else {
                stringResource(R.string.deal_identical_n_shops_fmt, comparison.validQuotes.size)
            }
        }
        comparison.lowestBillShopIds == comparison.bestDealShopIds -> {
            if (bestShops.size == 1) {
                stringResource(R.string.deal_lowest_vs_best_same)
            } else {
                stringResource(R.string.deal_lowest_and_best_same_tie_fmt, bestNames, metalWord)
            }
        }
        isLowestTie -> {
            stringResource(R.string.deal_lowest_tie_best_diff_fmt, lowestNames, bestNames, metalWord)
        }
        isBestTie -> {
            stringResource(R.string.deal_best_tie_lowest_diff_fmt, bestNames, metalWord, lowestNames)
        }
        else -> {
            stringResource(R.string.deal_lowest_vs_best_diff_fmt, lowestNames, bestNames, metalWord)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ResCardShape)
            .background(cardSurface)
            .border(BorderStroke(1.dp, subtleBorder), ResCardShape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.deal_lowest_vs_best_title),
            color = mutedText,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Left: Lowest Bill / Lowest Bill Tie
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(ResInnerShape)
                    .background(recessedSurface)
                    .border(BorderStroke(1.dp, subtleBorder), ResInnerShape)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalOffer,
                        contentDescription = null,
                        tint = goldAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = stringResource(
                            if (isLowestTie) R.string.deal_lowest_bill_tie_title
                            else R.string.deal_lowest_bill_title
                        ),
                        color = goldAccent,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = lowestNames,
                    color = primaryText,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formatCurrencyDouble(formatters, lowestShops.first().finalBill, 2),
                    color = primaryText,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                )
            }

            // Right: Overall Best Deal / Overall Best Deal Tie
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(ResInnerShape)
                    .background(emeraldAccent.copy(alpha = 0.12f))
                    .border(BorderStroke(1.dp, emeraldAccent.copy(alpha = 0.55f)), ResInnerShape)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = emeraldAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = stringResource(
                            if (isBestTie) R.string.deal_overall_best_tie_header
                            else R.string.deal_overall_best_header
                        ),
                        color = emeraldAccent,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = bestNames,
                    color = emeraldAccent,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = bestBillDisplay,
                    color = primaryText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(ResInnerShape)
                .background(recessedSurface)
                .border(BorderStroke(1.dp, subtleBorder), ResInnerShape)
                .padding(12.dp)
        ) {
            Text(
                text = explanationText,
                color = secondaryText,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }
    }
}

@Composable
private fun SameBudgetAnalysisCard(
    comparison: DealComparisonResult,
    budgetInput: String,
    isBudgetCustom: Boolean,
    sameBudgetComparison: SameBudgetComparison,
    onBudgetInputChange: (String) -> Unit,
    onResetBudget: () -> Unit,
    onDoneKeyboard: () -> Unit,
    formatters: LocaleFormatters,
    currencySymbol: String,
    cardSurface: Color,
    recessedSurface: Color,
    goldAccent: Color,
    emeraldAccent: Color,
    primaryText: Color,
    secondaryText: Color,
    mutedText: Color,
    subtleBorder: Color
) {
    val inputBg = if (isSystemDarkThemeGlobal) Color(0xFF16161B) else recessedSurface
    val metalWord = localizedDealMetalName(comparison.metal).lowercase()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ResCardShape)
            .background(cardSurface)
            .border(BorderStroke(1.dp, subtleBorder), ResCardShape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Savings,
                contentDescription = null,
                tint = goldAccent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = stringResource(R.string.deal_same_budget_title),
                color = primaryText,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.deal_compare_budget_label, currencySymbol),
                    color = secondaryText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (isBudgetCustom) {
                    Text(
                        text = stringResource(R.string.deal_budget_reset),
                        color = goldAccent,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onResetBudget)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 46.dp)
                    .clip(ResFieldShape)
                    .background(inputBg)
                    .border(BorderStroke(1.2.dp, goldAccent.copy(alpha = 0.45f)), ResFieldShape)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = currencySymbol,
                        color = goldAccent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    AmountTextField(
                        value = budgetInput,
                        onValueChange = onBudgetInputChange,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { onDoneKeyboard() }),
                        cursorBrush = SolidColor(goldAccent),
                        textStyle = LocalTextStyle.current.copy(
                            color = primaryText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            AmountInWords(budgetInput)
        }

        sameBudgetComparison.shopEstimates.forEach { est ->
            val isWinner = est.quote.shopId in sameBudgetComparison.bestBudgetShopIds
            val rowShopLabel = localizedDealShopName(est.quote)
            val displayShopLabel = if (isWinner && sameBudgetComparison.isBestBudgetTie) {
                "$rowShopLabel ${stringResource(R.string.deal_tied_suffix)}"
            } else {
                rowShopLabel
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ResInnerShape)
                    .background(if (isWinner) emeraldAccent.copy(alpha = 0.11f) else recessedSurface)
                    .border(
                        BorderStroke(1.dp, if (isWinner) emeraldAccent.copy(alpha = 0.5f) else subtleBorder),
                        ResInnerShape
                    )
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = displayShopLabel,
                        color = if (isWinner) emeraldAccent else primaryText,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${formatNumberDouble(formatters, est.estimatedPureWeight, 3, 3)} g pure",
                        color = if (isWinner) emeraldAccent else goldAccent,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                    )
                }
                Text(
                    text = stringResource(
                        R.string.deal_budget_row_metrics_fmt,
                        formatNumberDouble(formatters, est.estimatedNetWeight, 2, 2),
                        formatNumberDouble(formatters, est.estimatedPureWeight, 3, 3),
                        formatCurrencyDouble(formatters, est.estimatedFinalBill, 2)
                    ),
                    color = primaryText,
                    fontSize = 12.sp,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                )
                Text(
                    text = stringResource(
                        R.string.deal_budget_charges_fmt,
                        formatCurrencyDouble(formatters, est.estimatedMakingAmount, 0),
                        formatCurrencyDouble(formatters, est.estimatedWastageAmount, 0),
                        formatCurrencyDouble(formatters, est.estimatedGstAmount, 0)
                    ),
                    color = mutedText,
                    fontSize = 11.5.sp,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                )
            }
        }

        val bestBudgetShops = sameBudgetComparison.bestBudgetShops
        val bestEst = sameBudgetComparison.bestBudgetShop
        val runnerUpEst = sameBudgetComparison.runnerUpShop
        if (bestEst != null && runnerUpEst != null) {
            val bestLabel = if (bestBudgetShops.size > 1) {
                "${localizedJoinedShopNames(bestBudgetShops.map { it.quote })} ${stringResource(R.string.deal_tied_suffix)}"
            } else {
                localizedDealShopName(bestEst.quote)
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ResInnerShape)
                    .background(recessedSurface)
                    .border(BorderStroke(1.dp, goldAccent.copy(alpha = 0.25f)), ResInnerShape)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(
                        R.string.deal_savings_diff_fmt,
                        formatCurrencyDouble(formatters, sameBudgetComparison.effectivePriceDiffPerGram, 2),
                        formatNumberDouble(formatters, sameBudgetComparison.effectivePriceDiffPercent, 2, 2)
                    ),
                    color = goldAccent,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                )
                Text(
                    text = stringResource(
                        R.string.deal_savings_extra_pure_fmt,
                        bestLabel,
                        localizedDealShopName(runnerUpEst.quote),
                        formatNumberDouble(formatters, sameBudgetComparison.extraPureGramsOverRunnerUp, 4, 4),
                        metalWord
                    ),
                    color = secondaryText,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }
        } else if (bestBudgetShops.size > 1) {
            val tiedLabel = "${localizedJoinedShopNames(bestBudgetShops.map { it.quote })} ${stringResource(R.string.deal_tied_suffix)}"
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ResInnerShape)
                    .background(recessedSurface)
                    .border(BorderStroke(1.dp, goldAccent.copy(alpha = 0.25f)), ResInnerShape)
                    .padding(12.dp)
            ) {
                Text(
                    text = stringResource(
                        R.string.deal_same_budget_all_tied_fmt,
                        tiedLabel,
                        metalWord,
                        formatNumberDouble(formatters, bestBudgetShops.first().estimatedPureWeight, 4, 4)
                    ),
                    color = secondaryText,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryWinnersAndChecklistCard(
    comparison: DealComparisonResult,
    formatters: LocaleFormatters,
    cardSurface: Color,
    recessedSurface: Color,
    goldAccent: Color,
    emeraldAccent: Color,
    primaryText: Color,
    secondaryText: Color,
    mutedText: Color,
    subtleBorder: Color
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ResCardShape)
            .background(cardSurface)
            .border(BorderStroke(1.dp, subtleBorder), ResCardShape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.deal_category_winners_title),
            color = primaryText,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (comparison.lowestMakingShops.isNotEmpty()) {
                val shops = comparison.lowestMakingShops
                CategoryWinnerPill(
                    label = stringResource(R.string.deal_winner_lowest_making),
                    shopName = formatCategoryWinnerShopNames(shops),
                    metricValue = formatCurrencyDouble(formatters, shops.first().makingAmount, 2),
                    recessedSurface = recessedSurface,
                    accent = goldAccent,
                    primaryText = primaryText,
                    mutedText = mutedText,
                    subtleBorder = subtleBorder
                )
            }
            if (comparison.lowestAdditionalChargesShops.isNotEmpty()) {
                val shops = comparison.lowestAdditionalChargesShops
                CategoryWinnerPill(
                    label = stringResource(R.string.deal_winner_lowest_additional),
                    shopName = formatCategoryWinnerShopNames(shops),
                    metricValue = formatCurrencyDouble(formatters, shops.first().additionalChargesNet, 2),
                    recessedSurface = recessedSurface,
                    accent = goldAccent,
                    primaryText = primaryText,
                    mutedText = mutedText,
                    subtleBorder = subtleBorder
                )
            }
            if (comparison.maxPureMetalShops.isNotEmpty()) {
                val shops = comparison.maxPureMetalShops
                CategoryWinnerPill(
                    label = stringResource(R.string.deal_winner_max_pure),
                    shopName = formatCategoryWinnerShopNames(shops),
                    metricValue = "${formatNumberDouble(formatters, shops.first().pureEquivalentWeight, 3, 3)} g",
                    recessedSurface = recessedSurface,
                    accent = emeraldAccent,
                    primaryText = primaryText,
                    mutedText = mutedText,
                    subtleBorder = subtleBorder
                )
            }
        }

        HorizontalDivider(color = subtleBorder)

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Checklist,
                contentDescription = null,
                tint = goldAccent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = stringResource(R.string.deal_checklist_title),
                color = primaryText,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                R.string.deal_checklist_1,
                R.string.deal_checklist_2,
                R.string.deal_checklist_3
            ).forEach { tipRes ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = "•",
                        color = goldAccent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(tipRes),
                        color = secondaryText,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryWinnerPill(
    label: String,
    shopName: String,
    metricValue: String,
    recessedSurface: Color,
    accent: Color,
    primaryText: Color,
    mutedText: Color,
    subtleBorder: Color
) {
    Column(
        modifier = Modifier
            .clip(ResInnerShape)
            .background(recessedSurface)
            .border(BorderStroke(1.dp, subtleBorder), ResInnerShape)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            color = mutedText,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = "$shopName • $metricValue",
            color = accent.takeIf { primaryText != Color.Transparent } ?: primaryText,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
        )
    }
}
