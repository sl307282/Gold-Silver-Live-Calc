package com.goldsilver.livecalc.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.goldsilver.livecalc.R
import com.goldsilver.livecalc.calculator.WeightUnit
import com.goldsilver.livecalc.util.MetalType
import com.goldsilver.livecalc.util.ShareHearGoldUnit
import com.goldsilver.livecalc.util.ShareHearSilverUnit
import com.goldsilver.livecalc.util.TaxConfig
import com.goldsilver.livecalc.util.TaxKind

@Composable
fun taxLabel(taxConfig: TaxConfig): String = when (taxConfig.kind) {
    TaxKind.GST -> stringResource(R.string.gst_tax)
    TaxKind.VAT -> stringResource(R.string.tax_vat_label)
    TaxKind.OPTIONAL_TAX -> stringResource(R.string.tax_optional_label)
}

@Composable
fun taxShortLabel(taxConfig: TaxConfig): String = when (taxConfig.kind) {
    TaxKind.GST -> stringResource(R.string.tax_gst_short)
    TaxKind.VAT -> stringResource(R.string.tax_vat_label)
    TaxKind.OPTIONAL_TAX -> stringResource(R.string.tax_optional_label)
}

@Composable
fun taxPercentLabel(taxConfig: TaxConfig): String = when (taxConfig.kind) {
    TaxKind.GST -> stringResource(R.string.gst_percent_label)
    TaxKind.VAT -> stringResource(R.string.tax_vat_percent_label)
    TaxKind.OPTIONAL_TAX -> stringResource(R.string.tax_optional_percent_label)
}

@Composable
fun taxBreakdownLabel(taxConfig: TaxConfig, percentText: String): String = when (taxConfig.kind) {
    TaxKind.GST -> stringResource(R.string.gst_percent_breakdown, percentText)
    TaxKind.VAT -> stringResource(R.string.tax_vat_breakdown_fmt, percentText)
    TaxKind.OPTIONAL_TAX -> stringResource(R.string.tax_optional_breakdown_fmt, percentText)
}

@Composable
fun taxInfoMessage(taxConfig: TaxConfig, metal: MetalType): String = when (taxConfig.kind) {
    TaxKind.GST -> if (metal == MetalType.SILVER) {
        stringResource(R.string.gst_info_message_silver)
    } else {
        stringResource(R.string.gst_info_message)
    }
    TaxKind.VAT -> stringResource(R.string.tax_vat_info_message)
    TaxKind.OPTIONAL_TAX -> stringResource(R.string.tax_optional_info_message)
}

@Composable
fun weightUnitShortLabel(unit: WeightUnit): String = when (unit) {
    WeightUnit.GRAM -> stringResource(R.string.unit_short_g)
    WeightUnit.MILLIGRAM -> stringResource(R.string.unit_short_mg)
    WeightUnit.KILOGRAM -> stringResource(R.string.unit_short_kg)
    WeightUnit.TOLA -> stringResource(R.string.unit_short_tola)
    WeightUnit.OUNCE -> stringResource(R.string.unit_short_oz)
}

@Composable
fun shareHearGoldShortLabel(unit: ShareHearGoldUnit): String = when (unit) {
    ShareHearGoldUnit.ONE_GRAM -> stringResource(R.string.unit_share_1g)
    ShareHearGoldUnit.TEN_GRAMS -> stringResource(R.string.unit_share_10g)
    ShareHearGoldUnit.ONE_TOLA -> stringResource(R.string.unit_share_1tola)
    ShareHearGoldUnit.ONE_OUNCE -> stringResource(R.string.unit_share_1oz)
}

@Composable
fun shareHearGoldDropdownLabel(unit: ShareHearGoldUnit): String = when (unit) {
    ShareHearGoldUnit.ONE_GRAM -> stringResource(R.string.unit_share_1g)
    ShareHearGoldUnit.TEN_GRAMS -> stringResource(R.string.unit_share_10g)
    ShareHearGoldUnit.ONE_TOLA -> stringResource(R.string.unit_share_1tola_detail)
    ShareHearGoldUnit.ONE_OUNCE -> stringResource(R.string.unit_share_1oz_detail)
}

@Composable
fun shareHearGoldSuffixLabel(unit: ShareHearGoldUnit): String = when (unit) {
    ShareHearGoldUnit.ONE_GRAM -> stringResource(R.string.unit_share_1g)
    ShareHearGoldUnit.TEN_GRAMS -> stringResource(R.string.unit_share_10g)
    ShareHearGoldUnit.ONE_TOLA -> stringResource(R.string.unit_short_tola)
    ShareHearGoldUnit.ONE_OUNCE -> stringResource(R.string.unit_short_oz)
}

@Composable
fun shareHearSilverLabel(unit: ShareHearSilverUnit): String = when (unit) {
    ShareHearSilverUnit.ONE_GRAM -> stringResource(R.string.unit_share_1g)
    ShareHearSilverUnit.TEN_GRAMS -> stringResource(R.string.unit_share_10g)
    ShareHearSilverUnit.HUNDRED_GRAMS -> stringResource(R.string.unit_share_100g)
    ShareHearSilverUnit.ONE_KG -> stringResource(R.string.unit_share_1kg)
}

@Composable
fun shareHearSilverSuffixLabel(unit: ShareHearSilverUnit): String = when (unit) {
    ShareHearSilverUnit.ONE_GRAM -> stringResource(R.string.unit_share_1g)
    ShareHearSilverUnit.TEN_GRAMS -> stringResource(R.string.unit_share_10g)
    ShareHearSilverUnit.HUNDRED_GRAMS -> stringResource(R.string.unit_share_100g)
    ShareHearSilverUnit.ONE_KG -> stringResource(R.string.unit_short_kg)
}

@Composable
fun IndiaSpecificBadge(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = Color(0xFFE5C158).copy(alpha = 0.14f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, Color(0xFFE5C158).copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Public,
                contentDescription = null,
                tint = Color(0xFFE5C158),
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = stringResource(R.string.badge_india_specific),
                color = Color(0xFFE5C158),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}
