package com.goldsilver.livecalc.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.goldsilver.livecalc.R

private val SharedToolCardShape = RoundedCornerShape(18.dp)
private val HomeCompactCardShape = RoundedCornerShape(14.dp)

/** Logical categories for filtering tools on the Tools screen. */
enum class SmartToolCategory(@StringRes val labelRes: Int) {
    ALL(R.string.tools_filter_all),
    CALCULATORS(R.string.tools_filter_calculators),
    PLANNERS(R.string.tools_filter_planners),
    GUIDES(R.string.tools_filter_guides)
}

/** 4-section grouping shared between Home SMART TOOLS and ToolsScreen All (12). */
enum class SmartToolSection(@StringRes val headerRes: Int) {
    CALCULATORS(R.string.tools_section_calculators),
    PLAN_COMPARE(R.string.tools_section_plan_compare),
    VERIFY_LEARN(R.string.tools_section_verify_learn),
    QUICK_ACCESS(R.string.tools_section_quick_access)
}

internal enum class SmartToolAction {
    NAVIGATE,
    SHARE_RATES,
    HEAR_RATES
}

internal data class SmartToolDescriptor(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    val category: SmartToolCategory,
    val section: SmartToolSection,
    val testTag: String? = null,
    val route: String? = null,
    val action: SmartToolAction = SmartToolAction.NAVIGATE,
    val illustration: @Composable () -> Unit
)

