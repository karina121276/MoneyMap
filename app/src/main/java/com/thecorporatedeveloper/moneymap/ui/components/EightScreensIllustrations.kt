package com.thecorporatedeveloper.moneymap.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Clean, iOS-inspired top header bar shared across secondary redesigned screens.
 */
@Composable
fun RedesignedScreenTopBar(
    title: String,
    onBack: () -> Unit,
    backTestTag: String = "screen_back_button",
    titleTestTag: String? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Surface(color = RedesignPalette.screenCanvas()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag(backTestTag)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = RedesignPalette.primaryInk()
                )
            }
            Text(
                text = title,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = RedesignPalette.primaryInk(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp)
                    .let { if (titleTestTag != null) it.testTag(titleTestTag) else it }
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                content = actions
            )
        }
    }
}

/**
 * Splash Screen hero illustration: clipboard with checkmarks, coin stack, blue wallet,
 * rising bar chart, curved emerald growth arrow, and lush botanical leaves.
 */
@Composable
fun SplashHeroIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(width = 230.dp, height = 164.dp)) {
        val w = size.width
        val h = size.height

        // Soft floor shadow
        drawOval(
            color = Color(0xFF93C5FD).copy(alpha = 0.25f),
            topLeft = Offset(w * 0.10f, h * 0.80f),
            size = Size(w * 0.80f, h * 0.16f)
        )

        // Left botanical leaves
        val leftLeaf1 = Path().apply {
            moveTo(w * 0.24f, h * 0.80f)
            quadraticTo(w * 0.02f, h * 0.62f, w * 0.06f, h * 0.42f)
            quadraticTo(w * 0.22f, h * 0.48f, w * 0.27f, h * 0.78f)
            close()
        }
        drawPath(leftLeaf1, Brush.verticalGradient(listOf(Color(0xFF4ADE80), Color(0xFF16A34A))))

        val leftLeaf2 = Path().apply {
            moveTo(w * 0.28f, h * 0.84f)
            quadraticTo(w * 0.08f, h * 0.82f, w * 0.06f, h * 0.68f)
            quadraticTo(w * 0.19f, h * 0.66f, w * 0.30f, h * 0.82f)
            close()
        }
        drawPath(leftLeaf2, Brush.verticalGradient(listOf(Color(0xFF86EFAC), Color(0xFF22C55E))))

        // Right botanical leaf
        val rightLeaf = Path().apply {
            moveTo(w * 0.76f, h * 0.82f)
            quadraticTo(w * 0.96f, h * 0.66f, w * 0.94f, h * 0.44f)
            quadraticTo(w * 0.80f, h * 0.50f, w * 0.73f, h * 0.80f)
            close()
        }
        drawPath(rightLeaf, Brush.verticalGradient(listOf(Color(0xFF4ADE80), Color(0xFF15803D))))

        // Growth bar chart on right
        val barColors = listOf(
            listOf(Color(0xFF93C5FD), Color(0xFF3B82F6)),
            listOf(Color(0xFF818CF8), Color(0xFF4F46E5)),
            listOf(Color(0xFF60A5FA), Color(0xFF2563EB))
        )
        val barHeights = listOf(0.24f, 0.36f, 0.46f)
        barHeights.forEachIndexed { idx, bh ->
            val bx = w * (0.56f + idx * 0.09f)
            val by = h * (0.76f - bh)
            drawRoundRect(
                brush = Brush.verticalGradient(barColors[idx]),
                topLeft = Offset(bx, by),
                size = Size(w * 0.068f, h * bh),
                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
            )
        }

        // Curved green upward growth arrow
        val arrowCurve = Path().apply {
            moveTo(w * 0.54f, h * 0.38f)
            quadraticTo(w * 0.70f, h * 0.34f, w * 0.82f, h * 0.14f)
        }
        drawPath(
            path = arrowCurve,
            brush = Brush.horizontalGradient(listOf(Color(0xFF22C55E), Color(0xFF10B981))),
            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
        )
        val arrowHead = Path().apply {
            moveTo(w * 0.76f, h * 0.11f)
            lineTo(w * 0.86f, h * 0.10f)
            lineTo(w * 0.84f, h * 0.22f)
            close()
        }
        drawPath(arrowHead, Color(0xFF10B981))

        // Tilted Clipboard (center-left)
        rotate(-8f, Offset(w * 0.38f, h * 0.46f)) {
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF60A5FA), Color(0xFF2563EB))),
                topLeft = Offset(w * 0.20f, h * 0.16f),
                size = Size(w * 0.36f, h * 0.64f),
                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
            )
            // White paper
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(w * 0.23f, h * 0.22f),
                size = Size(w * 0.30f, h * 0.52f),
                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
            )
            // Top clip
            drawRoundRect(
                color = Color(0xFF1E40AF),
                topLeft = Offset(w * 0.32f, h * 0.12f),
                size = Size(w * 0.12f, h * 0.08f),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            // 3 checklist lines + check circles
            val lineYs = listOf(0.34f, 0.48f, 0.61f)
            lineYs.forEachIndexed { idx, ly ->
                val checkCol = if (idx == 0) Color(0xFF2563EB) else Color(0xFF16A34A)
                drawCircle(color = checkCol.copy(alpha = 0.18f), radius = 5.5.dp.toPx(), center = Offset(w * 0.285f, h * ly))
                drawLine(
                    color = checkCol,
                    start = Offset(w * 0.272f, h * ly),
                    end = Offset(w * 0.284f, h * (ly + 0.025f)),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = checkCol,
                    start = Offset(w * 0.284f, h * (ly + 0.025f)),
                    end = Offset(w * 0.302f, h * (ly - 0.02f)),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawRoundRect(
                    color = Color(0xFFCBD5E1),
                    topLeft = Offset(w * 0.34f, h * (ly - 0.018f)),
                    size = Size(w * (if (idx == 1) 0.13f else 0.15f), h * 0.036f),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
            }
        }

        // Stacked gold coins (center foreground)
        for (i in 0..3) {
            val cy = h * (0.76f - i * 0.065f)
            drawOval(Color(0xFFD97706), Offset(w * 0.44f, cy), Size(w * 0.18f, h * 0.09f))
            drawOval(Color(0xFFFCD34D), Offset(w * 0.44f, cy - h * 0.02f), Size(w * 0.18f, h * 0.08f))
        }
        // Standing front gold coin
        val frontCoin = Offset(w * 0.44f, h * 0.77f)
        drawCircle(Color(0xFFD97706), radius = h * 0.135f, center = frontCoin)
        drawCircle(Color(0xFFFDE047), radius = h * 0.112f, center = Offset(frontCoin.x - 1.dp.toPx(), frontCoin.y - 1.dp.toPx()))
        drawCircle(Color(0xFFD97706).copy(alpha = 0.45f), radius = h * 0.075f, center = frontCoin, style = Stroke(1.5.dp.toPx()))

        // Glossy blue wallet (bottom right foreground)
        drawRoundRect(
            brush = Brush.linearGradient(listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8))),
            topLeft = Offset(w * 0.56f, h * 0.58f),
            size = Size(w * 0.25f, h * 0.27f),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
        )
        // Wallet flap strap + button
        drawRoundRect(
            color = Color(0xFF60A5FA),
            topLeft = Offset(w * 0.72f, h * 0.67f),
            size = Size(w * 0.10f, h * 0.09f),
            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
        )
        drawCircle(Color.White, radius = 3.dp.toPx(), center = Offset(w * 0.755f, h * 0.715f))
    }
}

