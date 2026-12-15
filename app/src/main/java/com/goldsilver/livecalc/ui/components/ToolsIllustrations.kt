package com.goldsilver.livecalc.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

private val BadgeShape = RoundedCornerShape(12.dp)
private val WarmGoldAccent = Color(0xFFF5C84C)
private val WarmGoldMid = Color(0xFFE0AC32)
private val WarmGoldDeep = Color(0xFFB5801B)
private val WarmGoldHighlight = Color(0xFFFFF0B8)
private val CoolSilverAccent = Color(0xFFCFD8E3)
private val CoolSilverMid = Color(0xFFB0BCC9)
private val CoolSilverDeep = Color(0xFF707E8F)
private val InkDark = Color(0xFF131318)

// Palette tokens retained for Quick Converter illustrations below
private val GoldBright = WarmGoldAccent
private val GoldMid = Color(0xFFE5C158)
private val GoldDeep = WarmGoldDeep
private val NavyDark = Color(0xFF1D2436)
private val NavyMid = Color(0xFF28334D)
private val SilverBright = CoolSilverAccent
private val SilverMid = Color(0xFFCBD5E1)
private val SilverDeep = Color(0xFF64748B)
private val EmeraldBright = Color(0xFF34D399)

@Composable
private fun ToolIconBadge(
    isSilver: Boolean = false,
    modifier: Modifier = Modifier,
    onDraw: DrawScope.() -> Unit
) {
    val bgBrush = if (isSilver) {
        Brush.linearGradient(
            listOf(Color(0xFF232730), Color(0xFF1B1E24), Color(0xFF15181E))
        )
    } else {
        Brush.linearGradient(
            listOf(Color(0xFF2C271D), Color(0xFF232019), Color(0xFF1A1712))
        )
    }
    val borderColor = if (isSilver) {
        CoolSilverAccent.copy(alpha = 0.28f)
    } else {
        WarmGoldAccent.copy(alpha = 0.28f)
    }

    Box(
        modifier = modifier
            .size(38.dp)
            .clip(BadgeShape)
            .background(bgBrush)
            .border(BorderStroke(1.dp, borderColor), BadgeShape)
            .padding(6.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize(), onDraw = onDraw)
    }
}

/**
 * [Card 1] Gold Calculator: 3D-beveled Gold Ingot bar with engraved calculator grid & crisp ₹ symbol.
 */
@Composable
fun GoldCalculatorIllustration(modifier: Modifier = Modifier) {
    val topBevel = remember { Path() }
    val sideBevel = remember { Path() }
    val rupeePath = remember { Path() }
    ToolIconBadge(isSilver = false, modifier = modifier) {
        val w = size.width
        val h = size.height

        // 3D depth edge (bottom & right side of ingot)
        sideBevel.reset()
        sideBevel.moveTo(w * 0.14f, h * 0.26f)
        sideBevel.lineTo(w * 0.90f, h * 0.26f)
        sideBevel.lineTo(w * 0.94f, h * 0.86f)
        sideBevel.lineTo(w * 0.08f, h * 0.86f)
        sideBevel.close()
        drawPath(path = sideBevel, color = WarmGoldDeep)

        // Front/top beveled gold ingot slab
        topBevel.reset()
        topBevel.moveTo(w * 0.16f, h * 0.14f)
        topBevel.lineTo(w * 0.84f, h * 0.14f)
        topBevel.lineTo(w * 0.90f, h * 0.78f)
        topBevel.lineTo(w * 0.10f, h * 0.78f)
        topBevel.close()
        drawPath(
            path = topBevel,
            brush = Brush.verticalGradient(listOf(WarmGoldHighlight, WarmGoldAccent, WarmGoldMid))
        )
        drawPath(
            path = topBevel,
            color = WarmGoldHighlight.copy(alpha = 0.6f),
            style = Stroke(width = w * 0.03f, join = StrokeJoin.Round)
        )

        // Top-right engraved calculator display strip + ₹ symbol on left
        drawRoundRect(
            color = InkDark.copy(alpha = 0.85f),
            topLeft = Offset(w * 0.22f, h * 0.23f),
            size = Size(w * 0.56f, h * 0.20f),
            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
        )
        // Small crisp "₹" inside display
        val rx = w * 0.30f
        val ry = h * 0.27f
        val rw = w * 0.13f
        val rh = h * 0.12f
        drawLine(color = WarmGoldAccent, start = Offset(rx, ry), end = Offset(rx + rw, ry), strokeWidth = w * 0.032f, cap = StrokeCap.Round)
        drawLine(color = WarmGoldAccent, start = Offset(rx, ry + rh * 0.40f), end = Offset(rx + rw, ry + rh * 0.40f), strokeWidth = w * 0.03f, cap = StrokeCap.Round)
        rupeePath.reset()
        rupeePath.moveTo(rx + rw * 0.48f, ry)
        rupeePath.quadraticTo(rx + rw * 0.92f, ry + rh * 0.20f, rx + rw * 0.30f, ry + rh * 0.62f)
        rupeePath.lineTo(rx + rw * 0.85f, ry + rh)
        drawPath(path = rupeePath, color = WarmGoldAccent, style = Stroke(width = w * 0.032f, cap = StrokeCap.Round, join = StrokeJoin.Round))

        // Tiny display bars to right of ₹
        drawLine(color = WarmGoldAccent.copy(alpha = 0.75f), start = Offset(w * 0.54f, h * 0.33f), end = Offset(w * 0.71f, h * 0.33f), strokeWidth = h * 0.04f, cap = StrokeCap.Round)

        // Engraved 2x3 calculator keypad grid
        val cols = listOf(0.24f, 0.43f, 0.62f)
        val rows = listOf(0.49f, 0.62f)
        val keyW = w * 0.13f
        val keyH = h * 0.09f
        for (r in rows) {
            for (c in cols) {
                drawRoundRect(
                    color = InkDark.copy(alpha = 0.78f),
                    topLeft = Offset(w * c, h * r),
                    size = Size(keyW, keyH),
                    cornerRadius = CornerRadius(w * 0.025f, w * 0.025f)
                )
            }
        }
    }
}

