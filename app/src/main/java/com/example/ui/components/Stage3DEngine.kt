package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.data.AvatarConfig
import com.example.data.StageLightingTheme
import com.example.data.StageSceneMode
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.VictoryMint
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

object Stage3DMath {
    const val CAMERA_DISTANCE = 5.4f
    const val FOV_SCALE = 1.25f

    @Immutable
    data class Vec3(val x: Float, val y: Float, val z: Float) {
        operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
        operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
        operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
        fun dot(o: Vec3): Float = x * o.x + y * o.y + z * o.z
        fun cross(o: Vec3): Vec3 = Vec3(
            y * o.z - z * o.y,
            z * o.x - x * o.z,
            x * o.y - y * o.x
        )

        fun length(): Float = kotlin.math.sqrt(x * x + y * y + z * z)
        fun normalized(): Vec3 {
            val len = length()
            return if (len > 1e-5f) Vec3(x / len, y / len, z / len) else Vec3(0f, 0f, -1f)
        }
    }

    @Immutable
    data class ProjectedPoint(
        val x: Float,
        val y: Float,
        val depth: Float,
        val scale: Float
    )

    fun degToRad(deg: Float): Float = (deg * PI / 180.0).toFloat()

    fun transformPoint(p: Vec3, yawRad: Float, pitchRad: Float): Vec3 {
        val cy = cos(yawRad)
        val sy = sin(yawRad)
        val x1 = p.x * cy + p.z * sy
        val z1 = -p.x * sy + p.z * cy
        val y1 = p.y

        val cp = cos(pitchRad)
        val sp = sin(pitchRad)
        val y2 = y1 * cp - z1 * sp
        val z2 = y1 * sp + z1 * cp
        return Vec3(x1, y2, z2)
    }

    fun project(
        transformed: Vec3,
        width: Float,
        height: Float,
        zoom: Float = 1f,
        centerYRatio: Float = 0.54f
    ): ProjectedPoint {
        val dz = (CAMERA_DISTANCE + transformed.z).coerceAtLeast(0.45f)
        val scale = (min(width, height) * FOV_SCALE * zoom) / dz
        return ProjectedPoint(
            x = width * 0.5f + transformed.x * scale,
            y = height * centerYRatio + transformed.y * scale,
            depth = transformed.z,
            scale = scale
        )
    }
}

private sealed interface DrawPrimitive3D {
    val avgZ: Float

    data class Poly(
        override val avgZ: Float,
        val points: List<Offset>,
        val fillColor: Color,
        val strokeColor: Color? = null,
        val strokeWidth: Float = 1.2f
    ) : DrawPrimitive3D

    data class Sphere(
        override val avgZ: Float,
        val center: Offset,
        val radiusPx: Float,
        val baseColor: Color,
        val highlightColor: Color,
        val specular: Boolean = true
    ) : DrawPrimitive3D

    data class Segment(
        override val avgZ: Float,
        val a: Offset,
        val b: Offset,
        val color: Color,
        val strokeWidthPx: Float
    ) : DrawPrimitive3D
}

private data class StageLightingPalette(
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val keyGlow: Color,
    val rimGlow: Color,
    val pedestalBase: Color,
    val pedestalTop: Color,
    val floorAccent: Color
)

private fun lightingPaletteFor(theme: StageLightingTheme): StageLightingPalette = when (theme) {
    StageLightingTheme.NEON_CYBER -> StageLightingPalette(
        bgTop = Color(0xFF0A061C),
        bgMid = Color(0xFF1A1044),
        bgBottom = Color(0xFF0A1B3B),
        keyGlow = NeonCyan,
        rimGlow = NeonMagenta,
        pedestalBase = Color(0xFF1D164A),
        pedestalTop = Color(0xFF2B2168),
        floorAccent = NeonCyan
    )
    StageLightingTheme.GOLD_VIP -> StageLightingPalette(
        bgTop = Color(0xFF110A06),
        bgMid = Color(0xFF2B193D),
        bgBottom = Color(0xFF191208),
        keyGlow = ArcadeGold,
        rimGlow = NeonMagenta,
        pedestalBase = Color(0xFF2B2118),
        pedestalTop = Color(0xFF47331E),
        floorAccent = ArcadeGold
    )
    StageLightingTheme.AURORA_MINT -> StageLightingPalette(
        bgTop = Color(0xFF05131E),
        bgMid = Color(0xFF0D2D3E),
        bgBottom = Color(0xFF10193B),
        keyGlow = VictoryMint,
        rimGlow = NeonCyan,
        pedestalBase = Color(0xFF123242),
        pedestalTop = Color(0xFF1D4E5E),
        floorAccent = VictoryMint
    )
    StageLightingTheme.SUNSET_POP -> StageLightingPalette(
        bgTop = Color(0xFF1A0724),
        bgMid = Color(0xFF3E1347),
        bgBottom = Color(0xFF2B1228),
        keyGlow = Color(0xFFFF7B54),
        rimGlow = ArcadeGold,
        pedestalBase = Color(0xFF371645),
        pedestalTop = Color(0xFF56205A),
        floorAccent = Color(0xFFFF7B54)
    )
}

