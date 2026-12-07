package com.thecorporatedeveloper.moneymap.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thecorporatedeveloper.moneymap.core.model.CurrencyFormatter
import com.thecorporatedeveloper.moneymap.ui.theme.MoneyMapBlue

/**
 * Reliable dark-theme detector based on the active MaterialTheme ColorScheme,
 * respecting MoneyMap's in-app Light/Dark/System theme override.
 */
@Composable
fun isMoneyMapDarkTheme(): Boolean =
    MaterialTheme.colorScheme.background.luminance() < 0.5f

object RedesignPalette {
    val AccentBlueLight = Color(0xFF1A5CF6)
    val AccentBlueDark = Color(0xFF538BFF)

    @Composable
    fun accentBlue(): Color = MaterialTheme.colorScheme.primary

    @Composable
    fun screenCanvas(): Color =
        if (isMoneyMapDarkTheme()) MaterialTheme.colorScheme.background else Color(0xFFF4F7FD)

    @Composable
    fun cardSurface(): Color =
        if (isMoneyMapDarkTheme()) MaterialTheme.colorScheme.surface else Color.White

    @Composable
    fun cardBorder(): Color =
        if (isMoneyMapDarkTheme()) MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        else Color(0xFFE6EEF9)

    @Composable
    fun primaryInk(): Color =
        if (isMoneyMapDarkTheme()) MaterialTheme.colorScheme.onSurface else Color(0xFF0F1B33)

    @Composable
    fun secondaryInk(): Color =
        if (isMoneyMapDarkTheme()) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFF5C6B84)

    @Composable
    fun pastelBlueSurface(): Color =
        if (isMoneyMapDarkTheme()) Color(0xFF132440) else Color(0xFFECF4FF)

    @Composable
    fun pastelBlueBorder(): Color =
        if (isMoneyMapDarkTheme()) Color(0xFF233F6B) else Color(0xFFD9E9FF)

    @Composable
    fun pastelPinkSurface(): Color =
        if (isMoneyMapDarkTheme()) Color(0xFF341822) else Color(0xFFFFF0F2)

    @Composable
    fun pastelPinkBorder(): Color =
        if (isMoneyMapDarkTheme()) Color(0xFF572638) else Color(0xFFFDDCE1)

    @Composable
    fun pastelPurpleSurface(): Color =
        if (isMoneyMapDarkTheme()) Color(0xFF221B40) else Color(0xFFF1EEFF)

    @Composable
    fun pastelPurpleBorder(): Color =
        if (isMoneyMapDarkTheme()) Color(0xFF392E69) else Color(0xFFE2DBFF)

    @Composable
    fun pastelGreenSurface(): Color =
        if (isMoneyMapDarkTheme()) Color(0xFF122E22) else Color(0xFFEAF9F0)

    @Composable
    fun pastelGreenBorder(): Color =
        if (isMoneyMapDarkTheme()) Color(0xFF1F4E3A) else Color(0xFFD0F0DE)

    @Composable
    fun pastelPeachSurface(): Color =
        if (isMoneyMapDarkTheme()) Color(0xFF302315) else Color(0xFFFFF4E7)

    @Composable
    fun pastelPeachBorder(): Color =
        if (isMoneyMapDarkTheme()) Color(0xFF543C22) else Color(0xFFFCE2C4)

    @Composable
    fun incomeText(): Color =
        if (isMoneyMapDarkTheme()) Color(0xFF4ADE80) else Color(0xFF15803D)

    @Composable
    fun expenseText(): Color =
        if (isMoneyMapDarkTheme()) Color(0xFFF87171) else Color(0xFFDC2626)

    @Composable
    fun transferText(): Color =
        if (isMoneyMapDarkTheme()) Color(0xFF818CF8) else Color(0xFF3B49DF)
}