/**
 * [Card 2] Silver Calculator: Stacked Silver Bullion bars & coin with engraved calculator grid.
 */
@Composable
fun SilverCalculatorIllustration(modifier: Modifier = Modifier) {
    val backBar = remember { Path() }
    ToolIconBadge(isSilver = true, modifier = modifier) {
        val w = size.width
        val h = size.height

        // Upper stacked silver bullion bar peeking behind
        backBar.reset()
        backBar.moveTo(w * 0.14f, h * 0.18f)
        backBar.lineTo(w * 0.60f, h * 0.18f)
        backBar.lineTo(w * 0.66f, h * 0.42f)
        backBar.lineTo(w * 0.08f, h * 0.42f)
        backBar.close()
        drawPath(
            path = backBar,
            brush = Brush.verticalGradient(listOf(CoolSilverAccent, CoolSilverDeep))
        )

        // Top-right metallic silver coin
        val coinCenter = Offset(w * 0.78f, h * 0.28f)
        drawCircle(color = CoolSilverDeep, radius = w * 0.17f, center = coinCenter)
        drawCircle(
            brush = Brush.linearGradient(listOf(Color.White, CoolSilverAccent, CoolSilverMid)),
            radius = w * 0.145f,
            center = coinCenter
        )
        drawCircle(
            color = InkDark.copy(alpha = 0.35f),
            radius = w * 0.095f,
            center = coinCenter,
            style = Stroke(width = w * 0.025f)
        )

        // Foreground wide silver bullion slab with engraved calculator grid
        drawRoundRect(
            color = CoolSilverDeep,
            topLeft = Offset(w * 0.10f, h * 0.43f),
            size = Size(w * 0.80f, h * 0.46f),
            cornerRadius = CornerRadius(w * 0.11f, w * 0.11f)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFF3F7FA), CoolSilverAccent, CoolSilverMid)),
            topLeft = Offset(w * 0.10f, h * 0.38f),
            size = Size(w * 0.80f, h * 0.45f),
            cornerRadius = CornerRadius(w * 0.11f, w * 0.11f)
        )

        // Engraved 3x2 silver calculator grid
        val cols = listOf(0.20f, 0.42f, 0.64f)
        val rows = listOf(0.46f, 0.63f)
        val keyW = w * 0.15f
        val keyH = h * 0.11f
        for (r in rows) {
            for (c in cols) {
                drawRoundRect(
                    color = Color(0xFF252B35),
                    topLeft = Offset(w * c, h * r),
                    size = Size(keyW, keyH),
                    cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
                )
            }
        }
    }
}

/**
 * [Card 3] Smart Planner: Calendar with coin jar/coin dropping into planning target rings.
 */