private class Scene3DCollector(
    private val yawRad: Float,
    private val pitchRad: Float,
    private val width: Float,
    private val height: Float,
    private val zoom: Float,
    private val keyLightDir: Stage3DMath.Vec3,
    private val rimLightDir: Stage3DMath.Vec3,
    private val rimColor: Color
) {
    val primitives = ArrayList<DrawPrimitive3D>(220)

    private fun transform(v: Stage3DMath.Vec3): Stage3DMath.Vec3 =
        Stage3DMath.transformPoint(v, yawRad, pitchRad)

    private fun project(tv: Stage3DMath.Vec3): Stage3DMath.ProjectedPoint =
        Stage3DMath.project(tv, width, height, zoom)

    private fun shadeColor(
        base: Color,
        normal: Stage3DMath.Vec3,
        emissive: Float = 0f
    ): Color {
        val key = max(0f, normal.dot(keyLightDir))
        val rim = max(0f, normal.dot(rimLightDir))
        val ambient = 0.42f + emissive
        val brightness = (ambient + key * 0.56f).coerceIn(0.28f, 1.32f)
        val r = (base.red * brightness + rimColor.red * rim * 0.24f).coerceIn(0f, 1f)
        val g = (base.green * brightness + rimColor.green * rim * 0.24f).coerceIn(0f, 1f)
        val b = (base.blue * brightness + rimColor.blue * rim * 0.24f).coerceIn(0f, 1f)
        return Color(r, g, b, base.alpha)
    }

    fun addQuad(
        v0: Stage3DMath.Vec3,
        v1: Stage3DMath.Vec3,
        v2: Stage3DMath.Vec3,
        v3: Stage3DMath.Vec3,
        baseColor: Color,
        outwardReferenceCenter: Stage3DMath.Vec3? = null,
        emissive: Float = 0f,
        cullBackface: Boolean = true,
        strokeColor: Color? = null
    ) {
        val tv = arrayOf(transform(v0), transform(v1), transform(v2), transform(v3))
        val avgZ = (tv[0].z + tv[1].z + tv[2].z + tv[3].z) * 0.25f
        val faceCenter = (tv[0] + tv[1] + tv[2] + tv[3]) * 0.25f
        var normal = (tv[1] - tv[0]).cross(tv[2] - tv[0]).normalized()

        if (outwardReferenceCenter != null) {
            val tRef = transform(outwardReferenceCenter)
            if (normal.dot(faceCenter - tRef) < 0f) {
                normal = normal * -1f
            }
        }

        if (cullBackface) {
            val toCam = Stage3DMath.Vec3(0f, 0f, -Stage3DMath.CAMERA_DISTANCE) - faceCenter
            if (normal.dot(toCam) <= 0.01f) return
        }

        val pts = tv.map {
            val p = project(it)
            Offset(p.x, p.y)
        }
        val shaded = shadeColor(baseColor, normal, emissive)
        primitives.add(
            DrawPrimitive3D.Poly(
                avgZ = avgZ,
                points = pts,
                fillColor = shaded,
                strokeColor = strokeColor
            )
        )
    }

    fun addTri(
        v0: Stage3DMath.Vec3,
        v1: Stage3DMath.Vec3,
        v2: Stage3DMath.Vec3,
        baseColor: Color,
        outwardReferenceCenter: Stage3DMath.Vec3? = null,
        emissive: Float = 0f,
        cullBackface: Boolean = true,
        strokeColor: Color? = null
    ) {
        val tv = arrayOf(transform(v0), transform(v1), transform(v2))
        val avgZ = (tv[0].z + tv[1].z + tv[2].z) / 3f
        val faceCenter = (tv[0] + tv[1] + tv[2]) * (1f / 3f)
        var normal = (tv[1] - tv[0]).cross(tv[2] - tv[0]).normalized()

        if (outwardReferenceCenter != null) {
            val tRef = transform(outwardReferenceCenter)
            if (normal.dot(faceCenter - tRef) < 0f) {
                normal = normal * -1f
            }
        }

        if (cullBackface) {
            val toCam = Stage3DMath.Vec3(0f, 0f, -Stage3DMath.CAMERA_DISTANCE) - faceCenter
            if (normal.dot(toCam) <= 0.01f) return
        }

        val pts = tv.map {
            val p = project(it)
            Offset(p.x, p.y)
        }
        val shaded = shadeColor(baseColor, normal, emissive)
        primitives.add(
            DrawPrimitive3D.Poly(
                avgZ = avgZ,
                points = pts,
                fillColor = shaded,
                strokeColor = strokeColor
            )
        )
    }

    fun addBox(
        center: Stage3DMath.Vec3,
        sx: Float,
        sy: Float,
        sz: Float,
        color: Color,
        emissive: Float = 0f,
        strokeColor: Color? = null
    ) {
        val hx = sx * 0.5f
        val hy = sy * 0.5f
        val hz = sz * 0.5f
        val p000 = Stage3DMath.Vec3(center.x - hx, center.y - hy, center.z - hz)
        val p100 = Stage3DMath.Vec3(center.x + hx, center.y - hy, center.z - hz)
        val p110 = Stage3DMath.Vec3(center.x + hx, center.y + hy, center.z - hz)
        val p010 = Stage3DMath.Vec3(center.x - hx, center.y + hy, center.z - hz)

        val p001 = Stage3DMath.Vec3(center.x - hx, center.y - hy, center.z + hz)
        val p101 = Stage3DMath.Vec3(center.x + hx, center.y - hy, center.z + hz)
        val p111 = Stage3DMath.Vec3(center.x + hx, center.y + hy, center.z + hz)
        val p011 = Stage3DMath.Vec3(center.x - hx, center.y + hy, center.z + hz)

        addQuad(p000, p100, p110, p010, color, center, emissive, strokeColor = strokeColor) // front
        addQuad(p001, p101, p111, p011, color, center, emissive, strokeColor = strokeColor) // back
        addQuad(p000, p010, p011, p001, color, center, emissive, strokeColor = strokeColor) // left
        addQuad(p100, p110, p111, p101, color, center, emissive, strokeColor = strokeColor) // right
        addQuad(p000, p100, p101, p001, color, center, emissive, strokeColor = strokeColor) // top
        addQuad(p010, p110, p111, p011, color, center, emissive, strokeColor = strokeColor) // bottom
    }

    fun addPrism(
        centerY: Float,
        radiusTop: Float,
        radiusBottom: Float,
        height: Float,
        sides: Int = 8,
        sideColor: Color,
        topColor: Color,
        rimColor: Color? = null,
        emissive: Float = 0f
    ) {
        val yTop = centerY - height * 0.5f
        val yBot = centerY + height * 0.5f
        val center = Stage3DMath.Vec3(0f, centerY, 0f)
        val topCenter = Stage3DMath.Vec3(0f, yTop, 0f)
        val botCenter = Stage3DMath.Vec3(0f, yBot, 0f)

        val topPts = ArrayList<Stage3DMath.Vec3>(sides)
        val botPts = ArrayList<Stage3DMath.Vec3>(sides)
        for (i in 0 until sides) {
            val a = (2.0 * PI * i / sides).toFloat()
            val ca = cos(a)
            val sa = sin(a)
            topPts.add(Stage3DMath.Vec3(radiusTop * ca, yTop, radiusTop * sa))
            botPts.add(Stage3DMath.Vec3(radiusBottom * ca, yBot, radiusBottom * sa))
        }

        for (i in 0 until sides) {
            val next = (i + 1) % sides
            addQuad(
                topPts[i], topPts[next], botPts[next], botPts[i],
                baseColor = sideColor,
                outwardReferenceCenter = center,
                emissive = emissive,
                strokeColor = rimColor?.copy(alpha = 0.45f)
            )
            addTri(
                topCenter, topPts[i], topPts[next],
                baseColor = topColor,
                outwardReferenceCenter = center,
                emissive = emissive + 0.08f
            )
            addTri(
                botCenter, botPts[i], botPts[next],
                baseColor = sideColor,
                outwardReferenceCenter = center,
                emissive = 0f
            )
        }
    }

    fun addGemOctahedron(
        center: Stage3DMath.Vec3,
        rx: Float,
        ry: Float,
        rz: Float,
        color: Color,
        emissive: Float = 0.2f,
        strokeColor: Color? = Color.White.copy(alpha = 0.4f)
    ) {
        val top = Stage3DMath.Vec3(center.x, center.y - ry, center.z)
        val bot = Stage3DMath.Vec3(center.x, center.y + ry, center.z)
        val e0 = Stage3DMath.Vec3(center.x + rx, center.y, center.z)
        val e1 = Stage3DMath.Vec3(center.x, center.y, center.z + rz)
        val e2 = Stage3DMath.Vec3(center.x - rx, center.y, center.z)
        val e3 = Stage3DMath.Vec3(center.x, center.y, center.z - rz)
        val ring = listOf(e0, e1, e2, e3)
        for (i in 0 until 4) {
            val n = (i + 1) % 4
            addTri(top, ring[i], ring[n], color, center, emissive, strokeColor = strokeColor)
            addTri(bot, ring[n], ring[i], color, center, emissive, strokeColor = strokeColor)
        }
    }

    fun addSphereDot(
        center: Stage3DMath.Vec3,
        radiusWorld: Float,
        color: Color,
        specular: Boolean = true
    ) {
        val tv = transform(center)
        val p = project(tv)
        val radiusPx = (radiusWorld * p.scale).coerceAtLeast(1.5f)
        val highlight = Color(
            red = (color.red + 0.35f).coerceIn(0f, 1f),
            green = (color.green + 0.35f).coerceIn(0f, 1f),
            blue = (color.blue + 0.35f).coerceIn(0f, 1f),
            alpha = color.alpha
        )
        primitives.add(
            DrawPrimitive3D.Sphere(
                avgZ = tv.z,
                center = Offset(p.x, p.y),
                radiusPx = radiusPx,
                baseColor = color,
                highlightColor = highlight,
                specular = specular
            )
        )
    }

    fun addRing(
        center: Stage3DMath.Vec3,
        radius: Float,
        tiltZRad: Float = 0f,
        segments: Int = 24,
        color: Color,
        strokeWidthPx: Float = 4f
    ) {
        val pts = ArrayList<Stage3DMath.Vec3>(segments)
        val ct = cos(tiltZRad)
        val st = sin(tiltZRad)
        for (i in 0 until segments) {
            val a = (2.0 * PI * i / segments).toFloat()
            val rx = radius * cos(a)
            val rz = radius * sin(a)
            val x = center.x + rx * ct
            val y = center.y + rx * st
            val z = center.z + rz
            pts.add(transform(Stage3DMath.Vec3(x, y, z)))
        }
        for (i in 0 until segments) {
            val a = pts[i]
            val b = pts[(i + 1) % segments]
            val pa = project(a)
            val pb = project(b)
            primitives.add(
                DrawPrimitive3D.Segment(
                    avgZ = (a.z + b.z) * 0.5f,
                    a = Offset(pa.x, pa.y),
                    b = Offset(pb.x, pb.y),
                    color = color,
                    strokeWidthPx = strokeWidthPx
                )
            )
        }
    }

    fun flushTo(scope: DrawScope) {
        primitives.sortByDescending { it.avgZ }
        for (prim in primitives) {
            when (prim) {
                is DrawPrimitive3D.Poly -> {
                    if (prim.points.size >= 3) {
                        val path = Path().apply {
                            moveTo(prim.points[0].x, prim.points[0].y)
                            for (i in 1 until prim.points.size) {
                                lineTo(prim.points[i].x, prim.points[i].y)
                            }
                            close()
                        }
                        scope.drawPath(path = path, color = prim.fillColor)
                        if (prim.strokeColor != null) {
                            scope.drawPath(
                                path = path,
                                color = prim.strokeColor,
                                style = Stroke(width = prim.strokeWidth)
                            )
                        }
                    }
                }
                is DrawPrimitive3D.Sphere -> {
                    if (prim.specular) {
                        scope.drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(prim.highlightColor, prim.baseColor),
                                center = Offset(
                                    prim.center.x - prim.radiusPx * 0.30f,
                                    prim.center.y - prim.radiusPx * 0.30f
                                ),
                                radius = prim.radiusPx * 1.25f
                            ),
                            radius = prim.radiusPx,
                            center = prim.center
                        )
                    } else {
                        scope.drawCircle(
                            color = prim.baseColor,
                            radius = prim.radiusPx,
                            center = prim.center
                        )
                    }
                }
                is DrawPrimitive3D.Segment -> {
                    scope.drawLine(
                        color = prim.color,
                        start = prim.a,
                        end = prim.b,
                        strokeWidth = prim.strokeWidthPx,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

@Composable
fun Stage3DViewport(
    sceneMode: StageSceneMode,
    avatar: AvatarConfig,
    lightingTheme: StageLightingTheme,
    pedestalStyle: Int,
    yawDeg: Float,
    pitchDeg: Float,
    zoom: Float,
    autoRotate: Boolean,
    onRotateDelta: (deltaYawDeg: Float, deltaPitchDeg: Float, zoomMultiplier: Float) -> Unit,
    onTouchActiveChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = remember(lightingTheme) { lightingPaletteFor(lightingTheme) }
    var animTimeSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var startNanos = -1L
        while (true) {
            withFrameNanos { nanos ->
                if (startNanos < 0L) startNanos = nanos
                animTimeSec = (nanos - startNanos) / 1_000_000_000f
            }
        }
    }

    LaunchedEffect(autoRotate) {
        if (!autoRotate) return@LaunchedEffect
        var lastNanos = -1L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos > 0L) {
                    val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    onRotateDelta(dt * 24f, 0f, 1f)
                }
                lastNanos = nanos
            }
        }
    }

    Box(
        modifier = modifier
            .background(
                Brush.verticalGradient(
                    listOf(palette.bgTop, palette.bgMid, palette.bgBottom)
                )
            )
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, gestureZoom, _ ->
                    onTouchActiveChanged(true)
                    onRotateDelta(
                        -pan.x * 0.42f,
                        pan.y * 0.30f,
                        gestureZoom
                    )
                }
            }
            .semantics {
                contentDescription = when (sceneMode) {
                    StageSceneMode.AVATAR_3D -> "Palco 3D interativo do Avatar"
                    StageSceneMode.ARENA_3D -> "Arena 3D interativa de jogos"
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Stage spotlight halo backdrop
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.keyGlow.copy(alpha = 0.28f),
                        palette.rimGlow.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.46f),
                    radius = min(size.width, size.height) * 0.64f
                )
            )

            val collector = Scene3DCollector(
                yawRad = Stage3DMath.degToRad(yawDeg),
                pitchRad = Stage3DMath.degToRad(pitchDeg),
                width = size.width,
                height = size.height,
                zoom = zoom,
                keyLightDir = Stage3DMath.Vec3(-0.45f, -0.65f, -0.62f).normalized(),
                rimLightDir = Stage3DMath.Vec3(0.65f, -0.25f, 0.45f).normalized(),
                rimColor = palette.rimGlow
            )

            buildStagePedestal3D(
                collector = collector,
                pedestalStyle = pedestalStyle,
                palette = palette,
                animTime = animTimeSec
            )

            when (sceneMode) {
                StageSceneMode.AVATAR_3D -> buildAvatar3DScene(
                    collector = collector,
                    avatar = avatar,
                    palette = palette,
                    animTime = animTimeSec
                )
                StageSceneMode.ARENA_3D -> buildArena3DScene(
                    collector = collector,
                    palette = palette,
                    animTime = animTimeSec
                )
            }

            collector.flushTo(this)
        }
    }
}