@Composable
fun SectionHeaderRow(
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    actionTestTag: String? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = RedesignPalette.primaryInk(),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (actionLabel != null && onActionClick != null) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 6.dp, vertical = 6.dp)
                    .let { if (actionTestTag != null) it.testTag(actionTestTag) else it },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = actionLabel,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = RedesignPalette.accentBlue()
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = RedesignPalette.accentBlue(),
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
fun PastelQuickActionTile(
    label: String,
    icon: ImageVector,
    iconColor: Color,
    containerColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .height(92.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = if (isMoneyMapDarkTheme()) 0.dp else 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(iconColor.copy(alpha = if (isMoneyMapDarkTheme()) 0.22f else 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconColor,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.height(7.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = RedesignPalette.primaryInk(),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun BalanceHeroWavesOverlay(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        val backWave = Path().apply {
            moveTo(0f, h * 0.78f)
            cubicTo(w * 0.30f, h * 0.56f, w * 0.58f, h * 0.92f, w, h * 0.44f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(path = backWave, color = Color.White.copy(alpha = 0.09f))

        val frontWave = Path().apply {
            moveTo(w * 0.15f, h)
            cubicTo(w * 0.45f, h * 0.72f, w * 0.72f, h * 0.62f, w, h * 0.28f)
            lineTo(w, h)
            close()
        }
        drawPath(path = frontWave, color = Color.White.copy(alpha = 0.11f))

        drawCircle(
            color = Color.White.copy(alpha = 0.07f),
            radius = h * 0.58f,
            center = Offset(w * 0.88f, h * 0.15f)
        )
    }
}

data class DonutSlice(
    val label: String,
    val amountPaise: Long,
    val percentage: Int,
    val color: Color
)

@Composable
fun RedesignedDonutChart(
    slices: List<DonutSlice>,
    totalPaise: Long,
    hideAmounts: Boolean,
    sizeDp: Dp = 148.dp,
    modifier: Modifier = Modifier
) {
    val emptyTrack = if (isMoneyMapDarkTheme()) Color(0xFF24314A) else Color(0xFFE7EEF9)
    val holeColor = RedesignPalette.cardSurface()

    Box(
        modifier = modifier.size(sizeDp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = (size.minDimension * 0.19f).coerceAtLeast(18.dp.toPx())
            val inset = strokePx / 2f + 2.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)

            if (slices.isEmpty() || totalPaise <= 0L) {
                drawArc(
                    color = emptyTrack,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx)
                )
            } else {
                var startAngle = -90f
                val gapDegrees = if (slices.size > 1) 2.2f else 0f
                slices.forEach { slice ->
                    val rawSweep = (slice.amountPaise.toFloat() / totalPaise.toFloat()) * 360f
                    val sweep = (rawSweep - gapDegrees).coerceAtLeast(3f)
                    drawArc(
                        color = slice.color,
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                    )
                    startAngle += rawSweep
                }
            }

            drawCircle(
                color = holeColor,
                radius = (size.minDimension - strokePx * 2f) / 2f - 2.dp.toPx()
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 18.dp)
        ) {
            Text(
                text = "Total Spent",
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = RedesignPalette.secondaryInk(),
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (hideAmounts) "••••" else CurrencyFormatter.formatRupees(totalPaise),
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = RedesignPalette.primaryInk(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// =========================================================================
// Native Compose Vector/Canvas Illustrations (Crisp at all densities)
// =========================================================================

@Composable
fun HomeGreetingIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(width = 112.dp, height = 74.dp)) {
        val w = size.width
        val h = size.height

        // Soft background botanical leaves
        val leafPath1 = Path().apply {
            moveTo(w * 0.16f, h * 0.84f)
            quadraticTo(w * 0.04f, h * 0.42f, w * 0.24f, h * 0.22f)
            quadraticTo(w * 0.34f, h * 0.52f, w * 0.22f, h * 0.84f)
            close()
        }
        drawPath(leafPath1, color = Color(0xFF4ADE80).copy(alpha = 0.85f))

        val leafPath2 = Path().apply {
            moveTo(w * 0.26f, h * 0.86f)
            quadraticTo(w * 0.18f, h * 0.52f, w * 0.36f, h * 0.34f)
            quadraticTo(w * 0.42f, h * 0.60f, w * 0.30f, h * 0.86f)
            close()
        }
        drawPath(leafPath2, color = Color(0xFF10B981).copy(alpha = 0.78f))

        // Blue lounge beanbag cushion
        drawOval(
            brush = Brush.verticalGradient(listOf(Color(0xFF4F7DF9), Color(0xFF284FD6))),
            topLeft = Offset(w * 0.38f, h * 0.38f),
            size = Size(w * 0.56f, h * 0.56f)
        )

        // Character legs (navy pants)
        drawLine(
            color = Color(0xFF1E293B),
            start = Offset(w * 0.55f, h * 0.68f),
            end = Offset(w * 0.22f, h * 0.86f),
            strokeWidth = h * 0.14f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFF334155),
            start = Offset(w * 0.62f, h * 0.72f),
            end = Offset(w * 0.36f, h * 0.90f),
            strokeWidth = h * 0.13f,
            cap = StrokeCap.Round
        )

        // Warm yellow shirt torso
        drawRoundRect(
            color = Color(0xFFFBBF24),
            topLeft = Offset(w * 0.52f, h * 0.34f),
            size = Size(w * 0.28f, h * 0.36f),
            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
        )

        // Head & hair
        drawCircle(
            color = Color(0xFFF5C6A5),
            radius = h * 0.15f,
            center = Offset(w * 0.67f, h * 0.21f)
        )
        drawArc(
            color = Color(0xFF1E293B),
            startAngle = 195f,
            sweepAngle = 165f,
            useCenter = true,
            topLeft = Offset(w * 0.55f, h * 0.05f),
            size = Size(h * 0.32f, h * 0.28f)
        )

        // Smartphone held in hands
        rotate(degrees = -14f, pivot = Offset(w * 0.48f, h * 0.46f)) {
            drawRoundRect(
                color = Color(0xFF1E293B),
                topLeft = Offset(w * 0.44f, h * 0.36f),
                size = Size(w * 0.11f, h * 0.24f),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
            drawRoundRect(
                color = Color(0xFF93C5FD),
                topLeft = Offset(w * 0.455f, h * 0.39f),
                size = Size(w * 0.08f, h * 0.17f),
                cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
            )
        }
    }
}

@Composable
fun AccountsBankIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(width = 114.dp, height = 82.dp)) {
        val w = size.width
        val h = size.height

        // Pediment roof
        val roof = Path().apply {
            moveTo(w * 0.26f, h * 0.34f)
            lineTo(w * 0.62f, h * 0.10f)
            lineTo(w * 0.96f, h * 0.34f)
            close()
        }
        drawPath(
            path = roof,
            brush = Brush.verticalGradient(listOf(Color(0xFFF8FAFF), Color(0xFFD8E4FF)))
        )

        // Top frieze bar
        drawRoundRect(
            color = Color(0xFFE2EAFF),
            topLeft = Offset(w * 0.24f, h * 0.33f),
            size = Size(w * 0.74f, h * 0.09f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )

        // 4 classical pillars
        val pillarXs = listOf(0.32f, 0.48f, 0.64f, 0.80f)
        pillarXs.forEach { fx ->
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFC8D7FA))),
                topLeft = Offset(w * fx, h * 0.42f),
                size = Size(w * 0.095f, h * 0.34f),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
        }

        // Base steps
        drawRoundRect(
            color = Color(0xFFE7EEFF),
            topLeft = Offset(w * 0.24f, h * 0.76f),
            size = Size(w * 0.74f, h * 0.08f),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
        )
        drawRoundRect(
            color = Color(0xFFCEDCF9),
            topLeft = Offset(w * 0.20f, h * 0.83f),
            size = Size(w * 0.80f, h * 0.09f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )

        // Coin stack on left foreground
        for (i in 0..3) {
            val y = h * (0.82f - i * 0.08f)
            drawOval(
                color = Color(0xFFD97706),
                topLeft = Offset(w * 0.05f, y),
                size = Size(w * 0.28f, h * 0.11f)
            )
            drawOval(
                color = Color(0xFFFBBF24),
                topLeft = Offset(w * 0.05f, y - h * 0.025f),
                size = Size(w * 0.28f, h * 0.10f)
            )
        }

        // Upright golden coin in front
        drawCircle(
            color = Color(0xFFD97706),
            radius = h * 0.16f,
            center = Offset(w * 0.36f, h * 0.80f)
        )
        drawCircle(
            color = Color(0xFFFCD34D),
            radius = h * 0.13f,
            center = Offset(w * 0.35f, h * 0.79f)
        )
    }
}

@Composable
fun SavingsJarIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(width = 86.dp, height = 88.dp)) {
        val w = size.width
        val h = size.height

        // Sprout stem & leaves
        drawLine(
            color = Color(0xFF16A34A),
            start = Offset(w * 0.50f, h * 0.34f),
            end = Offset(w * 0.50f, h * 0.14f),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
        val leftLeaf = Path().apply {
            moveTo(w * 0.50f, h * 0.24f)
            quadraticTo(w * 0.26f, h * 0.04f, w * 0.20f, h * 0.20f)
            quadraticTo(w * 0.32f, h * 0.30f, w * 0.50f, h * 0.24f)
            close()
        }
        drawPath(leftLeaf, color = Color(0xFF4ADE80))

        val rightLeaf = Path().apply {
            moveTo(w * 0.50f, h * 0.20f)
            quadraticTo(w * 0.76f, h * 0.02f, w * 0.82f, h * 0.18f)
            quadraticTo(w * 0.68f, h * 0.28f, w * 0.50f, h * 0.20f)
            close()
        }
        drawPath(rightLeaf, color = Color(0xFF22C55E))

        // Jar neck & metallic lid
        drawRoundRect(
            color = Color(0xFF93C5FD),
            topLeft = Offset(w * 0.26f, h * 0.30f),
            size = Size(w * 0.48f, h * 0.10f),
            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
        )

        // Glass jar body
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFFDBEAFE).copy(alpha = 0.85f), Color(0xFFBFDBFE).copy(alpha = 0.72f))
            ),
            topLeft = Offset(w * 0.14f, h * 0.38f),
            size = Size(w * 0.72f, h * 0.56f),
            cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx())
        )
        drawRoundRect(
            color = Color(0xFF60A5FA).copy(alpha = 0.55f),
            topLeft = Offset(w * 0.14f, h * 0.38f),
            size = Size(w * 0.72f, h * 0.56f),
            cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
            style = Stroke(width = 1.5.dp.toPx())
        )

        // Stacked golden coins inside jar
        val coinRows = listOf(0.80f, 0.71f, 0.62f, 0.53f)
        coinRows.forEachIndexed { idx, fy ->
            drawOval(
                color = Color(0xFFD97706),
                topLeft = Offset(w * (0.24f + (idx % 2) * 0.04f), h * fy),
                size = Size(w * 0.34f, h * 0.09f)
            )
            drawOval(
                color = Color(0xFFFBBF24),
                topLeft = Offset(w * (0.24f + (idx % 2) * 0.04f), h * (fy - 0.02f)),
                size = Size(w * 0.34f, h * 0.085f)
            )
        }
        // Upright coin inside right
        drawCircle(
            color = Color(0xFFF59E0B),
            radius = h * 0.125f,
            center = Offset(w * 0.66f, h * 0.74f)
        )
        drawCircle(
            color = Color(0xFFFDE047),
            radius = h * 0.095f,
            center = Offset(w * 0.65f, h * 0.73f)
        )

        // Subtle glass shine streak
        drawLine(
            color = Color.White.copy(alpha = 0.65f),
            start = Offset(w * 0.22f, h * 0.46f),
            end = Offset(w * 0.22f, h * 0.76f),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun SmartEntryScanIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(width = 76.dp, height = 74.dp)) {
        val w = size.width
        val h = size.height

        // Decorative leaf accent behind phone
        val leaf = Path().apply {
            moveTo(w * 0.18f, h * 0.82f)
            quadraticTo(w * 0.02f, h * 0.48f, w * 0.24f, h * 0.34f)
            quadraticTo(w * 0.34f, h * 0.56f, w * 0.22f, h * 0.82f)
            close()
        }
        drawPath(leaf, color = Color(0xFF4ADE80).copy(alpha = 0.85f))

        // Tilted smartphone with scanner frame
        rotate(degrees = -12f, pivot = Offset(w * 0.54f, h * 0.48f)) {
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF3B82F6), Color(0xFF4F46E5))),
                topLeft = Offset(w * 0.26f, h * 0.10f),
                size = Size(w * 0.52f, h * 0.76f),
                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
            )
            drawRoundRect(
                color = Color(0xFFEFF6FF),
                topLeft = Offset(w * 0.31f, h * 0.18f),
                size = Size(w * 0.42f, h * 0.60f),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            )
            // Scan reticle corners
            val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            val frameColor = Color(0xFF6366F1)
            drawLine(frameColor, Offset(w * 0.39f, h * 0.34f), Offset(w * 0.46f, h * 0.34f), 2.dp.toPx())
            drawLine(frameColor, Offset(w * 0.39f, h * 0.34f), Offset(w * 0.39f, h * 0.41f), 2.dp.toPx())
            drawLine(frameColor, Offset(w * 0.65f, h * 0.34f), Offset(w * 0.58f, h * 0.34f), 2.dp.toPx())
            drawLine(frameColor, Offset(w * 0.65f, h * 0.34f), Offset(w * 0.65f, h * 0.41f), 2.dp.toPx())
            drawLine(frameColor, Offset(w * 0.39f, h * 0.60f), Offset(w * 0.46f, h * 0.60f), 2.dp.toPx())
            drawLine(frameColor, Offset(w * 0.39f, h * 0.60f), Offset(w * 0.39f, h * 0.53f), 2.dp.toPx())
            drawLine(frameColor, Offset(w * 0.65f, h * 0.60f), Offset(w * 0.58f, h * 0.60f), 2.dp.toPx())
            drawLine(frameColor, Offset(w * 0.65f, h * 0.60f), Offset(w * 0.65f, h * 0.53f), 2.dp.toPx())
            // Scan beam line
            drawLine(
                color = Color(0xFF38BDF8),
                start = Offset(w * 0.37f, h * 0.47f),
                end = Offset(w * 0.67f, h * 0.47f),
                strokeWidth = 2.5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Coin badge bottom-left
        drawCircle(
            color = Color(0xFFF59E0B),
            radius = h * 0.14f,
            center = Offset(w * 0.34f, h * 0.80f)
        )
        drawCircle(
            color = Color(0xFFFDE047),
            radius = h * 0.105f,
            center = Offset(w * 0.33f, h * 0.79f)
        )
    }
}