/**
 * Backup & Restore banner illustration: cloud with transfer arrows, stacked gold coins, leaves.
 */
@Composable
fun BackupCloudCoinsIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(width = 96.dp, height = 74.dp)) {
        val w = size.width
        val h = size.height

        // Left & right green leaves
        val leftLeaf = Path().apply {
            moveTo(w * 0.24f, h * 0.84f)
            quadraticTo(w * 0.04f, h * 0.76f, w * 0.06f, h * 0.58f)
            quadraticTo(w * 0.18f, h * 0.62f, w * 0.28f, h * 0.84f)
            close()
        }
        drawPath(leftLeaf, Color(0xFF22C55E))

        val rightLeaf = Path().apply {
            moveTo(w * 0.78f, h * 0.84f)
            quadraticTo(w * 0.96f, h * 0.72f, w * 0.92f, h * 0.54f)
            quadraticTo(w * 0.82f, h * 0.60f, w * 0.74f, h * 0.84f)
            close()
        }
        drawPath(rightLeaf, Color(0xFF16A34A))

        // Cloud body
        val cloudBrush = Brush.verticalGradient(listOf(Color(0xFF60A5FA), Color(0xFF2563EB)))
        drawCircle(brush = cloudBrush, radius = h * 0.26f, center = Offset(w * 0.46f, h * 0.36f))
        drawCircle(brush = cloudBrush, radius = h * 0.20f, center = Offset(w * 0.28f, h * 0.46f))
        drawCircle(brush = cloudBrush, radius = h * 0.21f, center = Offset(w * 0.65f, h * 0.45f))
        drawRoundRect(
            brush = cloudBrush,
            topLeft = Offset(w * 0.20f, h * 0.42f),
            size = Size(w * 0.56f, h * 0.24f),
            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
        )

        // Up/down transfer arrows inside cloud
        val stroke = 2.6.dp.toPx()
        // Up arrow
        drawLine(Color.White, Offset(w * 0.40f, h * 0.54f), Offset(w * 0.40f, h * 0.32f), stroke, StrokeCap.Round)
        drawLine(Color.White, Offset(w * 0.35f, h * 0.38f), Offset(w * 0.40f, h * 0.31f), stroke, StrokeCap.Round)
        drawLine(Color.White, Offset(w * 0.45f, h * 0.38f), Offset(w * 0.40f, h * 0.31f), stroke, StrokeCap.Round)
        // Down arrow
        drawLine(Color.White, Offset(w * 0.53f, h * 0.33f), Offset(w * 0.53f, h * 0.55f), stroke, StrokeCap.Round)
        drawLine(Color.White, Offset(w * 0.48f, h * 0.49f), Offset(w * 0.53f, h * 0.56f), stroke, StrokeCap.Round)
        drawLine(Color.White, Offset(w * 0.58f, h * 0.49f), Offset(w * 0.53f, h * 0.56f), stroke, StrokeCap.Round)

        // Stacked golden backup coins on right foreground
        for (i in 0..3) {
            val y = h * (0.78f - i * 0.08f)
            drawOval(Color(0xFFD97706), Offset(w * 0.46f, y), Size(w * 0.34f, h * 0.13f))
            drawOval(Color(0xFFFCD34D), Offset(w * 0.46f, y - h * 0.025f), Size(w * 0.34f, h * 0.12f))
        }
    }
}

