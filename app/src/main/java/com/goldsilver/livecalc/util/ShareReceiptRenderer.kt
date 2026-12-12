package com.goldsilver.livecalc.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.net.Uri
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.goldsilver.livecalc.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Renders a high-contrast branded receipt PNG for [CalculationResult] (Gold or Silver)
 * featuring the small rounded app icon next to "Calculated with Gold Silver Live Calc"
 * in the footer, saved to the app cache and exposed via FileProvider.
 */
object ShareReceiptRenderer {

    private const val FILE_PROVIDER_AUTHORITY_SUFFIX = ".ota.fileprovider"
    private const val RECEIPT_CACHE_DIR = "shared_receipts"

    private const val WIDTH_PX = 1080
    private const val OUTER_PAD = 36f
    private const val CARD_CORNER = 44f
    private const val INNER_PAD_X = 60f

    suspend fun createShareReceiptUri(
        context: Context,
        result: CalculationResult
    ): Uri? {
        val bitmap = withContext(Dispatchers.Default) {
            renderReceiptBitmap(context, result)
        }
        val fileName = "${result.metal.name.lowercase(Locale.US)}_receipt_${System.currentTimeMillis()}.png"
        return saveBitmapToCacheUri(context, fileName, bitmap)
    }

    suspend fun createLiveRatesShareUri(
        context: Context,
        snapshot: LiveRatesShareSnapshot
    ): Uri? {
        val bitmap = withContext(Dispatchers.Default) {
            renderLiveRatesBitmap(context, snapshot)
        }
        val fileName = "live_rates_${System.currentTimeMillis()}.png"
        return saveBitmapToCacheUri(context, fileName, bitmap)
    }

    private suspend fun saveBitmapToCacheUri(
        context: Context,
        fileName: String,
        bitmap: Bitmap
    ): Uri? = withContext(Dispatchers.IO) {
        try {
            val cacheSubDir = File(context.cacheDir, RECEIPT_CACHE_DIR).apply {
                if (!exists()) mkdirs()
            }
            // Keep only the latest shared image so cache size stays minimal without stale URI previews
            cacheSubDir.listFiles()?.forEach { oldFile ->
                oldFile.delete()
            }
            val outFile = File(cacheSubDir, fileName)
            FileOutputStream(outFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                stream.flush()
            }
            val authority = "${context.packageName}$FILE_PROVIDER_AUTHORITY_SUFFIX"
            FileProvider.getUriForFile(context, authority, outFile)
        } catch (_: Exception) {
            null
        } finally {
            bitmap.recycle()
        }
    }