@Composable
fun ReportsAnalyticsIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(width = 86.dp, height = 66.dp)) {
        val w = size.width
        val h = size.height

        // Leaf accent on left
        val leaf = Path().apply {
            moveTo(w * 0.16f, h * 0.90f)
            quadraticTo(w * 0.02f, h * 0.58f, w * 0.22f, h * 0.42f)
            quadraticTo(w * 0.30f, h * 0.66f, w * 0.18f, h * 0.90f)
            close()
        }
        drawPath(leaf, color = Color(0xFF4ADE80))

        // Ascending colorful bars
        val bars = listOf(
            Triple(0.24f, 0.34f, Color(0xFF34D399)),
            Triple(0.41f, 0.50f, Color(0xFFFBBF24)),
            Triple(0.58f, 0.64f, Color(0xFFFB7185)),
            Triple(0.75f, 0.78f, Color(0xFF6366F1))
        )
        bars.forEach { (fx, heightFrac, color) ->
            val barH = h * heightFrac
            drawRoundRect(
                color = color,
                topLeft = Offset(w * fx, h * 0.92f - barH),
                size = Size(w * 0.13f, barH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
        }

        // Smooth trend arrow sweeping upward
        val arrowPath = Path().apply {
            moveTo(w * 0.22f, h * 0.58f)
            quadraticTo(w * 0.52f, h * 0.42f, w * 0.84f, h * 0.12f)
        }
        drawPath(
            path = arrowPath,
            color = Color(0xFF1A5CF6),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
        // Arrowhead
        drawLine(Color(0xFF1A5CF6), Offset(w * 0.84f, h * 0.12f), Offset(w * 0.72f, h * 0.14f), 3.dp.toPx(), StrokeCap.Round)
        drawLine(Color(0xFF1A5CF6), Offset(w * 0.84f, h * 0.12f), Offset(w * 0.82f, h * 0.25f), 3.dp.toPx(), StrokeCap.Round)
    }
}

@Composable
fun PromoChecklistIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(width = 88.dp, height = 74.dp)) {
        val w = size.width
        val h = size.height

        // Leaf accent
        val leaf = Path().apply {
            moveTo(w * 0.20f, h * 0.92f)
            quadraticTo(w * 0.02f, h * 0.60f, w * 0.24f, h * 0.46f)
            quadraticTo(w * 0.32f, h * 0.70f, w * 0.22f, h * 0.92f)
            close()
        }
        drawPath(leaf, color = Color(0xFF34D399))

        // Clipboard card
        drawRoundRect(
            color = Color(0xFFCBD5E1),
            topLeft = Offset(w * 0.20f, h * 0.10f),
            size = Size(w * 0.48f, h * 0.78f),
            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
        )
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(w * 0.23f, h * 0.16f),
            size = Size(w * 0.42f, h * 0.68f),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        )
        // Top clip
        drawRoundRect(
            color = Color(0xFFF59E0B),
            topLeft = Offset(w * 0.34f, h * 0.05f),
            size = Size(w * 0.20f, h * 0.11f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
        // Checklist rows
        val ys = listOf(0.32f, 0.48f, 0.64f)
        ys.forEach { fy ->
            drawCircle(color = Color(0xFF10B981), radius = 3.5.dp.toPx(), center = Offset(w * 0.31f, h * fy))
            drawLine(
                color = Color(0xFF93C5FD),
                start = Offset(w * 0.38f, h * fy),
                end = Offset(w * 0.58f, h * fy),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Target bullseye bottom-right
        val tc = Offset(w * 0.76f, h * 0.68f)
        drawCircle(color = Color(0xFFEF4444), radius = h * 0.22f, center = tc)
        drawCircle(color = Color.White, radius = h * 0.145f, center = tc)
        drawCircle(color = Color(0xFFEF4444), radius = h * 0.075f, center = tc)

        // Coins near bottom
        drawOval(
            color = Color(0xFFFBBF24),
            topLeft = Offset(w * 0.46f, h * 0.78f),
            size = Size(w * 0.20f, h * 0.12f)
        )
    }
}

@Composable
fun PromoPrivacyShieldIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(width = 84.dp, height = 74.dp)) {
        val w = size.width
        val h = size.height

        val shield = Path().apply {
            moveTo(w * 0.50f, h * 0.08f)
            lineTo(w * 0.84f, h * 0.22f)
            lineTo(w * 0.84f, h * 0.52f)
            quadraticTo(w * 0.82f, h * 0.80f, w * 0.50f, h * 0.92f)
            quadraticTo(w * 0.18f, h * 0.80f, w * 0.16f, h * 0.52f)
            lineTo(w * 0.16f, h * 0.22f)
            close()
        }
        drawPath(
            path = shield,
            brush = Brush.verticalGradient(listOf(Color(0xFF38BDF8), Color(0xFF2563EB)))
        )

        // Lock body inside shield
        drawArc(
            color = Color.White,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.38f, h * 0.30f),
            size = Size(w * 0.24f, h * 0.22f),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(w * 0.34f, h * 0.42f),
            size = Size(w * 0.32f, h * 0.26f),
            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
        )
        drawCircle(
            color = Color(0xFF2563EB),
            radius = 3.dp.toPx(),
            center = Offset(w * 0.50f, h * 0.54f)
        )
    }
}