private fun buildStagePedestal3D(
    collector: Scene3DCollector,
    pedestalStyle: Int,
    palette: StageLightingPalette,
    animTime: Float
) {
    val style = pedestalStyle.coerceIn(0, 3)
    when (style) {
        1 -> { // Estrela VIP (tiered gold-trimmed double stage)
            collector.addPrism(
                centerY = 1.05f, radiusTop = 1.28f, radiusBottom = 1.42f, height = 0.20f, sides = 8,
                sideColor = palette.pedestalBase, topColor = palette.pedestalTop, rimColor = palette.keyGlow, emissive = 0.08f
            )
            collector.addPrism(
                centerY = 0.88f, radiusTop = 0.94f, radiusBottom = 1.04f, height = 0.14f, sides = 8,
                sideColor = palette.pedestalTop, topColor = palette.floorAccent.copy(alpha = 0.55f), rimColor = palette.rimGlow, emissive = 0.14f
            )
        }
        2 -> { // Nave Flutuante (hovering sci-fi disc + under-thruster gems)
            val hover = sin(animTime * 2.2f) * 0.04f
            collector.addPrism(
                centerY = 0.94f + hover, radiusTop = 1.24f, radiusBottom = 0.88f, height = 0.18f, sides = 10,
                sideColor = palette.pedestalBase, topColor = palette.pedestalTop, rimColor = palette.keyGlow, emissive = 0.12f
            )
            for (i in 0 until 4) {
                val a = (PI * 0.5 * i + animTime * 0.9f).toFloat()
                collector.addGemOctahedron(
                    center = Stage3DMath.Vec3(cos(a) * 0.95f, 1.12f + hover, sin(a) * 0.95f),
                    rx = 0.09f, ry = 0.11f, rz = 0.09f,
                    color = palette.keyGlow, emissive = 0.35f
                )
            }
        }
        3 -> { // Pódio Duplo Arcade
            collector.addBox(
                center = Stage3DMath.Vec3(0f, 1.02f, 0f), sx = 2.25f, sy = 0.22f, sz = 1.85f,
                color = palette.pedestalBase, emissive = 0.06f, strokeColor = palette.keyGlow.copy(alpha = 0.6f)
            )
            collector.addBox(
                center = Stage3DMath.Vec3(0f, 0.84f, 0f), sx = 1.40f, sy = 0.14f, sz = 1.25f,
                color = palette.pedestalTop, emissive = 0.12f, strokeColor = palette.rimGlow.copy(alpha = 0.7f)
            )
        }
        else -> { // Ciber Octágono clássico
            collector.addPrism(
                centerY = 0.98f, radiusTop = 1.22f, radiusBottom = 1.36f, height = 0.22f, sides = 8,
                sideColor = palette.pedestalBase, topColor = palette.pedestalTop, rimColor = palette.keyGlow, emissive = 0.10f
            )
        }
    }

    // Animated neon orbital turntable ring around stage
    collector.addRing(
        center = Stage3DMath.Vec3(0f, 0.85f, 0f),
        radius = 1.46f,
        segments = 28,
        color = palette.keyGlow.copy(alpha = 0.72f),
        strokeWidthPx = 4.5f
    )
}