/**
 * App Lock & Security banner illustration: glossy blue shield with white padlock & green leaves.
 */
@Composable
fun AppLockShieldIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(width = 92.dp, height = 74.dp)) {
        val w = size.width
        val h = size.height

        // Leaves behind shield
        val leafLeft = Path().apply {
            moveTo(w * 0.30f, h * 0.84f)
            quadraticTo(w * 0.06f, h * 0.70f, w * 0.10f, h * 0.44f)
            quadraticTo(w * 0.26f, h * 0.52f, w * 0.34f, h * 0.82f)
            close()
        }
        drawPath(leafLeft, Brush.verticalGradient(listOf(Color(0xFF4ADE80), Color(0xFF16A34A))))

        val leafRight = Path().apply {
            moveTo(w * 0.70f, h * 0.84f)
            quadraticTo(w * 0.94f, h * 0.70f, w * 0.90f, h * 0.44f)
            quadraticTo(w * 0.74f, h * 0.52f, w * 0.66f, h * 0.82f)
            close()
        }
        drawPath(leafRight, Brush.verticalGradient(listOf(Color(0xFF4ADE80), Color(0xFF15803D))))

        // Shield shape
        val shield = Path().apply {
            moveTo(w * 0.50f, h * 0.08f)
            lineTo(w * 0.80f, h * 0.20f)
            lineTo(w * 0.80f, h * 0.50f)
            quadraticTo(w * 0.80f, h * 0.76f, w * 0.50f, h * 0.92f)
            quadraticTo(w * 0.20f, h * 0.76f, w * 0.20f, h * 0.50f)
            lineTo(w * 0.20f, h * 0.20f)
            close()
        }
        drawPath(shield, Brush.verticalGradient(listOf(Color(0xFF60A5FA), Color(0xFF1D4ED8))))
        drawPath(shield, Color.White.copy(alpha = 0.55f), style = Stroke(width = 2.dp.toPx()))

        // White padlock inside shield
        drawArc(
            color = Color.White,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.40f, h * 0.29f),
            size = Size(w * 0.20f, h * 0.22f),
            style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
        )
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(w * 0.36f, h * 0.42f),
            size = Size(w * 0.28f, h * 0.26f),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        )
        drawCircle(color = Color(0xFF2563EB), radius = 3.dp.toPx(), center = Offset(w * 0.50f, h * 0.53f))
        drawLine(
            color = Color(0xFF2563EB),
            start = Offset(w * 0.50f, h * 0.54f),
            end = Offset(w * 0.50f, h * 0.62f),
            strokeWidth = 2.4.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

/**
 * Budget Management banner illustration: calendar card with green check badge & coin stack.
 */
@Composable
fun BudgetCalendarCoinsIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(width = 96.dp, height = 74.dp)) {
        val w = size.width
        val h = size.height

        // Leaves behind
        val leftLeaf = Path().apply {
            moveTo(w * 0.26f, h * 0.86f)
            quadraticTo(w * 0.06f, h * 0.72f, w * 0.12f, h * 0.46f)
            quadraticTo(w * 0.26f, h * 0.54f, w * 0.30f, h * 0.84f)
            close()
        }
        drawPath(leftLeaf, Color(0xFF22C55E))

        val rightLeaf = Path().apply {
            moveTo(w * 0.78f, h * 0.56f)
            quadraticTo(w * 0.96f, h * 0.34f, w * 0.88f, h * 0.12f)
            quadraticTo(w * 0.74f, h * 0.26f, w * 0.72f, h * 0.56f)
            close()
        }
        drawPath(rightLeaf, Color(0xFF16A34A))

        // Calendar body
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(w * 0.20f, h * 0.16f),
            size = Size(w * 0.54f, h * 0.66f),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
        )
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(Color(0xFF60A5FA), Color(0xFF2563EB))),
            topLeft = Offset(w * 0.20f, h * 0.16f),
            size = Size(w * 0.54f, h * 0.18f),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
        )
        // Calendar top rings
        listOf(0.32f, 0.47f, 0.62f).forEach { rx ->
            drawRoundRect(
                color = Color(0xFF1E40AF),
                topLeft = Offset(w * rx - 2.dp.toPx(), h * 0.10f),
                size = Size(4.dp.toPx(), h * 0.11f),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
        }
        // Grid cells
        for (r in 0..2) {
            for (c in 0..3) {
                drawRoundRect(
                    color = Color(0xFFDBEAFE),
                    topLeft = Offset(w * (0.26f + c * 0.11f), h * (0.40f + r * 0.12f)),
                    size = Size(w * 0.08f, h * 0.08f),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
            }
        }
        // Check badge on calendar
        val ckCenter = Offset(w * 0.34f, h * 0.64f)
        drawCircle(Color(0xFF22C55E), radius = h * 0.12f, center = ckCenter)
        drawLine(Color.White, Offset(ckCenter.x - 3.dp.toPx(), ckCenter.y), Offset(ckCenter.x - 0.5.dp.toPx(), ckCenter.y + 3.dp.toPx()), 2.dp.toPx(), StrokeCap.Round)
        drawLine(Color.White, Offset(ckCenter.x - 0.5.dp.toPx(), ckCenter.y + 3.dp.toPx()), Offset(ckCenter.x + 4.dp.toPx(), ckCenter.y - 3.dp.toPx()), 2.dp.toPx(), StrokeCap.Round)

        // Coin stack foreground right
        for (i in 0..4) {
            val y = h * (0.80f - i * 0.08f)
            drawOval(Color(0xFFD97706), Offset(w * 0.56f, y), Size(w * 0.32f, h * 0.12f))
            drawOval(Color(0xFFFCD34D), Offset(w * 0.56f, y - h * 0.025f), Size(w * 0.32f, h * 0.11f))
        }
    }
}