@Composable
fun PromoBackupIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(width = 84.dp, height = 74.dp)) {
        val w = size.width
        val h = size.height

        // Folder / archive box
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF818CF8), Color(0xFF4F46E5))),
            topLeft = Offset(w * 0.14f, h * 0.24f),
            size = Size(w * 0.72f, h * 0.60f),
            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
        )
        drawRoundRect(
            color = Color(0xFFA5B4FC),
            topLeft = Offset(w * 0.14f, h * 0.16f),
            size = Size(w * 0.34f, h * 0.16f),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        )
        // Check badge
        drawCircle(
            color = Color(0xFF34D399),
            radius = h * 0.18f,
            center = Offset(w * 0.72f, h * 0.72f)
        )
        drawLine(
            color = Color.White,
            start = Offset(w * 0.65f, h * 0.72f),
            end = Offset(w * 0.70f, h * 0.77f),
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color.White,
            start = Offset(w * 0.70f, h * 0.77f),
            end = Offset(w * 0.79f, h * 0.66f),
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

// =========================================================================
// Shared Redesigned Components (Part 1 Common Design System)
// =========================================================================

@Composable
fun RedesignedPromoBanner(
    title: String,
    subtitle: String,
    gradientColors: List<Color>,
    borderColor: Color,
    illustration: @Composable () -> Unit,
    illustrationOnStart: Boolean = true,
    compact: Boolean = false,
    onClick: (() -> Unit)? = null,
    testTag: String? = null,
    modifier: Modifier = Modifier
) {
    val baseMod = modifier
        .fillMaxWidth()
        .let { if (testTag != null) it.testTag(testTag) else it }

    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(gradientColors))
                .padding(horizontal = 14.dp, vertical = if (compact) 8.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (illustrationOnStart) {
                illustration()
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = if (compact) 14.sp else 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = RedesignPalette.primaryInk(),
                    lineHeight = if (compact) 17.sp else 20.sp,
                    maxLines = if (compact) 1 else 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(if (compact) 2.dp else 3.dp))
                Text(
                    text = subtitle,
                    fontSize = if (compact) 11.sp else 12.sp,
                    lineHeight = if (compact) 14.sp else 16.sp,
                    color = RedesignPalette.secondaryInk(),
                    maxLines = if (compact) 1 else 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!illustrationOnStart) {
                illustration()
            }
        }
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = baseMod,
            shape = RoundedCornerShape(22.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, borderColor)
        ) {
            content()
        }
    } else {
        Surface(
            modifier = baseMod,
            shape = RoundedCornerShape(22.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, borderColor)
        ) {
            content()
        }
    }
}