    private fun renderLiveRatesBitmap(
        context: Context,
        snapshot: LiveRatesShareSnapshot
    ): Bitmap {
        val goldAccentInt = 0xFFE5C158.toInt()
        val goldBorderInt = 0x55E5C158
        val silverAccentInt = 0xFFCBD5E1.toInt()
        val silverBorderInt = 0x33CBD5E1

        val outerBgInt = 0xFF0B0B0F.toInt()
        val cardBgInt = 0xFF18181D.toInt()
        val sectionBgInt = 0xFF131317.toInt()
        val textPrimaryInt = 0xFFF5F5F7.toInt()
        val textSecondaryInt = 0xFFD0CFD4.toInt()
        val textMutedInt = 0xFF9E9DA4.toInt()
        val dividerSubtleInt = 0x1FFFFFFF

        val dateHeaderHeight = 148f
        val goldHeaderHeight = 52f
        val goldRowsCount = 3
        val rateRowHeight = 88f
        val silverHeaderHeight = 52f
        val silverRowsCount = 1
        val disclaimerHeight = 46f
        val footerHeight = 76f

        val cardContentHeight =
            58f + // top pad
                dateHeaderHeight +
                32f +
                goldHeaderHeight +
                goldRowsCount * rateRowHeight +
                40f +
                silverHeaderHeight +
                silverRowsCount * rateRowHeight +
                44f +
                disclaimerHeight +
                32f +
                34f +
                footerHeight +
                48f

        val totalHeightPx = (OUTER_PAD * 2f + cardContentHeight).roundToInt()
        val bitmap = Bitmap.createBitmap(WIDTH_PX, totalHeightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(outerBgInt)

        val cardLeft = OUTER_PAD
        val cardTop = OUTER_PAD
        val cardRight = WIDTH_PX - OUTER_PAD
        val cardBottom = totalHeightPx - OUTER_PAD
        val cardRect = RectF(cardLeft, cardTop, cardRight, cardBottom)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = cardBgInt
        }
        canvas.drawRoundRect(cardRect, CARD_CORNER, CARD_CORNER, fillPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = goldBorderInt
        }
        canvas.drawRoundRect(cardRect, CARD_CORNER, CARD_CORNER, borderPaint)

        val contentLeft = cardLeft + INNER_PAD_X
        val contentRight = cardRight - INNER_PAD_X
        var y = cardTop + 58f

        // 1. Header Row: Dynamic mini calendar icon + Title + Date & Spot subtitle
        val calSize = 86f
        val calTop = y + (dateHeaderHeight - calSize) / 2f
        drawDynamicCalendarBadge(
            canvas = canvas,
            left = contentLeft,
            top = calTop,
            size = calSize,
            timestampMillis = snapshot.timestampMillis,
            accentInt = goldAccentInt
        )

        val headerTextLeft = contentLeft + calSize + 28f
        val maxHeaderTextWidth = (contentRight - headerTextLeft).coerceAtLeast(200f)
        val headerTitle = "Last Updated Gold & Silver Rates"
        var titleFontSize = 44f
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldAccentInt
            textSize = titleFontSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        while (titlePaint.measureText(headerTitle) > maxHeaderTextWidth && titleFontSize > 30f) {
            titleFontSize -= 2f
            titlePaint.textSize = titleFontSize
        }
        canvas.drawText(headerTitle, headerTextLeft, y + 48f, titlePaint)

        val dateText = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH)
            .format(Date(snapshot.timestampMillis))
        val subDatePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textSecondaryInt
            textSize = 31f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        canvas.drawText("Last updated: $dateText", headerTextLeft, y + 96f, subDatePaint)

        val modePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMutedInt
            textSize = 27f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        canvas.drawText("Spot • Exclusive of GST", headerTextLeft, y + 134f, modePaint)