@Composable
fun PlannerCoinStackIllustration(modifier: Modifier = Modifier) {
    ToolIconBadge(isSilver = false, modifier = modifier) {
        val w = size.width
        val h = size.height

        // Mini calendar frame (left/upper)
        drawRoundRect(
            color = Color(0xFF14120E),
            topLeft = Offset(w * 0.08f, h * 0.18f),
            size = Size(w * 0.56f, h * 0.54f),
            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
        )
        drawRoundRect(
            color = WarmGoldAccent,
            topLeft = Offset(w * 0.08f, h * 0.18f),
            size = Size(w * 0.56f, h * 0.54f),
            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
            style = Stroke(width = w * 0.045f)
        )
        // Calendar top header strip & binding rings
        drawRoundRect(
            color = WarmGoldAccent,
            topLeft = Offset(w * 0.08f, h * 0.18f),
            size = Size(w * 0.56f, h * 0.16f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
        )
        drawLine(color = WarmGoldHighlight, start = Offset(w * 0.22f, h * 0.10f), end = Offset(w * 0.22f, h * 0.22f), strokeWidth = w * 0.055f, cap = StrokeCap.Round)
        drawLine(color = WarmGoldHighlight, start = Offset(w * 0.50f, h * 0.10f), end = Offset(w * 0.50f, h * 0.22f), strokeWidth = w * 0.055f, cap = StrokeCap.Round)

        // Calendar grid dots
        for (dx in listOf(0.20f, 0.36f, 0.52f)) {
            for (dy in listOf(0.46f, 0.60f)) {
                drawCircle(color = WarmGoldAccent.copy(alpha = 0.75f), radius = w * 0.035f, center = Offset(w * dx, h * dy))
            }
        }

        // Dynamic planning target rings + coin jar rim (bottom-right)
        val targetCenter = Offset(w * 0.68f, h * 0.68f)
        drawCircle(color = Color(0xFF191610), radius = w * 0.24f, center = targetCenter)
        drawCircle(color = WarmGoldAccent.copy(alpha = 0.45f), radius = w * 0.24f, center = targetCenter, style = Stroke(width = w * 0.04f))
        drawCircle(color = WarmGoldAccent, radius = w * 0.14f, center = targetCenter, style = Stroke(width = w * 0.04f))

        // Dropping gold coin above target
        val coinCenter = Offset(w * 0.74f, h * 0.32f)
        drawCircle(color = WarmGoldDeep, radius = w * 0.125f, center = coinCenter)
        drawCircle(
            brush = Brush.verticalGradient(listOf(WarmGoldHighlight, WarmGoldAccent)),
            radius = w * 0.105f,
            center = coinCenter
        )
        // Drop trail dashes
        drawLine(color = WarmGoldAccent.copy(alpha = 0.85f), start = Offset(w * 0.72f, h * 0.48f), end = Offset(w * 0.70f, h * 0.56f), strokeWidth = w * 0.04f, cap = StrokeCap.Round)
    }
}

/**
 * [Card 4] Best Deal Finder: Dual overlapping price tag labels with miniature balancing scale & star.
 */
@Composable
fun DealBalanceScaleIllustration(modifier: Modifier = Modifier) {
    val backTag = remember { Path() }
    val frontTag = remember { Path() }
    val starPath = remember { Path() }
    ToolIconBadge(isSilver = false, modifier = modifier) {
        val w = size.width
        val h = size.height

        // Back overlapping price tag (right)
        backTag.reset()
        backTag.moveTo(w * 0.44f, h * 0.20f)
        backTag.lineTo(w * 0.76f, h * 0.20f)
        backTag.lineTo(w * 0.90f, h * 0.36f)
        backTag.lineTo(w * 0.58f, h * 0.68f)
        backTag.lineTo(w * 0.36f, h * 0.46f)
        backTag.close()
        drawPath(path = backTag, color = Color(0xFF1C1913))
        drawPath(path = backTag, color = WarmGoldDeep, style = Stroke(width = w * 0.04f, join = StrokeJoin.Round))

        // Front overlapping price tag (left)
        frontTag.reset()
        frontTag.moveTo(w * 0.10f, h * 0.28f)
        frontTag.lineTo(w * 0.42f, h * 0.28f)
        frontTag.lineTo(w * 0.56f, h * 0.44f)
        frontTag.lineTo(w * 0.28f, h * 0.74f)
        frontTag.lineTo(w * 0.08f, h * 0.54f)
        frontTag.close()
        drawPath(path = frontTag, color = Color(0xFF2B261B))
        drawPath(path = frontTag, color = WarmGoldAccent, style = Stroke(width = w * 0.045f, join = StrokeJoin.Round))
        drawCircle(color = WarmGoldAccent, radius = w * 0.035f, center = Offset(w * 0.22f, h * 0.42f))

        // Miniature balancing scale foreground bottom
        drawLine(color = WarmGoldAccent, start = Offset(w * 0.50f, h * 0.52f), end = Offset(w * 0.50f, h * 0.88f), strokeWidth = w * 0.055f, cap = StrokeCap.Round)
        drawLine(color = WarmGoldHighlight, start = Offset(w * 0.34f, h * 0.88f), end = Offset(w * 0.66f, h * 0.88f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
        drawLine(color = WarmGoldAccent, start = Offset(w * 0.24f, h * 0.58f), end = Offset(w * 0.76f, h * 0.54f), strokeWidth = w * 0.05f, cap = StrokeCap.Round)
        drawArc(color = WarmGoldAccent, startAngle = 0f, sweepAngle = 180f, useCenter = true, topLeft = Offset(w * 0.14f, h * 0.62f), size = Size(w * 0.20f, h * 0.14f))
        drawArc(color = WarmGoldMid, startAngle = 0f, sweepAngle = 180f, useCenter = true, topLeft = Offset(w * 0.66f, h * 0.58f), size = Size(w * 0.20f, h * 0.14f))

        // Top-right star checkmark seal badge
        val sx = w * 0.80f
        val sy = h * 0.20f
        val sr = w * 0.14f
        starPath.reset()
        starPath.moveTo(sx, sy - sr)
        starPath.quadraticTo(sx, sy, sx + sr, sy)
        starPath.quadraticTo(sx, sy, sx, sy + sr)
        starPath.quadraticTo(sx, sy, sx - sr, sy)
        starPath.quadraticTo(sx, sy, sx, sy - sr)
        starPath.close()
        drawPath(path = starPath, color = WarmGoldAccent)
        // Mini checkmark accent beside/over star corner
        drawLine(
            color = InkDark,
            start = Offset(sx - sr * 0.34f, sy + sr * 0.05f),
            end = Offset(sx - sr * 0.05f, sy + sr * 0.36f),
            strokeWidth = w * 0.036f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = InkDark,
            start = Offset(sx - sr * 0.05f, sy + sr * 0.36f),
            end = Offset(sx + sr * 0.42f, sy - sr * 0.28f),
            strokeWidth = w * 0.036f,
            cap = StrokeCap.Round
        )
    }
}

/**
 * [Card 5] Verify My Bill: Official folded receipt with magnifying glass and verified checkmark badge.
 */
@Composable
fun VerifyBillReceiptIllustration(modifier: Modifier = Modifier) {
    val receiptPath = remember { Path() }
    val checkPath = remember { Path() }
    ToolIconBadge(isSilver = false, modifier = modifier) {
        val w = size.width
        val h = size.height

        // Folded receipt with serrated bottom edge
        receiptPath.reset()
        receiptPath.moveTo(w * 0.14f, h * 0.10f)
        receiptPath.lineTo(w * 0.56f, h * 0.10f)
        receiptPath.lineTo(w * 0.68f, h * 0.22f)
        receiptPath.lineTo(w * 0.68f, h * 0.84f)
        receiptPath.lineTo(w * 0.58f, h * 0.77f)
        receiptPath.lineTo(w * 0.49f, h * 0.84f)
        receiptPath.lineTo(w * 0.40f, h * 0.77f)
        receiptPath.lineTo(w * 0.31f, h * 0.84f)
        receiptPath.lineTo(w * 0.22f, h * 0.77f)
        receiptPath.lineTo(w * 0.14f, h * 0.84f)
        receiptPath.close()
        drawPath(path = receiptPath, color = Color(0xFF17140F))
        drawPath(path = receiptPath, color = WarmGoldAccent.copy(alpha = 0.85f), style = Stroke(width = w * 0.042f, join = StrokeJoin.Round))

        // Folded dog-ear corner
        drawLine(color = WarmGoldAccent, start = Offset(w * 0.56f, h * 0.10f), end = Offset(w * 0.56f, h * 0.22f), strokeWidth = w * 0.035f)
        drawLine(color = WarmGoldAccent, start = Offset(w * 0.56f, h * 0.22f), end = Offset(w * 0.68f, h * 0.22f), strokeWidth = w * 0.035f)

        // Receipt line items
        drawLine(color = WarmGoldAccent, start = Offset(w * 0.24f, h * 0.31f), end = Offset(w * 0.54f, h * 0.31f), strokeWidth = h * 0.055f, cap = StrokeCap.Round)
        drawLine(color = WarmGoldMid.copy(alpha = 0.75f), start = Offset(w * 0.24f, h * 0.45f), end = Offset(w * 0.48f, h * 0.45f), strokeWidth = h * 0.05f, cap = StrokeCap.Round)
        drawLine(color = WarmGoldMid.copy(alpha = 0.55f), start = Offset(w * 0.24f, h * 0.58f), end = Offset(w * 0.42f, h * 0.58f), strokeWidth = h * 0.05f, cap = StrokeCap.Round)

        // Magnifying glass + verified checkmark badge (bottom-right)
        val glassCenter = Offset(w * 0.66f, h * 0.62f)
        val radius = w * 0.20f
        drawLine(
            color = WarmGoldDeep,
            start = Offset(glassCenter.x + radius * 0.65f, glassCenter.y + radius * 0.65f),
            end = Offset(w * 0.92f, h * 0.90f),
            strokeWidth = w * 0.09f,
            cap = StrokeCap.Round
        )
        drawCircle(color = Color(0xFF191610), radius = radius, center = glassCenter)
        drawCircle(color = WarmGoldAccent, radius = radius, center = glassCenter, style = Stroke(width = w * 0.05f))

        // Crisp checkmark inside lens
        checkPath.reset()
        checkPath.moveTo(glassCenter.x - radius * 0.42f, glassCenter.y + radius * 0.04f)
        checkPath.lineTo(glassCenter.x - radius * 0.08f, glassCenter.y + radius * 0.38f)
        checkPath.lineTo(glassCenter.x + radius * 0.46f, glassCenter.y - radius * 0.32f)
        drawPath(path = checkPath, color = WarmGoldHighlight, style = Stroke(width = w * 0.055f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/**
 * [Card 6] Shagun Vault: Ornate traditional Indian jewellery chest / Shagun box with gold filigree & jewel lock.
 */
@Composable
fun ShagunVaultDoorIllustration(modifier: Modifier = Modifier) {
    val lidPath = remember { Path() }
    val jewelPath = remember { Path() }
    val sparklePath = remember { Path() }
    ToolIconBadge(isSilver = false, modifier = modifier) {
        val w = size.width
        val h = size.height

        // Ornate domed Shagun lid
        lidPath.reset()
        lidPath.moveTo(w * 0.14f, h * 0.42f)
        lidPath.quadraticTo(w * 0.18f, h * 0.20f, w * 0.50f, h * 0.20f)
        lidPath.quadraticTo(w * 0.82f, h * 0.20f, w * 0.86f, h * 0.42f)
        lidPath.close()
        drawPath(
            path = lidPath,
            brush = Brush.verticalGradient(listOf(WarmGoldHighlight, WarmGoldAccent, WarmGoldDeep))
        )

        // Lower ornate chest body
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF332917), Color(0xFF1D1810))),
            topLeft = Offset(w * 0.14f, h * 0.42f),
            size = Size(w * 0.72f, h * 0.42f),
            cornerRadius = CornerRadius(w * 0.09f, w * 0.09f)
        )
        drawRoundRect(
            color = WarmGoldAccent,
            topLeft = Offset(w * 0.14f, h * 0.42f),
            size = Size(w * 0.72f, h * 0.42f),
            cornerRadius = CornerRadius(w * 0.09f, w * 0.09f),
            style = Stroke(width = w * 0.048f)
        )

        // Gold filigree straps & corner studs
        drawLine(color = WarmGoldAccent.copy(alpha = 0.75f), start = Offset(w * 0.30f, h * 0.24f), end = Offset(w * 0.30f, h * 0.82f), strokeWidth = w * 0.04f)
        drawLine(color = WarmGoldAccent.copy(alpha = 0.75f), start = Offset(w * 0.70f, h * 0.24f), end = Offset(w * 0.70f, h * 0.82f), strokeWidth = w * 0.04f)

        // Central clasp + jewel diamond lock
        val cx = w * 0.50f
        val cy = h * 0.48f
        drawCircle(color = InkDark, radius = w * 0.14f, center = Offset(cx, cy))
        drawCircle(color = WarmGoldHighlight, radius = w * 0.14f, center = Offset(cx, cy), style = Stroke(width = w * 0.045f))
        jewelPath.reset()
        jewelPath.moveTo(cx, cy - w * 0.075f)
        jewelPath.lineTo(cx + w * 0.065f, cy)
        jewelPath.lineTo(cx, cy + w * 0.075f)
        jewelPath.lineTo(cx - w * 0.065f, cy)
        jewelPath.close()
        drawPath(path = jewelPath, color = WarmGoldAccent)

        // Top-right sparkle
        val sx = w * 0.84f
        val sy = h * 0.17f
        val sr = w * 0.10f
        sparklePath.reset()
        sparklePath.moveTo(sx, sy - sr)
        sparklePath.quadraticTo(sx, sy, sx + sr, sy)
        sparklePath.quadraticTo(sx, sy, sx, sy + sr)
        sparklePath.quadraticTo(sx, sy, sx - sr, sy)
        sparklePath.quadraticTo(sx, sy, sx, sy - sr)
        sparklePath.close()
        drawPath(path = sparklePath, color = WarmGoldHighlight)
    }
}

/**
 * [Card 7] Hallmark Guide: Triangular BIS Hallmark certification emblem with faceted diamond & certificate ribbon.
 */
@Composable
fun HallmarkLoupeIllustration(modifier: Modifier = Modifier) {
    val outerTri = remember { Path() }
    val diamond = remember { Path() }
    val leftRibbon = remember { Path() }
    val rightRibbon = remember { Path() }
    ToolIconBadge(isSilver = false, modifier = modifier) {
        val w = size.width
        val h = size.height

        // Certification ribbon tails below emblem
        leftRibbon.reset()
        leftRibbon.moveTo(w * 0.34f, h * 0.64f)
        leftRibbon.lineTo(w * 0.24f, h * 0.90f)
        leftRibbon.lineTo(w * 0.37f, h * 0.83f)
        leftRibbon.lineTo(w * 0.45f, h * 0.90f)
        leftRibbon.lineTo(w * 0.48f, h * 0.64f)
        leftRibbon.close()
        drawPath(path = leftRibbon, color = WarmGoldDeep)

        rightRibbon.reset()
        rightRibbon.moveTo(w * 0.52f, h * 0.64f)
        rightRibbon.lineTo(w * 0.55f, h * 0.90f)
        rightRibbon.lineTo(w * 0.63f, h * 0.83f)
        rightRibbon.lineTo(w * 0.76f, h * 0.90f)
        rightRibbon.lineTo(w * 0.66f, h * 0.64f)
        rightRibbon.close()
        drawPath(path = rightRibbon, color = WarmGoldMid)

        // Triangular BIS Hallmark crest
        outerTri.reset()
        outerTri.moveTo(w * 0.50f, h * 0.10f)
        outerTri.lineTo(w * 0.14f, h * 0.69f)
        outerTri.lineTo(w * 0.86f, h * 0.69f)
        outerTri.close()
        drawPath(path = outerTri, color = Color(0xFF191610))
        drawPath(
            path = outerTri,
            color = WarmGoldAccent,
            style = Stroke(width = w * 0.065f, join = StrokeJoin.Round)
        )

        // Faceted diamond inside triangle
        diamond.reset()
        diamond.moveTo(w * 0.40f, h * 0.35f)
        diamond.lineTo(w * 0.60f, h * 0.35f)
        diamond.lineTo(w * 0.67f, h * 0.45f)
        diamond.lineTo(w * 0.50f, h * 0.62f)
        diamond.lineTo(w * 0.33f, h * 0.45f)
        diamond.close()
        drawPath(
            path = diamond,
            brush = Brush.verticalGradient(listOf(WarmGoldHighlight, WarmGoldAccent))
        )
        drawLine(color = InkDark.copy(alpha = 0.35f), start = Offset(w * 0.33f, h * 0.45f), end = Offset(w * 0.67f, h * 0.45f), strokeWidth = w * 0.025f)
    }
}

/**
 * [Card 8] Alerts: Ringing notification bell with dynamic live rate pulse waves.
 */
@Composable
fun AlertsBellIllustration(modifier: Modifier = Modifier) {
    val bellPath = remember { Path() }
    ToolIconBadge(isSilver = false, modifier = modifier) {
        val w = size.width
        val h = size.height

        // Dynamic live-rate pulse waves on left & right
        drawArc(
            color = WarmGoldAccent.copy(alpha = 0.85f),
            startAngle = 140f,
            sweepAngle = 80f,
            useCenter = false,
            topLeft = Offset(w * 0.10f, h * 0.24f),
            size = Size(w * 0.28f, h * 0.44f),
            style = Stroke(width = w * 0.048f, cap = StrokeCap.Round)
        )
        drawArc(
            color = WarmGoldAccent.copy(alpha = 0.45f),
            startAngle = 145f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = Offset(w * 0.02f, h * 0.18f),
            size = Size(w * 0.30f, h * 0.56f),
            style = Stroke(width = w * 0.04f, cap = StrokeCap.Round)
        )
        drawArc(
            color = WarmGoldAccent.copy(alpha = 0.85f),
            startAngle = -40f,
            sweepAngle = 80f,
            useCenter = false,
            topLeft = Offset(w * 0.62f, h * 0.24f),
            size = Size(w * 0.28f, h * 0.44f),
            style = Stroke(width = w * 0.048f, cap = StrokeCap.Round)
        )
        drawArc(
            color = WarmGoldAccent.copy(alpha = 0.45f),
            startAngle = -35f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = Offset(w * 0.68f, h * 0.18f),
            size = Size(w * 0.30f, h * 0.56f),
            style = Stroke(width = w * 0.04f, cap = StrokeCap.Round)
        )

        // Clapper & top mount
        drawCircle(color = WarmGoldDeep, radius = w * 0.09f, center = Offset(w * 0.50f, h * 0.79f))
        drawCircle(color = WarmGoldHighlight, radius = w * 0.06f, center = Offset(w * 0.50f, h * 0.15f))

        // Ringing golden bell body
        bellPath.reset()
        bellPath.moveTo(w * 0.50f, h * 0.17f)
        bellPath.cubicTo(w * 0.32f, h * 0.17f, w * 0.27f, h * 0.38f, w * 0.25f, h * 0.58f)
        bellPath.lineTo(w * 0.19f, h * 0.72f)
        bellPath.lineTo(w * 0.81f, h * 0.72f)
        bellPath.lineTo(w * 0.75f, h * 0.58f)
        bellPath.cubicTo(w * 0.73f, h * 0.38f, w * 0.68f, h * 0.17f, w * 0.50f, h * 0.17f)
        bellPath.close()
        drawPath(
            path = bellPath,
            brush = Brush.verticalGradient(listOf(WarmGoldHighlight, WarmGoldAccent, WarmGoldDeep))
        )
    }
}

/**
 * [Card 9] Share Rates: Rate card document with outgoing curved share arrow & node network icon.
 */
@Composable
fun ShareRatesIllustration(modifier: Modifier = Modifier) {
    val arrowHead = remember { Path() }
    ToolIconBadge(isSilver = false, modifier = modifier) {
        val w = size.width
        val h = size.height

        // Rate card document on left
        drawRoundRect(
            color = Color(0xFF17140F),
            topLeft = Offset(w * 0.08f, h * 0.14f),
            size = Size(w * 0.52f, h * 0.72f),
            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
        )
        drawRoundRect(
            color = WarmGoldAccent.copy(alpha = 0.85f),
            topLeft = Offset(w * 0.08f, h * 0.14f),
            size = Size(w * 0.52f, h * 0.72f),
            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
            style = Stroke(width = w * 0.042f)
        )
        drawLine(color = WarmGoldHighlight, start = Offset(w * 0.18f, h * 0.32f), end = Offset(w * 0.48f, h * 0.32f), strokeWidth = h * 0.06f, cap = StrokeCap.Round)
        drawLine(color = WarmGoldMid.copy(alpha = 0.7f), start = Offset(w * 0.18f, h * 0.48f), end = Offset(w * 0.44f, h * 0.48f), strokeWidth = h * 0.055f, cap = StrokeCap.Round)
        drawLine(color = WarmGoldMid.copy(alpha = 0.55f), start = Offset(w * 0.18f, h * 0.64f), end = Offset(w * 0.38f, h * 0.64f), strokeWidth = h * 0.055f, cap = StrokeCap.Round)

        // Outgoing curved share arrow (top-right)
        drawArc(
            color = WarmGoldHighlight,
            startAngle = 200f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = Offset(w * 0.42f, h * 0.16f),
            size = Size(w * 0.40f, h * 0.34f),
            style = Stroke(width = w * 0.06f, cap = StrokeCap.Round)
        )
        arrowHead.reset()
        arrowHead.moveTo(w * 0.88f, h * 0.22f)
        arrowHead.lineTo(w * 0.70f, h * 0.12f)
        arrowHead.lineTo(w * 0.73f, h * 0.33f)
        arrowHead.close()
        drawPath(path = arrowHead, color = WarmGoldHighlight)

        // Connected 3-node network emblem (bottom-right)
        val nLeft = Offset(w * 0.58f, h * 0.68f)
        val nTop = Offset(w * 0.82f, h * 0.54f)
        val nBottom = Offset(w * 0.82f, h * 0.82f)
        drawLine(color = WarmGoldAccent, start = nLeft, end = nTop, strokeWidth = w * 0.045f, cap = StrokeCap.Round)
        drawLine(color = WarmGoldAccent, start = nLeft, end = nBottom, strokeWidth = w * 0.045f, cap = StrokeCap.Round)
        drawCircle(color = WarmGoldAccent, radius = w * 0.075f, center = nLeft)
        drawCircle(color = WarmGoldHighlight, radius = w * 0.075f, center = nTop)
        drawCircle(color = WarmGoldMid, radius = w * 0.075f, center = nBottom)
    }
}

/**
 * [Card 10] Hear Rates: Audio speaker with 3 dynamic sound equalizer wave bars emitting live rates.
 */
@Composable
fun HearRatesSpeakerIllustration(modifier: Modifier = Modifier) {
    val conePath = remember { Path() }
    ToolIconBadge(isSilver = false, modifier = modifier) {
        val w = size.width
        val h = size.height

        // Audio speaker cabinet + horn cone
        drawRoundRect(
            color = WarmGoldMid,
            topLeft = Offset(w * 0.10f, h * 0.35f),
            size = Size(w * 0.17f, h * 0.30f),
            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
        )
        conePath.reset()
        conePath.moveTo(w * 0.25f, h * 0.35f)
        conePath.lineTo(w * 0.48f, h * 0.18f)
        conePath.lineTo(w * 0.48f, h * 0.82f)
        conePath.lineTo(w * 0.25f, h * 0.65f)
        conePath.close()
        drawPath(
            path = conePath,
            brush = Brush.verticalGradient(listOf(WarmGoldHighlight, WarmGoldAccent, WarmGoldDeep))
        )

        // 3 dynamic sound equalizer wave bars
        drawLine(
            color = WarmGoldHighlight,
            start = Offset(w * 0.60f, h * 0.34f),
            end = Offset(w * 0.60f, h * 0.66f),
            strokeWidth = w * 0.068f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = WarmGoldAccent,
            start = Offset(w * 0.73f, h * 0.22f),
            end = Offset(w * 0.73f, h * 0.78f),
            strokeWidth = w * 0.068f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = WarmGoldMid,
            start = Offset(w * 0.86f, h * 0.30f),
            end = Offset(w * 0.86f, h * 0.70f),
            strokeWidth = w * 0.068f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun WeightConverterIllustration(modifier: Modifier = Modifier) {
    val trapezoid = remember { Path() }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Gold bullion trapezoid weight block
        trapezoid.reset()
        trapezoid.moveTo(w * 0.22f, h * 0.38f)
        trapezoid.lineTo(w * 0.66f, h * 0.38f)
        trapezoid.lineTo(w * 0.76f, h * 0.84f)
        trapezoid.lineTo(w * 0.12f, h * 0.84f)
        trapezoid.close()
        drawPath(
            path = trapezoid,
            brush = Brush.verticalGradient(listOf(GoldBright, GoldDeep))
        )
        // Top handle ring
        drawCircle(
            color = GoldMid,
            radius = w * 0.12f,
            center = Offset(w * 0.44f, h * 0.26f),
            style = Stroke(width = w * 0.06f)
        )
        // Companion silver bar beside it
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(SilverBright, SilverDeep)),
            topLeft = Offset(w * 0.62f, h * 0.52f),
            size = Size(w * 0.28f, h * 0.32f),
            cornerRadius = CornerRadius(w * 0.07f, w * 0.07f)
        )
    }
}

@Composable
fun PurityConverterIllustration(modifier: Modifier = Modifier) {
    val diamond = remember { Path() }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Outer dark-navy hexagon/gem glow
        drawCircle(
            color = NavyMid,
            radius = w * 0.40f,
            center = Offset(w * 0.50f, h * 0.50f)
        )
        // Faceted gold diamond prism
        diamond.reset()
        diamond.moveTo(w * 0.26f, h * 0.24f)
        diamond.lineTo(w * 0.74f, h * 0.24f)
        diamond.lineTo(w * 0.88f, h * 0.44f)
        diamond.lineTo(w * 0.50f, h * 0.84f)
        diamond.lineTo(w * 0.12f, h * 0.44f)
        diamond.close()
        drawPath(
            path = diamond,
            brush = Brush.verticalGradient(listOf(GoldBright, GoldDeep))
        )
        drawLine(color = InkDark.copy(alpha = 0.24f), start = Offset(w * 0.12f, h * 0.44f), end = Offset(w * 0.88f, h * 0.44f), strokeWidth = w * 0.03f)
        drawLine(color = InkDark.copy(alpha = 0.20f), start = Offset(w * 0.36f, h * 0.24f), end = Offset(w * 0.50f, h * 0.84f), strokeWidth = w * 0.025f)
        drawLine(color = InkDark.copy(alpha = 0.20f), start = Offset(w * 0.64f, h * 0.24f), end = Offset(w * 0.50f, h * 0.84f), strokeWidth = w * 0.025f)
    }
}

@Composable
fun OldGoldExchangeIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val center = Offset(w * 0.50f, h * 0.50f)

        // Exchange cycle arcs (Emerald top, Gold bottom)
        drawArc(
            color = EmeraldBright,
            startAngle = 200f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(w * 0.10f, h * 0.10f),
            size = Size(w * 0.80f, h * 0.80f),
            style = Stroke(width = w * 0.075f, cap = StrokeCap.Round)
        )
        drawArc(
            color = GoldMid,
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(w * 0.10f, h * 0.10f),
            size = Size(w * 0.80f, h * 0.80f),
            style = Stroke(width = w * 0.075f, cap = StrokeCap.Round)
        )
        // Center gold coin
        drawCircle(color = GoldDeep, radius = w * 0.22f, center = center)
        drawCircle(
            brush = Brush.verticalGradient(listOf(GoldBright, GoldMid)),
            radius = w * 0.19f,
            center = center
        )
    }
}