@Composable
fun RedesignedInfoRow(
    label: String,
    value: String,
    leadingIcon: ImageVector? = null,
    leadingIconTint: Color = RedesignPalette.accentBlue(),
    valueColor: Color = RedesignPalette.primaryInk(),
    showDivider: Boolean = true
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontSize = 13.sp,
                color = RedesignPalette.secondaryInk(),
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.width(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                if (leadingIcon != null) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(leadingIconTint.copy(alpha = if (isMoneyMapDarkTheme()) 0.22f else 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = null,
                            tint = leadingIconTint,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                Text(
                    text = value,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = valueColor,
                    textAlign = TextAlign.End,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (showDivider) {
            HorizontalDivider(color = RedesignPalette.cardBorder().copy(alpha = 0.65f))
        }
    }
}

@Composable
fun QuickCalculatorDialog(
    initialValue: String,
    onDismiss: () -> Unit,
    onConfirmAmount: (String) -> Unit
) {
    var expression by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(initialValue.ifBlank { "" })
    }

    fun evaluate(expr: String): Double? {
        val cleaned = expr.replace("×", "*").replace("÷", "/").replace(" ", "")
        if (cleaned.isBlank()) return null
        val tokens = mutableListOf<String>()
        var currentNum = StringBuilder()
        for (i in cleaned.indices) {
            val ch = cleaned[i]
            if (ch.isDigit() || ch == '.') {
                currentNum.append(ch)
            } else if (ch in listOf('+', '-', '*', '/')) {
                if (currentNum.isNotEmpty()) {
                    tokens.add(currentNum.toString())
                    currentNum = StringBuilder()
                }
                if (tokens.isEmpty() && ch == '-') {
                    currentNum.append(ch)
                } else if (tokens.isNotEmpty() && tokens.last() !in listOf("+", "-", "*", "/")) {
                    tokens.add(ch.toString())
                }
            }
        }
        if (currentNum.isNotEmpty()) tokens.add(currentNum.toString())
        if (tokens.isEmpty()) return null
        if (tokens.last() in listOf("+", "-", "*", "/")) tokens.removeAt(tokens.lastIndex)
        if (tokens.isEmpty()) return null

        // First pass: * and /
        val pass1 = mutableListOf<String>()
        var idx = 0
        while (idx < tokens.size) {
            val tok = tokens[idx]
            if ((tok == "*" || tok == "/") && pass1.isNotEmpty() && idx + 1 < tokens.size) {
                val left = pass1.removeAt(pass1.lastIndex).toDoubleOrNull() ?: return null
                val right = tokens[idx + 1].toDoubleOrNull() ?: return null
                val res = if (tok == "*") left * right else if (right != 0.0) left / right else return null
                pass1.add(res.toString())
                idx += 2
            } else {
                pass1.add(tok)
                idx++
            }
        }
        // Second pass: + and -
        var acc = pass1.firstOrNull()?.toDoubleOrNull() ?: return null
        var p = 1
        while (p + 1 < pass1.size) {
            val op = pass1[p]
            val rhs = pass1[p + 1].toDoubleOrNull() ?: return null
            acc = if (op == "+") acc + rhs else acc - rhs
            p += 2
        }
        return acc
    }

    val previewResult = evaluate(expression)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Quick Calculator", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = RedesignPalette.pastelBlueSurface(),
                    border = BorderStroke(1.dp, RedesignPalette.pastelBlueBorder()),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_calc_dialog")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = expression.ifBlank { "0" },
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = RedesignPalette.primaryInk(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (previewResult != null && previewResult >= 0) {
                            val formattedPreview = if (previewResult % 1.0 == 0.0) {
                                previewResult.toLong().toString()
                            } else {
                                String.format(java.util.Locale.ENGLISH, "%.2f", previewResult)
                            }
                            Text(
                                text = "= $formattedPreview",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = RedesignPalette.accentBlue()
                            )
                        }
                    }
                }

                val rows = listOf(
                    listOf("7", "8", "9", "÷"),
                    listOf("4", "5", "6", "×"),
                    listOf("1", "2", "3", "-"),
                    listOf("C", "0", ".", "+")
                )
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { key ->
                            val isOp = key in listOf("÷", "×", "-", "+", "C")
                            Surface(
                                onClick = {
                                    when (key) {
                                        "C" -> expression = ""
                                        else -> expression += key
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .testTag("calc_key_$key"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (isOp) RedesignPalette.pastelBlueSurface() else RedesignPalette.cardSurface(),
                                border = BorderStroke(1.dp, RedesignPalette.cardBorder())
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = key,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isOp) RedesignPalette.accentBlue() else RedesignPalette.primaryInk()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val value = evaluate(expression)
                    if (value != null && value > 0.0) {
                        val out = if (value % 1.0 == 0.0) {
                            value.toLong().toString()
                        } else {
                            String.format(java.util.Locale.ENGLISH, "%.2f", value)
                        }
                        onConfirmAmount(out)
                    } else {
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = RedesignPalette.accentBlue()),
                modifier = Modifier.testTag("calc_apply_button")
            ) {
                Text("Use Amount", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = { if (expression.isNotEmpty()) expression = expression.dropLast(1) }
                ) {
                    Text("⌫")
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}

// =========================================================================
// Additional Native Compose Illustrations for Secondary Redesigned Screens
// =========================================================================

@Composable
fun TransactionHeroIncomeIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(width = 110.dp, height = 74.dp)) {
        val w = size.width
        val h = size.height

        // Sparkle accents
        drawLine(Color(0xFF22C55E), Offset(w * 0.14f, h * 0.34f), Offset(w * 0.19f, h * 0.44f), 3.dp.toPx(), StrokeCap.Round)
        drawLine(Color(0xFFF59E0B), Offset(w * 0.08f, h * 0.50f), Offset(w * 0.16f, h * 0.56f), 3.dp.toPx(), StrokeCap.Round)
        drawLine(Color(0xFF6366F1), Offset(w * 0.85f, h * 0.38f), Offset(w * 0.91f, h * 0.32f), 3.dp.toPx(), StrokeCap.Round)

        // Green banknotes fan
        rotate(-12f, Offset(w * 0.44f, h * 0.38f)) {
            drawRoundRect(
                color = Color(0xFF4ADE80),
                topLeft = Offset(w * 0.30f, h * 0.12f),
                size = Size(w * 0.24f, h * 0.40f),
                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
            )
        }
        rotate(10f, Offset(w * 0.56f, h * 0.36f)) {
            drawRoundRect(
                color = Color(0xFF22C55E),
                topLeft = Offset(w * 0.46f, h * 0.10f),
                size = Size(w * 0.24f, h * 0.40f),
                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
            )
        }

        // Golden wallet body
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFFBBF24), Color(0xFFF59E0B))),
            topLeft = Offset(w * 0.28f, h * 0.38f),
            size = Size(w * 0.42f, h * 0.48f),
            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
        )
        drawRoundRect(
            color = Color(0xFFFDE68A),
            topLeft = Offset(w * 0.34f, h * 0.46f),
            size = Size(w * 0.22f, h * 0.08f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )

        // Green verified check badge
        val bc = Offset(w * 0.70f, h * 0.74f)
        drawCircle(color = Color.White, radius = h * 0.22f, center = bc)
        drawCircle(color = Color(0xFF16A34A), radius = h * 0.18f, center = bc)
        drawLine(Color.White, Offset(bc.x - 5.dp.toPx(), bc.y), Offset(bc.x - 1.dp.toPx(), bc.y + 4.dp.toPx()), 2.5.dp.toPx(), StrokeCap.Round)
        drawLine(Color.White, Offset(bc.x - 1.dp.toPx(), bc.y + 4.dp.toPx()), Offset(bc.x + 6.dp.toPx(), bc.y - 4.dp.toPx()), 2.5.dp.toPx(), StrokeCap.Round)
    }
}

@Composable
fun TransactionHeroExpenseIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(width = 110.dp, height = 74.dp)) {
        val w = size.width
        val h = size.height

        // Sparkle accents
        drawLine(Color(0xFFFB7185), Offset(w * 0.15f, h * 0.34f), Offset(w * 0.20f, h * 0.44f), 3.dp.toPx(), StrokeCap.Round)
        drawLine(Color(0xFFF59E0B), Offset(w * 0.84f, h * 0.34f), Offset(w * 0.90f, h * 0.28f), 3.dp.toPx(), StrokeCap.Round)

        // Shopping bag handle
        drawArc(
            color = Color(0xFFFB7185),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.38f, h * 0.08f),
            size = Size(w * 0.24f, h * 0.24f),
            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
        )

        // Coral shopping bag body
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFFB7185), Color(0xFFE11D48))),
            topLeft = Offset(w * 0.30f, h * 0.26f),
            size = Size(w * 0.40f, h * 0.60f),
            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
        )
        // Soft receipt slip peeking out
        drawRoundRect(
            color = Color.White.copy(alpha = 0.85f),
            topLeft = Offset(w * 0.38f, h * 0.40f),
            size = Size(w * 0.24f, h * 0.08f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.65f),
            topLeft = Offset(w * 0.38f, h * 0.54f),
            size = Size(w * 0.16f, h * 0.07f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )

        // Golden coin badge
        val cc = Offset(w * 0.72f, h * 0.74f)
        drawCircle(color = Color(0xFFD97706), radius = h * 0.19f, center = cc)
        drawCircle(color = Color(0xFFFCD34D), radius = h * 0.15f, center = Offset(cc.x - 1.dp.toPx(), cc.y - 1.dp.toPx()))
    }
}

