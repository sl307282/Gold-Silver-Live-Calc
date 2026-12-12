package com.goldsilver.livecalc.ui.components

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import com.goldsilver.livecalc.R
import com.goldsilver.livecalc.ui.theme.*
import com.goldsilver.livecalc.util.LiveRatesShareSnapshot
import com.goldsilver.livecalc.util.ShareFormatter
import com.goldsilver.livecalc.util.ShareReceiptRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private object ShareLogoBitmapCache {
    @Volatile
    var cachedLogo: ImageBitmap? = null
}

@Composable
fun ShareRatesBottomSheet(
    snapshot: LiveRatesShareSnapshot,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var isSharingImage by remember { mutableStateOf(false) }

    val cardSurfaceColor = if (isSystemDarkThemeGlobal) Color(0xFF18181D) else DarkSurface
    val cardBorderColor = if (isSystemDarkThemeGlobal) {
        Color(0xFFE5C158).copy(alpha = 0.26f)
    } else {
        GoldPrimary.copy(alpha = 0.30f)
    }
    val innerSectionBg = if (isSystemDarkThemeGlobal) Color(0xFF131317) else DarkBackground
    val dividerColor = if (isSystemDarkThemeGlobal) {
        Color.White.copy(alpha = 0.08f)
    } else {
        Color.Black.copy(alpha = 0.08f)
    }
    val goldAccent = if (isSystemDarkThemeGlobal) Color(0xFFE5C158) else GoldPrimary
    val silverAccent = if (isSystemDarkThemeGlobal) Color(0xFFCBD5E1) else SilverPrimary
    val primaryTextColor = if (isSystemDarkThemeGlobal) Color(0xFFF5F5F7) else TextPrimary
    val secondaryTextColor = if (isSystemDarkThemeGlobal) Color(0xFFD0CFD4) else TextSecondary
    val mutedTextColor = if (isSystemDarkThemeGlobal) Color(0xFF9E9DA4) else TextMuted

    val cardShape = remember { RoundedCornerShape(16.dp) }
    val innerSectionShape = remember { RoundedCornerShape(12.dp) }
    val buttonShape = remember { RoundedCornerShape(12.dp) }
    val logoShape = remember { RoundedCornerShape(5.dp) }
    val cardBorder = remember(cardBorderColor) { BorderStroke(1.dp, cardBorderColor) }
    val goldInnerBorder = remember(goldAccent) { BorderStroke(0.5.dp, goldAccent.copy(alpha = 0.20f)) }
    val silverInnerBorder = remember(silverAccent) { BorderStroke(0.5.dp, silverAccent.copy(alpha = 0.20f)) }
    val outlinedButtonBorder = remember(goldAccent) { BorderStroke(1.dp, goldAccent.copy(alpha = 0.45f)) }

    val formattedHeaderDate = remember(snapshot.timestampMillis) {
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH)
            .format(Date(snapshot.timestampMillis))
    }

    var appLogoBitmap by remember { mutableStateOf(ShareLogoBitmapCache.cachedLogo) }
    LaunchedEffect(context) {
        if (appLogoBitmap == null) {
            delay(200L)
            val decoded = withContext(Dispatchers.Default) {
                val drawable = ContextCompat.getDrawable(context, R.mipmap.ic_launcher)
                    ?: runCatching { context.packageManager.getApplicationIcon(context.applicationInfo) }.getOrNull()
                drawable?.toBitmap(width = 66, height = 66)?.asImageBitmap()
            }
            if (decoded != null) {
                ShareLogoBitmapCache.cachedLogo = decoded
                appLogoBitmap = decoded
            }
        }
    }

    GoldElevatedModalBottomSheet(
        onDismiss = onDismiss,
        contentSpacing = 16.dp,
        headerContent = {
            Text(
                text = stringResource(R.string.sheet_share_todays_rates_title),
                color = primaryTextColor,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
    ) {
        // Sleek Dark-and-Gold Live Rate Summary Preview Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .border(
                        border = cardBorder,
                        shape = cardShape
                    )
                    .background(cardSurfaceColor)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.share_rates_card_title),
                            color = goldAccent,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.share_rates_spot_excl_gst),
                            color = mutedTextColor,
                            fontSize = 11.sp
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = stringResource(R.string.share_rates_last_updated_fmt, formattedHeaderDate),
                        color = secondaryTextColor,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.9f)
                    )
                }

                HorizontalDivider(color = dividerColor)

                // Gold (XAU) Section
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.gold_xau).uppercase(Locale.ENGLISH),
                        color = goldAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(innerSectionShape)
                            .border(
                                border = goldInnerBorder,
                                shape = innerSectionShape
                            )
                            .background(innerSectionBg)
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        ShareRatePreviewRow(
                            label = stringResource(R.string.share_rates_gold_24k_label),
                            value = snapshot.gold24kRate,
                            primaryColor = primaryTextColor,
                            valueAccent = goldAccent
                        )
                        HorizontalDivider(color = dividerColor)
                        ShareRatePreviewRow(
                            label = stringResource(R.string.share_rates_gold_22k_label),
                            value = snapshot.gold22kRate,
                            primaryColor = primaryTextColor,
                            valueAccent = goldAccent
                        )
                        HorizontalDivider(color = dividerColor)
                        ShareRatePreviewRow(
                            label = stringResource(R.string.share_rates_gold_18k_label),
                            value = snapshot.gold18kRate,
                            primaryColor = primaryTextColor,
                            valueAccent = goldAccent
                        )
                    }
                }

                // Silver (XAG) Section
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.silver_xag).uppercase(Locale.ENGLISH),
                        color = silverAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(innerSectionShape)
                            .border(
                                border = silverInnerBorder,
                                shape = innerSectionShape
                            )
                            .background(innerSectionBg)
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        ShareRatePreviewRow(
                            label = stringResource(R.string.share_rates_silver_999_label),
                            value = snapshot.silver999Rate,
                            primaryColor = primaryTextColor,
                            valueAccent = silverAccent
                        )
                    }
                }

                HorizontalDivider(color = dividerColor)

                // Footer Branding
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val logo = appLogoBitmap
                        if (logo != null) {
                            Image(
                                bitmap = logo,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(logoShape)
                            )
                        } else {
                            Spacer(modifier = Modifier.size(20.dp))
                        }
                        val footerPrefix = stringResource(R.string.share_rates_footer_prefix)
                        val footerBrand = stringResource(R.string.share_rates_footer_brand)
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = mutedTextColor)) {
                                    append(footerPrefix)
                                }
                                withStyle(SpanStyle(color = goldAccent, fontWeight = FontWeight.SemiBold)) {
                                    append(footerBrand)
                                }
                            },
                            fontSize = 11.5.sp
                        )
                    }
                    Text(
                        text = stringResource(R.string.share_rates_disclaimer),
                        color = mutedTextColor,
                        fontSize = 10.5.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Read-Only Active Unit Info Note
            RateUnitIndicatorBanner(
                goldUnit = snapshot.goldUnit,
                silverUnit = snapshot.silverUnit
            )

            // Primary Gold Button: Share Image (generate Bitmap + FileProvider URI only on tap)
            Button(
                onClick = {
                    if (!isSharingImage) {
                        isSharingImage = true
                        coroutineScope.launch(Dispatchers.Default) {
                            try {
                                val captionText = ShareFormatter.buildLiveRatesShareText(snapshot)
                                val imageUri = ShareReceiptRenderer.createLiveRatesShareUri(context, snapshot)
                                withContext(Dispatchers.Main) {
                                    launchShareLiveRatesImageIntent(context, captionText, imageUri)
                                    onDismiss()
                                }
                            } finally {
                                withContext(Dispatchers.Main) {
                                    isSharingImage = false
                                }
                            }
                        }
                    }
                },
                enabled = !isSharingImage,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = buttonShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFE5C158),
                    contentColor = Color(0xFF18150E)
                )
            ) {
                if (isSharingImage) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = Color(0xFF18150E)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Image,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.btn_share_image),
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Secondary Outlined Button: Share as Text
            OutlinedButton(
                onClick = {
                    launchShareLiveRatesText(context, snapshot)
                    onDismiss()
                },
                enabled = !isSharingImage,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = buttonShape,
                border = outlinedButtonBorder,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = goldAccent)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Description,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.btn_share_as_text),
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
    }
}