object SmartToolsCatalog {
    private val toolsOrdering: List<SmartToolDescriptor> = listOf(
        // 1. CALCULATORS
        SmartToolDescriptor(
            id = "gold_calc",
            titleRes = R.string.title_gold_calc,
            descriptionRes = R.string.tools_desc_gold_calc,
            category = SmartToolCategory.CALCULATORS,
            section = SmartToolSection.CALCULATORS,
            testTag = "tile_gold_calculator",
            route = "gold_calc",
            illustration = { GoldCalculatorIcon() }
        ),
        SmartToolDescriptor(
            id = "silver_calc",
            titleRes = R.string.title_silver_calc,
            descriptionRes = R.string.tools_desc_silver_calc,
            category = SmartToolCategory.CALCULATORS,
            section = SmartToolSection.CALCULATORS,
            route = "silver_calc",
            illustration = { SilverCalculatorIcon() }
        ),
        // 2. PLAN & COMPARE
        SmartToolDescriptor(
            id = "purchase_planner",
            titleRes = R.string.home_suite_smart_planner_title,
            descriptionRes = R.string.subtitle_smart_planner,
            category = SmartToolCategory.PLANNERS,
            section = SmartToolSection.PLAN_COMPARE,
            testTag = "tile_smart_purchase_planner",
            route = "purchase_planner",
            illustration = { SmartPlannerIcon() }
        ),
        SmartToolDescriptor(
            id = "best_deal_finder",
            titleRes = R.string.title_best_deal_finder,
            descriptionRes = R.string.tools_desc_deal_finder,
            category = SmartToolCategory.PLANNERS,
            section = SmartToolSection.PLAN_COMPARE,
            testTag = "tile_best_deal_finder",
            route = "best_deal_finder",
            illustration = { BestDealFinderIcon() }
        ),
        SmartToolDescriptor(
            id = "loan_estimator",
            titleRes = R.string.title_loan_estimator,
            descriptionRes = R.string.tools_desc_loan_estimator,
            category = SmartToolCategory.PLANNERS,
            section = SmartToolSection.PLAN_COMPARE,
            testTag = "tile_loan_estimator",
            route = "loan_estimator",
            illustration = { LoanEstimatorIcon() }
        ),
        SmartToolDescriptor(
            id = "jewellery_emi",
            titleRes = R.string.title_jewellery_emi,
            descriptionRes = R.string.tools_desc_jewellery_emi,
            category = SmartToolCategory.PLANNERS,
            section = SmartToolSection.PLAN_COMPARE,
            testTag = "tile_jewellery_emi",
            route = "jewellery_emi",
            illustration = { JewelleryEmiIcon() }
        ),
        SmartToolDescriptor(
            id = "physical_vs_digital_gold",
            titleRes = R.string.title_physical_vs_digital,
            descriptionRes = R.string.tools_desc_physical_vs_digital,
            category = SmartToolCategory.PLANNERS,
            section = SmartToolSection.PLAN_COMPARE,
            testTag = "tile_physical_vs_digital_gold",
            route = "physical_vs_digital_gold",
            illustration = { PhysicalVsDigitalGoldIcon() }
        ),
        SmartToolDescriptor(
            id = "gold_goals",
            titleRes = R.string.title_gold_goals,
            descriptionRes = R.string.tools_desc_gold_goals,
            category = SmartToolCategory.PLANNERS,
            section = SmartToolSection.PLAN_COMPARE,
            testTag = "tile_gold_goals",
            route = "gold_goals",
            illustration = { GoldGoalsIcon() }
        ),
        SmartToolDescriptor(
            id = "jeweller_schemes",
            titleRes = R.string.title_jeweller_schemes,
            descriptionRes = R.string.tools_desc_jeweller_schemes,
            category = SmartToolCategory.PLANNERS,
            section = SmartToolSection.PLAN_COMPARE,
            testTag = "tile_jeweller_schemes",
            route = "jeweller_schemes",
            illustration = { JewellerSchemesIcon() }
        ),
        // 3. VERIFY & LEARN
        SmartToolDescriptor(
            id = "verify_bill",
            titleRes = R.string.title_verify_bill,
            descriptionRes = R.string.tools_desc_verify_bill,
            category = SmartToolCategory.GUIDES,
            section = SmartToolSection.VERIFY_LEARN,
            testTag = "tile_verify_my_bill",
            route = "verify_bill",
            illustration = { VerifyMyBillIcon() }
        ),
        SmartToolDescriptor(
            id = "hallmark",
            titleRes = R.string.title_hallmark,
            descriptionRes = R.string.tools_desc_hallmark,
            category = SmartToolCategory.GUIDES,
            section = SmartToolSection.VERIFY_LEARN,
            route = "hallmark",
            illustration = { HallmarkGuideIcon() }
        ),
        SmartToolDescriptor(
            id = "ring_bangle_size",
            titleRes = R.string.title_ring_bangle_size,
            descriptionRes = R.string.tools_desc_ring_bangle_size,
            category = SmartToolCategory.GUIDES,
            section = SmartToolSection.VERIFY_LEARN,
            testTag = "tile_ring_bangle_size",
            route = "ring_bangle_size",
            illustration = { RingBangleSizeIcon() }
        ),
        // 4. QUICK ACCESS
        SmartToolDescriptor(
            id = "shagun_vault",
            titleRes = R.string.title_shagun_vault,
            descriptionRes = R.string.tools_desc_shagun_vault,
            category = SmartToolCategory.GUIDES,
            section = SmartToolSection.QUICK_ACCESS,
            testTag = "tile_shagun_vault",
            route = "shagun_vault",
            illustration = { ShagunVaultIcon() }
        ),
        SmartToolDescriptor(
            id = "alerts",
            titleRes = R.string.title_alerts,
            descriptionRes = R.string.tools_desc_alerts,
            category = SmartToolCategory.GUIDES,
            section = SmartToolSection.QUICK_ACCESS,
            route = "alerts",
            illustration = { AlertsIcon() }
        ),
        SmartToolDescriptor(
            id = "share_rates",
            titleRes = R.string.title_share_rates,
            descriptionRes = R.string.tools_desc_share,
            category = SmartToolCategory.GUIDES,
            section = SmartToolSection.QUICK_ACCESS,
            action = SmartToolAction.SHARE_RATES,
            illustration = { ShareRatesIcon() }
        ),
        SmartToolDescriptor(
            id = "hear_rates",
            titleRes = R.string.title_hear_rate,
            descriptionRes = R.string.tools_desc_hear,
            category = SmartToolCategory.GUIDES,
            section = SmartToolSection.QUICK_ACCESS,
            action = SmartToolAction.HEAR_RATES,
            illustration = { HearRatesIcon() }
        )
    )

    /** Dynamic count backing the "All (N)" filter chip on ToolsScreen. */
    val totalCount: Int
        get() = toolsOrdering.size

    internal fun orderedDescriptors(
        @Suppress("UNUSED_PARAMETER") placeJewelleryEmiNextToLoan: Boolean = false
    ): List<SmartToolDescriptor> = toolsOrdering
}

private data class SmartToolSuiteEntry(
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    val category: SmartToolCategory,
    val section: SmartToolSection,
    val testTag: String? = null,
    val onClick: () -> Unit,
    val illustration: @Composable () -> Unit
)

/**
 * Reusable 2x2 tool grid card shared between the Home tool sections and the Tools screen.
 * When [showDescription] is false, renders a taller (86.dp+ min) title-only card with a
 * 34.dp icon badge, top-right chevron, and balanced vertical breathing room.
 */