@Composable
fun TransactionHeroTransferIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(width = 116.dp, height = 74.dp)) {
        val w = size.width
        val h = size.height

        fun drawMiniBank(leftFrac: Float, tintTop: Color, tintBottom: Color) {
            val left = w * leftFrac
            val bw = w * 0.30f
            val roof = Path().apply {
                moveTo(left, h * 0.54f)
                lineTo(left + bw / 2f, h * 0.36f)
                lineTo(left + bw, h * 0.54f)
                close()
            }
            drawPath(roof, brush = Brush.verticalGradient(listOf(tintTop, tintBottom)))
            drawRoundRect(
                color = tintTop,
                topLeft = Offset(left + bw * 0.08f, h * 0.56f),
                size = Size(bw * 0.84f, h * 0.28f),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            drawRoundRect(
                color = tintBottom,
                topLeft = Offset(left, h * 0.82f),
                size = Size(bw, h * 0.09f),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
        }

        drawMiniBank(0.10f, Color(0xFF93C5FD), Color(0xFF3B82F6))
        drawMiniBank(0.60f, Color(0xFF6EE7B7), Color(0xFF0EA5E9))

        // Curved transfer arc above
        val arc = Path().apply {
            moveTo(w * 0.28f, h * 0.28f)
            quadraticTo(w * 0.50f, h * 0.02f, w * 0.72f, h * 0.28f)
        }
        drawPath(arc, color = Color(0xFF1A5CF6), style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round))
        drawLine(Color(0xFF1A5CF6), Offset(w * 0.72f, h * 0.28f), Offset(w * 0.64f, h * 0.24f), 3.dp.toPx(), StrokeCap.Round)
        drawLine(Color(0xFF1A5CF6), Offset(w * 0.72f, h * 0.28f), Offset(w * 0.69f, h * 0.18f), 3.dp.toPx(), StrokeCap.Round)
    }
}

