package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.PartySoundEngine
import com.example.data.GiftEffectType
import com.example.data.GiftEvent
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NightVoid
import com.example.ui.theme.VictoryMint
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GiftEffectOverlay(
    event: GiftEvent?,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }
    var visible by remember(event?.id, event?.giftName, event?.effectType) {
        mutableStateOf(event != null)
    }

    LaunchedEffect(event?.id, event?.giftName, event?.effectType, event?.durationSec) {
        if (event != null) {
            visible = true
            PartySoundEngine.playGiftEffect(event.parsedEffectType)
            progress.snapTo(0f)
            val durationMs = event.clampedDurationSec * 1000
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = durationMs, easing = LinearEasing)
            )
            visible = false
            onFinished()
        } else {
            visible = false
        }
    }

    AnimatedVisibility(
        visible = visible && event != null,
        enter = fadeIn(tween(220)) + scaleIn(
            initialScale = 0.85f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
        ),
        exit = fadeOut(tween(260)) + scaleOut(targetScale = 0.92f),
        modifier = modifier
            .fillMaxSize()
            .testTag("gift_effect_overlay")
    ) {
        if (event != null) {
            val accent = Color(event.accentColorLong)
            val effect = event.parsedEffectType
            val t = progress.value

            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    when (effect) {
                        GiftEffectType.SPARKLE_BURST -> drawSparkleBurst(t, accent)
                        GiftEffectType.ROCKET_LAUNCH -> drawRocketLaunch(t, accent)
                        GiftEffectType.NEON_FIREWORKS -> drawNeonFireworks(t, accent)
                        GiftEffectType.HEART_RAIN -> drawHeartRain(t, accent)
                        GiftEffectType.CROWN_HALO -> drawCrownHalo(t, accent)
                    }
                }

                // Floating Celebration Banner Card
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = NightVoid.copy(alpha = 0.88f),
                    border = BorderStroke(1.5.dp, accent.copy(alpha = 0.85f)),
                    shadowElevation = 12.dp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 72.dp, start = 20.dp, end = 20.dp)
                        .widthIn(max = 420.dp)
                        .clickable {
                            visible = false
                            onFinished()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = accent.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                            modifier = Modifier.size(54.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(event.giftEmoji, fontSize = 28.sp)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${event.senderName} enviou ${event.giftName}!",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Para: ${event.recipientName} • ${effect.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (event.xpBonus > 0L) {
                                Text(
                                    text = "+${event.xpBonus} XP bônus na festa!",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VictoryMint
                                )
                            }
                        }
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Fechar efeito",
                            tint = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawSparkleBurst(t: Float, accent: Color) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.48f
    val maxR = size.minDimension * 0.48f
    val palette = listOf(accent, ArcadeGold, NeonCyan, Color.White)

    // Expanding glow ring
    val ringProgress = (t * 1.4f).coerceIn(0f, 1f)
    drawCircle(
        color = accent.copy(alpha = (1f - ringProgress) * 0.45f),
        radius = maxR * ringProgress,
        center = Offset(cx, cy),
        style = Stroke(width = 6f)
    )

    // Radiating stars
    for (i in 0 until 28) {
        val angle = (i * (2.0 * PI / 28.0)) + t * 1.8
        val wave = ((t * 1.6f + (i % 4) * 0.14f) % 1f)
        val dist = maxR * (0.15f + wave * 0.95f)
        val px = cx + (cos(angle) * dist).toFloat()
        val py = cy + (sin(angle) * dist).toFloat()
        val color = palette[i % palette.size].copy(alpha = (1f - wave) * 0.9f)
        val starRadius = (8f + (i % 3) * 4f) * (1f - wave * 0.4f)
        drawStarBurst(Offset(px, py), starRadius, color)
    }
}

private fun DrawScope.drawRocketLaunch(t: Float, accent: Color) {
    val cx = size.width * 0.5f + sin(t * 18f) * 14f
    val startY = size.height * 0.92f
    val endY = size.height * 0.16f
    val rocketY = startY + (endY - startY) * (1f - (1f - t) * (1f - t))

    // Launch shockwave near bottom
    val baseRing = (t * 2.2f).coerceIn(0f, 1f)
    drawCircle(
        color = accent.copy(alpha = (1f - baseRing) * 0.55f),
        radius = size.minDimension * 0.35f * baseRing,
        center = Offset(size.width * 0.5f, startY - 30f),
        style = Stroke(width = 8f)
    )

    // Exhaust flame trail particles
    val trailColors = listOf(ArcadeGold, NeonMagenta, accent, NeonCyan)
    for (i in 0 until 26) {
        val age = (i / 26f)
        val py = rocketY + 38f + age * 260f
        val drift = sin(t * 25f + i * 1.7f) * (12f + age * 36f)
        val alpha = ((1f - age) * (1f - t * 0.35f)).coerceIn(0f, 1f)
        drawCircle(
            color = trailColors[i % trailColors.size].copy(alpha = alpha * 0.85f),
            radius = (14f * (1f - age * 0.7f)).coerceAtLeast(3f),
            center = Offset(cx + drift, py)
        )
    }

    // Stylized geometric neon rocket hull
    val hull = Path().apply {
        moveTo(cx, rocketY - 46f)
        lineTo(cx + 24f, rocketY + 14f)
        lineTo(cx - 24f, rocketY + 14f)
        close()
    }
    drawPath(hull, color = Color.White.copy(alpha = 0.95f))
    drawPath(hull, color = accent, style = Stroke(width = 5f))
    drawCircle(color = NeonCyan, radius = 9f, center = Offset(cx, rocketY - 8f))
}