private fun buildAvatar3DScene(
    collector: Scene3DCollector,
    avatar: AvatarConfig,
    palette: StageLightingPalette,
    animTime: Float
) {
    val skin = AvatarCatalog.skinTones[avatar.skin.coerceIn(0, AvatarCatalog.skinTones.lastIndex)]
    val hairColor = AvatarCatalog.hairColors[avatar.hairColor.coerceIn(0, AvatarCatalog.hairColors.lastIndex)]
    val outfit = AvatarCatalog.outfitColors[avatar.outfit.coerceIn(0, AvatarCatalog.outfitColors.lastIndex)]
    val aura = AvatarCatalog.auraPalettes[avatar.aura.coerceIn(0, AvatarCatalog.auraPalettes.lastIndex)]
    val bounce = sin(animTime * 2.5f) * 0.03f

    // Legs & Neon Sneakers
    collector.addBox(Stage3DMath.Vec3(-0.19f, 0.56f, 0f), 0.22f, 0.36f, 0.24f, Color(0xFF21244A))
    collector.addBox(Stage3DMath.Vec3(0.19f, 0.56f, 0f), 0.22f, 0.36f, 0.24f, Color(0xFF21244A))
    collector.addBox(Stage3DMath.Vec3(-0.19f, 0.76f, -0.05f), 0.24f, 0.12f, 0.34f, aura.first(), emissive = 0.18f)
    collector.addBox(Stage3DMath.Vec3(0.19f, 0.76f, -0.05f), 0.24f, 0.12f, 0.34f, aura.last(), emissive = 0.18f)

    // Torso / Jacket
    collector.addBox(
        center = Stage3DMath.Vec3(0f, 0.18f + bounce, 0f),
        sx = 0.68f, sy = 0.56f, sz = 0.42f,
        color = outfit, emissive = 0.08f, strokeColor = Color.White.copy(alpha = 0.16f)
    )
    // Chest Emblem
    collector.addBox(
        center = Stage3DMath.Vec3(0f, 0.14f + bounce, -0.22f),
        sx = 0.26f, sy = 0.16f, sz = 0.04f,
        color = aura.first(), emissive = 0.30f
    )

    // Arms with gentle idle swing
    val armSwing = sin(animTime * 2.5f) * 0.06f
    collector.addBox(Stage3DMath.Vec3(-0.46f, 0.18f + bounce + armSwing, 0f), 0.18f, 0.48f, 0.20f, outfit)
    collector.addBox(Stage3DMath.Vec3(0.46f, 0.18f + bounce - armSwing, 0f), 0.18f, 0.48f, 0.20f, outfit)
    collector.addSphereDot(Stage3DMath.Vec3(-0.46f, 0.45f + bounce + armSwing, 0f), 0.095f, skin)
    collector.addSphereDot(Stage3DMath.Vec3(0.46f, 0.45f + bounce - armSwing, 0f), 0.095f, skin)

    // Neck & Head
    val headY = -0.44f + bounce
    collector.addBox(Stage3DMath.Vec3(0f, -0.14f + bounce, 0f), 0.22f, 0.14f, 0.20f, skin)
    collector.addBox(
        center = Stage3DMath.Vec3(0f, headY, 0f),
        sx = 0.66f, sy = 0.62f, sz = 0.60f,
        color = skin, strokeColor = Color.Black.copy(alpha = 0.08f)
    )
    // Ears
    collector.addSphereDot(Stage3DMath.Vec3(-0.36f, headY + 0.02f, 0f), 0.085f, skin)
    collector.addSphereDot(Stage3DMath.Vec3(0.36f, headY + 0.02f, 0f), 0.085f, skin)

    // Eyes & Mouth on Front Face (-Z)
    val eyeColor = when (avatar.eyes % 6) {
        2 -> ArcadeGold
        4 -> NeonCyan
        else -> Color(0xFF171038)
    }
    collector.addSphereDot(Stage3DMath.Vec3(-0.15f, headY - 0.02f, -0.32f), 0.065f, eyeColor, specular = true)
    if (avatar.eyes % 6 == 1) { // Wink right eye
        collector.addBox(Stage3DMath.Vec3(0.15f, headY - 0.02f, -0.31f), 0.13f, 0.03f, 0.03f, eyeColor)
    } else {
        collector.addSphereDot(Stage3DMath.Vec3(0.15f, headY - 0.02f, -0.32f), 0.065f, eyeColor, specular = true)
    }
    // Cheeks + Smile
    collector.addSphereDot(Stage3DMath.Vec3(-0.22f, headY + 0.09f, -0.31f), 0.045f, Color(0xFFFF6B9D).copy(alpha = 0.6f), specular = false)
    collector.addSphereDot(Stage3DMath.Vec3(0.22f, headY + 0.09f, -0.31f), 0.045f, Color(0xFFFF6B9D).copy(alpha = 0.6f), specular = false)
    collector.addBox(Stage3DMath.Vec3(0f, headY + 0.13f, -0.31f), 0.18f, 0.045f, 0.03f, Color(0xFF5A2A2A))

    // 3D Hair styles
    when (avatar.hair % 6) {
        0 -> { // Spiky
            collector.addBox(Stage3DMath.Vec3(0f, headY - 0.34f, 0.03f), 0.70f, 0.16f, 0.64f, hairColor)
            collector.addGemOctahedron(Stage3DMath.Vec3(-0.20f, headY - 0.48f, -0.05f), 0.11f, 0.18f, 0.11f, hairColor, strokeColor = null)
            collector.addGemOctahedron(Stage3DMath.Vec3(0.02f, headY - 0.54f, -0.02f), 0.12f, 0.22f, 0.12f, hairColor, strokeColor = null)
            collector.addGemOctahedron(Stage3DMath.Vec3(0.22f, headY - 0.47f, 0.04f), 0.11f, 0.17f, 0.11f, hairColor, strokeColor = null)
        }
        1 -> { // Bob Neon
            collector.addBox(Stage3DMath.Vec3(0f, headY - 0.33f, 0.02f), 0.74f, 0.16f, 0.68f, hairColor)
            collector.addBox(Stage3DMath.Vec3(-0.37f, headY + 0.04f, 0.06f), 0.12f, 0.62f, 0.54f, hairColor)
            collector.addBox(Stage3DMath.Vec3(0.37f, headY + 0.04f, 0.06f), 0.12f, 0.62f, 0.54f, hairColor)
            collector.addBox(Stage3DMath.Vec3(0f, headY + 0.04f, 0.34f), 0.72f, 0.62f, 0.14f, hairColor)
        }
        2 -> { // Curly puffs
            collector.addSphereDot(Stage3DMath.Vec3(0f, headY - 0.36f, 0.04f), 0.24f, hairColor)
            collector.addSphereDot(Stage3DMath.Vec3(-0.28f, headY - 0.26f, 0.02f), 0.20f, hairColor)
            collector.addSphereDot(Stage3DMath.Vec3(0.28f, headY - 0.26f, 0.02f), 0.20f, hairColor)
            collector.addSphereDot(Stage3DMath.Vec3(-0.24f, headY - 0.06f, 0.24f), 0.18f, hairColor)
            collector.addSphereDot(Stage3DMath.Vec3(0.24f, headY - 0.06f, 0.24f), 0.18f, hairColor)
        }
        3 -> { // Twin Buns
            collector.addBox(Stage3DMath.Vec3(0f, headY - 0.32f, 0.03f), 0.68f, 0.14f, 0.64f, hairColor)
            collector.addSphereDot(Stage3DMath.Vec3(-0.40f, headY - 0.44f, 0f), 0.18f, hairColor)
            collector.addSphereDot(Stage3DMath.Vec3(0.40f, headY - 0.44f, 0f), 0.18f, hairColor)
        }
        4 -> { // Bangs
            collector.addBox(Stage3DMath.Vec3(0f, headY - 0.33f, 0.02f), 0.70f, 0.16f, 0.66f, hairColor)
            collector.addBox(Stage3DMath.Vec3(0f, headY - 0.20f, -0.32f), 0.64f, 0.15f, 0.08f, hairColor)
        }
        else -> { // Pompadour Topete
            collector.addBox(Stage3DMath.Vec3(0f, headY - 0.35f, -0.06f), 0.52f, 0.24f, 0.68f, hairColor)
            collector.addBox(Stage3DMath.Vec3(0f, headY - 0.46f, -0.18f), 0.42f, 0.16f, 0.40f, hairColor)
        }
    }

    // 3D Accessories
    when (avatar.accessory % 6) {
        1 -> { // 3D Neon Visor Glasses
            collector.addBox(Stage3DMath.Vec3(0f, headY - 0.02f, -0.36f), 0.64f, 0.16f, 0.08f, NeonCyan, emissive = 0.35f, strokeColor = NeonMagenta)
            collector.addBox(Stage3DMath.Vec3(-0.34f, headY - 0.02f, -0.10f), 0.05f, 0.06f, 0.48f, NeonMagenta, emissive = 0.25f)
            collector.addBox(Stage3DMath.Vec3(0.34f, headY - 0.02f, -0.10f), 0.05f, 0.06f, 0.48f, NeonMagenta, emissive = 0.25f)
        }
        2 -> { // 3D Gaming Headset
            collector.addBox(Stage3DMath.Vec3(0f, headY - 0.42f, 0f), 0.80f, 0.09f, 0.14f, NeonCyan, emissive = 0.3f)
            collector.addBox(Stage3DMath.Vec3(-0.41f, headY + 0.02f, 0f), 0.13f, 0.28f, 0.26f, NeonMagenta, emissive = 0.25f)
            collector.addBox(Stage3DMath.Vec3(0.41f, headY + 0.02f, 0f), 0.13f, 0.28f, 0.26f, NeonMagenta, emissive = 0.25f)
        }
        3 -> { // 3D Gold Crown
            collector.addBox(Stage3DMath.Vec3(0f, headY - 0.44f, 0f), 0.46f, 0.10f, 0.46f, ArcadeGold, emissive = 0.3f)
            collector.addGemOctahedron(Stage3DMath.Vec3(-0.16f, headY - 0.56f, -0.14f), 0.07f, 0.12f, 0.07f, ArcadeGold, emissive = 0.4f)
            collector.addGemOctahedron(Stage3DMath.Vec3(0.16f, headY - 0.56f, -0.14f), 0.07f, 0.12f, 0.07f, ArcadeGold, emissive = 0.4f)
            collector.addGemOctahedron(Stage3DMath.Vec3(0f, headY - 0.60f, 0f), 0.08f, 0.16f, 0.08f, ArcadeGold, emissive = 0.45f)
        }
        4 -> { // 3D Cat Ears
            collector.addGemOctahedron(Stage3DMath.Vec3(-0.24f, headY - 0.48f, 0f), 0.11f, 0.18f, 0.09f, NeonMagenta, emissive = 0.3f)
            collector.addGemOctahedron(Stage3DMath.Vec3(0.24f, headY - 0.48f, 0f), 0.11f, 0.18f, 0.09f, NeonMagenta, emissive = 0.3f)
        }
        5 -> { // Floating 3D Halo Ring
            collector.addRing(
                center = Stage3DMath.Vec3(0f, headY - 0.56f + sin(animTime * 3.1f) * 0.03f, 0f),
                radius = 0.34f,
                segments = 20,
                color = ArcadeGold,
                strokeWidthPx = 6f
            )
        }
    }

    // Orbiting 3D Aura Gems
    for (i in 0 until 3) {
        val angle = animTime * 1.4f + (i * 2.094f)
        val orb = Stage3DMath.Vec3(
            x = cos(angle) * 1.10f,
            y = 0.08f + sin(animTime * 2.4f + i) * 0.18f,
            z = sin(angle) * 1.10f
        )
        collector.addGemOctahedron(
            center = orb,
            rx = 0.085f, ry = 0.12f, rz = 0.085f,
            color = if (i % 2 == 0) aura.first() else palette.keyGlow,
            emissive = 0.42f
        )
    }
}

