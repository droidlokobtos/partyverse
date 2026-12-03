package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.AvatarConfig

object AvatarCatalog {
    val skinTones = listOf(
        Color(0xFFFFDFC4),
        Color(0xFFF3C6A5),
        Color(0xFFE0A47A),
        Color(0xFFC28157),
        Color(0xFF935A39),
        Color(0xFF633A22)
    )
    val hairColors = listOf(
        Color(0xFF1D1B2A),
        Color(0xFF5D3A24),
        Color(0xFFF6C65B),
        Color(0xFFFF4D94),
        Color(0xFF00E5FF),
        Color(0xFF9B5CFF),
        Color(0xFFFF6B4A)
    )
    val outfitColors = listOf(
        Color(0xFF00C2FF),
        Color(0xFFFF3D8B),
        Color(0xFF8B5CF6),
        Color(0xFF2EE59D),
        Color(0xFFFFB703),
        Color(0xFF3A4999)
    )
    val auraPalettes = listOf(
        listOf(Color(0xFF00E5FF), Color(0xFF8B5CF6)),
        listOf(Color(0xFFFF3D8B), Color(0xFFFFC93C)),
        listOf(Color(0xFF2EE59D), Color(0xFF00C2FF)),
        listOf(Color(0xFFFF9F1C), Color(0xFFFF3D8B)),
        listOf(Color(0xFF7B2CBF), Color(0xFF00F5D4)),
        listOf(Color(0xFFFFD166), Color(0xFFEF476F))
    )
    val hairNames = listOf("Espetado", "Bob Neon", "Cacheado", "Coques", "Franja", "Topete")
    val eyeNames = listOf("Clássico", "Piscadinha", "Estrelas", "Zen", "Brilho", "Alegre")
    val accessoryNames = listOf("Nenhum", "Óculos Neon", "Headset", "Coroa VIP", "Orelhinhas", "Halo")
    val outfitNames = listOf("Ciano", "Magenta", "Violeta", "Menta", "Ouro", "Espacial")
    val auraNames = listOf("Ciber", "Sunset", "Aurora", "Fogo", "Galáxia", "Estrela")
}