@Composable
fun AccountShieldIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(width = 76.dp, height = 70.dp)) {
        val w = size.width
        val h = size.height

        // Leaf accent
        val leaf = Path().apply {
            moveTo(w * 0.22f, h * 0.88f)
            quadraticTo(w * 0.02f, h * 0.56f, w * 0.24f, h * 0.44f)
            quadraticTo(w * 0.34f, h * 0.68f, w * 0.24f, h * 0.88f)
            close()
        }
        drawPath(leaf, color = Color(0xFF34D399))

        // Indigo-blue shield
        val shield = Path().apply {
            moveTo(w * 0.54f, h * 0.08f)
            lineTo(w * 0.86f, h * 0.22f)
            lineTo(w * 0.86f, h * 0.52f)
            quadraticTo(w * 0.84f, h * 0.80f, w * 0.54f, h * 0.92f)
            quadraticTo(w * 0.24f, h * 0.80f, w * 0.22f, h * 0.52f)
            lineTo(w * 0.22f, h * 0.22f)
            close()
        }
        drawPath(
            path = shield,
            brush = Brush.verticalGradient(listOf(Color(0xFF818CF8), Color(0xFF4F46E5)))
        )

        // Checkmark inside shield
        drawLine(Color.White, Offset(w * 0.41f, h * 0.52f), Offset(w * 0.50f, h * 0.62f), 3.5.dp.toPx(), StrokeCap.Round)
        drawLine(Color.White, Offset(w * 0.50f, h * 0.62f), Offset(w * 0.68f, h * 0.40f), 3.5.dp.toPx(), StrokeCap.Round)
    }
}

@Composable
fun CategoryInsightIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(width = 76.dp, height = 70.dp)) {
        val w = size.width
        val h = size.height

        // Leaf accent on right
        val leaf = Path().apply {
            moveTo(w * 0.78f, h * 0.86f)
            quadraticTo(w * 0.96f, h * 0.54f, w * 0.74f, h * 0.38f)
            quadraticTo(w * 0.68f, h * 0.64f, w * 0.76f, h * 0.86f)
            close()
        }
        drawPath(leaf, color = Color(0xFF4ADE80))

        // Stylized purple card/terminal
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF818CF8), Color(0xFF4F46E5))),
            topLeft = Offset(w * 0.14f, h * 0.12f),
            size = Size(w * 0.58f, h * 0.74f),
            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
        )
        drawRoundRect(
            color = Color(0xFFE0E7FF),
            topLeft = Offset(w * 0.22f, h * 0.24f),
            size = Size(w * 0.42f, h * 0.24f),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        )
        // Mini bar lines
        drawLine(Color(0xFF6366F1), Offset(w * 0.28f, h * 0.36f), Offset(w * 0.58f, h * 0.36f), 3.dp.toPx(), StrokeCap.Round)

        // Golden coins foreground
        drawCircle(color = Color(0xFFD97706), radius = h * 0.17f, center = Offset(w * 0.70f, h * 0.76f))
        drawCircle(color = Color(0xFFFCD34D), radius = h * 0.13f, center = Offset(w * 0.69f, h * 0.75f))
    }
}