private fun buildArena3DScene(
    collector: Scene3DCollector,
    palette: StageLightingPalette,
    animTime: Float
) {
    // Central glowing dance-floor tiles (3x3 isometric checkerboard)
    val tileColors = listOf(palette.keyGlow, palette.rimGlow, ElectricViolet, VictoryMint)
    for (gx in -1..1) {
        for (gz in -1..1) {
            val c = tileColors[((gx + 1) * 3 + (gz + 1)) % tileColors.size]
            val pulse = 0.15f + 0.15f * sin(animTime * 3.2f + gx + gz)
            collector.addBox(
                center = Stage3DMath.Vec3(gx * 0.44f, 0.85f, gz * 0.44f),
                sx = 0.36f, sy = 0.06f, sz = 0.36f,
                color = c.copy(alpha = 0.85f),
                emissive = pulse
            )
        }
    }

    // 4 Corner Neon Light Towers with Glowing Beacons
    val corners = listOf(
        Stage3DMath.Vec3(-0.98f, 0f, -0.98f),
        Stage3DMath.Vec3(0.98f, 0f, -0.98f),
        Stage3DMath.Vec3(-0.98f, 0f, 0.98f),
        Stage3DMath.Vec3(0.98f, 0f, 0.98f)
    )
    corners.forEachIndexed { idx, corner ->
        val pillarColor = if (idx % 2 == 0) palette.keyGlow else palette.rimGlow
        collector.addBox(
            center = Stage3DMath.Vec3(corner.x, 0.34f, corner.z),
            sx = 0.16f, sy = 1.05f, sz = 0.16f,
            color = Color(0xFF282058),
            strokeColor = pillarColor.copy(alpha = 0.7f)
        )
        collector.addGemOctahedron(
            center = Stage3DMath.Vec3(corner.x, -0.28f + sin(animTime * 2.5f + idx) * 0.04f, corner.z),
            rx = 0.14f, ry = 0.16f, rz = 0.14f,
            color = pillarColor,
            emissive = 0.45f
        )
    }

    // Central Levitating PartyVerse Core Crystal + Dual Gyroscope Rings
    val coreY = -0.10f + sin(animTime * 2.1f) * 0.08f
    collector.addGemOctahedron(
        center = Stage3DMath.Vec3(0f, coreY, 0f),
        rx = 0.36f, ry = 0.48f, rz = 0.36f,
        color = palette.keyGlow,
        emissive = 0.38f,
        strokeColor = Color.White.copy(alpha = 0.65f)
    )
    collector.addRing(
        center = Stage3DMath.Vec3(0f, coreY, 0f),
        radius = 0.64f,
        tiltZRad = 0.45f + sin(animTime * 1.1f) * 0.2f,
        segments = 24,
        color = palette.rimGlow,
        strokeWidthPx = 4.5f
    )
    collector.addRing(
        center = Stage3DMath.Vec3(0f, coreY, 0f),
        radius = 0.78f,
        tiltZRad = -0.45f - sin(animTime * 1.1f) * 0.2f,
        segments = 24,
        color = palette.floorAccent,
        strokeWidthPx = 3.5f
    )

    // 4 Orbiting Mini-Game Totems (Mic, Spaceship, Paint Easel, Spy Badge)
    val totemConfigs = listOf(
        Pair(VictoryMint, 0f),
        Pair(ElectricViolet, (PI * 0.5).toFloat()),
        Pair(NeonCyan, PI.toFloat()),
        Pair(ArcadeGold, (PI * 1.5).toFloat())
    )
    totemConfigs.forEachIndexed { i, (color, offset) ->
        val angle = animTime * 0.85f + offset
        val tx = cos(angle) * 0.92f
        val tz = sin(angle) * 0.92f
        val ty = 0.30f + sin(animTime * 2.8f + i) * 0.07f
        collector.addBox(
            center = Stage3DMath.Vec3(tx, ty, tz),
            sx = 0.24f, sy = 0.24f, sz = 0.24f,
            color = color,
            emissive = 0.25f,
            strokeColor = Color.White.copy(alpha = 0.55f)
        )
        collector.addSphereDot(
            center = Stage3DMath.Vec3(tx, ty - 0.20f, tz),
            radiusWorld = 0.08f,
            color = Color.White
        )
    }
}