/**
 * Settings banner illustration: glossy 3D indigo/blue gear with green botanical leaves.
 */
@Composable
fun SettingsGearIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(width = 92.dp, height = 74.dp)) {
        val w = size.width
        val h = size.height

        // Left & right green leaves
        val leftLeaf = Path().apply {
            moveTo(w * 0.36f, h * 0.80f)
            quadraticTo(w * 0.06f, h * 0.66f, w * 0.10f, h * 0.36f)
            quadraticTo(w * 0.28f, h * 0.42f, w * 0.40f, h * 0.78f)
            close()
        }
        drawPath(leftLeaf, Brush.verticalGradient(listOf(Color(0xFF4ADE80), Color(0xFF16A34A))))

        val rightLeaf = Path().apply {
            moveTo(w * 0.66f, h * 0.82f)
            quadraticTo(w * 0.94f, h * 0.72f, w * 0.90f, h * 0.50f)
            quadraticTo(w * 0.76f, h * 0.56f, w * 0.62f, h * 0.80f)
            close()
        }
        drawPath(rightLeaf, Brush.verticalGradient(listOf(Color(0xFF86EFAC), Color(0xFF22C55E))))

        // Gear center
        val cx = w * 0.52f
        val cy = h * 0.48f
        val outerR = h * 0.38f
        val toothCount = 8
        for (i in 0 until toothCount) {
            val angleDeg = i * (360f / toothCount)
            rotate(angleDeg, Offset(cx, cy)) {
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFF818CF8), Color(0xFF4F46E5))),
                    topLeft = Offset(cx - 5.5.dp.toPx(), cy - outerR),
                    size = Size(11.dp.toPx(), outerR * 2f),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
            }
        }
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFA5B4FC), Color(0xFF4F46E5)),
                center = Offset(cx - 4.dp.toPx(), cy - 4.dp.toPx()),
                radius = outerR
            ),
            radius = h * 0.29f,
            center = Offset(cx, cy)
        )
        drawCircle(color = Color.White, radius = h * 0.13f, center = Offset(cx, cy))
        drawCircle(color = Color(0xFFE0E7FF), radius = h * 0.08f, center = Offset(cx, cy))
    }
}