@Composable
fun ToolGridCard(
    title: String,
    description: String?,
    cardSurface: Color,
    borderColor: Color,
    titleColor: Color,
    descriptionColor: Color,
    onClick: () -> Unit,
    illustration: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    showDescription: Boolean = true,
    minHeight: Dp = 114.dp
) {
    val hasDescription = showDescription && !description.isNullOrBlank()

    if (hasDescription) {
        Column(
            modifier = modifier
                .fillMaxHeight()
                .heightIn(min = minHeight)
                .clip(SharedToolCardShape)
                .background(cardSurface)
                .border(BorderStroke(1.dp, borderColor), SharedToolCardShape)
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            illustration()
            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    color = titleColor,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 18.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = description.orEmpty(),
                    color = descriptionColor,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Normal,
                    lineHeight = 15.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxHeight()
                .heightIn(min = 86.dp)
                .clip(HomeCompactCardShape)
                .background(cardSurface)
                .border(BorderStroke(1.dp, borderColor), HomeCompactCardShape)
                .clickable(onClick = onClick)
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            illustration()
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                color = titleColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 18.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Renders the 4-section grouped grid of all 12 Smart Tools when [selectedCategory] is ALL,
 * or a filtered 2-column grid for a specific category chip.
 */
@Composable
fun SmartToolsSuiteGrid(
    cardSurface: Color,
    borderColor: Color,
    titleColor: Color,
    descriptionColor: Color,
    onNavigate: (String) -> Unit,
    onShareRates: () -> Unit,
    onHearRates: () -> Unit,
    modifier: Modifier = Modifier,
    sectionHeaderColor: Color = descriptionColor,
    selectedCategory: SmartToolCategory = SmartToolCategory.ALL,
    showDescription: Boolean = true,
    placeJewelleryEmiNextToLoan: Boolean = false,
    gridSpacing: Dp = 10.dp,
    sectionSpacing: Dp = 14.dp
) {
    val currentOnNavigate by rememberUpdatedState(onNavigate)
    val currentOnShareRates by rememberUpdatedState(onShareRates)
    val currentOnHearRates by rememberUpdatedState(onHearRates)

    val entries = remember(placeJewelleryEmiNextToLoan) {
        SmartToolsCatalog.orderedDescriptors(placeJewelleryEmiNextToLoan).map { descriptor ->
            SmartToolSuiteEntry(
                titleRes = descriptor.titleRes,
                descriptionRes = descriptor.descriptionRes,
                category = descriptor.category,
                section = descriptor.section,
                testTag = descriptor.testTag,
                onClick = {
                    when (descriptor.action) {
                        SmartToolAction.NAVIGATE -> descriptor.route?.let { currentOnNavigate(it) }
                        SmartToolAction.SHARE_RATES -> currentOnShareRates()
                        SmartToolAction.HEAR_RATES -> currentOnHearRates()
                    }
                },
                illustration = descriptor.illustration
            )
        }
    }

    if (selectedCategory == SmartToolCategory.ALL) {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(sectionSpacing)
        ) {
            SmartToolSection.entries.forEach { section ->
                val sectionEntries = entries.filter { it.section == section }
                if (sectionEntries.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(section.headerRes),
                            fontSize = 11.sp,
                            color = sectionHeaderColor,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.2.sp
                        )
                        SmartToolsTwoColumnGrid(
                            entries = sectionEntries,
                            cardSurface = cardSurface,
                            borderColor = borderColor,
                            titleColor = titleColor,
                            descriptionColor = descriptionColor,
                            showDescription = showDescription,
                            gridSpacing = gridSpacing
                        )
                    }
                }
            }
        }
    } else {
        val filteredEntries = remember(entries, selectedCategory) {
            entries.filter { it.category == selectedCategory }
        }
        SmartToolsTwoColumnGrid(
            entries = filteredEntries,
            cardSurface = cardSurface,
            borderColor = borderColor,
            titleColor = titleColor,
            descriptionColor = descriptionColor,
            showDescription = showDescription,
            gridSpacing = gridSpacing,
            modifier = modifier
        )
    }
}

@Composable
private fun SmartToolsTwoColumnGrid(
    entries: List<SmartToolSuiteEntry>,
    cardSurface: Color,
    borderColor: Color,
    titleColor: Color,
    descriptionColor: Color,
    showDescription: Boolean,
    gridSpacing: Dp,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(gridSpacing)
    ) {
        entries.chunked(2).forEach { rowEntries ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(gridSpacing)
            ) {
                rowEntries.forEach { entry ->
                    val cardModifier = Modifier
                        .weight(1f)
                        .let { base -> if (entry.testTag != null) base.testTag(entry.testTag) else base }

                    ToolGridCard(
                        title = stringResource(entry.titleRes),
                        description = if (showDescription) stringResource(entry.descriptionRes) else null,
                        cardSurface = cardSurface,
                        borderColor = borderColor,
                        titleColor = titleColor,
                        descriptionColor = descriptionColor,
                        onClick = entry.onClick,
                        illustration = entry.illustration,
                        showDescription = showDescription,
                        modifier = cardModifier
                    )
                }
                if (rowEntries.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
