package com.goldsilver.livecalc.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val GoldHighlight = Color(0xFFFFE58F)
private val GoldBrightTop = Color(0xFFFFE082)
private val GoldWarm = Color(0xFFF5C84C)
private val GoldRich = Color(0xFFD4AF37)
private val GoldSideBevel = Color(0xFFB2891E)

private val SilverTop = Color(0xFFF5F7FA)
private val SilverMid = Color(0xFFCFD8E3)
private val SilverBottom = Color(0xFF9AA5B1)
private val SilverBevel = Color(0xFF6B7582)

private val DarkCutout = Color(0xFF16181C)

private fun DrawScope.drawRupeeGlyph(
    topLeft: Offset,
    width: Float,
    height: Float,
    color: Color,
    strokeWidth: Float
) {
    val path = Path().apply {
        moveTo(topLeft.x + width * 0.44f, topLeft.y)
        quadraticTo(
            topLeft.x + width * 0.92f,
            topLeft.y + height * 0.20f,
            topLeft.x + width * 0.26f,
            topLeft.y + height * 0.60f
        )
        lineTo(topLeft.x + width * 0.86f, topLeft.y + height)
    }
    drawLine(
        color = color,
        start = topLeft,
        end = Offset(topLeft.x + width, topLeft.y),
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round
    )
    drawLine(
        color = color,
        start = Offset(topLeft.x, topLeft.y + height * 0.36f),
        end = Offset(topLeft.x + width, topLeft.y + height * 0.36f),
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round
    )
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawFourPointSparkle(
    center: Offset,
    radius: Float,
    color: Color
) {
    val sparkle = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x, center.y, center.x + radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + radius)
        quadraticTo(center.x, center.y, center.x - radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - radius)
        close()
    }
    drawPath(path = sparkle, color = color)
}

/**
 * 1. Gold Calculator: 3D trapezoidal gold bullion ingot with bevel, ₹ stamp, and 4-dot mini keypad badge.
 */
@Composable
fun GoldCalculatorIcon(modifier: Modifier = Modifier) {
    val topFace = remember { Path() }
    val sideBevel = remember { Path() }
    Canvas(modifier = modifier.size(30.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 1.8.dp.toPx()

        // Side & bottom 3D bevel
        sideBevel.reset()
        sideBevel.moveTo(w * 0.13f, h * 0.24f)
        sideBevel.lineTo(w * 0.85f, h * 0.24f)
        sideBevel.lineTo(w * 0.93f, h * 0.78f)
        sideBevel.lineTo(w * 0.07f, h * 0.78f)
        sideBevel.close()
        drawPath(path = sideBevel, color = GoldSideBevel)

        // Top trapezoidal gold bullion face
        topFace.reset()
        topFace.moveTo(w * 0.17f, h * 0.12f)
        topFace.lineTo(w * 0.81f, h * 0.12f)
        topFace.lineTo(w * 0.89f, h * 0.66f)
        topFace.lineTo(w * 0.09f, h * 0.66f)
        topFace.close()
        drawPath(
            path = topFace,
            brush = Brush.linearGradient(
                colors = listOf(GoldBrightTop, GoldRich),
                start = Offset(0f, 0f),
                end = Offset(w, h * 0.7f)
            )
        )
        drawPath(
            path = topFace,
            color = GoldHighlight.copy(alpha = 0.55f),
            style = Stroke(width = stroke * 0.45f, join = StrokeJoin.Round)
        )

        // Crisp engraved ₹ symbol on upper-left ingot face
        drawRupeeGlyph(
            topLeft = Offset(w * 0.26f, h * 0.23f),
            width = w * 0.16f,
            height = h * 0.24f,
            color = DarkCutout,
            strokeWidth = stroke * 0.78f
        )

        // Dark mini calculator keypad badge in bottom-right with 4 gold dots
        val badgeLeft = w * 0.50f
        val badgeTop = h * 0.48f
        val badgeSize = w * 0.44f
        drawRoundRect(
            color = DarkCutout,
            topLeft = Offset(badgeLeft, badgeTop),
            size = Size(badgeSize, badgeSize),
            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
        )
        drawRoundRect(
            color = GoldBrightTop,
            topLeft = Offset(badgeLeft, badgeTop),
            size = Size(badgeSize, badgeSize),
            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
            style = Stroke(width = stroke * 0.82f)
        )
        val dotRadius = w * 0.048f
        for (dx in listOf(0.64f, 0.80f)) {
            for (dy in listOf(0.62f, 0.78f)) {
                drawCircle(
                    color = GoldWarm,
                    radius = dotRadius,
                    center = Offset(w * dx, h * dy)
                )
            }
        }
    }
}

/**
 * 2. Silver Calculator: 3D trapezoidal silver bullion bar with overlapping coin and mini keypad badge.
 */
@Composable
fun SilverCalculatorIcon(modifier: Modifier = Modifier) {
    val barTop = remember { Path() }
    val barSide = remember { Path() }
    Canvas(modifier = modifier.size(30.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 1.8.dp.toPx()

        // 3D side bevel
        barSide.reset()
        barSide.moveTo(w * 0.15f, h * 0.22f)
        barSide.lineTo(w * 0.85f, h * 0.22f)
        barSide.lineTo(w * 0.93f, h * 0.68f)
        barSide.lineTo(w * 0.07f, h * 0.68f)
        barSide.close()
        drawPath(path = barSide, color = SilverBevel)

        // Top silver bullion trapezoid
        barTop.reset()
        barTop.moveTo(w * 0.19f, h * 0.10f)
        barTop.lineTo(w * 0.81f, h * 0.10f)
        barTop.lineTo(w * 0.89f, h * 0.56f)
        barTop.lineTo(w * 0.11f, h * 0.56f)
        barTop.close()
        drawPath(
            path = barTop,
            brush = Brush.linearGradient(
                colors = listOf(SilverTop, SilverBottom),
                start = Offset(0f, 0f),
                end = Offset(w, h * 0.6f)
            )
        )
        drawLine(
            color = Color.White.copy(alpha = 0.7f),
            start = Offset(w * 0.28f, h * 0.24f),
            end = Offset(w * 0.68f, h * 0.24f),
            strokeWidth = stroke * 0.55f,
            cap = StrokeCap.Round
        )

        // Silver coin overlapping bottom-left
        val coinCenter = Offset(w * 0.27f, h * 0.72f)
        val coinRadius = w * 0.21f
        drawCircle(color = SilverBevel, radius = coinRadius, center = coinCenter)
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(SilverTop, SilverBottom),
                start = Offset(coinCenter.x - coinRadius, coinCenter.y - coinRadius),
                end = Offset(coinCenter.x + coinRadius, coinCenter.y + coinRadius)
            ),
            radius = coinRadius * 0.88f,
            center = coinCenter
        )
        drawCircle(
            color = DarkCutout.copy(alpha = 0.45f),
            radius = coinRadius * 0.54f,
            center = coinCenter,
            style = Stroke(width = stroke * 0.6f)
        )

        // Dark mini calculator badge bottom-right with 4 silver dots
        val badgeLeft = w * 0.52f
        val badgeTop = h * 0.50f
        val badgeSize = w * 0.42f
        drawRoundRect(
            color = DarkCutout,
            topLeft = Offset(badgeLeft, badgeTop),
            size = Size(badgeSize, badgeSize),
            cornerRadius = CornerRadius(w * 0.09f, w * 0.09f)
        )
        drawRoundRect(
            color = SilverTop,
            topLeft = Offset(badgeLeft, badgeTop),
            size = Size(badgeSize, badgeSize),
            cornerRadius = CornerRadius(w * 0.09f, w * 0.09f),
            style = Stroke(width = stroke * 0.8f)
        )
        val dotRadius = w * 0.044f
        for (dx in listOf(0.65f, 0.81f)) {
            for (dy in listOf(0.63f, 0.79f)) {
                drawCircle(
                    color = SilverMid,
                    radius = dotRadius,
                    center = Offset(w * dx, h * dy)
                )
            }
        }
    }
}

