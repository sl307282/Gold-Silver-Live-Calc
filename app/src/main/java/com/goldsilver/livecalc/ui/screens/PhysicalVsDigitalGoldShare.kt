package com.goldsilver.livecalc.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.graphics.drawable.toBitmap
import com.goldsilver.livecalc.R
import com.goldsilver.livecalc.ui.components.PhysicalVsDigitalGoldIcon
import com.goldsilver.livecalc.util.ComparisonWinner
import com.goldsilver.livecalc.util.LocaleFormatters
import com.goldsilver.livecalc.util.PhysicalDigitalComparisonInput
import com.goldsilver.livecalc.util.PhysicalDigitalComparisonResult
import com.goldsilver.livecalc.util.PhysicalDigitalGoldEngine
import com.goldsilver.livecalc.util.PhysicalDigitalInsightKind
import com.goldsilver.livecalc.util.PhysicalGoldOption
import com.goldsilver.livecalc.util.ShareUtils
import com.goldsilver.livecalc.util.buildInsight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.math.BigDecimal

const val PLAY_STORE_URL = "https://play.google.com/store/apps/details?id=com.goldsilver.livecalc"

private const val SHARE_CACHE_DIR = "shared"
private const val SHARE_CACHE_MAX_AGE_MS = 60L * 60L * 1000L

private val ShareGold = Color(0xFFF5C542)
private val ShareEmerald = Color(0xFF10B981)
private val ShareBg = Color(0xFF111114)
private val ShareCardBg = Color(0xFF1F2125)
private val ShareWinnerBg = Color(0xFF14281E)
private val SharePrimary = Color(0xFFF5F5F7)
private val ShareSecondary = Color(0xFFD0CFD6)
private val ShareMuted = Color(0xFF9E9DA6)

/**
 * Branded 4:5 (360.dp x 450.dp -> 1080x1350 px at 3x density) dark comparison summary card
 * rendered off-screen for WhatsApp/system image sharing.
 */
