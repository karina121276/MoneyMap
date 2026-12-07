package com.thecorporatedeveloper.moneymap.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thecorporatedeveloper.moneymap.BuildConfig
import com.thecorporatedeveloper.moneymap.ui.components.RedesignPalette
import com.thecorporatedeveloper.moneymap.ui.components.SplashHeroIllustration
import com.thecorporatedeveloper.moneymap.ui.components.isMoneyMapDarkTheme
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    isDataLoaded: Boolean = true,
    autoNavigate: Boolean = true,
    onTimeout: () -> Unit
) {
    val isDark = isMoneyMapDarkTheme()
    val accent = RedesignPalette.accentBlue()
    val alphaAnim = remember { Animatable(0f) }
    val progressAnim = remember { Animatable(0.35f) }

    LaunchedEffect(Unit) {
        alphaAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
        )
    }

    // Tied strictly to real app data readiness — no artificial blocking multi-second splash delay
    LaunchedEffect(isDataLoaded, autoNavigate) {
        if (!autoNavigate) return@LaunchedEffect
        if (isDataLoaded) {
            progressAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
            )
            delay(120)
            onTimeout()
        } else {
            progressAnim.animateTo(
                targetValue = 0.78f,
                animationSpec = tween(durationMillis = 500, easing = LinearEasing)
            )
        }
    }

    val canvasBg = if (isDark) MaterialTheme.colorScheme.background else Color.White
    val wavePrimary = if (isDark) Color(0xFF132440) else Color(0xFFE6F0FF)
    val waveSecondary = if (isDark) Color(0xFF0E1B30) else Color(0xFFF1F7FF)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBg)
            .testTag("splash_screen_root")
    ) {
        // Subtle curved top and bottom wave accents matching MoneyMap branding
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val topWave = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.14f)
                quadraticTo(w * 0.72f, h * 0.04f, w * 0.36f, h * 0.12f)
                quadraticTo(w * 0.14f, h * 0.16f, 0f, h * 0.11f)
                close()
            }
            drawPath(topWave, waveSecondary)

            val topRightAccent = Path().apply {
                moveTo(w * 0.58f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.11f)
                quadraticTo(w * 0.80f, h * 0.09f, w * 0.58f, 0f)
                close()
            }
            drawPath(topRightAccent, wavePrimary)

            val bottomWave = Path().apply {
                moveTo(0f, h)
                lineTo(w, h)
                lineTo(w, h * 0.89f)
                quadraticTo(w * 0.76f, h * 0.98f, w * 0.38f, h * 0.93f)
                quadraticTo(w * 0.14f, h * 0.90f, 0f, h * 0.95f)
                close()
            }
            drawPath(bottomWave, wavePrimary)

            drawCircle(
                color = waveSecondary,
                radius = w * 0.34f,
                center = Offset(w * 0.08f, h * 0.95f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp, vertical = 20.dp)
                .alpha(alphaAnim.value),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Brand Section
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 24.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = if (isDark) RedesignPalette.cardSurface() else Color.White,
                    shadowElevation = if (isDark) 0.dp else 10.dp,
                    modifier = Modifier.size(86.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        SplashLogoMark(modifier = Modifier.size(56.dp))
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "MoneyMap",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent,
                    letterSpacing = (-0.5).sp,
                    modifier = Modifier.testTag("splash_app_title")
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Track  •  Plan  •  Grow",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = RedesignPalette.secondaryInk()
                )
            }

            // Center Illustration & Tagline
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                SplashHeroIllustration(
                    modifier = Modifier.size(width = 232.dp, height = 166.dp)
                )

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "Your Personal Finance Companion",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = RedesignPalette.primaryInk(),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Track expenses, set budgets, analyze spending and take control of your money — completely offline & private.",
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = RedesignPalette.secondaryInk(),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )

                Spacer(modifier = Modifier.height(22.dp))

                // Real data-readiness loading bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.68f)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = if (isDark) 0.25f else 0.16f))
                        .testTag("splash_progress_bar")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressAnim.value.coerceIn(0.15f, 1f))
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(accent, accent.copy(alpha = 0.85f))
                                )
                            )
                    )
                }
            }

            // Bottom Trust Badges & Real BuildConfig Version
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Top
                ) {
                    SplashTrustBadge(
                        icon = Icons.Default.Shield,
                        label = "100%\nPrivate",
                        iconTint = accent,
                        bgColor = RedesignPalette.pastelBlueSurface()
                    )
                    SplashTrustBadge(
                        icon = Icons.Default.WifiOff,
                        label = "Works\nOffline",
                        iconTint = RedesignPalette.transferText(),
                        bgColor = RedesignPalette.pastelPurpleSurface()
                    )
                    SplashTrustBadge(
                        icon = Icons.Default.Bolt,
                        label = "Fast &\nLightweight",
                        iconTint = Color(0xFFF59E0B),
                        bgColor = RedesignPalette.pastelPeachSurface()
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "Made in India \uD83C\uDDEE\uD83C\uDDF3 \u2764\uFE0F",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = RedesignPalette.secondaryInk()
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Version ${BuildConfig.VERSION_NAME}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = RedesignPalette.secondaryInk().copy(alpha = 0.85f),
                    modifier = Modifier.testTag("splash_version_text")
                )
            }
        }
    }
}

@Composable
private fun SplashTrustBadge(
    icon: ImageVector,
    label: String,
    iconTint: Color,
    bgColor: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(86.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(bgColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label.replace("\n", " "),
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = RedesignPalette.primaryInk(),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun SplashLogoMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        val barColors = listOf(Color(0xFF0EA5E9), Color(0xFF10B981), Color(0xFF16A34A))
        val barWidth = w * 0.11f
        barColors.forEachIndexed { idx, col ->
            val left = w * (0.44f + idx * 0.14f)
            val barH = h * (0.24f + idx * 0.14f)
            drawRoundRect(
                color = col,
                topLeft = Offset(left, h * 0.86f - barH),
                size = androidx.compose.ui.geometry.Size(barWidth, barH),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }

        val mPath = Path().apply {
            moveTo(w * 0.14f, h * 0.80f)
            lineTo(w * 0.30f, h * 0.34f)
            lineTo(w * 0.50f, h * 0.58f)
            lineTo(w * 0.82f, h * 0.22f)
        }
        drawPath(
            path = mPath,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF1A5CF6), Color(0xFF06B6D4), Color(0xFF16A34A)),
                start = Offset(0f, h),
                end = Offset(w, 0f)
            ),
            style = androidx.compose.ui.graphics.drawscope.Stroke(
                width = w * 0.14f,
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
                join = androidx.compose.ui.graphics.StrokeJoin.Round
            )
        )

        val head = Path().apply {
            moveTo(w * 0.65f, h * 0.20f)
            lineTo(w * 0.86f, h * 0.18f)
            lineTo(w * 0.84f, h * 0.39f)
        }
        drawPath(
            path = head,
            color = Color(0xFF16A34A),
            style = androidx.compose.ui.graphics.drawscope.Stroke(
                width = w * 0.11f,
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
                join = androidx.compose.ui.graphics.StrokeJoin.Round
            )
        )
    }
}