@Composable
fun RateScaleTableIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        drawRoundRect(
            brush = Brush.verticalGradient(listOf(NavyMid, NavyDark)),
            topLeft = Offset(w * 0.10f, h * 0.14f),
            size = Size(w * 0.80f, h * 0.72f),
            cornerRadius = CornerRadius(w * 0.13f, w * 0.13f)
        )
        drawRoundRect(
            color = SilverMid.copy(alpha = 0.35f),
            topLeft = Offset(w * 0.10f, h * 0.14f),
            size = Size(w * 0.80f, h * 0.72f),
            cornerRadius = CornerRadius(w * 0.13f, w * 0.13f),
            style = Stroke(width = w * 0.03f)
        )
        // Stepped unit rate bars
        drawLine(color = GoldBright, start = Offset(w * 0.22f, h * 0.33f), end = Offset(w * 0.44f, h * 0.33f), strokeWidth = h * 0.08f, cap = StrokeCap.Round)
        drawLine(color = GoldMid, start = Offset(w * 0.22f, h * 0.51f), end = Offset(w * 0.60f, h * 0.51f), strokeWidth = h * 0.08f, cap = StrokeCap.Round)
        drawLine(color = SilverBright, start = Offset(w * 0.22f, h * 0.69f), end = Offset(w * 0.76f, h * 0.69f), strokeWidth = h * 0.08f, cap = StrokeCap.Round)
    }
}