@Composable
fun PhysicalDigitalShareCard(
    result: PhysicalDigitalComparisonResult,
    investmentAmount: BigDecimal,
    live24kRatePerGram: BigDecimal,
    expectedReturnPercentText: String,
    formatters: LocaleFormatters,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appIconBitmap = remember(context) {
        runCatching {
            ContextCompat.getDrawable(context, R.mipmap.ic_launcher)
                ?.toBitmap(width = 96, height = 96)
                ?.asImageBitmap()
        }.getOrNull()
    }

    val isPhysicalWinner = result.isValid && result.exitWinner == ComparisonWinner.PHYSICAL
    val isDigitalWinner = result.isValid && result.exitWinner == ComparisonWinner.DIGITAL

    val durationText = if (result.holdingPeriodYears == 1) {
        stringResource(R.string.pvd_year_single_fmt, result.holdingPeriodYears)
    } else {
        stringResource(R.string.pvd_year_plural_fmt, result.holdingPeriodYears)
    }
    val winnerLabel = when (result.exitWinner) {
        ComparisonWinner.DIGITAL -> stringResource(R.string.pvd_verdict_digital_label)
        ComparisonWinner.PHYSICAL -> stringResource(R.string.pvd_verdict_physical_label)
        else -> ""
    }
    val verdictHeadline = if (result.exitWinner == ComparisonWinner.TIE) {
        stringResource(R.string.pvd_verdict_tie_headline_fmt, durationText)
    } else {
        stringResource(
            R.string.pvd_verdict_wins_over_fmt,
            winnerLabel,
            durationText,
            formatShareCurrency(formatters, result.exitAdvantageAmount)
        )
    }

    val insightObj = remember(result) { PhysicalDigitalGoldEngine.evaluateInsight(result) }
    val insightText = remember(insightObj, formatters) {
        buildInsight(result)
    }

    val inputsLine = stringResource(
        R.string.pvd_share_inputs_fmt,
        formatShareCurrency(formatters, investmentAmount),
        formatters.formatCurrency(live24kRatePerGram, decimals = 2),
        durationText,
        expectedReturnPercentText.ifBlank { "0" }
    )

    Column(
        modifier = modifier
            .requiredSize(width = 360.dp, height = 450.dp)
            .background(ShareBg)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. Header with App Icon + Brand Name
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (appIconBitmap != null) {
                    Image(
                        bitmap = appIconBitmap,
                        contentDescription = stringResource(R.string.app_name),
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(Color(0xFF232019))
                            .border(BorderStroke(1.dp, ShareGold.copy(alpha = 0.45f)), RoundedCornerShape(9.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        PhysicalVsDigitalGoldIcon(modifier = Modifier.size(22.dp))
                    }
                }
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        color = ShareGold,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.title_physical_vs_digital),
                        color = ShareSecondary,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(ShareGold.copy(alpha = 0.14f))
                    .border(BorderStroke(1.dp, ShareGold.copy(alpha = 0.45f)), RoundedCornerShape(50))
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (result.physical.option == PhysicalGoldOption.COIN_BAR_24K) {
                        stringResource(R.string.pvd_option_24k_coin)
                    } else {
                        stringResource(R.string.pvd_option_22k_jewellery)
                    },
                    color = ShareGold,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // 2. Verdict Highlight Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(ShareWinnerBg)
                .border(BorderStroke(1.4.dp, ShareEmerald.copy(alpha = 0.78f)), RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = ShareEmerald,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = stringResource(R.string.pvd_verdict_badge),
                        color = ShareEmerald,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                }
                if (result.exitWinner != ComparisonWinner.TIE && result.exitAdvantagePercent > BigDecimal.ZERO) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(ShareEmerald)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = stringResource(
                                R.string.pvd_verdict_pct_saved_fmt,
                                formatters.formatNumber(result.exitAdvantagePercent, minDecimals = 1, maxDecimals = 2)
                            ),
                            color = Color(0xFF0A1912),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Text(
                text = verdictHeadline,
                color = SharePrimary,
                fontSize = 16.5.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 21.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (insightText.isNotBlank() && insightObj.kind != PhysicalDigitalInsightKind.NONE) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        tint = ShareGold,
                        modifier = Modifier
                            .size(14.dp)
                            .padding(top = 1.dp)
                    )
                    Text(
                        text = insightText,
                        color = ShareGold,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 14.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 3. Side-by-Side Comparison Tiles (Physical vs Digital Net Value)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(136.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ShareComparisonTile(
                title = stringResource(R.string.pvd_verdict_physical_label).uppercase(),
                valueLabel = stringResource(R.string.pvd_row_net_resale_value),
                netValueText = formatShareCurrency(formatters, result.physical.netResaleValue),
                weightText = "${formatters.formatNumber(result.physical.pureGoldGrams, 3, 3)} g pure",
                gainLabel = stringResource(R.string.pvd_row_net_gain),
                gainValue = formatShareSignedCurrency(formatters, result.physical.netGain),
                isWinner = isPhysicalWinner,
                accentColor = if (isPhysicalWinner) ShareEmerald else ShareGold,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            ShareComparisonTile(
                title = stringResource(R.string.pvd_verdict_digital_label).uppercase(),
                valueLabel = stringResource(R.string.pvd_row_net_sell_value),
                netValueText = formatShareCurrency(formatters, result.digital.netSellValue),
                weightText = "${formatters.formatNumber(result.digital.netGoldGrams, 3, 3)} g (24K)",
                gainLabel = stringResource(R.string.pvd_row_net_gain),
                gainValue = formatShareSignedCurrency(formatters, result.digital.netGain),
                isWinner = isDigitalWinner,
                accentColor = if (isDigitalWinner) ShareEmerald else ShareGold,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }

        // 4. Key Inputs Strip & Branded Footer
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(ShareCardBg)
                .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)), RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = ShareGold,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = inputsLine,
                    color = SharePrimary,
                    fontSize = 9.8.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            HorizontalDivider(thickness = 0.75.dp, color = Color.White.copy(alpha = 0.08f))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.pvd_share_footer_note),
                    color = ShareMuted,
                    fontSize = 8.8.sp,
                    lineHeight = 11.5.sp,
                    maxLines = 2
                )
                Text(
                    text = PLAY_STORE_URL,
                    color = ShareGold.copy(alpha = 0.92f),
                    fontSize = 8.2.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ShareComparisonTile(
    title: String,
    valueLabel: String,
    netValueText: String,
    weightText: String,
    gainLabel: String,
    gainValue: String,
    isWinner: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val bgColor = if (isWinner) ShareWinnerBg else ShareCardBg
    val borderColor = if (isWinner) ShareEmerald else Color.White.copy(alpha = 0.09f)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(BorderStroke(if (isWinner) 1.5.dp else 1.dp, borderColor), RoundedCornerShape(14.dp))
            .padding(horizontal = 11.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = accentColor,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.4.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (isWinner) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(ShareEmerald.copy(alpha = 0.2f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.pvd_winner_tag),
                        color = ShareEmerald,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = valueLabel,
                color = ShareMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = netValueText,
                color = accentColor,
                fontSize = 16.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = weightText,
                color = ShareSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$gainLabel: $gainValue",
                color = ShareMuted,
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Encodes [bitmap] as PNG into `context.cacheDir/shared/` on [Dispatchers.IO], generates a
 * [FileProvider] URI under `"${context.packageName}.fileprovider"`, and launches Android's share chooser.
 */
suspend fun saveComparisonCardAndShare(
    context: Context,
    bitmap: Bitmap,
    captionText: String,
    chooserTitle: String
) {
    val imageUri: Uri? = withContext(Dispatchers.IO) {
        try {
            val sharedDir = File(context.cacheDir, SHARE_CACHE_DIR).apply {
                if (!exists()) mkdirs()
            }
            val now = System.currentTimeMillis()
            sharedDir.listFiles()?.forEach { old ->
                if (old.isFile && now - old.lastModified() > SHARE_CACHE_MAX_AGE_MS) {
                    old.delete()
                }
            }
            val outFile = File(sharedDir, "physical_vs_digital_$now.png")
            FileOutputStream(outFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                stream.flush()
            }
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
        } catch (_: Throwable) {
            null
        }
    }

    ShareUtils.shareImage(
        context = context,
        imageUri = imageUri,
        text = captionText,
        title = chooserTitle,
        mimeType = "image/png"
    )
}

private fun formatShareCurrency(formatters: LocaleFormatters, amount: BigDecimal): String {
    val absVal = amount.abs()
    val decimals = if (absVal > BigDecimal.ZERO && absVal < BigDecimal("100")) 2 else 0
    return formatters.formatCurrency(amount, decimals = decimals)
}

private fun formatShareSignedCurrency(formatters: LocaleFormatters, amount: BigDecimal): String {
    val absVal = amount.abs()
    val decimals = if (absVal > BigDecimal.ZERO && absVal < BigDecimal("100")) 2 else 0
    return formatters.formatSignedCurrency(amount, decimals = decimals)
}

@Preview(name = "Share Card - Digital Wins", widthDp = 360, heightDp = 450, backgroundColor = 0xFF111114, showBackground = true)
@Composable
private fun PreviewPhysicalDigitalShareCardDigitalWins() {
    val result = PhysicalDigitalGoldEngine.compare(
        PhysicalDigitalComparisonInput(
            investmentAmount = BigDecimal("100000"),
            live24kRatePerGram = BigDecimal("12528.99"),
            physicalOption = PhysicalGoldOption.COIN_BAR_24K,
            physicalMakingChargePercent = BigDecimal("2"),
            physicalResaleDeductionPercent = BigDecimal("2"),
            digitalBuySellSpreadPercent = BigDecimal("3"),
            holdingPeriodYears = 5
        )
    )
    PhysicalDigitalShareCard(
        result = result,
        investmentAmount = BigDecimal("100000"),
        live24kRatePerGram = BigDecimal("12528.99"),
        expectedReturnPercentText = "9",
        formatters = LocaleFormatters.forTagAndCurrency("en", "INR")
    )
}

@Preview(name = "Share Card - Physical Wins", widthDp = 360, heightDp = 450, backgroundColor = 0xFF111114, showBackground = true)
@Composable
private fun PreviewPhysicalDigitalShareCardPhysicalWins() {
    val result = PhysicalDigitalGoldEngine.compare(
        PhysicalDigitalComparisonInput(
            investmentAmount = BigDecimal("200000"),
            live24kRatePerGram = BigDecimal("12528.99"),
            physicalOption = PhysicalGoldOption.COIN_BAR_24K,
            physicalMakingChargePercent = BigDecimal("1"),
            physicalResaleDeductionPercent = BigDecimal("1"),
            digitalBuySellSpreadPercent = BigDecimal("3"),
            digitalAnnualVaultFeePercent = BigDecimal("0.5"),
            holdingPeriodYears = 5
        )
    )
    PhysicalDigitalShareCard(
        result = result,
        investmentAmount = BigDecimal("200000"),
        live24kRatePerGram = BigDecimal("12528.99"),
        expectedReturnPercentText = "9",
        formatters = LocaleFormatters.forTagAndCurrency("en", "INR")
    )
}