/**
 * Categories banner illustration: open purple box with floating colorful category tiles & leaves.
 */
@Composable
fun CategoriesBoxIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(width = 92.dp, height = 74.dp)) {
        val w = size.width
        val h = size.height

        // Leaves behind box
        val leafLeft = Path().apply {
            moveTo(w * 0.24f, h * 0.78f)
            quadraticTo(w * 0.04f, h * 0.64f, w * 0.10f, h * 0.36f)
            quadraticTo(w * 0.24f, h * 0.46f, w * 0.28f, h * 0.76f)
            close()
        }
        drawPath(leafLeft, Color(0xFF22C55E))

        val leafRight = Path().apply {
            moveTo(w * 0.76f, h * 0.76f)
            quadraticTo(w * 0.96f, h * 0.60f, w * 0.90f, h * 0.32f)
            quadraticTo(w * 0.76f, h * 0.44f, w * 0.72f, h * 0.74f)
            close()
        }
        drawPath(leafRight, Color(0xFF16A34A))

        // Floating colorful category tiles emerging from box
        rotate(-14f, Offset(w * 0.34f, h * 0.34f)) {
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF34D399), Color(0xFF059669))),
                topLeft = Offset(w * 0.20f, h * 0.20f),
                size = Size(w * 0.26f, h * 0.28f),
                cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
            )
            // Plus symbol
            drawLine(Color.White, Offset(w * 0.33f, h * 0.27f), Offset(w * 0.33f, h * 0.41f), 2.2.dp.toPx(), StrokeCap.Round)
            drawLine(Color.White, Offset(w * 0.26f, h * 0.34f), Offset(w * 0.40f, h * 0.34f), 2.2.dp.toPx(), StrokeCap.Round)
        }

        rotate(12f, Offset(w * 0.58f, h * 0.24f)) {
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFFBBF24), Color(0xFFF59E0B))),
                topLeft = Offset(w * 0.44f, h * 0.10f),
                size = Size(w * 0.28f, h * 0.28f),
                cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
            )
            // Tag icon dot
            drawCircle(Color.White, radius = 3.dp.toPx(), center = Offset(w * 0.54f, h * 0.20f))
            drawLine(Color.White, Offset(w * 0.54f, h * 0.26f), Offset(w * 0.64f, h * 0.26f), 2.dp.toPx(), StrokeCap.Round)
        }

        // Open purple organizer box (foreground)
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF818CF8), Color(0xFF6366F1))),
            topLeft = Offset(w * 0.24f, h * 0.52f),
            size = Size(w * 0.52f, h * 0.36f),
            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
        )
        // Box top rim highlight
        drawRoundRect(
            color = Color(0xFFA5B4FC),
            topLeft = Offset(w * 0.20f, h * 0.46f),
            size = Size(w * 0.60f, h * 0.10f),
            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
        )
    }
}

