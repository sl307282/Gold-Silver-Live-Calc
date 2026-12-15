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
import android.graphics.pdf.PdfDocument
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
import java.math.BigDecimal
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Renders branded receipt PNGs and A4 PDFs with full localization, currency formatting,
 * and RTL layout mirroring when [LocaleFormatters.isRtl] is true.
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
        result: CalculationResult,
        formatters: LocaleFormatters
    ): Uri? {
        val bitmap = try {
            withContext(Dispatchers.Default) {
                renderReceiptBitmap(context, result, formatters)
            }
        } catch (_: Throwable) {
            return null
        }
        val fileName = "${result.metal.name.lowercase(Locale.US)}_receipt_${System.currentTimeMillis()}.png"
        return saveBitmapToCacheUri(context, fileName, bitmap)
    }

    suspend fun createLiveRatesShareUri(
        context: Context,
        snapshot: LiveRatesShareSnapshot,
        formatters: LocaleFormatters
    ): Uri? {
        val bitmap = try {
            withContext(Dispatchers.Default) {
                renderLiveRatesBitmap(context, snapshot, formatters)
            }
        } catch (_: Throwable) {
            return null
        }
        val fileName = "live_rates_${System.currentTimeMillis()}.png"
        return saveBitmapToCacheUri(context, fileName, bitmap)
    }

    suspend fun createBillAuditReceiptUri(
        context: Context,
        audit: BillAuditResult,
        counterOffer: CounterOfferResult?,
        purityLabel: String,
        verdictTitle: String,
        verdictColorInt: Int,
        currency: String,
        formatters: LocaleFormatters
    ): Uri? {
        val bitmap = try {
            withContext(Dispatchers.Default) {
                renderBillAuditBitmap(
                    context = context,
                    audit = audit,
                    counterOffer = counterOffer,
                    purityLabel = purityLabel,
                    verdictTitle = verdictTitle,
                    verdictColorInt = verdictColorInt,
                    currency = currency,
                    formatters = formatters
                )
            }
        } catch (_: Throwable) {
            return null
        }
        val fileName = "bill_audit_${System.currentTimeMillis()}.png"
        return saveBitmapToCacheUri(context, fileName, bitmap)
    }

    suspend fun createShagunPlanPdfUri(
        context: Context,
        summary: ShagunPlanSummary,
        currency: String,
        formatters: LocaleFormatters
    ): Uri? = withContext(Dispatchers.IO) {
        val document = PdfDocument()
        try {
            val taxConfig = TaxConfig.forCurrency(currency)
            val templates = ShareLocalizedTemplates.fromContext(context, taxConfig, formatters)
            val isRtl = formatters.isRtl

            val pageWidth = 595
            val pageHeight = 842
            val marginX = 40f
            val contentRight = pageWidth - marginX
            var pageNumber = 1
            var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            var page = document.startPage(pageInfo)
            var canvas = page.canvas

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF131316.toInt()
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF5A5A64.toInt()
                textSize = 11f
                textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
            }
            val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFB38714.toInt()
                textSize = 12f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
            }
            val rowLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF1F2026.toInt()
                textSize = 11.5f
                textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
            }
            val rowValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF131316.toInt()
                textSize = 11.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = if (isRtl) Paint.Align.LEFT else Paint.Align.RIGHT
            }
            val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFDCDCE2.toInt()
                strokeWidth = 1f
            }

            val labelX = if (isRtl) contentRight else marginX
            val valueX = if (isRtl) marginX else contentRight
            val detailX = if (isRtl) contentRight - 12f else marginX + 12f

            var y = 48f
            canvas.drawText(
                String.format(formatters.baseLocale, templates.shagunTitleFmt, summary.planName),
                labelX,
                y,
                titlePaint
            )
            y += 18f
            val dateText = formatters.formatDateTimeMedium(System.currentTimeMillis())
            canvas.drawText(
                String.format(formatters.baseLocale, templates.shagunGeneratedFmt, dateText),
                labelX,
                y,
                subPaint
            )
            y += 16f
            canvas.drawLine(marginX, y, contentRight, y, dividerPaint)
            y += 20f

            canvas.drawText(templates.shagunOverview, labelX, y, accentPaint)
            y += 18f

            val overviewPairs = buildList {
                add(templates.shagunTargetBudget to formatters.formatCurrency(summary.targetBudget, 2))
                if (summary.totalGoldWeightGrams > BigDecimal.ZERO) {
                    add(templates.shagunTotalGoldWeight to formatters.formatWeight(summary.totalGoldWeightGrams, templates.unitG, 0, 2))
                }
                if (summary.totalSilverWeightGrams > BigDecimal.ZERO) {
                    add(templates.shagunTotalSilverWeight to formatters.formatWeight(summary.totalSilverWeightGrams, templates.unitG, 0, 2))
                }
                add(templates.shagunPureMetal to formatters.formatCurrency(summary.totalPureMetalValue, 2))
                add(templates.shagunMakingHuid to formatters.formatCurrency(summary.totalMakingAndHuid, 2))
                if (summary.totalStoneCost > BigDecimal.ZERO) {
                    add(templates.shagunStoneCost to formatters.formatCurrency(summary.totalStoneCost, 2))
                }
                add(templates.taxBreakdownLabel to formatters.formatCurrency(summary.totalGstAmount, 2))
                add(templates.shagunGrandTotal to formatters.formatCurrency(summary.grandEstimatedTotal, 2))
                if (summary.isOldGoldOffsetApplied) {
                    add(templates.shagunOldGoldOffset to "-${formatters.formatCurrency(summary.oldGoldExchangeValue, 2)}")
                    add(
                        templates.shagunBalanceToPay.substringBefore(":").trim() to
                            formatters.formatCurrency(summary.netEstimatedPayable, 2)
                    )
                }
                if (summary.isOverBudget) {
                    add(
                        templates.shagunOverBudgetFmt.substringBefore(":").trim() to
                            formatters.formatCurrency(summary.overBudgetBy, 2)
                    )
                } else {
                    add(
                        templates.shagunRemainingBudgetFmt.substringBefore(":").trim() to
                            formatters.formatCurrency(summary.remainingBudget, 2)
                    )
                }
            }

            overviewPairs.forEach { (k, v) ->
                canvas.drawText(k, labelX, y, rowLabelPaint)
                canvas.drawText(v, valueX, y, rowValuePaint)
                y += 17f
            }

            y += 8f
            canvas.drawLine(marginX, y, contentRight, y, dividerPaint)
            y += 20f
            canvas.drawText(
                "${templates.shagunItemsHeaderFmt} (${summary.itemResults.size})",
                labelX,
                y,
                accentPaint
            )
            y += 18f

            summary.itemResults.forEachIndexed { index, item ->
                if (y > pageHeight - 64f) {
                    document.finishPage(page)
                    pageNumber += 1
                    pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                    page = document.startPage(pageInfo)
                    canvas = page.canvas
                    y = 48f
                }
                val itemName = item.name.ifEmpty {
                    "${templates.shagunItemFallback} ${index + 1}"
                }
                val purityLabel = when (item.purity) {
                    ShagunPurity.GOLD_24K -> templates.gold24kShort
                    ShagunPurity.GOLD_22K -> templates.gold22kShort
                    ShagunPurity.GOLD_18K -> templates.gold18kShort
                    ShagunPurity.SILVER_999 -> templates.silver999Short
                    ShagunPurity.SILVER_925 -> templates.silver925Short
                }
                val qtyStr = if (item.quantity > 1) " ×${item.quantity}" else ""
                val mcStr = if (item.isMakingPercent) {
                    formatters.formatPercent(item.makingInput, 1)
                } else {
                    formatters.formatRatePerUnit(item.makingInput, templates.unitG, 2)
                }
                val weightStr = formatters.formatWeight(item.totalWeightGrams, templates.unitG, 0, 2)
                val headline = "${index + 1}. $itemName$qtyStr"
                val detail = "$purityLabel • $weightStr • ${templates.shagunMcOnly} $mcStr"
                val priceStr = formatters.formatCurrency(item.finalItemCost, 2)

                canvas.drawText(headline, labelX, y, rowLabelPaint)
                canvas.drawText(priceStr, valueX, y, rowValuePaint)
                y += 14f
                canvas.drawText(detail, detailX, y, subPaint)
                y += 18f
            }

            document.finishPage(page)

            val cacheSubDir = File(context.cacheDir, RECEIPT_CACHE_DIR).apply {
                if (!exists()) mkdirs()
            }
            cacheSubDir.listFiles()?.forEach { it.delete() }
            val outFile = File(cacheSubDir, "shagun_vault_plan_${System.currentTimeMillis()}.pdf")
            FileOutputStream(outFile).use { stream ->
                document.writeTo(stream)
                stream.flush()
            }
            val authority = "${context.packageName}$FILE_PROVIDER_AUTHORITY_SUFFIX"
            FileProvider.getUriForFile(context, authority, outFile)
        } catch (_: Exception) {
            null
        } finally {
            document.close()
        }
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
            cacheSubDir.listFiles()?.forEach { oldFile -> oldFile.delete() }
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
        snapshot: LiveRatesShareSnapshot,
        formatters: LocaleFormatters
    ): Bitmap {
        val taxConfig = TaxConfig.forCurrency(snapshot.currency)
        val templates = ShareLocalizedTemplates.fromContext(context, taxConfig, formatters)
        val isRtl = formatters.isRtl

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
            58f +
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

        canvas.drawRoundRect(
            cardRect, CARD_CORNER, CARD_CORNER,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = cardBgInt }
        )
        canvas.drawRoundRect(
            cardRect, CARD_CORNER, CARD_CORNER,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3f; color = goldBorderInt }
        )

        val contentLeft = cardLeft + INNER_PAD_X
        val contentRight = cardRight - INNER_PAD_X
        var y = cardTop + 58f

        // 1. Header Row: Dynamic mini calendar icon + Title + Date & Spot subtitle
        val calSize = 86f
        val calTop = y + (dateHeaderHeight - calSize) / 2f
        val calLeft = if (isRtl) contentRight - calSize else contentLeft
        drawDynamicCalendarBadge(
            canvas = canvas,
            left = calLeft,
            top = calTop,
            size = calSize,
            timestampMillis = snapshot.timestampMillis,
            accentInt = goldAccentInt,
            formatters = formatters
        )

        val headerTextX = if (isRtl) contentRight - calSize - 28f else contentLeft + calSize + 28f
        val maxHeaderTextWidth = (contentRight - contentLeft - calSize - 28f).coerceAtLeast(200f)
        val headerTitle = templates.liveHeaderTitle
        var titleFontSize = 44f
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldAccentInt
            textSize = titleFontSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
        }
        while (titlePaint.measureText(headerTitle) > maxHeaderTextWidth && titleFontSize > 30f) {
            titleFontSize -= 2f
            titlePaint.textSize = titleFontSize
        }
        canvas.drawText(headerTitle, headerTextX, y + 48f, titlePaint)

        val dateText = formatters.formatDateTimeMedium(snapshot.timestampMillis)
        val subDatePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textSecondaryInt
            textSize = 31f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
        }
        canvas.drawText(
            String.format(formatters.baseLocale, templates.liveLastUpdatedFmt, dateText),
            headerTextX,
            y + 96f,
            subDatePaint
        )

        val modePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMutedInt
            textSize = 27f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
        }
        canvas.drawText(
            String.format(formatters.baseLocale, templates.liveSpotExclTaxFmt, templates.taxShortLabel),
            headerTextX,
            y + 134f,
            modePaint
        )

        y += dateHeaderHeight + 32f
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = dividerSubtleInt
            strokeWidth = 2f
        }
        canvas.drawLine(contentLeft, y, contentRight, y, dividerPaint)

        val sectionX = if (isRtl) contentRight else contentLeft
        // 2. Gold (XAU) Section
        val sectionTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldAccentInt
            textSize = 31f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = if (isRtl) 0f else 0.08f
            textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
        }
        canvas.drawText(templates.liveGoldHeader.uppercase(formatters.baseLocale), sectionX, y + 36f, sectionTitlePaint)
        y += goldHeaderHeight

        val goldRows = listOf(
            LiveRateBitmapRow(templates.gold24kLabel, snapshot.gold24kRate),
            LiveRateBitmapRow(templates.gold22kLabel, snapshot.gold22kRate),
            LiveRateBitmapRow(templates.gold18kLabel, snapshot.gold18kRate)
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
            valueColorInt = goldAccentInt,
            isRtl = isRtl
        )

        y += 40f

        // 3. Silver (XAG) Section
        sectionTitlePaint.color = silverAccentInt
        canvas.drawText(templates.liveSilverHeader.uppercase(formatters.baseLocale), sectionX, y + 36f, sectionTitlePaint)
        y += silverHeaderHeight

        val silverRows = listOf(
            LiveRateBitmapRow(templates.silver999Label, snapshot.silver999Rate)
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
            valueColorInt = silverAccentInt,
            isRtl = isRtl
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
            String.format(formatters.baseLocale, templates.liveDisclaimerExclTaxFmt, templates.taxShortLabel),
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
            brandColor = goldAccentInt,
            prefix = templates.footerPrefix,
            brand = templates.brandName,
            isRtl = isRtl
        )

        return bitmap
    }

    private fun drawDynamicCalendarBadge(
        canvas: Canvas,
        left: Float,
        top: Float,
        size: Float,
        timestampMillis: Long,
        accentInt: Int,
        formatters: LocaleFormatters
    ) {
        val zoned = Instant.ofEpochMilli(timestampMillis).atZone(ZoneId.systemDefault())
        val monthStr = DateTimeFormatter.ofPattern("MMM", formatters.baseLocale)
            .format(zoned)
            .uppercase(formatters.baseLocale)
        val dayStr = formatters.formatInteger(zoned.dayOfMonth.toLong())

        val corner = 18f
        val rect = RectF(left, top, left + size, top + size)
        val clipPath = Path().apply {
            addRoundRect(rect, corner, corner, Path.Direction.CW)
        }
        val saveCount = canvas.save()
        canvas.clipPath(clipPath)

        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
        canvas.drawRect(rect, bodyPaint)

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
        valueColorInt: Int,
        isRtl: Boolean
    ): Float {
        val totalHeight = rows.size * rowHeight
        val rect = RectF(left, topY, right, topY + totalHeight)
        val corner = 28f

        canvas.drawRoundRect(rect, corner, corner, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = boxBgInt })
        canvas.drawRoundRect(
            rect, corner, corner,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f; color = boxBorderInt }
        )

        val padX = 32f
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = labelColorInt
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = valueColorInt
            textSize = 38f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = if (isRtl) Paint.Align.LEFT else Paint.Align.RIGHT
        }
        val rowDividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = dividerInt
            strokeWidth = 1.5f
        }

        val labelX = if (isRtl) right - padX else left + padX
        val valueX = if (isRtl) left + padX else right - padX

        rows.forEachIndexed { index, row ->
            val rowTop = topY + index * rowHeight
            val rowCy = rowTop + rowHeight / 2f
            val labelBaseline = rowCy - (labelPaint.descent() + labelPaint.ascent()) / 2f
            val valueBaseline = rowCy - (valuePaint.descent() + valuePaint.ascent()) / 2f
            canvas.drawText(row.label, labelX, labelBaseline, labelPaint)
            canvas.drawText(row.value, valueX, valueBaseline, valuePaint)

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

    private fun renderReceiptBitmap(
        context: Context,
        result: CalculationResult,
        formatters: LocaleFormatters
    ): Bitmap {
        val taxConfig = TaxConfig.forCurrency(result.currency)
        val templates = ShareLocalizedTemplates.fromContext(context, taxConfig, formatters)
        val isRtl = formatters.isRtl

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

        val dateText = formatters.formatDateTimeMedium(result.timestampMillis)
        val purityText = when (result.metal) {
            MetalType.GOLD -> result.purityCode
            MetalType.SILVER -> MetalCalculator.silverPurityDisplayLabel(result.purityCode)
        }
        val weightText = ShareFormatter.formatWeight(result.weight, result.unit, result.weightInGrams, formatters, templates)
        val rateLabel = if (result.isCustomRate) {
            templates.rateCustomLabel
        } else {
            String.format(formatters.baseLocale, templates.rateFmt, result.purityCode)
        }
        val makingLabel = if (result.isMakingPercentage) {
            String.format(formatters.baseLocale, templates.mcFmt, formatters.formatPercent(result.makingChargeInput, 2))
        } else {
            val formattedRate = formatters.formatRatePerUnit(result.makingChargeInput, ShareFormatter.unitLabel(result.unit, templates), 2)
            String.format(formatters.baseLocale, templates.mcFmt, formattedRate)
        }
        val taxLabel = String.format(formatters.baseLocale, templates.taxFmt, templates.taxShortLabel, formatters.formatPercent(result.gstPercent, 1))

        val infoRows = listOf(
            ReceiptRow(templates.dateLabel, dateText, textSecondaryInt, bold = false),
            ReceiptRow(templates.purityLabel, purityText, textPrimaryInt, bold = true),
            ReceiptRow(templates.weightLabel, weightText, textPrimaryInt, bold = true),
            ReceiptRow(rateLabel, formatters.formatRatePerUnit(result.ratePerGram, templates.unitG, 2), accentInt, bold = true)
        )
        val breakdownRows = listOf(
            ReceiptRow(templates.metalValueLabel, result.formattedMetalValue, textPrimaryInt, bold = true),
            ReceiptRow(makingLabel, result.formattedMakingCharges, textPrimaryInt, bold = true),
            ReceiptRow(taxLabel, result.formattedGstAmount, textPrimaryInt, bold = true)
        )

        val headerHeight = 90f
        val infoHeight = infoRows.size * 64f
        val breakdownHeaderHeight = 56f
        val breakdownHeight = breakdownRows.size * 66f
        val totalCardHeight = 228f
        val disclaimerHeight = 46f
        val footerHeight = 76f

        val cardContentHeight =
            60f +
                headerHeight +
                36f +
                32f +
                infoHeight +
                24f +
                38f +
                breakdownHeaderHeight +
                breakdownHeight +
                28f +
                totalCardHeight +
                50f +
                disclaimerHeight +
                36f +
                38f +
                footerHeight +
                52f

        val totalHeightPx = (OUTER_PAD * 2f + cardContentHeight).roundToInt()
        val bitmap = Bitmap.createBitmap(WIDTH_PX, totalHeightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(outerBgInt)

        val cardLeft = OUTER_PAD
        val cardTop = OUTER_PAD
        val cardRight = WIDTH_PX - OUTER_PAD
        val cardBottom = totalHeightPx - OUTER_PAD
        val cardRect = RectF(cardLeft, cardTop, cardRight, cardBottom)

        canvas.drawRoundRect(cardRect, CARD_CORNER, CARD_CORNER, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = cardBgInt })
        canvas.drawRoundRect(
            cardRect, CARD_CORNER, CARD_CORNER,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3f; color = accentMutedInt }
        )

        val contentLeft = cardLeft + INNER_PAD_X
        val contentRight = cardRight - INNER_PAD_X
        val contentWidth = contentRight - contentLeft
        var y = cardTop + 60f

        // 1. Header Row: Metal emblem badge + Title
        val badgeSize = 68f
        val badgeCy = y + badgeSize / 2f
        val badgeCx = if (isRtl) contentRight - badgeSize / 2f else contentLeft + badgeSize / 2f
        canvas.drawCircle(badgeCx, badgeCy, badgeSize / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentSoftBgInt; style = Paint.Style.FILL })
        canvas.drawCircle(badgeCx, badgeCy, badgeSize / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentInt; style = Paint.Style.STROKE; strokeWidth = 2.5f })

        val symbolText = if (isGold) templates.symbolAu else templates.symbolAg
        val symbolPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentInt
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val symbolBaseline = badgeCy - (symbolPaint.descent() + symbolPaint.ascent()) / 2f
        canvas.drawText(symbolText, badgeCx, symbolBaseline, symbolPaint)

        val headerTitle = if (isGold) templates.calcTitleGold else templates.calcTitleSilver
        val titleX = if (isRtl) contentRight - badgeSize - 24f else contentLeft + badgeSize + 24f
        val maxTitleW = (contentWidth - badgeSize - 24f).coerceAtLeast(200f)
        var titleFontSize = 52f
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = titleColorInt
            textSize = titleFontSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
        }
        while (titlePaint.measureText(headerTitle) > maxTitleW && titleFontSize > 32f) {
            titleFontSize -= 2f
            titlePaint.textSize = titleFontSize
        }
        val titleBaseline = badgeCy - (titlePaint.descent() + titlePaint.ascent()) / 2f
        canvas.drawText(headerTitle, titleX, titleBaseline, titlePaint)

        y += headerHeight + 36f
        val accentDividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentMutedInt
            strokeWidth = 2f
        }
        canvas.drawLine(contentLeft, y, contentRight, y, accentDividerPaint)
        y += 32f

        // 2. Calculation Summary Rows
        y = drawKeyValueRows(canvas, infoRows, contentLeft, contentRight, y, textMutedInt, fontSize = 38f, rowHeight = 64f, isRtl = isRtl)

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
            letterSpacing = if (isRtl) 0f else 0.08f
            textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
        }
        canvas.drawText(
            templates.priceBreakdownLabel.uppercase(formatters.baseLocale),
            if (isRtl) contentRight else contentLeft,
            y + 28f,
            sectionTitlePaint
        )
        y += breakdownHeaderHeight

        y = drawKeyValueRows(canvas, breakdownRows, contentLeft, contentRight, y, textSecondaryInt, fontSize = 40f, rowHeight = 66f, isRtl = isRtl)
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
        canvas.drawRoundRect(
            totalRect, totalCorner, totalCorner,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 4f; color = accentInt }
        )

        val totalCenterX = totalRect.centerX()
        val pillLabel = templates.totalPayableLabel.uppercase(formatters.baseLocale)
        val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = totalBadgeTextInt
            textSize = 29f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = if (isRtl) 0f else 0.06f
        }
        val pillTextW = pillTextPaint.measureText(pillLabel)
        val pillRect = RectF(
            totalCenterX - pillTextW / 2f - 28f,
            y + 30f,
            totalCenterX + pillTextW / 2f + 28f,
            y + 78f
        )
        canvas.drawRoundRect(pillRect, 24f, 24f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = totalBadgeBgInt })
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
        canvas.drawText(templates.disclaimer, WIDTH_PX / 2f, y + 28f, disclaimerPaint)
        y += disclaimerHeight + 36f

        canvas.drawLine(contentLeft, y, contentRight, y, subtleDividerPaint)
        y += 38f

        // 6. Branded Footer
        drawFooterWithAppLogo(
            context = context,
            canvas = canvas,
            centerX = WIDTH_PX / 2f,
            topY = y,
            rowHeight = footerHeight,
            prefixColor = textMutedInt,
            brandColor = accentInt,
            prefix = templates.footerPrefix,
            brand = templates.brandName,
            isRtl = isRtl
        )

        return bitmap
    }

    private fun renderBillAuditBitmap(
        context: Context,
        audit: BillAuditResult,
        counterOffer: CounterOfferResult?,
        purityLabel: String,
        verdictTitle: String,
        verdictColorInt: Int,
        currency: String,
        formatters: LocaleFormatters
    ): Bitmap {
        val taxConfig = TaxConfig.forCurrency(currency)
        val templates = ShareLocalizedTemplates.fromContext(context, taxConfig, formatters)
        val isRtl = formatters.isRtl

        val outerBgInt = 0xFF0B0B0F.toInt()
        val cardBgInt = 0xFF18181D.toInt()
        val sectionBgInt = 0xFF131317.toInt()
        val goldAccentInt = 0xFFE5C158.toInt()
        val emeraldAccentInt = 0xFF10B981.toInt()
        val goldBorderInt = 0x55E5C158
        val textPrimaryInt = 0xFFF5F5F7.toInt()
        val textSecondaryInt = 0xFFD0CFD4.toInt()
        val textMutedInt = 0xFF9E9DA4.toInt()
        val dividerSubtleInt = 0x1FFFFFFF

        val mcPctStr = formatters.formatPercent(audit.mcPercent, 1)
        val mcPerGramStr = formatters.formatRatePerUnit(audit.mcPerGram, templates.unitG, 2)
        val weightStr = formatters.formatWeight(audit.weightGrams, templates.unitG, 0, 2)
        val boardRateStr = formatters.formatRatePerUnit(audit.boardRatePerGram, templates.unitG, 2)

        val breakdownRows = buildList {
            add(ReceiptRow(templates.billPureMetalLabel, formatters.formatCurrency(audit.vMetal, 2), textPrimaryInt, bold = true))
            add(
                ReceiptRow(
                    String.format(formatters.baseLocale, templates.billImpliedMcFmt, formatters.formatNumber(audit.mcPercent, 1, 1)),
                    formatters.formatCurrency(audit.mcAmount, 2),
                    verdictColorInt,
                    bold = true
                )
            )
            if (audit.stoneValue > BigDecimal.ZERO) {
                add(ReceiptRow(templates.billStoneLabel, formatters.formatCurrency(audit.stoneValue, 2), textPrimaryInt, bold = true))
            }
            if (audit.huidFee > BigDecimal.ZERO) {
                add(ReceiptRow(templates.billHuidLabel, formatters.formatCurrency(audit.huidFee, 2), textPrimaryInt, bold = true))
            }
            if (audit.gstIncluded) {
                add(ReceiptRow(templates.taxBreakdownLabel, formatters.formatCurrency(audit.estimatedGst, 2), textPrimaryInt, bold = true))
            }
            add(ReceiptRow(templates.billQuotedTotalLabel, formatters.formatCurrency(audit.quotedFinalBill, 2), goldAccentInt, bold = true))
        }

        val infoRows = listOf(
            ReceiptRow(templates.billMetalPurityLabel, purityLabel, textPrimaryInt, bold = true),
            ReceiptRow(templates.billNetWeightLabel, weightStr, textPrimaryInt, bold = true),
            ReceiptRow(templates.billBoardRateLabel, boardRateStr, goldAccentInt, bold = true)
        )

        val counterRows = if (counterOffer != null) {
            val targetPct = formatters.formatPercent(counterOffer.targetMcPercent, 1)
            buildList {
                add(
                    ReceiptRow(
                        "${templates.billFairPriceFmt} ($targetPct)",
                        formatters.formatCurrency(counterOffer.fairBill, 2),
                        goldAccentInt,
                        bold = true
                    )
                )
                if (counterOffer.potentialSavings > BigDecimal("0.01")) {
                    add(
                        ReceiptRow(
                            templates.billPotentialSavingsLabel,
                            formatters.formatCurrency(counterOffer.potentialSavings, 2),
                            emeraldAccentInt,
                            bold = true
                        )
                    )
                }
            }
        } else {
            emptyList()
        }

        val headerHeight = 96f
        val infoHeight = infoRows.size * 60f
        val metricBannerHeight = 166f
        val breakdownHeaderHeight = 52f
        val breakdownHeight = breakdownRows.size * 64f
        val counterSectionHeight = if (counterRows.isNotEmpty()) (54f + counterRows.size * 62f + 34f) else 0f
        val footerHeight = 76f

        val cardContentHeight =
            60f +
                headerHeight +
                30f +
                infoHeight +
                24f +
                metricBannerHeight +
                36f +
                breakdownHeaderHeight +
                breakdownHeight +
                (if (counterSectionHeight > 0f) 28f + counterSectionHeight else 24f) +
                32f +
                footerHeight +
                50f

        val totalHeightPx = (OUTER_PAD * 2f + cardContentHeight).roundToInt()
        val bitmap = Bitmap.createBitmap(WIDTH_PX, totalHeightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(outerBgInt)

        val cardLeft = OUTER_PAD
        val cardTop = OUTER_PAD
        val cardRight = WIDTH_PX - OUTER_PAD
        val cardBottom = totalHeightPx - OUTER_PAD
        val cardRect = RectF(cardLeft, cardTop, cardRight, cardBottom)

        canvas.drawRoundRect(cardRect, CARD_CORNER, CARD_CORNER, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = cardBgInt })
        canvas.drawRoundRect(
            cardRect, CARD_CORNER, CARD_CORNER,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3f; color = goldBorderInt }
        )

        val contentLeft = cardLeft + INNER_PAD_X
        val contentRight = cardRight - INNER_PAD_X
        val subtleDividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = dividerSubtleInt
            strokeWidth = 2f
        }
        var y = cardTop + 60f

        val headerX = if (isRtl) contentRight else contentLeft
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textPrimaryInt
            textSize = 48f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
        }
        canvas.drawText(templates.billCardTitle, headerX, y + 48f, titlePaint)
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldAccentInt
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
        }
        canvas.drawText(verdictTitle, headerX, y + 90f, subPaint)
        y += headerHeight + 14f

        canvas.drawLine(contentLeft, y, contentRight, y, subtleDividerPaint)
        y += 28f

        // Info rows
        y = drawKeyValueRows(
            canvas = canvas,
            rows = infoRows,
            left = contentLeft,
            right = contentRight,
            startY = y,
            labelColor = textSecondaryInt,
            fontSize = 35f,
            rowHeight = 60f,
            isRtl = isRtl
        )
        y += 20f

        // Implied MC Hero Box
        val bannerRect = RectF(contentLeft, y, contentRight, y + metricBannerHeight)
        canvas.drawRoundRect(bannerRect, 26f, 26f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = sectionBgInt; style = Paint.Style.FILL })
        canvas.drawRoundRect(
            bannerRect, 26f, 26f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = verdictColorInt; alpha = 110; style = Paint.Style.STROKE; strokeWidth = 2.5f }
        )

        val heroPrimaryX = if (isRtl) contentRight - 34f else contentLeft + 34f
        val heroSecondaryX = if (isRtl) contentLeft + 34f else contentRight - 34f

        val mcLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMutedInt
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
        }
        canvas.drawText(templates.billImpliedMcTitle, heroPrimaryX, y + 54f, mcLabelPaint)

        val mcPctPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = verdictColorInt
            textSize = 62f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
        }
        canvas.drawText(mcPctStr, heroPrimaryX, y + 128f, mcPctPaint)

        val perGramPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = verdictColorInt
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = if (isRtl) Paint.Align.LEFT else Paint.Align.RIGHT
        }
        canvas.drawText(mcPerGramStr, heroSecondaryX, y + 102f, perGramPaint)

        y += metricBannerHeight + 34f

        // Breakdown section
        val sectionHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textPrimaryInt
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
        }
        canvas.drawText(templates.billItemizedTitle, headerX, y + 36f, sectionHeaderPaint)
        y += breakdownHeaderHeight

        y = drawKeyValueRows(
            canvas = canvas,
            rows = breakdownRows,
            left = contentLeft,
            right = contentRight,
            startY = y,
            labelColor = textSecondaryInt,
            fontSize = 34f,
            rowHeight = 64f,
            isRtl = isRtl
        )

        if (counterRows.isNotEmpty()) {
            y += 28f
            canvas.drawLine(contentLeft, y, contentRight, y, subtleDividerPaint)
            y += 30f
            canvas.drawText(templates.billCounterOfferTitle, headerX, y + 32f, sectionHeaderPaint)
            y += 50f
            y = drawKeyValueRows(
                canvas = canvas,
                rows = counterRows,
                left = contentLeft,
                right = contentRight,
                startY = y,
                labelColor = textSecondaryInt,
                fontSize = 34f,
                rowHeight = 62f,
                isRtl = isRtl
            )
        }

        y += 32f
        canvas.drawLine(contentLeft, y, contentRight, y, subtleDividerPaint)
        y += 28f

        drawFooterWithAppLogo(
            context = context,
            canvas = canvas,
            centerX = WIDTH_PX / 2f,
            topY = y,
            rowHeight = footerHeight,
            prefixColor = textMutedInt,
            brandColor = goldAccentInt,
            prefix = templates.billVerifiedPrefix,
            brand = templates.brandName,
            isRtl = isRtl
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
        rowHeight: Float,
        isRtl: Boolean
    ): Float {
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = labelColor
            textSize = fontSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = fontSize
            textAlign = if (isRtl) Paint.Align.LEFT else Paint.Align.RIGHT
        }
        val labelX = if (isRtl) right else left
        val valueX = if (isRtl) left else right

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
            canvas.drawText(fittedLabel, labelX, baseline, labelPaint)
            canvas.drawText(row.value, valueX, baseline, valuePaint)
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
        brandColor: Int,
        prefix: String,
        brand: String,
        isRtl: Boolean
    ) {
        val iconSize = 66f
        val iconCorner = 16f
        val gap = 22f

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
            val iconLeft = if (isRtl) startX + totalWidth - iconSize else startX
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
            if (!isRtl) textX += iconSize + gap
        }

        val textBaseline = centerY - (brandPaint.descent() + brandPaint.ascent()) / 2f
        if (isRtl) {
            canvas.drawText(brand, textX, textBaseline, brandPaint)
            canvas.drawText(prefix, textX + brandWidth, textBaseline, prefixPaint)
        } else {
            canvas.drawText(prefix, textX, textBaseline, prefixPaint)
            canvas.drawText(brand, textX + prefixWidth, textBaseline, brandPaint)
        }
    }

    private data class ReceiptRow(
        val label: String,
        val value: String,
        val valueColor: Int,
        val bold: Boolean
    )
}