@Composable
fun CalendarPromoIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(width = 76.dp, height = 70.dp)) {
        val w = size.width
        val h = size.height

        // Leaf accent
        val leaf = Path().apply {
            moveTo(w * 0.16f, h * 0.86f)
            quadraticTo(w * 0.02f, h * 0.54f, w * 0.20f, h * 0.40f)
            quadraticTo(w * 0.28f, h * 0.64f, w * 0.18f, h * 0.86f)
            close()
        }
        drawPath(leaf, color = Color(0xFF4ADE80))

        // Tilted Calendar page
        rotate(-8f, Offset(w * 0.52f, h * 0.50f)) {
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(w * 0.22f, h * 0.16f),
                size = Size(w * 0.60f, h * 0.66f),
                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
            )
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(Color(0xFF818CF8), Color(0xFF3B82F6))),
                topLeft = Offset(w * 0.22f, h * 0.16f),
                size = Size(w * 0.60f, h * 0.20f),
                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
            )
            // Calendar grid dots
            val cols = listOf(0.32f, 0.46f, 0.60f, 0.72f)
            val rows = listOf(0.48f, 0.60f, 0.72f)
            rows.forEachIndexed { rIdx, ry ->
                cols.forEachIndexed { cIdx, cx ->
                    val dotColor = if (rIdx == 1 && cIdx == 1) Color(0xFF22C55E) else Color(0xFFCBD5E1)
                    drawCircle(color = dotColor, radius = 3.dp.toPx(), center = Offset(w * cx, h * ry))
                }
            }
        }

        // Golden check circle bottom-right
        val bc = Offset(w * 0.76f, h * 0.76f)
        drawCircle(color = Color(0xFFF59E0B), radius = h * 0.17f, center = bc)
        drawCircle(color = Color(0xFFFCD34D), radius = h * 0.14f, center = bc)
        drawLine(Color.White, Offset(bc.x - 4.dp.toPx(), bc.y), Offset(bc.x - 1.dp.toPx(), bc.y + 3.dp.toPx()), 2.dp.toPx(), StrokeCap.Round)
        drawLine(Color.White, Offset(bc.x - 1.dp.toPx(), bc.y + 3.dp.toPx()), Offset(bc.x + 5.dp.toPx(), bc.y - 3.dp.toPx()), 2.dp.toPx(), StrokeCap.Round)
    }
}

@Composable
fun AddExpenseBannerIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(width = 96.dp, height = 74.dp)) {
        val w = size.width
        val h = size.height

        // Blue back shopping bag
        drawArc(
            color = Color(0xFF3B82F6),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.50f, h * 0.06f),
            size = Size(w * 0.22f, h * 0.22f),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF60A5FA), Color(0xFF2563EB))),
            topLeft = Offset(w * 0.42f, h * 0.20f),
            size = Size(w * 0.38f, h * 0.58f),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
        )

        // Pink front shopping bag
        drawArc(
            color = Color(0xFFFB7185),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.20f, h * 0.18f),
            size = Size(w * 0.20f, h * 0.20f),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFF472B6), Color(0xFFEC4899))),
            topLeft = Offset(w * 0.12f, h * 0.30f),
            size = Size(w * 0.38f, h * 0.56f),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
        )

        // Golden coin bottom-right
        val cc = Offset(w * 0.72f, h * 0.72f)
        drawCircle(color = Color(0xFFD97706), radius = h * 0.22f, center = cc)
        drawCircle(color = Color(0xFFFCD34D), radius = h * 0.18f, center = Offset(cc.x - 1.dp.toPx(), cc.y - 1.dp.toPx()))
    }
}

@Composable
fun AddIncomeBannerIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(width = 96.dp, height = 74.dp)) {
        val w = size.width
        val h = size.height

        // Rising emerald arrow behind coins
        val arrowShaft = Path().apply {
            moveTo(w * 0.70f, h * 0.80f)
            lineTo(w * 0.70f, h * 0.22f)
        }
        drawPath(arrowShaft, color = Color(0xFF16A34A), style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round))
        val arrowHead = Path().apply {
            moveTo(w * 0.54f, h * 0.30f)
            lineTo(w * 0.70f, h * 0.08f)
            lineTo(w * 0.86f, h * 0.30f)
            close()
        }
        drawPath(arrowHead, color = Color(0xFF22C55E))

        // Left stack of coins
        for (i in 0..3) {
            val y = h * (0.78f - i * 0.10f)
            drawOval(Color(0xFFD97706), Offset(w * 0.12f, y), Size(w * 0.34f, h * 0.12f))
            drawOval(Color(0xFFFBBF24), Offset(w * 0.12f, y - h * 0.03f), Size(w * 0.34f, h * 0.11f))
        }
        // Center taller stack
        for (i in 0..5) {
            val y = h * (0.78f - i * 0.10f)
            drawOval(Color(0xFFD97706), Offset(w * 0.36f, y), Size(w * 0.34f, h * 0.12f))
            drawOval(Color(0xFFFCD34D), Offset(w * 0.36f, y - h * 0.03f), Size(w * 0.34f, h * 0.11f))
        }
    }
}