/**
 * Bullseye target + arrow illustration for the "Create a New Budget" promo card.
 */
@Composable
fun TargetGoalIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(56.dp)) {
        val w = size.width
        val h = size.height
        val center = Offset(w * 0.46f, h * 0.54f)
        val r = minOf(w, h) * 0.40f

        drawCircle(color = Color(0xFFEF4444), radius = r, center = center)
        drawCircle(color = Color.White, radius = r * 0.70f, center = center)
        drawCircle(color = Color(0xFFEF4444), radius = r * 0.42f, center = center)
        drawCircle(color = Color.White, radius = r * 0.16f, center = center)

        // Dart shaft into bullseye
        drawLine(
            color = Color(0xFF2563EB),
            start = Offset(w * 0.86f, h * 0.14f),
            end = center,
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
        // Dart fletching
        val fletch = Path().apply {
            moveTo(w * 0.78f, h * 0.10f)
            lineTo(w * 0.92f, h * 0.08f)
            lineTo(w * 0.90f, h * 0.22f)
            lineTo(w * 0.78f, h * 0.22f)
            close()
        }
        drawPath(fletch, Color(0xFF60A5FA))
    }
}

/**
 * Preset accent color catalog for Settings > Appearance > Accent Color.
 */
data class AccentColorOption(
    val name: String,
    val hex: String,
    val previewColor: Color
)

val MoneyMapAccentOptions = listOf(
    AccentColorOption("Blue", "#1E56F0", Color(0xFF1A5CF6)),
    AccentColorOption("Emerald", "#16A34A", Color(0xFF16A34A)),
    AccentColorOption("Indigo", "#4F46E5", Color(0xFF4F46E5)),
    AccentColorOption("Purple", "#7C3AED", Color(0xFF7C3AED)),
    AccentColorOption("Teal", "#0D9488", Color(0xFF0D9488)),
    AccentColorOption("Orange", "#EA580C", Color(0xFFEA580C)),
    AccentColorOption("Rose", "#E11D48", Color(0xFFE11D48))
)

fun accentColorDisplayName(hex: String): String {
    return MoneyMapAccentOptions.firstOrNull { it.hex.equals(hex, ignoreCase = true) }?.name ?: "Blue"
}