@Composable
private fun ShareRatePreviewRow(
    label: String,
    value: String,
    primaryColor: Color,
    valueAccent: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = primaryColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = value,
            color = valueAccent,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
        )
    }
}

private fun launchShareLiveRatesImageIntent(
    context: Context,
    captionText: String,
    imageUri: android.net.Uri?
) {
    val intent = if (imageUri != null) {
        Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, imageUri)
            putExtra(Intent.EXTRA_TEXT, captionText)
            clipData = ClipData.newRawUri("", imageUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    } else {
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, captionText)
        }
    }
    startShareChooser(context, intent, grantReadUri = imageUri != null)
}

private fun launchShareLiveRatesText(
    context: Context,
    snapshot: LiveRatesShareSnapshot
) {
    val shareText = ShareFormatter.buildLiveRatesShareText(snapshot)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    startShareChooser(context, intent, grantReadUri = false)
}

private fun startShareChooser(
    context: Context,
    intent: Intent,
    grantReadUri: Boolean
) {
    val chooser = Intent.createChooser(intent, context.getString(R.string.share_rates_via)).apply {
        if (grantReadUri) {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
    try {
        context.startActivity(chooser)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(
            context,
            context.getString(R.string.no_app_available_to_share),
            Toast.LENGTH_SHORT
        ).show()
    }
}