        y += dateHeaderHeight + 32f
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = dividerSubtleInt
            strokeWidth = 2f
        }
        canvas.drawLine(contentLeft, y, contentRight, y, dividerPaint)

        // 2. Gold (XAU) Section
        val sectionTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldAccentInt
            textSize = 31f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        canvas.drawText("GOLD (XAU)", contentLeft, y + 36f, sectionTitlePaint)
        y += goldHeaderHeight

        val goldRows = listOf(
            LiveRateBitmapRow("Gold 24K (99.9%)", snapshot.gold24kRate),
            LiveRateBitmapRow("Gold 22K (91.6%)", snapshot.gold22kRate),
            LiveRateBitmapRow("Gold 18K (75.0%)", snapshot.gold18kRate)
        )
        y = drawLiveRateSectionBox(
            canvas = canvas,
            left = contentLeft,
            right = contentRight,
            topY = y,
            rowHeight = rateRowHeight,
            rows = goldRows,
            boxBgInt = sectionBgInt,
            boxBorderInt = 0x33E5C158,
            dividerInt = dividerSubtleInt,
            labelColorInt = textPrimaryInt,
            valueColorInt = goldAccentInt
        )

        y += 40f

        // 3. Silver (XAG) Section
        sectionTitlePaint.color = silverAccentInt
        canvas.drawText("SILVER (XAG)", contentLeft, y + 36f, sectionTitlePaint)
        y += silverHeaderHeight

        val silverRows = listOf(
            LiveRateBitmapRow("Silver 999 (Fine)", snapshot.silver999Rate)
        )
        y = drawLiveRateSectionBox(
            canvas = canvas,
            left = contentLeft,
            right = contentRight,
            topY = y,
            rowHeight = rateRowHeight,
            rows = silverRows,
            boxBgInt = sectionBgInt,
            boxBorderInt = silverBorderInt,
            dividerInt = dividerSubtleInt,
            labelColorInt = textPrimaryInt,
            valueColorInt = silverAccentInt
        )

        y += 44f

        // 4. Indicative Disclaimer + Branded Footer
        val disclaimerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMutedInt
            textSize = 29f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "Rates are indicative and exclude GST & making charges.",
            WIDTH_PX / 2f,
            y + 28f,
            disclaimerPaint
        )
        y += disclaimerHeight + 32f

        canvas.drawLine(contentLeft, y, contentRight, y, dividerPaint)
        y += 34f

        drawFooterWithAppLogo(
            context = context,
            canvas = canvas,
            centerX = WIDTH_PX / 2f,
            topY = y,
            rowHeight = footerHeight,
            prefixColor = textMutedInt,
            brandColor = goldAccentInt
        )

        return bitmap
    }

    private fun drawDynamicCalendarBadge(
        canvas: Canvas,
        left: Float,
        top: Float,
        size: Float,
        timestampMillis: Long,
        accentInt: Int
    ) {
        val date = Date(timestampMillis)
        val monthStr = SimpleDateFormat("MMM", Locale.ENGLISH).format(date).uppercase(Locale.ENGLISH)
        val dayStr = SimpleDateFormat("dd", Locale.ENGLISH).format(date)

        val corner = 18f
        val rect = RectF(left, top, left + size, top + size)
        val clipPath = Path().apply {
            addRoundRect(rect, corner, corner, Path.Direction.CW)
        }
        val saveCount = canvas.save()
        canvas.clipPath(clipPath)

        // Bottom white day body
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
        canvas.drawRect(rect, bodyPaint)

        // Top gold header strip (~34% height)
        val headerHeight = size * 0.34f
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentInt }
        canvas.drawRect(left, top, left + size, top + headerHeight, headerPaint)

        val monthPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF18150E.toInt()
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val monthCy = top + headerHeight / 2f
        val monthBaseline = monthCy - (monthPaint.descent() + monthPaint.ascent()) / 2f
        canvas.drawText(monthStr, left + size / 2f, monthBaseline, monthPaint)

        val dayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF131316.toInt()
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val bodyCy = top + headerHeight + (size - headerHeight) / 2f
        val dayBaseline = bodyCy - (dayPaint.descent() + dayPaint.ascent()) / 2f
        canvas.drawText(dayStr, left + size / 2f, dayBaseline, dayPaint)

        canvas.restoreToCount(saveCount)

        val calBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = 0x66E5C158
        }
        canvas.drawRoundRect(rect, corner, corner, calBorderPaint)
    }

    private fun drawLiveRateSectionBox(
        canvas: Canvas,
        left: Float,
        right: Float,
        topY: Float,
        rowHeight: Float,
        rows: List<LiveRateBitmapRow>,
        boxBgInt: Int,
        boxBorderInt: Int,
        dividerInt: Int,
        labelColorInt: Int,
        valueColorInt: Int
    ): Float {
        val totalHeight = rows.size * rowHeight
        val rect = RectF(left, topY, right, topY + totalHeight)
        val corner = 28f

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = boxBgInt }
        canvas.drawRoundRect(rect, corner, corner, bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = boxBorderInt
        }
        canvas.drawRoundRect(rect, corner, corner, borderPaint)

        val padX = 32f
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = labelColorInt
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = valueColorInt
            textSize = 38f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val rowDividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = dividerInt
            strokeWidth = 1.5f
        }

        rows.forEachIndexed { index, row ->
            val rowTop = topY + index * rowHeight
            val rowCy = rowTop + rowHeight / 2f
            val labelBaseline = rowCy - (labelPaint.descent() + labelPaint.ascent()) / 2f
            val valueBaseline = rowCy - (valuePaint.descent() + valuePaint.ascent()) / 2f
            canvas.drawText(row.label, left + padX, labelBaseline, labelPaint)
            canvas.drawText(row.value, right - padX, valueBaseline, valuePaint)

            if (index < rows.lastIndex) {
                val divY = rowTop + rowHeight
                canvas.drawLine(left + padX, divY, right - padX, divY, rowDividerPaint)
            }
        }

        return topY + totalHeight
    }

    private data class LiveRateBitmapRow(
        val label: String,
        val value: String
    )

    private fun renderReceiptBitmap(context: Context, result: CalculationResult): Bitmap {
        val isGold = result.metal == MetalType.GOLD
        val accentInt = if (isGold) 0xFFE5C158.toInt() else 0xFFCBD5E1.toInt()
        val accentMutedInt = if (isGold) 0x55E5C158 else 0x55CBD5E1
        val accentSoftBgInt = if (isGold) 0x26E5C158 else 0x26CBD5E1
        val titleColorInt = if (isGold) 0xFFE5C158.toInt() else 0xFFF1F5F9.toInt()

        val cardBgInt = 0xFF15161D.toInt()
        val outerBgInt = 0xFF0B0B0F.toInt()
        val textPrimaryInt = 0xFFFFFFFF.toInt()
        val textSecondaryInt = 0xFFD1D5DB.toInt()
        val textMutedInt = 0xFF9CA3AF.toInt()
        val dividerSubtleInt = 0x1FFFFFFF

        val totalGradTop = if (isGold) 0xFFFFFDF5.toInt() else 0xFFF8FAFC.toInt()
        val totalGradBottom = if (isGold) 0xFFFBF1D5.toInt() else 0xFFE2E8F0.toInt()
        val totalBadgeTextInt = if (isGold) 0xFF7C5200.toInt() else 0xFF334155.toInt()
        val totalValueTextInt = if (isGold) 0xFF1E1A11.toInt() else 0xFF0F172A.toInt()
        val totalBadgeBgInt = if (isGold) 0x2EE5C158 else 0x3394A3B8

        val dateText = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH)
            .format(Date(result.timestampMillis))
        val purityText = when (result.metal) {
            MetalType.GOLD -> result.purityCode
            MetalType.SILVER -> MetalCalculator.silverPurityDisplayLabel(result.purityCode)
        }
        val weightText = ShareFormatter.formatWeight(result.weight, result.unit, result.weightInGrams)
        val rateLabel = if (result.isCustomRate) "Rate (Custom)" else "Rate (${result.purityCode})"
        val makingLabel = if (result.isMakingPercentage) {
            "Making Charges (${ShareFormatter.formatCleanNumber(result.makingChargeInput)}%)"
        } else {
            val formattedRate = MetalCalculator.formatMoneyTrimZeros(result.makingChargeInput, result.currency)
            "Making Charges ($formattedRate/${result.unit.shortLabel})"
        }
        val gstLabel = "GST (${ShareFormatter.formatCleanNumber(result.gstPercent)}%)"

        val infoRows = listOf(
            ReceiptRow("Date", dateText, textSecondaryInt, bold = false),
            ReceiptRow("Purity", purityText, textPrimaryInt, bold = true),
            ReceiptRow("Weight", weightText, textPrimaryInt, bold = true),
            ReceiptRow(rateLabel, "${result.formattedRatePerGram} / g", accentInt, bold = true)
        )
        val breakdownRows = listOf(
            ReceiptRow("Metal Value", result.formattedMetalValue, textPrimaryInt, bold = true),
            ReceiptRow(makingLabel, result.formattedMakingCharges, textPrimaryInt, bold = true),
            ReceiptRow(gstLabel, result.formattedGstAmount, textPrimaryInt, bold = true)
        )

        // Pre-compute exact receipt height so bottom spacing matches top cleanly
        val headerHeight = 90f
        val infoHeight = infoRows.size * 64f
        val breakdownHeaderHeight = 56f
        val breakdownHeight = breakdownRows.size * 66f
        val totalCardHeight = 228f
        val disclaimerHeight = 46f
        val footerHeight = 76f

        val cardContentHeight =
            60f + // top padding
                headerHeight +
                36f + // divider gap
                32f + // after divider
                infoHeight +
                24f + // before divider
                38f + // after divider
                breakdownHeaderHeight +
                breakdownHeight +
                28f +
                totalCardHeight +
                50f +
                disclaimerHeight +
                36f + // divider gap
                38f + // after footer divider
                footerHeight +
                52f // bottom padding inside card

        val totalHeightPx = (OUTER_PAD * 2f + cardContentHeight).roundToInt()
        val bitmap = Bitmap.createBitmap(WIDTH_PX, totalHeightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(outerBgInt)

        val cardLeft = OUTER_PAD
        val cardTop = OUTER_PAD
        val cardRight = WIDTH_PX - OUTER_PAD
        val cardBottom = totalHeightPx - OUTER_PAD
        val cardRect = RectF(cardLeft, cardTop, cardRight, cardBottom)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = cardBgInt
        }
        canvas.drawRoundRect(cardRect, CARD_CORNER, CARD_CORNER, fillPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = accentMutedInt
        }
        canvas.drawRoundRect(cardRect, CARD_CORNER, CARD_CORNER, borderPaint)

        val contentLeft = cardLeft + INNER_PAD_X
        val contentRight = cardRight - INNER_PAD_X
        val contentWidth = contentRight - contentLeft
        var y = cardTop + 60f

        // 1. Header Row: Metal emblem badge + Title
        val badgeSize = 68f
        val badgeCy = y + badgeSize / 2f
        val badgeCx = contentLeft + badgeSize / 2f
        val emblemBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentSoftBgInt
            style = Paint.Style.FILL
        }
        val emblemBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentInt
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        canvas.drawCircle(badgeCx, badgeCy, badgeSize / 2f, emblemBgPaint)
        canvas.drawCircle(badgeCx, badgeCy, badgeSize / 2f, emblemBorderPaint)

        val symbolText = if (isGold) "Au" else "Ag"
        val symbolPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentInt
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val symbolBaseline = badgeCy - (symbolPaint.descent() + symbolPaint.ascent()) / 2f
        canvas.drawText(symbolText, badgeCx, symbolBaseline, symbolPaint)

        val headerTitle = if (isGold) "Gold Price Calculation" else "Silver Price Calculation"
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = titleColorInt
            textSize = 52f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val titleBaseline = badgeCy - (titlePaint.descent() + titlePaint.ascent()) / 2f
        canvas.drawText(headerTitle, contentLeft + badgeSize + 24f, titleBaseline, titlePaint)

        y += headerHeight + 36f
        val accentDividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentMutedInt
            strokeWidth = 2f
        }
        canvas.drawLine(contentLeft, y, contentRight, y, accentDividerPaint)
        y += 32f

        // 2. Calculation Summary Rows
        y = drawKeyValueRows(canvas, infoRows, contentLeft, contentRight, y, textMutedInt, fontSize = 38f, rowHeight = 64f)

        y += 24f
        val subtleDividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = dividerSubtleInt
            strokeWidth = 2f
        }
        canvas.drawLine(contentLeft, y, contentRight, y, subtleDividerPaint)
        y += 38f

        // 3. Price Breakdown Section
        val sectionTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentInt
            textSize = 31f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        canvas.drawText("PRICE BREAKDOWN", contentLeft, y + 28f, sectionTitlePaint)
        y += breakdownHeaderHeight

        y = drawKeyValueRows(canvas, breakdownRows, contentLeft, contentRight, y, textSecondaryInt, fontSize = 40f, rowHeight = 66f)
        y += 28f

        // 4. Total Payable Highlight Card
        val totalRect = RectF(contentLeft, y, contentRight, y + totalCardHeight)
        val totalCorner = 36f
        val totalGradPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                totalRect.left, totalRect.top,
                totalRect.left, totalRect.bottom,
                totalGradTop, totalGradBottom,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(totalRect, totalCorner, totalCorner, totalGradPaint)

        val totalBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            color = accentInt
        }
        canvas.drawRoundRect(totalRect, totalCorner, totalCorner, totalBorderPaint)

        val totalCenterX = totalRect.centerX()
        val pillLabel = "TOTAL PAYABLE AMOUNT"
        val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = totalBadgeTextInt
            textSize = 29f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.06f
        }
        val pillTextW = pillTextPaint.measureText(pillLabel)
        val pillRect = RectF(
            totalCenterX - pillTextW / 2f - 28f,
            y + 30f,
            totalCenterX + pillTextW / 2f + 28f,
            y + 78f
        )
        val pillBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = totalBadgeBgInt }
        canvas.drawRoundRect(pillRect, 24f, 24f, pillBgPaint)
        val pillBaseline = pillRect.centerY() - (pillTextPaint.descent() + pillTextPaint.ascent()) / 2f
        canvas.drawText(pillLabel, totalCenterX, pillBaseline, pillTextPaint)

        var totalFontSize = 86f
        val totalMaxWidth = contentWidth - 72f
        val totalValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = totalValueTextInt
            textSize = totalFontSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        while (totalValuePaint.measureText(result.formattedTotalPayable) > totalMaxWidth && totalFontSize > 48f) {
            totalFontSize -= 4f
            totalValuePaint.textSize = totalFontSize
        }
        val totalValueCenterY = y + 150f
        val totalValueBaseline = totalValueCenterY - (totalValuePaint.descent() + totalValuePaint.ascent()) / 2f
        canvas.drawText(result.formattedTotalPayable, totalCenterX, totalValueBaseline, totalValuePaint)

        y += totalCardHeight + 50f

        // 5. Disclaimer
        val disclaimerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMutedInt
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "Rates are indicative. Final price may vary by jeweller.",
            WIDTH_PX / 2f,
            y + 28f,
            disclaimerPaint
        )
        y += disclaimerHeight + 36f

        canvas.drawLine(contentLeft, y, contentRight, y, subtleDividerPaint)
        y += 38f

        // 6. Branded Footer with small rounded app logo beside "Calculated with Gold Silver Live Calc"
        drawFooterWithAppLogo(
            context = context,
            canvas = canvas,
            centerX = WIDTH_PX / 2f,
            topY = y,
            rowHeight = footerHeight,
            prefixColor = textMutedInt,
            brandColor = accentInt
        )

        return bitmap
    }

    private fun drawKeyValueRows(
        canvas: Canvas,
        rows: List<ReceiptRow>,
        left: Float,
        right: Float,
        startY: Float,
        labelColor: Int,
        fontSize: Float,
        rowHeight: Float
    ): Float {
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = labelColor
            textSize = fontSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = fontSize
            textAlign = Paint.Align.RIGHT
        }
        var y = startY
        rows.forEach { row ->
            valuePaint.color = row.valueColor
            valuePaint.typeface = Typeface.create(
                Typeface.DEFAULT,
                if (row.bold) Typeface.BOLD else Typeface.NORMAL
            )
            val valWidth = valuePaint.measureText(row.value)
            val maxLabelWidth = (right - left - valWidth - 36f).coerceAtLeast(120f)
            val fittedLabel = TextUtils.ellipsize(
                row.label,
                labelPaint,
                maxLabelWidth,
                TextUtils.TruncateAt.END
            ).toString()

            val rowCenterY = y + rowHeight / 2f
            val baseline = rowCenterY - (valuePaint.descent() + valuePaint.ascent()) / 2f
            canvas.drawText(fittedLabel, left, baseline, labelPaint)
            canvas.drawText(row.value, right, baseline, valuePaint)
            y += rowHeight
        }
        return y
    }

    private fun drawFooterWithAppLogo(
        context: Context,
        canvas: Canvas,
        centerX: Float,
        topY: Float,
        rowHeight: Float,
        prefixColor: Int,
        brandColor: Int
    ) {
        val iconSize = 66f // ~22dp at 3x receipt scale
        val iconCorner = 16f
        val gap = 22f

        val prefix = "Calculated with "
        val brand = "Gold Silver Live Calc"

        val prefixPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = prefixColor
            textSize = 35f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = brandColor
            textSize = 35f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val prefixWidth = prefixPaint.measureText(prefix)
        val brandWidth = brandPaint.measureText(brand)
        val appDrawable: Drawable? = ContextCompat.getDrawable(context, R.mipmap.ic_launcher)?.mutate()
            ?: runCatching { context.packageManager.getApplicationIcon(context.applicationInfo).mutate() }.getOrNull()

        val hasIcon = appDrawable != null
        val totalWidth = (if (hasIcon) iconSize + gap else 0f) + prefixWidth + brandWidth
        val startX = centerX - totalWidth / 2f
        val centerY = topY + rowHeight / 2f

        var textX = startX
        if (appDrawable != null) {
            val iconLeft = startX
            val iconTop = centerY - iconSize / 2f
            val iconRect = RectF(iconLeft, iconTop, iconLeft + iconSize, iconTop + iconSize)
            val clipPath = Path().apply {
                addRoundRect(iconRect, iconCorner, iconCorner, Path.Direction.CW)
            }
            val saveCount = canvas.save()
            canvas.clipPath(clipPath)
            appDrawable.setBounds(
                iconRect.left.roundToInt(),
                iconRect.top.roundToInt(),
                iconRect.right.roundToInt(),
                iconRect.bottom.roundToInt()
            )
            appDrawable.draw(canvas)
            canvas.restoreToCount(saveCount)
            textX += iconSize + gap
        }

        val textBaseline = centerY - (brandPaint.descent() + brandPaint.ascent()) / 2f
        canvas.drawText(prefix, textX, textBaseline, prefixPaint)
        canvas.drawText(brand, textX + prefixWidth, textBaseline, brandPaint)
    }

    private data class ReceiptRow(
        val label: String,
        val value: String,
        val valueColor: Int,
        val bold: Boolean
    )
}