@Composable
fun PartyAvatar(
    config: AvatarConfig,
    size: Dp = 64.dp,
    modifier: Modifier = Modifier,
    speaking: Boolean = false,
    description: String = "Avatar do jogador"
) {
    val skin = AvatarCatalog.skinTones[config.skin.coerceIn(0, AvatarCatalog.skinTones.lastIndex)]
    val hairColor = AvatarCatalog.hairColors[config.hairColor.coerceIn(0, AvatarCatalog.hairColors.lastIndex)]
    val outfit = AvatarCatalog.outfitColors[config.outfit.coerceIn(0, AvatarCatalog.outfitColors.lastIndex)]
    val aura = AvatarCatalog.auraPalettes[config.aura.coerceIn(0, AvatarCatalog.auraPalettes.lastIndex)]

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = description }
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val r = minOf(w, h) / 2f

            // Outer glowing aura ring
            drawCircle(
                brush = Brush.sweepGradient(aura + aura.first()),
                radius = r,
                center = Offset(cx, cy)
            )
            // Inner backdrop
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(aura.first().copy(alpha = 0.42f), Color(0xFF171038)),
                    center = Offset(cx, cy * 0.85f),
                    radius = r * 0.9f
                ),
                radius = r * (if (speaking) 0.86f else 0.90f),
                center = Offset(cx, cy)
            )

            // Shoulders / Outfit
            drawRoundRect(
                color = outfit,
                topLeft = Offset(cx - r * 0.56f, cy + r * 0.30f),
                size = Size(r * 1.12f, r * 0.58f),
                cornerRadius = CornerRadius(r * 0.35f, r * 0.35f)
            )
            // Outfit collar accent
            drawArc(
                color = Color.White.copy(alpha = 0.25f),
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(cx - r * 0.20f, cy + r * 0.22f),
                size = Size(r * 0.40f, r * 0.24f),
                style = Stroke(width = r * 0.06f, cap = StrokeCap.Round)
            )

            // Back hair layer for long / twin-bun styles
            when (config.hair % 6) {
                1 -> {
                    drawRoundRect(
                        color = hairColor,
                        topLeft = Offset(cx - r * 0.44f, cy - r * 0.36f),
                        size = Size(r * 0.88f, r * 0.72f),
                        cornerRadius = CornerRadius(r * 0.36f, r * 0.36f)
                    )
                }
                2 -> {
                    drawCircle(hairColor, radius = r * 0.46f, center = Offset(cx, cy - r * 0.14f))
                    drawCircle(hairColor, radius = r * 0.24f, center = Offset(cx - r * 0.34f, cy - r * 0.22f))
                    drawCircle(hairColor, radius = r * 0.24f, center = Offset(cx + r * 0.34f, cy - r * 0.22f))
                }
                3 -> {
                    drawCircle(hairColor, radius = r * 0.21f, center = Offset(cx - r * 0.38f, cy - r * 0.42f))
                    drawCircle(hairColor, radius = r * 0.21f, center = Offset(cx + r * 0.38f, cy - r * 0.42f))
                }
            }

            // Neck
            drawRoundRect(
                color = skin.copy(alpha = 0.92f),
                topLeft = Offset(cx - r * 0.13f, cy + r * 0.18f),
                size = Size(r * 0.26f, r * 0.22f),
                cornerRadius = CornerRadius(r * 0.10f, r * 0.10f)
            )

            // Ears
            drawCircle(skin, radius = r * 0.10f, center = Offset(cx - r * 0.35f, cy - r * 0.02f))
            drawCircle(skin, radius = r * 0.10f, center = Offset(cx + r * 0.35f, cy - r * 0.02f))

            // Head
            drawCircle(
                color = skin,
                radius = r * 0.36f,
                center = Offset(cx, cy - r * 0.06f)
            )

            // Blush cheeks
            drawCircle(Color(0xFFFF6B9D).copy(alpha = 0.28f), radius = r * 0.08f, center = Offset(cx - r * 0.19f, cy + r * 0.04f))
            drawCircle(Color(0xFFFF6B9D).copy(alpha = 0.28f), radius = r * 0.08f, center = Offset(cx + r * 0.19f, cy + r * 0.04f))

            // Front Hair
            when (config.hair % 6) {
                0 -> {
                    val path = Path().apply {
                        moveTo(cx - r * 0.37f, cy - r * 0.14f)
                        lineTo(cx - r * 0.26f, cy - r * 0.50f)
                        lineTo(cx - r * 0.08f, cy - r * 0.36f)
                        lineTo(cx + r * 0.05f, cy - r * 0.54f)
                        lineTo(cx + r * 0.20f, cy - r * 0.36f)
                        lineTo(cx + r * 0.36f, cy - r * 0.44f)
                        lineTo(cx + r * 0.37f, cy - r * 0.14f)
                        close()
                    }
                    drawPath(path, hairColor)
                }
                4 -> {
                    drawArc(
                        color = hairColor,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(cx - r * 0.38f, cy - r * 0.46f),
                        size = Size(r * 0.76f, r * 0.52f)
                    )
                }
                5 -> {
                    drawOval(
                        color = hairColor,
                        topLeft = Offset(cx - r * 0.34f, cy - r * 0.50f),
                        size = Size(r * 0.72f, r * 0.34f)
                    )
                }
                else -> {
                    drawArc(
                        color = hairColor,
                        startAngle = 185f,
                        sweepAngle = 170f,
                        useCenter = true,
                        topLeft = Offset(cx - r * 0.37f, cy - r * 0.44f),
                        size = Size(r * 0.74f, r * 0.46f)
                    )
                }
            }

            // Eyes
            val eyeY = cy - r * 0.05f
            val leftEyeX = cx - r * 0.14f
            val rightEyeX = cx + r * 0.14f
            val eyeDark = Color(0xFF171038)
            when (config.eyes % 6) {
                1 -> { // Wink
                    drawCircle(eyeDark, radius = r * 0.052f, center = Offset(leftEyeX, eyeY))
                    drawCircle(Color.White, radius = r * 0.018f, center = Offset(leftEyeX - r * 0.015f, eyeY - r * 0.015f))
                    drawArc(
                        color = eyeDark,
                        startAngle = 190f,
                        sweepAngle = 160f,
                        useCenter = false,
                        topLeft = Offset(rightEyeX - r * 0.06f, eyeY - r * 0.03f),
                        size = Size(r * 0.12f, r * 0.08f),
                        style = Stroke(width = r * 0.035f, cap = StrokeCap.Round)
                    )
                }
                2 -> { // Star sparkle eyes
                    drawCircle(Color(0xFFFFC93C), radius = r * 0.062f, center = Offset(leftEyeX, eyeY))
                    drawCircle(Color(0xFFFFC93C), radius = r * 0.062f, center = Offset(rightEyeX, eyeY))
                    drawCircle(Color.White, radius = r * 0.025f, center = Offset(leftEyeX, eyeY))
                    drawCircle(Color.White, radius = r * 0.025f, center = Offset(rightEyeX, eyeY))
                }
                3 -> { // Zen closed arcs
                    drawArc(eyeDark, 190f, 160f, false, Offset(leftEyeX - r * 0.06f, eyeY - r * 0.02f), Size(r * 0.12f, r * 0.08f), style = Stroke(r * 0.035f, cap = StrokeCap.Round))
                    drawArc(eyeDark, 190f, 160f, false, Offset(rightEyeX - r * 0.06f, eyeY - r * 0.02f), Size(r * 0.12f, r * 0.08f), style = Stroke(r * 0.035f, cap = StrokeCap.Round))
                }
                4 -> { // Glowing cyan anime eyes
                    drawCircle(Color(0xFF00E5FF), radius = r * 0.06f, center = Offset(leftEyeX, eyeY))
                    drawCircle(Color(0xFF00E5FF), radius = r * 0.06f, center = Offset(rightEyeX, eyeY))
                    drawCircle(eyeDark, radius = r * 0.03f, center = Offset(leftEyeX, eyeY))
                    drawCircle(eyeDark, radius = r * 0.03f, center = Offset(rightEyeX, eyeY))
                    drawCircle(Color.White, radius = r * 0.018f, center = Offset(leftEyeX - r * 0.02f, eyeY - r * 0.02f))
                    drawCircle(Color.White, radius = r * 0.018f, center = Offset(rightEyeX - r * 0.02f, eyeY - r * 0.02f))
                }
                else -> { // Classic glossy eyes
                    drawCircle(eyeDark, radius = r * 0.055f, center = Offset(leftEyeX, eyeY))
                    drawCircle(eyeDark, radius = r * 0.055f, center = Offset(rightEyeX, eyeY))
                    drawCircle(Color.White, radius = r * 0.02f, center = Offset(leftEyeX - r * 0.018f, eyeY - r * 0.018f))
                    drawCircle(Color.White, radius = r * 0.02f, center = Offset(rightEyeX - r * 0.018f, eyeY - r * 0.018f))
                }
            }

            // Friendly Smile
            drawArc(
                color = Color(0xFF5A2A2A),
                startAngle = 15f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(cx - r * 0.12f, cy + r * 0.02f),
                size = Size(r * 0.24f, r * 0.16f),
                style = Stroke(width = r * 0.038f, cap = StrokeCap.Round)
            )

            // Accessories
            when (config.accessory % 6) {
                1 -> { // Neon visor sunglasses
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(Color(0xFF00E5FF), Color(0xFFFF3D8B))),
                        topLeft = Offset(cx - r * 0.30f, eyeY - r * 0.08f),
                        size = Size(r * 0.60f, r * 0.16f),
                        cornerRadius = CornerRadius(r * 0.06f, r * 0.06f)
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.65f),
                        start = Offset(cx - r * 0.22f, eyeY - r * 0.03f),
                        end = Offset(cx - r * 0.06f, eyeY - r * 0.03f),
                        strokeWidth = r * 0.025f,
                        cap = StrokeCap.Round
                    )
                }
                2 -> { // Pro Gaming Headset
                    drawArc(
                        color = Color(0xFF00E5FF),
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(cx - r * 0.42f, cy - r * 0.48f),
                        size = Size(r * 0.84f, r * 0.80f),
                        style = Stroke(width = r * 0.065f, cap = StrokeCap.Round)
                    )
                    drawRoundRect(Color(0xFFFF3D8B), Offset(cx - r * 0.47f, cy - r * 0.16f), Size(r * 0.14f, r * 0.28f), CornerRadius(r * 0.06f, r * 0.06f))
                    drawRoundRect(Color(0xFFFF3D8B), Offset(cx + r * 0.33f, cy - r * 0.16f), Size(r * 0.14f, r * 0.28f), CornerRadius(r * 0.06f, r * 0.06f))
                }
                3 -> { // Gold Crown
                    val crown = Path().apply {
                        moveTo(cx - r * 0.22f, cy - r * 0.40f)
                        lineTo(cx - r * 0.24f, cy - r * 0.64f)
                        lineTo(cx - r * 0.08f, cy - r * 0.50f)
                        lineTo(cx, cy - r * 0.68f)
                        lineTo(cx + r * 0.08f, cy - r * 0.50f)
                        lineTo(cx + r * 0.24f, cy - r * 0.64f)
                        lineTo(cx + r * 0.22f, cy - r * 0.40f)
                        close()
                    }
                    drawPath(crown, Color(0xFFFFC93C))
                }
                4 -> { // Neon Cat Ears
                    val leftEar = Path().apply {
                        moveTo(cx - r * 0.32f, cy - r * 0.32f)
                        lineTo(cx - r * 0.38f, cy - r * 0.62f)
                        lineTo(cx - r * 0.12f, cy - r * 0.42f)
                        close()
                    }
                    val rightEar = Path().apply {
                        moveTo(cx + r * 0.32f, cy - r * 0.32f)
                        lineTo(cx + r * 0.38f, cy - r * 0.62f)
                        lineTo(cx + r * 0.12f, cy - r * 0.42f)
                        close()
                    }
                    drawPath(leftEar, Color(0xFFFF3D8B))
                    drawPath(rightEar, Color(0xFFFF3D8B))
                }
                5 -> { // Floating Halo
                    drawOval(
                        color = Color(0xFFFFC93C),
                        topLeft = Offset(cx - r * 0.26f, cy - r * 0.66f),
                        size = Size(r * 0.52f, r * 0.14f),
                        style = Stroke(width = r * 0.045f)
                    )
                }
            }
        }
    }
}
