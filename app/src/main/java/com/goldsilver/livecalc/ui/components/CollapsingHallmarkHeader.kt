package com.goldsilver.livecalc.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.goldsilver.livecalc.R
import com.goldsilver.livecalc.ui.screens.HallmarkPrimary
import com.goldsilver.livecalc.ui.theme.*

val HALLMARK_HEADER_MAX_COLLAPSE_DP: Dp = 120.dp
val HALLMARK_HEADER_COLLAPSED_HEIGHT: Dp = 56.dp

/**
 * Collapsing header for Hallmark Verification screen.
 * Shrinks from the full "Verify Hallmark via BIS CARE" card (~156dp)
 * to a compact pinned single-row bar (56dp).
 */
@Composable
fun CollapsingHallmarkHeader(
    collapseFraction: Float,
    modifier: Modifier = Modifier,
    onHeaderClick: (() -> Unit)? = null
) {
    val clampedFraction = collapseFraction.coerceIn(0f, 1f)
    val density = LocalDensity.current

    var measuredExpandedHeightPx by remember { mutableIntStateOf(0) }
    val expandedHeightDp = if (measuredExpandedHeightPx > 0) {
        with(density) { measuredExpandedHeightPx.toDp() }
    } else {
        156.dp
    }

    val cardHeight = lerp(expandedHeightDp, HALLMARK_HEADER_COLLAPSED_HEIGHT, clampedFraction)
    val cardPaddingVertical = lerp(16.dp, 10.dp, clampedFraction)

    val iconBoxSize = lerp(44.dp, 28.dp, clampedFraction)
    val iconSize = lerp(26.dp, 18.dp, clampedFraction)
    val iconCornerRadius = lerp(10.dp, 7.dp, clampedFraction)

    val titleFontSize = (16f + (15f - 16f) * clampedFraction).sp

    // Subtitle collapses & fades out over 0f..0.5f
    val subtitleFraction = (clampedFraction / 0.5f).coerceIn(0f, 1f)
    val subtitleAlpha = 1f - subtitleFraction
    val subtitleHeight = lerp(18.dp, 0.dp, subtitleFraction)

    // Divider & Disclaimer info box collapse & fade out over 0f..0.7f
    val disclaimerFraction = (clampedFraction / 0.7f).coerceIn(0f, 1f)
    val disclaimerAlpha = 1f - disclaimerFraction
    val disclaimerHeight = lerp(68.dp, 0.dp, disclaimerFraction)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (clampedFraction == 0f) Modifier.wrapContentHeight()
                else Modifier.height(cardHeight)
            )
            .clip(RoundedCornerShape(16.dp))
            .border(
                width = 0.5.dp,
                color = HallmarkPrimary.copy(alpha = 0.25f),
                shape = RoundedCornerShape(16.dp)
            )
            .then(
                if (clampedFraction > 0.5f && onHeaderClick != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onHeaderClick
                    )
                } else Modifier
            )
            .onSizeChanged { size ->
                if (clampedFraction == 0f && size.height > 0) {
                    measuredExpandedHeightPx = size.height
                }
            },
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = cardPaddingVertical)
                .then(if (clampedFraction > 0f) Modifier.fillMaxHeight() else Modifier),
            verticalArrangement = if (clampedFraction >= 0.7f) Arrangement.Center else Arrangement.spacedBy(lerp(12.dp, 0.dp, disclaimerFraction))
        ) {
            // Row with Icon + Title (and Subtitle when expanded)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(iconBoxSize)
                        .clip(RoundedCornerShape(iconCornerRadius))
                        .background(HallmarkPrimary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Verified,
                        contentDescription = stringResource(R.string.hallmark_intro_title),
                        tint = HallmarkPrimary,
                        modifier = Modifier.size(iconSize)
                    )
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = stringResource(R.string.hallmark_intro_title),
                        color = TextPrimary,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        fontSize = titleFontSize,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtitleAlpha > 0.01f) {
                        Box(
                            modifier = Modifier
                                .height(subtitleHeight)
                                .graphicsLayer {
                                    alpha = subtitleAlpha
                                    clip = true
                                }
                        ) {
                            Text(
                                text = stringResource(R.string.hallmark_intro_subtitle),
                                color = HallmarkPrimary,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Divider and Disclaimer (visible in expanded state, collapses on scroll)
            if (disclaimerAlpha > 0.01f) {
                HorizontalDivider(
                    color = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f),
                    modifier = Modifier.graphicsLayer { alpha = disclaimerAlpha }
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(disclaimerHeight)
                        .graphicsLayer {
                            alpha = disclaimerAlpha
                            clip = true
                        }
                ) {
                    // Official BIS Platform Disclaimer Info Box
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isSystemDarkThemeGlobal)
                                    Color.White.copy(alpha = 0.04f)
                                else
                                    Color.Black.copy(alpha = 0.04f)
                            )
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = HallmarkPrimary.copy(alpha = 0.8f),
                            modifier = Modifier
                                .size(15.dp)
                                .padding(top = 1.dp)
                        )
                        Text(
                            text = stringResource(R.string.hallmark_disclaimer),
                            color = TextMuted,
                            style = MaterialTheme.typography.labelSmall,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }
    }
}