/**
 * 3. Smart Planner: Gold-bordered calendar card with top rings, coin-target emblem, and growth arrow.
 */
@Composable
fun SmartPlannerIcon(modifier: Modifier = Modifier) {
    val arrowPath = remember { Path() }
    Canvas(modifier = modifier.size(30.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 1.8.dp.toPx()

        // Calendar frame
        drawRoundRect(
            color = DarkCutout,
            topLeft = Offset(w * 0.12f, h * 0.18f),
            size = Size(w * 0.76f, h * 0.72f),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
        )
        drawRoundRect(
            color = GoldRich,
            topLeft = Offset(w * 0.12f, h * 0.18f),
            size = Size(w * 0.76f, h * 0.72f),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
            style = Stroke(width = stroke, join = StrokeJoin.Round)
        )
        // Top header bar
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(GoldBrightTop, GoldRich),
                start = Offset(w * 0.12f, h * 0.18f),
                end = Offset(w * 0.88f, h * 0.36f)
            ),
            topLeft = Offset(w * 0.12f, h * 0.18f),
            size = Size(w * 0.76f, h * 0.18f),
            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
        )
        // Top calendar rings
        drawLine(
            color = GoldBrightTop,
            start = Offset(w * 0.32f, h * 0.08f),
            end = Offset(w * 0.32f, h * 0.24f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = GoldBrightTop,
            start = Offset(w * 0.68f, h * 0.08f),
            end = Offset(w * 0.68f, h * 0.24f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )

        // Circular coin-target emblem in center
        val targetCenter = Offset(w * 0.48f, h * 0.62f)
        drawCircle(
            color = GoldRich.copy(alpha = 0.85f),
            radius = w * 0.18f,
            center = targetCenter,
            style = Stroke(width = stroke * 0.82f)
        )
        drawCircle(
            brush = Brush.linearGradient(listOf(GoldBrightTop, GoldRich)),
            radius = w * 0.085f,
            center = targetCenter
        )

        // Small upward growth arrow emerging top-right
        arrowPath.reset()
        arrowPath.moveTo(w * 0.54f, h * 0.70f)
        arrowPath.lineTo(w * 0.82f, h * 0.44f)
        drawPath(
            path = arrowPath,
            color = GoldBrightTop,
            style = Stroke(width = stroke * 0.9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawLine(
            color = GoldBrightTop,
            start = Offset(w * 0.68f, h * 0.44f),
            end = Offset(w * 0.82f, h * 0.44f),
            strokeWidth = stroke * 0.9f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = GoldBrightTop,
            start = Offset(w * 0.82f, h * 0.58f),
            end = Offset(w * 0.82f, h * 0.44f),
            strokeWidth = stroke * 0.9f,
            cap = StrokeCap.Round
        )
    }
}

/**
 * 4. Best Deal Finder: Overlapping angled price tags with miniature balance/star emblem in center.
 */
@Composable
fun BestDealFinderIcon(modifier: Modifier = Modifier) {
    val backTag = remember { Path() }
    val frontTag = remember { Path() }
    Canvas(modifier = modifier.size(30.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 1.8.dp.toPx()

        // Back angled tag (dark gold outline)
        backTag.reset()
        backTag.moveTo(w * 0.42f, h * 0.12f)
        backTag.lineTo(w * 0.80f, h * 0.12f)
        backTag.lineTo(w * 0.92f, h * 0.30f)
        backTag.lineTo(w * 0.60f, h * 0.72f)
        backTag.lineTo(w * 0.34f, h * 0.46f)
        backTag.close()
        drawPath(path = backTag, color = DarkCutout)
        drawPath(
            path = backTag,
            color = GoldSideBevel,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Front angled tag (filled warm gold gradient)
        frontTag.reset()
        frontTag.moveTo(w * 0.10f, h * 0.28f)
        frontTag.lineTo(w * 0.48f, h * 0.28f)
        frontTag.lineTo(w * 0.66f, h * 0.50f)
        frontTag.lineTo(w * 0.34f, h * 0.88f)
        frontTag.lineTo(w * 0.08f, h * 0.60f)
        frontTag.close()
        drawPath(
            path = frontTag,
            brush = Brush.linearGradient(
                colors = listOf(GoldBrightTop, GoldRich),
                start = Offset(w * 0.1f, h * 0.28f),
                end = Offset(w * 0.66f, h * 0.88f)
            )
        )
        drawCircle(color = DarkCutout, radius = w * 0.045f, center = Offset(w * 0.22f, h * 0.44f))

        // Miniature balance scale in tag center + winning star
        drawLine(
            color = DarkCutout,
            start = Offset(w * 0.28f, h * 0.60f),
            end = Offset(w * 0.48f, h * 0.56f),
            strokeWidth = stroke * 0.85f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = DarkCutout,
            start = Offset(w * 0.38f, h * 0.58f),
            end = Offset(w * 0.38f, h * 0.74f),
            strokeWidth = stroke * 0.85f,
            cap = StrokeCap.Round
        )
        drawFourPointSparkle(
            center = Offset(w * 0.72f, h * 0.34f),
            radius = w * 0.115f,
            color = GoldBrightTop
        )
    }
}

/**
 * 5. Verify My Bill: Serrated-bottom receipt with ₹ mark, lines, and overlapping magnifying glass checkmark.
 */
@Composable
fun VerifyMyBillIcon(modifier: Modifier = Modifier) {
    val receipt = remember { Path() }
    val check = remember { Path() }
    Canvas(modifier = modifier.size(30.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 1.8.dp.toPx()

        // Serrated-bottom receipt
        receipt.reset()
        receipt.moveTo(w * 0.12f, h * 0.10f)
        receipt.lineTo(w * 0.68f, h * 0.10f)
        receipt.lineTo(w * 0.68f, h * 0.86f)
        receipt.lineTo(w * 0.58f, h * 0.78f)
        receipt.lineTo(w * 0.49f, h * 0.86f)
        receipt.lineTo(w * 0.40f, h * 0.78f)
        receipt.lineTo(w * 0.31f, h * 0.86f)
        receipt.lineTo(w * 0.22f, h * 0.78f)
        receipt.lineTo(w * 0.12f, h * 0.86f)
        receipt.close()
        drawPath(path = receipt, color = DarkCutout)
        drawPath(
            path = receipt,
            color = GoldRich,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // ₹ mark at top-left
        drawRupeeGlyph(
            topLeft = Offset(w * 0.22f, h * 0.22f),
            width = w * 0.16f,
            height = h * 0.20f,
            color = GoldBrightTop,
            strokeWidth = stroke * 0.75f
        )

        // Horizontal invoice text lines
        drawLine(
            color = GoldRich.copy(alpha = 0.85f),
            start = Offset(w * 0.44f, h * 0.31f),
            end = Offset(w * 0.58f, h * 0.31f),
            strokeWidth = stroke * 0.8f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = GoldRich.copy(alpha = 0.72f),
            start = Offset(w * 0.22f, h * 0.53f),
            end = Offset(w * 0.54f, h * 0.53f),
            strokeWidth = stroke * 0.75f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = GoldRich.copy(alpha = 0.52f),
            start = Offset(w * 0.22f, h * 0.66f),
            end = Offset(w * 0.44f, h * 0.66f),
            strokeWidth = stroke * 0.75f,
            cap = StrokeCap.Round
        )

        // Overlapping circular magnifying glass with bright checkmark in bottom-right
        val center = Offset(w * 0.67f, h * 0.64f)
        val radius = w * 0.22f
        drawLine(
            color = GoldSideBevel,
            start = Offset(center.x + radius * 0.68f, center.y + radius * 0.68f),
            end = Offset(w * 0.94f, h * 0.92f),
            strokeWidth = stroke * 1.15f,
            cap = StrokeCap.Round
        )
        drawCircle(color = DarkCutout, radius = radius, center = center)
        drawCircle(
            color = GoldBrightTop,
            radius = radius,
            center = center,
            style = Stroke(width = stroke * 0.95f)
        )

        check.reset()
        check.moveTo(center.x - radius * 0.42f, center.y + radius * 0.04f)
        check.lineTo(center.x - radius * 0.08f, center.y + radius * 0.36f)
        check.lineTo(center.x + radius * 0.46f, center.y - radius * 0.32f)
        drawPath(
            path = check,
            color = GoldBrightTop,
            style = Stroke(width = stroke * 0.9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * 6. Shagun Vault: Ornate curved-lid Indian treasure/jewellery box with diamond clasp & corner sparkles.
 */
@Composable
fun ShagunVaultIcon(modifier: Modifier = Modifier) {
    val lidPath = remember { Path() }
    val clasp = remember { Path() }
    Canvas(modifier = modifier.size(30.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 1.8.dp.toPx()

        // Curved lid filled with metallic gold gradient
        lidPath.reset()
        lidPath.moveTo(w * 0.14f, h * 0.44f)
        lidPath.quadraticTo(w * 0.18f, h * 0.20f, w * 0.50f, h * 0.20f)
        lidPath.quadraticTo(w * 0.82f, h * 0.20f, w * 0.86f, h * 0.44f)
        lidPath.close()
        drawPath(
            path = lidPath,
            brush = Brush.linearGradient(
                colors = listOf(GoldBrightTop, GoldRich),
                start = Offset(w * 0.14f, h * 0.20f),
                end = Offset(w * 0.86f, h * 0.44f)
            )
        )

        // Ornate box body
        drawRoundRect(
            color = DarkCutout,
            topLeft = Offset(w * 0.14f, h * 0.44f),
            size = Size(w * 0.72f, h * 0.42f),
            cornerRadius = CornerRadius(w * 0.09f, w * 0.09f)
        )
        drawRoundRect(
            color = GoldRich,
            topLeft = Offset(w * 0.14f, h * 0.44f),
            size = Size(w * 0.72f, h * 0.42f),
            cornerRadius = CornerRadius(w * 0.09f, w * 0.09f),
            style = Stroke(width = stroke, join = StrokeJoin.Round)
        )

        // Gold vertical trim bands
        drawLine(
            color = GoldSideBevel,
            start = Offset(w * 0.31f, h * 0.23f),
            end = Offset(w * 0.31f, h * 0.84f),
            strokeWidth = stroke * 0.8f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = GoldSideBevel,
            start = Offset(w * 0.69f, h * 0.23f),
            end = Offset(w * 0.69f, h * 0.84f),
            strokeWidth = stroke * 0.8f,
            cap = StrokeCap.Round
        )

        // Central diamond-shaped clasp lock
        val cx = w * 0.50f
        val cy = h * 0.48f
        val r = w * 0.12f
        clasp.reset()
        clasp.moveTo(cx, cy - r)
        clasp.lineTo(cx + r * 0.9f, cy)
        clasp.lineTo(cx, cy + r)
        clasp.lineTo(cx - r * 0.9f, cy)
        clasp.close()
        drawPath(path = clasp, color = DarkCutout)
        drawPath(
            path = clasp,
            color = GoldBrightTop,
            style = Stroke(width = stroke * 0.85f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Two small 4-point sparkles at the top corners
        drawFourPointSparkle(Offset(w * 0.15f, h * 0.16f), w * 0.09f, GoldBrightTop)
        drawFourPointSparkle(Offset(w * 0.85f, h * 0.16f), w * 0.09f, GoldBrightTop)
    }
}

/**
 * 7. Hallmark Guide: Classic BIS triangular hallmark emblem with faceted diamond & ribbon below.
 */
@Composable
fun HallmarkGuideIcon(modifier: Modifier = Modifier) {
    val triangle = remember { Path() }
    val diamond = remember { Path() }
    val leftRibbon = remember { Path() }
    val rightRibbon = remember { Path() }
    Canvas(modifier = modifier.size(30.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 1.8.dp.toPx()

        // Certification ribbon tails below triangle
        leftRibbon.reset()
        leftRibbon.moveTo(w * 0.34f, h * 0.66f)
        leftRibbon.lineTo(w * 0.24f, h * 0.92f)
        leftRibbon.lineTo(w * 0.37f, h * 0.85f)
        leftRibbon.lineTo(w * 0.46f, h * 0.92f)
        leftRibbon.lineTo(w * 0.49f, h * 0.66f)
        leftRibbon.close()
        drawPath(path = leftRibbon, color = GoldSideBevel)

        rightRibbon.reset()
        rightRibbon.moveTo(w * 0.51f, h * 0.66f)
        rightRibbon.lineTo(w * 0.54f, h * 0.92f)
        rightRibbon.lineTo(w * 0.63f, h * 0.85f)
        rightRibbon.lineTo(w * 0.76f, h * 0.92f)
        rightRibbon.lineTo(w * 0.66f, h * 0.66f)
        rightRibbon.close()
        drawPath(path = rightRibbon, color = GoldRich)

        // Classic BIS triangular emblem
        triangle.reset()
        triangle.moveTo(w * 0.50f, h * 0.10f)
        triangle.lineTo(w * 0.14f, h * 0.70f)
        triangle.lineTo(w * 0.86f, h * 0.70f)
        triangle.close()
        drawPath(path = triangle, color = DarkCutout)
        drawPath(
            path = triangle,
            color = GoldRich,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Faceted diamond inside the triangle
        diamond.reset()
        diamond.moveTo(w * 0.40f, h * 0.37f)
        diamond.lineTo(w * 0.60f, h * 0.37f)
        diamond.lineTo(w * 0.68f, h * 0.47f)
        diamond.lineTo(w * 0.50f, h * 0.64f)
        diamond.lineTo(w * 0.32f, h * 0.47f)
        diamond.close()
        drawPath(
            path = diamond,
            brush = Brush.linearGradient(listOf(GoldBrightTop, GoldRich))
        )
        drawLine(
            color = DarkCutout.copy(alpha = 0.45f),
            start = Offset(w * 0.32f, h * 0.47f),
            end = Offset(w * 0.68f, h * 0.47f),
            strokeWidth = stroke * 0.55f,
            cap = StrokeCap.Round
        )
    }
}

/**
 * 8. Alerts: Filled-gradient gold notification bell with clapper & upper-left/right live-rate pulse arcs.
 */
@Composable
fun AlertsIcon(modifier: Modifier = Modifier) {
    val bell = remember { Path() }
    Canvas(modifier = modifier.size(30.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 1.8.dp.toPx()

        // Two curved live-rate pulse arcs on upper-left & upper-right
        drawArc(
            color = GoldBrightTop,
            startAngle = 140f,
            sweepAngle = 72f,
            useCenter = false,
            topLeft = Offset(w * 0.08f, h * 0.18f),
            size = Size(w * 0.30f, h * 0.42f),
            style = Stroke(width = stroke * 0.9f, cap = StrokeCap.Round)
        )
        drawArc(
            color = GoldBrightTop,
            startAngle = -32f,
            sweepAngle = 72f,
            useCenter = false,
            topLeft = Offset(w * 0.62f, h * 0.18f),
            size = Size(w * 0.30f, h * 0.42f),
            style = Stroke(width = stroke * 0.9f, cap = StrokeCap.Round)
        )

        // Clapper & top loop
        drawCircle(color = GoldSideBevel, radius = w * 0.095f, center = Offset(w * 0.50f, h * 0.81f))
        drawCircle(color = GoldBrightTop, radius = w * 0.06f, center = Offset(w * 0.50f, h * 0.14f))

        // Filled-gradient gold bell body
        bell.reset()
        bell.moveTo(w * 0.50f, h * 0.16f)
        bell.cubicTo(w * 0.31f, h * 0.16f, w * 0.25f, h * 0.38f, w * 0.24f, h * 0.58f)
        bell.lineTo(w * 0.18f, h * 0.72f)
        bell.lineTo(w * 0.82f, h * 0.72f)
        bell.lineTo(w * 0.76f, h * 0.58f)
        bell.cubicTo(w * 0.75f, h * 0.38f, w * 0.69f, h * 0.16f, w * 0.50f, h * 0.16f)
        bell.close()
        drawPath(
            path = bell,
            brush = Brush.linearGradient(
                colors = listOf(GoldBrightTop, GoldRich, GoldSideBevel),
                start = Offset(w * 0.2f, h * 0.16f),
                end = Offset(w * 0.8f, h * 0.72f)
            )
        )
    }
}

/**
 * 9. Share Rates: Mini live-rate card with ₹ symbol and 2 rate lines, paired with bold curved share arrow.
 */
@Composable
fun ShareRatesIcon(modifier: Modifier = Modifier) {
    val arrowHead = remember { Path() }
    Canvas(modifier = modifier.size(30.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 1.8.dp.toPx()

        // Mini live-rate card
        drawRoundRect(
            color = DarkCutout,
            topLeft = Offset(w * 0.08f, h * 0.14f),
            size = Size(w * 0.56f, h * 0.72f),
            cornerRadius = CornerRadius(w * 0.11f, w * 0.11f)
        )
        drawRoundRect(
            color = GoldRich,
            topLeft = Offset(w * 0.08f, h * 0.14f),
            size = Size(w * 0.56f, h * 0.72f),
            cornerRadius = CornerRadius(w * 0.11f, w * 0.11f),
            style = Stroke(width = stroke, join = StrokeJoin.Round)
        )

        // ₹ symbol
        drawRupeeGlyph(
            topLeft = Offset(w * 0.18f, h * 0.26f),
            width = w * 0.15f,
            height = h * 0.18f,
            color = GoldBrightTop,
            strokeWidth = stroke * 0.78f
        )

        // Two rate lines
        drawLine(
            color = GoldBrightTop,
            start = Offset(w * 0.18f, h * 0.56f),
            end = Offset(w * 0.52f, h * 0.56f),
            strokeWidth = stroke * 0.85f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = GoldRich.copy(alpha = 0.72f),
            start = Offset(w * 0.18f, h * 0.70f),
            end = Offset(w * 0.44f, h * 0.70f),
            strokeWidth = stroke * 0.75f,
            cap = StrokeCap.Round
        )

        // Bold curved share arrow emerging from right side
        drawArc(
            color = GoldBrightTop,
            startAngle = 195f,
            sweepAngle = 115f,
            useCenter = false,
            topLeft = Offset(w * 0.46f, h * 0.28f),
            size = Size(w * 0.42f, h * 0.44f),
            style = Stroke(width = stroke * 1.1f, cap = StrokeCap.Round)
        )
        arrowHead.reset()
        arrowHead.moveTo(w * 0.94f, h * 0.34f)
        arrowHead.lineTo(w * 0.74f, h * 0.20f)
        arrowHead.lineTo(w * 0.76f, h * 0.46f)
        arrowHead.close()
        drawPath(path = arrowHead, color = GoldBrightTop)
    }
}

/**
 * 10. Hear Rates: Filled-gradient gold speaker cone paired with 3 vertical rounded equalizer bars.
 */
@Composable
fun HearRatesIcon(modifier: Modifier = Modifier) {
    val cone = remember { Path() }
    Canvas(modifier = modifier.size(30.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 1.8.dp.toPx()

        // Speaker cabinet + cone
        drawRoundRect(
            color = GoldSideBevel,
            topLeft = Offset(w * 0.08f, h * 0.35f),
            size = Size(w * 0.17f, h * 0.30f),
            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
        )
        cone.reset()
        cone.moveTo(w * 0.23f, h * 0.35f)
        cone.lineTo(w * 0.48f, h * 0.16f)
        cone.lineTo(w * 0.48f, h * 0.84f)
        cone.lineTo(w * 0.23f, h * 0.65f)
        cone.close()
        drawPath(
            path = cone,
            brush = Brush.linearGradient(
                colors = listOf(GoldBrightTop, GoldRich, GoldSideBevel),
                start = Offset(w * 0.23f, h * 0.16f),
                end = Offset(w * 0.48f, h * 0.84f)
            )
        )

        // Three vertical rounded equalizer bars of varying heights
        drawLine(
            color = GoldBrightTop,
            start = Offset(w * 0.62f, h * 0.36f),
            end = Offset(w * 0.62f, h * 0.64f),
            strokeWidth = stroke * 1.15f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = GoldWarm,
            start = Offset(w * 0.76f, h * 0.20f),
            end = Offset(w * 0.76f, h * 0.80f),
            strokeWidth = stroke * 1.15f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = GoldRich,
            start = Offset(w * 0.90f, h * 0.30f),
            end = Offset(w * 0.90f, h * 0.70f),
            strokeWidth = stroke * 1.15f,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Quick Converter 1: Classic beveled gold/brass calibration weight with top lifting knob & "10g" mark.
 */
@Composable
fun WeightConverterIcon(
    modifier: Modifier = Modifier,
    iconSize: Dp = 28.dp
) {
    val body = remember { Path() }
    val bottomBevel = remember { Path() }
    Canvas(modifier = modifier.size(iconSize)) {
        val w = size.width
        val h = size.height
        val stroke = 1.6.dp.toPx()

        // Top lifting knob & neck
        drawRoundRect(
            color = GoldSideBevel,
            topLeft = Offset(w * 0.41f, h * 0.23f),
            size = Size(w * 0.18f, h * 0.14f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(GoldBrightTop, GoldRich),
                start = Offset(w * 0.38f, h * 0.06f),
                end = Offset(w * 0.62f, h * 0.28f)
            ),
            radius = w * 0.115f,
            center = Offset(w * 0.50f, h * 0.17f)
        )

        // Bottom depth bevel
        bottomBevel.reset()
        bottomBevel.moveTo(w * 0.24f, h * 0.42f)
        bottomBevel.lineTo(w * 0.76f, h * 0.42f)
        bottomBevel.lineTo(w * 0.90f, h * 0.90f)
        bottomBevel.lineTo(w * 0.10f, h * 0.90f)
        bottomBevel.close()
        drawPath(path = bottomBevel, color = GoldSideBevel)

        // Main calibration weight trapezoid
        body.reset()
        body.moveTo(w * 0.27f, h * 0.34f)
        body.lineTo(w * 0.73f, h * 0.34f)
        body.lineTo(w * 0.86f, h * 0.83f)
        body.lineTo(w * 0.14f, h * 0.83f)
        body.close()
        drawPath(
            path = body,
            brush = Brush.linearGradient(
                colors = listOf(GoldBrightTop, GoldRich),
                start = Offset(w * 0.20f, h * 0.34f),
                end = Offset(w * 0.84f, h * 0.86f)
            )
        )

        // Engraved "10g" mark & underline
        val glyphStroke = stroke * 0.65f
        // "1"
        drawLine(
            color = DarkCutout,
            start = Offset(w * 0.35f, h * 0.50f),
            end = Offset(w * 0.35f, h * 0.67f),
            strokeWidth = glyphStroke,
            cap = StrokeCap.Round
        )
        // "0"
        drawOval(
            color = DarkCutout,
            topLeft = Offset(w * 0.42f, h * 0.50f),
            size = Size(w * 0.12f, h * 0.17f),
            style = Stroke(width = glyphStroke)
        )
        // "g" loop + descender
        drawCircle(
            color = DarkCutout,
            radius = w * 0.048f,
            center = Offset(w * 0.64f, h * 0.56f),
            style = Stroke(width = glyphStroke)
        )
        drawLine(
            color = DarkCutout,
            start = Offset(w * 0.688f, h * 0.53f),
            end = Offset(w * 0.688f, h * 0.69f),
            strokeWidth = glyphStroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = DarkCutout.copy(alpha = 0.65f),
            start = Offset(w * 0.32f, h * 0.73f),
            end = Offset(w * 0.68f, h * 0.73f),
            strokeWidth = stroke * 0.5f,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Quick Converter 2: Multi-faceted diamond/gemstone with internal facet lines & sparkle star.
 */
@Composable
fun PurityConverterIcon(
    modifier: Modifier = Modifier,
    iconSize: Dp = 28.dp
) {
    val gem = remember { Path() }
    Canvas(modifier = modifier.size(iconSize)) {
        val w = size.width
        val h = size.height
        val stroke = 1.5.dp.toPx()

        // Outer multi-faceted diamond polygon
        gem.reset()
        gem.moveTo(w * 0.25f, h * 0.22f)
        gem.lineTo(w * 0.71f, h * 0.22f)
        gem.lineTo(w * 0.88f, h * 0.44f)
        gem.lineTo(w * 0.48f, h * 0.88f)
        gem.lineTo(w * 0.08f, h * 0.44f)
        gem.close()
        drawPath(
            path = gem,
            brush = Brush.linearGradient(
                colors = listOf(GoldBrightTop, GoldRich),
                start = Offset(w * 0.10f, h * 0.20f),
                end = Offset(w * 0.86f, h * 0.86f)
            )
        )
        drawPath(
            path = gem,
            color = GoldHighlight.copy(alpha = 0.6f),
            style = Stroke(width = stroke * 0.5f, join = StrokeJoin.Round)
        )

        // Crisp internal crown & pavilion facet lines
        val facetColor = DarkCutout.copy(alpha = 0.45f)
        val facetStroke = stroke * 0.68f
        drawLine(color = facetColor, start = Offset(w * 0.08f, h * 0.44f), end = Offset(w * 0.88f, h * 0.44f), strokeWidth = facetStroke)
        drawLine(color = facetColor, start = Offset(w * 0.25f, h * 0.22f), end = Offset(w * 0.36f, h * 0.44f), strokeWidth = facetStroke)
        drawLine(color = facetColor, start = Offset(w * 0.71f, h * 0.22f), end = Offset(w * 0.60f, h * 0.44f), strokeWidth = facetStroke)
        drawLine(color = facetColor, start = Offset(w * 0.36f, h * 0.44f), end = Offset(w * 0.48f, h * 0.88f), strokeWidth = facetStroke)
        drawLine(color = facetColor, start = Offset(w * 0.60f, h * 0.44f), end = Offset(w * 0.48f, h * 0.88f), strokeWidth = facetStroke)

        // Small warm-gold sparkle star at top-right
        drawFourPointSparkle(
            center = Offset(w * 0.84f, h * 0.18f),
            radius = w * 0.115f,
            color = GoldHighlight
        )
    }
}

/**
 * Quick Converter 3: Dual curved circular exchange arrows surrounding a glowing gold coin.
 */
@Composable
fun OldGoldExchangeIcon(
    modifier: Modifier = Modifier,
    iconSize: Dp = 28.dp
) {
    val topArrow = remember { Path() }
    val bottomArrow = remember { Path() }
    Canvas(modifier = modifier.size(iconSize)) {
        val w = size.width
        val h = size.height
        val stroke = 1.8.dp.toPx()
        val center = Offset(w * 0.50f, h * 0.50f)

        // Subtle outer glow & glowing center gold coin
        drawCircle(
            color = GoldBrightTop.copy(alpha = 0.16f),
            radius = w * 0.29f,
            center = center
        )
        drawCircle(color = GoldSideBevel, radius = w * 0.20f, center = center)
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(GoldBrightTop, GoldRich),
                start = Offset(center.x - w * 0.18f, center.y - h * 0.18f),
                end = Offset(center.x + w * 0.18f, center.y + h * 0.18f)
            ),
            radius = w * 0.175f,
            center = center
        )
        drawCircle(
            color = DarkCutout.copy(alpha = 0.35f),
            radius = w * 0.105f,
            center = center,
            style = Stroke(width = stroke * 0.5f)
        )

        // Top curved exchange arrow
        drawArc(
            brush = Brush.linearGradient(listOf(GoldBrightTop, GoldRich)),
            startAngle = 205f,
            sweepAngle = 122f,
            useCenter = false,
            topLeft = Offset(w * 0.11f, h * 0.11f),
            size = Size(w * 0.78f, h * 0.78f),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        topArrow.reset()
        topArrow.moveTo(w * 0.87f, h * 0.34f)
        topArrow.lineTo(w * 0.86f, h * 0.17f)
        topArrow.lineTo(w * 0.70f, h * 0.25f)
        topArrow.close()
        drawPath(path = topArrow, color = GoldRich)

        // Bottom curved exchange arrow
        drawArc(
            brush = Brush.linearGradient(listOf(GoldRich, GoldBrightTop)),
            startAngle = 25f,
            sweepAngle = 122f,
            useCenter = false,
            topLeft = Offset(w * 0.11f, h * 0.11f),
            size = Size(w * 0.78f, h * 0.78f),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        bottomArrow.reset()
        bottomArrow.moveTo(w * 0.13f, h * 0.66f)
        bottomArrow.lineTo(w * 0.14f, h * 0.83f)
        bottomArrow.lineTo(w * 0.30f, h * 0.75f)
        bottomArrow.close()
        drawPath(path = bottomArrow, color = GoldBrightTop)
    }
}

/**
 * Quick Converter 4: Sleek measurement scale bar with tick marks and a "₹" rate indicator tag.
 */
@Composable
fun UnitRateScaleIcon(
    modifier: Modifier = Modifier,
    iconSize: Dp = 28.dp
) {
    Canvas(modifier = modifier.size(iconSize)) {
        val w = size.width
        val h = size.height
        val stroke = 1.6.dp.toPx()

        // Horizontal measurement scale bar along bottom
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(GoldBrightTop, GoldRich),
                start = Offset(w * 0.08f, h * 0.56f),
                end = Offset(w * 0.92f, h * 0.88f)
            ),
            topLeft = Offset(w * 0.08f, h * 0.56f),
            size = Size(w * 0.84f, h * 0.30f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
        )

        // Crisp ruler tick marks along top edge of scale bar
        val tickXs = listOf(0.20f, 0.35f, 0.50f, 0.65f, 0.80f)
        tickXs.forEachIndexed { idx, xFrac ->
            val tickBottom = if (idx % 2 == 0) h * 0.72f else h * 0.67f
            drawLine(
                color = DarkCutout,
                start = Offset(w * xFrac, h * 0.56f),
                end = Offset(w * xFrac, tickBottom),
                strokeWidth = stroke * 0.72f,
                cap = StrokeCap.Round
            )
        }

        // Rate indicator pointer stem + "₹" tag at upper-right
        drawLine(
            color = GoldRich,
            start = Offset(w * 0.65f, h * 0.44f),
            end = Offset(w * 0.65f, h * 0.56f),
            strokeWidth = stroke * 0.85f,
            cap = StrokeCap.Round
        )
        drawRoundRect(
            color = DarkCutout,
            topLeft = Offset(w * 0.44f, h * 0.10f),
            size = Size(w * 0.42f, h * 0.36f),
            cornerRadius = CornerRadius(w * 0.09f, w * 0.09f)
        )
        drawRoundRect(
            brush = Brush.linearGradient(listOf(GoldBrightTop, GoldRich)),
            topLeft = Offset(w * 0.44f, h * 0.10f),
            size = Size(w * 0.42f, h * 0.36f),
            cornerRadius = CornerRadius(w * 0.09f, w * 0.09f),
            style = Stroke(width = stroke * 0.85f)
        )
        drawRupeeGlyph(
            topLeft = Offset(w * 0.57f, h * 0.17f),
            width = w * 0.16f,
            height = h * 0.22f,
            color = GoldBrightTop,
            strokeWidth = stroke * 0.75f
        )
    }
}

/**
 * 11. Loan Estimator: Gold bullion/coin stack above an institutional bank pillar base with ₹ badge.
 */
@Composable
fun LoanEstimatorIcon(modifier: Modifier = Modifier) {
    val pediment = remember { Path() }
    Canvas(modifier = modifier.size(30.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 1.7.dp.toPx()

        // Institutional bank vault plinth & 3 columns (lower half)
        drawRoundRect(
            color = GoldSideBevel,
            topLeft = Offset(w * 0.10f, h * 0.80f),
            size = Size(w * 0.72f, h * 0.11f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
        for (colX in listOf(0.18f, 0.40f, 0.62f)) {
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(GoldBrightTop, GoldRich)),
                topLeft = Offset(w * colX, h * 0.54f),
                size = Size(w * 0.11f, h * 0.25f),
                cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
            )
        }
        // Triangular pediment roof supporting the bullion stack
        pediment.reset()
        pediment.moveTo(w * 0.46f, h * 0.36f)
        pediment.lineTo(w * 0.10f, h * 0.52f)
        pediment.lineTo(w * 0.82f, h * 0.52f)
        pediment.close()
        drawPath(
            path = pediment,
            brush = Brush.linearGradient(listOf(GoldBrightTop, GoldRich))
        )

        // Stacked gold bullion / coin wafers resting above roof
        drawRoundRect(
            color = GoldSideBevel,
            topLeft = Offset(w * 0.22f, h * 0.24f),
            size = Size(w * 0.48f, h * 0.10f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
        drawRoundRect(
            brush = Brush.linearGradient(listOf(GoldBrightTop, GoldRich)),
            topLeft = Offset(w * 0.25f, h * 0.12f),
            size = Size(w * 0.42f, h * 0.10f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )

        // Warm gold circular ₹ badge in bottom-right corner
        val badgeCenter = Offset(w * 0.78f, h * 0.72f)
        val badgeRadius = w * 0.20f
        drawCircle(color = DarkCutout, radius = badgeRadius, center = badgeCenter)
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(GoldBrightTop, GoldRich),
                start = Offset(badgeCenter.x - badgeRadius, badgeCenter.y - badgeRadius),
                end = Offset(badgeCenter.x + badgeRadius, badgeCenter.y + badgeRadius)
            ),
            radius = badgeRadius * 0.88f,
            center = badgeCenter
        )
        drawRupeeGlyph(
            topLeft = Offset(badgeCenter.x - w * 0.068f, badgeCenter.y - h * 0.092f),
            width = w * 0.135f,
            height = h * 0.185f,
            color = DarkCutout,
            strokeWidth = stroke * 0.72f
        )
    }
}

/**
 * 12. Jewellery EMI: Sleek metallic gold calendar grid with top rings and overlapping circular ₹ coin badge.
 */
@Composable
fun JewelleryEmiIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(30.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 1.8.dp.toPx()

        // Main calendar frame (borderless 30dp icon matching SmartPlannerIcon & LoanEstimatorIcon)
        drawRoundRect(
            color = DarkCutout,
            topLeft = Offset(w * 0.10f, h * 0.19f),
            size = Size(w * 0.68f, h * 0.68f),
            cornerRadius = CornerRadius(w * 0.13f, w * 0.13f)
        )
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(GoldBrightTop, GoldRich),
                start = Offset(w * 0.10f, h * 0.19f),
                end = Offset(w * 0.78f, h * 0.87f)
            ),
            topLeft = Offset(w * 0.10f, h * 0.19f),
            size = Size(w * 0.68f, h * 0.68f),
            cornerRadius = CornerRadius(w * 0.13f, w * 0.13f),
            style = Stroke(width = stroke, join = StrokeJoin.Round)
        )

        // Calendar header bar
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(GoldBrightTop, GoldRich),
                start = Offset(w * 0.10f, h * 0.19f),
                end = Offset(w * 0.78f, h * 0.36f)
            ),
            topLeft = Offset(w * 0.10f, h * 0.19f),
            size = Size(w * 0.68f, h * 0.17f),
            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
        )

        // Top calendar binding rings
        for (ringX in listOf(0.28f, 0.58f)) {
            drawLine(
                color = GoldBrightTop,
                start = Offset(w * ringX, h * 0.09f),
                end = Offset(w * ringX, h * 0.24f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }

        // Sleek 2x2 calendar date grid cells (avoiding bottom-right badge overlap cleanly)
        val cellSize = w * 0.11f
        val cellRadius = CornerRadius(w * 0.03f, w * 0.03f)
        val cellPositions = listOf(
            Offset(w * 0.22f, h * 0.45f),
            Offset(w * 0.44f, h * 0.45f),
            Offset(w * 0.22f, h * 0.63f)
        )
        cellPositions.forEach { pos ->
            drawRoundRect(
                color = GoldBrightTop.copy(alpha = 0.90f),
                topLeft = pos,
                size = Size(cellSize, cellSize),
                cornerRadius = cellRadius
            )
        }

        // Circular ₹ coin badge overlapping bottom-right
        val coinCenter = Offset(w * 0.73f, h * 0.72f)
        val coinRadius = w * 0.22f
        drawCircle(
            color = DarkCutout,
            radius = coinRadius + stroke * 0.45f,
            center = coinCenter
        )
        drawCircle(
            color = GoldSideBevel,
            radius = coinRadius,
            center = coinCenter
        )
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(GoldBrightTop, GoldRich),
                start = Offset(coinCenter.x - coinRadius, coinCenter.y - coinRadius),
                end = Offset(coinCenter.x + coinRadius, coinCenter.y + coinRadius)
            ),
            radius = coinRadius * 0.88f,
            center = coinCenter
        )
        drawRupeeGlyph(
            topLeft = Offset(coinCenter.x - w * 0.072f, coinCenter.y - h * 0.098f),
            width = w * 0.145f,
            height = h * 0.195f,
            color = DarkCutout,
            strokeWidth = stroke * 0.75f
        )
    }
}

/**
 * 13. Physical vs. Digital Gold: High-fill beveled physical gold bullion bar on the left,
 * bold comparison swap arrows in the center, and digital coin/chip node on the right.
 */
@Composable
fun PhysicalVsDigitalGoldIcon(modifier: Modifier = Modifier) {
    val ingotTop = remember { Path() }
    val ingotSide = remember { Path() }
    Canvas(modifier = modifier.size(30.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 1.85.dp.toPx()

        // Left: Full-height 3D beveled physical gold bullion bar (fills 0.05..0.38 X, 0.11..0.89 Y)
        ingotTop.reset()
        ingotTop.moveTo(w * 0.09f, h * 0.11f)
        ingotTop.lineTo(w * 0.34f, h * 0.11f)
        ingotTop.lineTo(w * 0.38f, h * 0.77f)
        ingotTop.lineTo(w * 0.05f, h * 0.77f)
        ingotTop.close()

        ingotSide.reset()
        ingotSide.moveTo(w * 0.05f, h * 0.77f)
        ingotSide.lineTo(w * 0.38f, h * 0.77f)
        ingotSide.lineTo(w * 0.36f, h * 0.89f)
        ingotSide.lineTo(w * 0.07f, h * 0.89f)
        ingotSide.close()

        drawPath(path = ingotSide, color = GoldSideBevel)
        drawPath(
            path = ingotTop,
            brush = Brush.linearGradient(
                colors = listOf(GoldHighlight, GoldWarm, GoldRich),
                start = Offset(w * 0.05f, h * 0.11f),
                end = Offset(w * 0.38f, h * 0.77f)
            )
        )
        drawPath(
            path = ingotTop,
            color = GoldHighlight.copy(alpha = 0.55f),
            style = Stroke(width = stroke * 0.40f, join = StrokeJoin.Round)
        )
        // Crisp dark hallmark stamp lines on physical ingot face
        drawLine(
            color = DarkCutout,
            start = Offset(w * 0.14f, h * 0.36f),
            end = Offset(w * 0.29f, h * 0.36f),
            strokeWidth = stroke * 0.82f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = DarkCutout,
            start = Offset(w * 0.14f, h * 0.51f),
            end = Offset(w * 0.29f, h * 0.51f),
            strokeWidth = stroke * 0.82f,
            cap = StrokeCap.Round
        )

        // Center: Bold opposing exchange/comparison arrows (0.41..0.54 X)
        drawLine(
            color = GoldHighlight,
            start = Offset(w * 0.41f, h * 0.40f),
            end = Offset(w * 0.53f, h * 0.40f),
            strokeWidth = stroke * 0.75f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = GoldHighlight,
            start = Offset(w * 0.485f, h * 0.33f),
            end = Offset(w * 0.535f, h * 0.40f),
            strokeWidth = stroke * 0.75f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = GoldRich,
            start = Offset(w * 0.415f, h * 0.60f),
            end = Offset(w * 0.54f, h * 0.60f),
            strokeWidth = stroke * 0.75f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = GoldRich,
            start = Offset(w * 0.415f, h * 0.60f),
            end = Offset(w * 0.465f, h * 0.67f),
            strokeWidth = stroke * 0.75f,
            cap = StrokeCap.Round
        )

        // Right: Bold digital gold coin & microchip node (0.56..0.96 X, 0.11..0.89 Y)
        val nodeCenter = Offset(w * 0.76f, h * 0.50f)
        val outerR = w * 0.205f
        val pinStroke = stroke * 0.82f

        // Vertical circuit pins + node pads reaching 0.12..0.88 Y to match full bullion height
        drawLine(
            color = GoldBrightTop,
            start = Offset(nodeCenter.x, h * 0.14f),
            end = Offset(nodeCenter.x, nodeCenter.y - outerR + stroke * 0.2f),
            strokeWidth = pinStroke,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = GoldHighlight,
            radius = w * 0.042f,
            center = Offset(nodeCenter.x, h * 0.13f)
        )
        drawLine(
            color = GoldRich,
            start = Offset(nodeCenter.x, nodeCenter.y + outerR - stroke * 0.2f),
            end = Offset(nodeCenter.x, h * 0.86f),
            strokeWidth = pinStroke,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = GoldRich,
            radius = w * 0.042f,
            center = Offset(nodeCenter.x, h * 0.87f)
        )

        // Main outer digital coin body + subtle bevel
        drawCircle(
            color = GoldSideBevel,
            radius = outerR,
            center = Offset(nodeCenter.x, nodeCenter.y + h * 0.025f)
        )
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(GoldHighlight, GoldWarm, GoldRich),
                start = Offset(nodeCenter.x - outerR, nodeCenter.y - outerR),
                end = Offset(nodeCenter.x + outerR, nodeCenter.y + outerR)
            ),
            radius = outerR,
            center = nodeCenter
        )
        drawCircle(
            color = DarkCutout,
            radius = outerR * 0.58f,
            center = nodeCenter
        )
        // Microchip center core inside dark ring
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(GoldHighlight, GoldWarm),
                start = Offset(nodeCenter.x - w * 0.06f, nodeCenter.y - h * 0.06f),
                end = Offset(nodeCenter.x + w * 0.06f, nodeCenter.y + h * 0.06f)
            ),
            topLeft = Offset(nodeCenter.x - w * 0.062f, nodeCenter.y - h * 0.062f),
            size = Size(w * 0.124f, h * 0.124f),
            cornerRadius = CornerRadius(w * 0.025f, w * 0.025f)
        )
    }
}

/**
 * 14. Gold Goals: Concentric gold target rings with upward milestone flag & sparkle star.
 */
@Composable
fun GoldGoalsIcon(modifier: Modifier = Modifier) {
    val flagShape = remember { Path() }
    Canvas(modifier = modifier.size(30.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 1.85.dp.toPx()
        val center = Offset(w * 0.44f, h * 0.56f)

        // Outer target ring
        drawCircle(
            color = DarkCutout,
            radius = w * 0.34f,
            center = center
        )
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(GoldHighlight, GoldRich),
                start = Offset(w * 0.10f, h * 0.22f),
                end = Offset(w * 0.78f, h * 0.90f)
            ),
            radius = w * 0.34f,
            center = center,
            style = Stroke(width = stroke)
        )
        // Inner ring
        drawCircle(
            color = GoldWarm,
            radius = w * 0.19f,
            center = center,
            style = Stroke(width = stroke * 0.85f)
        )
        // Center gold dot
        drawCircle(
            brush = Brush.linearGradient(listOf(GoldHighlight, GoldRich)),
            radius = w * 0.085f,
            center = center
        )

        // Goal milestone mast + pennant rising toward top-right
        val mastBase = center
        val mastTop = Offset(w * 0.72f, h * 0.14f)
        drawLine(
            color = GoldHighlight,
            start = mastBase,
            end = mastTop,
            strokeWidth = stroke * 0.95f,
            cap = StrokeCap.Round
        )
        flagShape.reset()
        flagShape.moveTo(mastTop.x, mastTop.y)
        flagShape.lineTo(w * 0.94f, h * 0.22f)
        flagShape.lineTo(mastTop.x, h * 0.34f)
        flagShape.close()
        drawPath(
            path = flagShape,
            brush = Brush.linearGradient(listOf(GoldHighlight, GoldWarm))
        )

        drawFourPointSparkle(
            center = Offset(w * 0.20f, h * 0.20f),
            radius = w * 0.085f,
            color = GoldHighlight
        )
    }
}

/**
 * Jeweller Schemes: instalment calendar with a gold coin completing the last cell.
 */
@Composable
fun JewellerSchemesIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(30.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 1.85.dp.toPx()
        val gold = Brush.linearGradient(listOf(GoldHighlight, GoldRich))
        val cardTopLeft = Offset(w * 0.10f, h * 0.18f)
        val cardSize = Size(w * 0.70f, h * 0.66f)
        val corner = CornerRadius(w * 0.09f, w * 0.09f)

        drawRoundRect(color = DarkCutout, topLeft = cardTopLeft, size = cardSize, cornerRadius = corner)
        drawRoundRect(
            brush = gold,
            topLeft = cardTopLeft,
            size = cardSize,
            cornerRadius = corner,
            style = Stroke(width = stroke)
        )
        drawLine(
            color = GoldWarm,
            start = Offset(w * 0.10f, h * 0.37f),
            end = Offset(w * 0.80f, h * 0.37f),
            strokeWidth = stroke * 0.85f
        )
        listOf(0.28f, 0.62f).forEach { x ->
            drawLine(
                color = GoldHighlight,
                start = Offset(w * x, h * 0.10f),
                end = Offset(w * x, h * 0.25f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
        listOf(0.26f to 0.51f, 0.45f to 0.51f, 0.64f to 0.51f, 0.26f to 0.69f, 0.45f to 0.69f).forEach { (x, y) ->
            drawCircle(color = GoldWarm, radius = w * 0.042f, center = Offset(w * x, h * y))
        }
        val coin = Offset(w * 0.76f, h * 0.76f)
        drawCircle(color = DarkCutout, radius = w * 0.22f, center = coin)
        drawCircle(brush = gold, radius = w * 0.17f, center = coin)
    }
}

/**
 * 15. Ring & Bangle Size: Calibrated jewel ring circle with precision top ruler tick bar.
 */
@Composable
fun RingBangleSizeIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(30.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 1.85.dp.toPx()

        // Top caliper / mm ruler bar
        drawRoundRect(
            color = DarkCutout,
            topLeft = Offset(w * 0.08f, h * 0.11f),
            size = Size(w * 0.84f, h * 0.20f),
            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
        )
        drawRoundRect(
            brush = Brush.linearGradient(listOf(GoldHighlight, GoldRich)),
            topLeft = Offset(w * 0.08f, h * 0.11f),
            size = Size(w * 0.84f, h * 0.20f),
            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
            style = Stroke(width = stroke * 0.78f)
        )
        val ticks = listOf(0.22f, 0.36f, 0.50f, 0.64f, 0.78f)
        ticks.forEachIndexed { idx, frac ->
            val len = if (idx % 2 == 0) h * 0.29f else h * 0.23f
            drawLine(
                color = GoldHighlight,
                start = Offset(w * frac, h * 0.12f),
                end = Offset(w * frac, len),
                strokeWidth = stroke * 0.68f,
                cap = StrokeCap.Round
            )
        }

        // Real-size gold ring band centered below ruler
        val ringCenter = Offset(w * 0.50f, h * 0.63f)
        val outerR = w * 0.27f
        drawCircle(
            color = GoldSideBevel,
            radius = outerR,
            center = Offset(ringCenter.x, ringCenter.y + h * 0.025f),
            style = Stroke(width = stroke * 1.35f)
        )
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(GoldHighlight, GoldWarm, GoldRich),
                start = Offset(ringCenter.x - outerR, ringCenter.y - outerR),
                end = Offset(ringCenter.x + outerR, ringCenter.y + outerR)
            ),
            radius = outerR,
            center = ringCenter,
            style = Stroke(width = stroke * 1.25f)
        )
        // Crosshair ticks inside ring
        drawLine(
            color = GoldRich.copy(alpha = 0.75f),
            start = Offset(ringCenter.x - outerR * 0.55f, ringCenter.y),
            end = Offset(ringCenter.x + outerR * 0.55f, ringCenter.y),
            strokeWidth = stroke * 0.55f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = GoldRich.copy(alpha = 0.75f),
            start = Offset(ringCenter.x, ringCenter.y - outerR * 0.55f),
            end = Offset(ringCenter.x, ringCenter.y + outerR * 0.55f),
            strokeWidth = stroke * 0.55f,
            cap = StrokeCap.Round
        )
    }
}