private fun DrawScope.drawNeonFireworks(t: Float, accent: Color) {
    val centers = listOf(
        Offset(size.width * 0.28f, size.height * 0.34f),
        Offset(size.width * 0.72f, size.height * 0.40f),
        Offset(size.width * 0.50f, size.height * 0.28f)
    )
    val colors = listOf(accent, NeonCyan, NeonMagenta, ArcadeGold, VictoryMint)

    centers.forEachIndexed { idx, center ->
        val localT = ((t * 1.6f - idx * 0.25f) % 1f).coerceIn(0f, 1f)
        if (localT > 0.02f) {
            val burstR = size.minDimension * 0.34f * localT
            val fade = (1f - localT).coerceIn(0f, 1f)
            val mainColor = colors[idx % colors.size]
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(mainColor.copy(alpha = fade * 0.32f), Color.Transparent),
                    center = center,
                    radius = burstR.coerceAtLeast(10f)
                ),
                radius = burstR.coerceAtLeast(10f),
                center = center
            )
            for (ray in 0 until 18) {
                val angle = ray * (2.0 * PI / 18.0)
                val inner = Offset(
                    center.x + (cos(angle) * burstR * 0.32f).toFloat(),
                    center.y + (sin(angle) * burstR * 0.32f).toFloat()
                )
                val outer = Offset(
                    center.x + (cos(angle) * burstR).toFloat(),
                    center.y + (sin(angle) * burstR).toFloat()
                )
                drawLine(
                    color = colors[(ray + idx) % colors.size].copy(alpha = fade * 0.92f),
                    start = inner,
                    end = outer,
                    strokeWidth = 4.5f,
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = Color.White.copy(alpha = fade),
                    radius = 4.5f,
                    center = outer
                )
            }
        }
    }
}

private fun DrawScope.drawHeartRain(t: Float, accent: Color) {
    val colors = listOf(NeonMagenta, accent, Color(0xFFFF6B9D), ArcadeGold)
    for (i in 0 until 20) {
        val seedX = ((i * 73 + 19) % 100) / 100f
        val speed = 0.75f + (i % 4) * 0.22f
        val yProg = ((t * speed + (i % 5) * 0.17f) % 1.1f)
        val py = size.height * (0.95f - yProg * 0.95f)
        val px = size.width * (0.1f + seedX * 0.8f) + sin(t * 7f + i) * 24f
        val alpha = (1f - (yProg / 1.1f)).coerceIn(0f, 1f)
        val heartSize = 22f + (i % 3) * 10f
        drawVectorHeart(
            center = Offset(px, py),
            sizePx = heartSize,
            color = colors[i % colors.size].copy(alpha = alpha * 0.9f)
        )
    }
}

private fun DrawScope.drawCrownHalo(t: Float, accent: Color) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.45f
    val radius = size.minDimension * 0.30f

    // Radial VIP aura
    drawCircle(
        brush = Brush.radialGradient(
            listOf(ArcadeGold.copy(alpha = 0.35f * (1f - t * 0.2f)), Color.Transparent),
            center = Offset(cx, cy),
            radius = radius * 1.4f
        ),
        radius = radius * 1.4f,
        center = Offset(cx, cy)
    )

    // Rotating golden halo rays & orbiting diamonds
    for (i in 0 until 12) {
        val angle = i * (2.0 * PI / 12.0) + t * 2.0 * PI
        val rInner = radius * 0.45f
        val rOuter = radius * (0.95f + 0.15f * sin(t * 10f + i))
        drawLine(
            color = ArcadeGold.copy(alpha = 0.72f),
            start = Offset(cx + (cos(angle) * rInner).toFloat(), cy + (sin(angle) * rInner).toFloat()),
            end = Offset(cx + (cos(angle) * rOuter).toFloat(), cy + (sin(angle) * rOuter).toFloat()),
            strokeWidth = 4f,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = if (i % 2 == 0) accent else Color.White,
            radius = 7f,
            center = Offset(cx + (cos(angle) * (rOuter + 14f)).toFloat(), cy + (sin(angle) * (rOuter + 14f)).toFloat())
        )
    }
    drawCircle(
        color = ArcadeGold.copy(alpha = 0.85f),
        radius = radius * 0.46f,
        center = Offset(cx, cy),
        style = Stroke(width = 6f)
    )
}

private fun DrawScope.drawStarBurst(center: Offset, radius: Float, color: Color) {
    drawLine(
        color = color,
        start = Offset(center.x - radius, center.y),
        end = Offset(center.x + radius, center.y),
        strokeWidth = 3.5f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = color,
        start = Offset(center.x, center.y - radius),
        end = Offset(center.x, center.y + radius),
        strokeWidth = 3.5f,
        cap = StrokeCap.Round
    )
    drawCircle(color = Color.White.copy(alpha = color.alpha), radius = radius * 0.3f, center = center)
}

private fun DrawScope.drawVectorHeart(center: Offset, sizePx: Float, color: Color) {
    val half = sizePx * 0.5f
    val path = Path().apply {
        moveTo(center.x, center.y + half * 0.85f)
        cubicTo(
            center.x - sizePx * 0.9f, center.y + half * 0.1f,
            center.x - sizePx * 0.65f, center.y - sizePx * 0.65f,
            center.x, center.y - half * 0.25f
        )
        cubicTo(
            center.x + sizePx * 0.65f, center.y - sizePx * 0.65f,
            center.x + sizePx * 0.9f, center.y + half * 0.1f,
            center.x, center.y + half * 0.85f
        )
        close()
    }
    drawPath(path, color = color)
}
