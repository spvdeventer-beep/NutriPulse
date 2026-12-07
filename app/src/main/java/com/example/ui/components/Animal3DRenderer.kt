package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class FoodAnimalTier(
    val displayName: String,
    val statusLabel: String,
    val rangeHint: String,
    val accentColor: Color,
    val isIdeal: Boolean = false
) {
    HUMMINGBIRD("Hummingbird", "Light Intake", "< 45% of goal", Color(0xFF14B8A6)),
    SPRINGBOK("Springbok", "Building Up", "45% – 79% of goal", Color(0xFFF59E0B)),
    GORILLA("Gorilla", "Ideal Fuel", "80% – 108% of goal", Color(0xFF10B981), isIdeal = true),
    BOAR("Boar", "Hearty Surplus", "109% – 130% of goal", Color(0xFFF97316)),
    WALRUS("Walrus", "Heavy Surplus", "> 130% of goal", Color(0xFFEF4444));

    companion object {
        fun fromRatio(ratio: Double): FoodAnimalTier = when {
            ratio < 0.45 -> HUMMINGBIRD
            ratio < 0.80 -> SPRINGBOK
            ratio <= 1.08 -> GORILLA
            ratio <= 1.30 -> BOAR
            else -> WALRUS
        }
    }
}

enum class WaterAnimalTier(
    val displayName: String,
    val statusLabel: String,
    val rangeHint: String,
    val accentColor: Color,
    val isIdeal: Boolean = false
) {
    SEAHORSE("Seahorse", "Low Hydration", "< 40% of goal", Color(0xFFF97316)),
    CLOWNFISH("Clownfish", "Warming Up", "40% – 74% of goal", Color(0xFFFB923C)),
    DOLPHIN("Dolphin", "Ideal Flow", "75% – 115% of goal", Color(0xFF0EA5E9), isIdeal = true),
    MANTA_RAY("Manta Ray", "Deep Hydration", "116% – 145% of goal", Color(0xFF6366F1)),
    BLUE_WHALE("Blue Whale", "Ocean Max", "> 145% of goal", Color(0xFF2563EB));

    companion object {
        fun fromRatio(ratio: Double): WaterAnimalTier = when {
            ratio < 0.40 -> SEAHORSE
            ratio < 0.75 -> CLOWNFISH
            ratio <= 1.15 -> DOLPHIN
            ratio <= 1.45 -> MANTA_RAY
            else -> BLUE_WHALE
        }
    }
}

private data class AnimalPalette(
    val primary: Color,
    val highlight: Color,
    val shadow: Color,
    val secondary: Color,
    val accent: Color,
    val eye: Color,
    val glow: Color
)

private fun monochromePalette(): AnimalPalette = AnimalPalette(
    primary = Color(0xFF6B7280),
    highlight = Color(0xFFE5E7EB),
    shadow = Color(0xFF1F2937),
    secondary = Color(0xFF9CA3AF),
    accent = Color(0xFFD1D5DB),
    eye = Color(0xFF111827),
    glow = Color.Transparent
)

/**
 * Renders a 3D-shaded sculpted animal figurine.
 * Inactive tiers render in sleek Black & White monochrome 3D;
 * the active tier renders in vivid full 3D color with species-specific 3D motion.
 */
@Composable
fun Animated3DAnimalFigurine(
    animalKey: String,
    isActive: Boolean,
    size: Dp = 48.dp,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "animal3d_$animalKey")
    val fastFlutter by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (animalKey == "HUMMINGBIRD") 260 else 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "motionPhase"
    )
    val yawSwing by infinite.animateFloat(
        initialValue = -11f,
        targetValue = 11f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "yaw3d"
    )

    val scale by animateFloatAsState(
        targetValue = if (isActive) 1.18f else 0.86f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "animalScale"
    )
    val density = LocalDensity.current.density

    val activeBobPx = if (isActive) {
        when (animalKey) {
            "HUMMINGBIRD" -> -4f * sin(fastFlutter * PI).toFloat()
            "SPRINGBOK" -> -7f * sin(fastFlutter * PI).toFloat()
            "GORILLA" -> -2.5f * fastFlutter
            "BOAR" -> -2f * sin(fastFlutter * PI).toFloat()
            "WALRUS" -> -1.5f * fastFlutter
            "SEAHORSE" -> -4.5f * sin(fastFlutter * PI).toFloat()
            "CLOWNFISH" -> -3f * sin(fastFlutter * PI).toFloat()
            "DOLPHIN" -> -6.5f * sin(fastFlutter * PI).toFloat()
            "MANTA_RAY" -> -4f * sin(fastFlutter * PI).toFloat()
            else -> -3f * fastFlutter
        }
    } else {
        0f
    }

    val activeTiltZ = if (isActive) {
        when (animalKey) {
            "SPRINGBOK" -> -8f * fastFlutter + 4f
            "DOLPHIN" -> -12f * fastFlutter + 6f
            "WALRUS" -> (fastFlutter - 0.5f) * 10f
            "BOAR" -> (fastFlutter - 0.5f) * 6f
            else -> (fastFlutter - 0.5f) * 5f
        }
    } else {
        0f
    }

    val palette = if (isActive) colorPaletteFor(animalKey) else monochromePalette()
    val motion = if (isActive) fastFlutter else 0.25f

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationY = activeBobPx * density * 0.5f
                    rotationY = if (isActive) yawSwing else 0f
                    rotationX = if (isActive) 6f else 2f
                    rotationZ = activeTiltZ
                    cameraDistance = 10f * density
                }
        ) {
            // Pedestal 3D shadow + active radiant aura
            if (isActive && palette.glow != Color.Transparent) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.glow.copy(alpha = 0.45f), Color.Transparent),
                        center = Offset(size.toPx() * 0.5f, size.toPx() * 0.52f),
                        radius = size.toPx() * 0.54f
                    ),
                    radius = size.toPx() * 0.54f,
                    center = Offset(size.toPx() * 0.5f, size.toPx() * 0.52f)
                )
            }
            drawOval(
                color = Color.Black.copy(alpha = if (isActive) 0.22f else 0.12f),
                topLeft = Offset(this.size.width * 0.2f, this.size.height * 0.84f),
                size = Size(this.size.width * 0.6f, this.size.height * 0.11f)
            )

            when (animalKey) {
                "HUMMINGBIRD" -> draw3DHummingbird(palette, motion)
                "SPRINGBOK" -> draw3DSpringbok(palette, motion)
                "GORILLA" -> draw3DGorilla(palette, motion)
                "BOAR" -> draw3DBoar(palette, motion)
                "WALRUS" -> draw3DWalrus(palette, motion)
                "SEAHORSE" -> draw3DSeahorse(palette, motion)
                "CLOWNFISH" -> draw3DClownfish(palette, motion)
                "DOLPHIN" -> draw3DDolphin(palette, motion)
                "MANTA_RAY" -> draw3DMantaRay(palette, motion)
                "BLUE_WHALE" -> draw3DBlueWhale(palette, motion)
            }
        }
    }
}

private fun colorPaletteFor(key: String): AnimalPalette = when (key) {
    "HUMMINGBIRD" -> AnimalPalette(
        primary = Color(0xFF0D9488),
        highlight = Color(0xFF5EEAD4),
        shadow = Color(0xFF115E59),
        secondary = Color(0xFFF43F5E),
        accent = Color(0xFF2DD4BF),
        eye = Color(0xFF0F172A),
        glow = Color(0xFF14B8A6)
    )
    "SPRINGBOK" -> AnimalPalette(
        primary = Color(0xFFD97706),
        highlight = Color(0xFFFDE68A),
        shadow = Color(0xFF78350F),
        secondary = Color(0xFFFFFBEB),
        accent = Color(0xFF451A03),
        eye = Color(0xFF1C1917),
        glow = Color(0xFFF59E0B)
    )
    "GORILLA" -> AnimalPalette(
        primary = Color(0xFF2E3A36),
        highlight = Color(0xFF94A3B8),
        shadow = Color(0xFF0F1715),
        secondary = Color(0xFFCBD5E1),
        accent = Color(0xFF10B981),
        eye = Color(0xFFF8FAFC),
        glow = Color(0xFF10B981)
    )
    "BOAR" -> AnimalPalette(
        primary = Color(0xFF9A3412),
        highlight = Color(0xFFFB923C),
        shadow = Color(0xFF431407),
        secondary = Color(0xFFFEF3C7),
        accent = Color(0xFFEA580C),
        eye = Color(0xFF1C1917),
        glow = Color(0xFFF97316)
    )
    "WALRUS" -> AnimalPalette(
        primary = Color(0xFFB45309),
        highlight = Color(0xFFFDBA74),
        shadow = Color(0xFF7C2D12),
        secondary = Color(0xFFFFFBEB),
        accent = Color(0xFFEF4444),
        eye = Color(0xFF1C1917),
        glow = Color(0xFFEF4444)
    )
    "SEAHORSE" -> AnimalPalette(
        primary = Color(0xFFF97316),
        highlight = Color(0xFFFED7AA),
        shadow = Color(0xFF9A3412),
        secondary = Color(0xFFFDE047),
        accent = Color(0xFFFB923C),
        eye = Color(0xFF1E293B),
        glow = Color(0xFFF97316)
    )
    "CLOWNFISH" -> AnimalPalette(
        primary = Color(0xFFEA580C),
        highlight = Color(0xFFFDBA74),
        shadow = Color(0xFF9A3412),
        secondary = Color(0xFFFFFFFF),
        accent = Color(0xFF1E293B),
        eye = Color(0xFF0F172A),
        glow = Color(0xFFFB923C)
    )
    "DOLPHIN" -> AnimalPalette(
        primary = Color(0xFF0284C7),
        highlight = Color(0xFF7DD3FC),
        shadow = Color(0xFF0C4A6E),
        secondary = Color(0xFFE0F2FE),
        accent = Color(0xFF38BDF8),
        eye = Color(0xFF0F172A),
        glow = Color(0xFF0EA5E9)
    )
    "MANTA_RAY" -> AnimalPalette(
        primary = Color(0xFF4338CA),
        highlight = Color(0xFFA5B4FC),
        shadow = Color(0xFF1E1B4B),
        secondary = Color(0xFF38BDF8),
        accent = Color(0xFF818CF8),
        eye = Color(0xFFE0E7FF),
        glow = Color(0xFF6366F1)
    )
    else -> AnimalPalette(
        primary = Color(0xFF1D4ED8),
        highlight = Color(0xFF93C5FD),
        shadow = Color(0xFF1E3A8A),
        secondary = Color(0xFFDBEAFE),
        accent = Color(0xFF38BDF8),
        eye = Color(0xFF0F172A),
        glow = Color(0xFF3B82F6)
    )
}

private fun DrawScope.sphereBrush(p: AnimalPalette, center: Offset, radius: Float) =
    Brush.radialGradient(
        colors = listOf(p.highlight, p.primary, p.shadow),
        center = Offset(center.x - radius * 0.3f, center.y - radius * 0.32f),
        radius = radius * 1.45f
    )

private fun DrawScope.draw3DHummingbird(p: AnimalPalette, motion: Float) {
    val w = size.width
    val h = size.height
    val wingFlap = -28f + motion * 52f

    // Back fluttering 3D wing
    rotate(degrees = wingFlap, pivot = Offset(w * 0.48f, h * 0.44f)) {
        val wing = Path().apply {
            moveTo(w * 0.48f, h * 0.44f)
            cubicTo(w * 0.25f, h * 0.10f, w * 0.12f, h * 0.18f, w * 0.26f, h * 0.48f)
            close()
        }
        drawPath(wing, brush = Brush.linearGradient(listOf(p.highlight, p.accent, p.shadow)))
    }

    // Tail fan
    val tail = Path().apply {
        moveTo(w * 0.38f, h * 0.60f)
        lineTo(w * 0.14f, h * 0.78f)
        lineTo(w * 0.28f, h * 0.78f)
        close()
    }
    drawPath(tail, color = p.shadow)

    // Sculpted 3D pear-shaped body
    drawOval(
        brush = sphereBrush(p, Offset(w * 0.48f, h * 0.56f), w * 0.22f),
        topLeft = Offset(w * 0.30f, h * 0.38f),
        size = Size(w * 0.34f, h * 0.36f)
    )

    // Ruby/secondary throat patch
    drawCircle(
        brush = Brush.radialGradient(listOf(p.secondary, p.shadow), center = Offset(w * 0.62f, h * 0.46f), radius = w * 0.11f),
        radius = w * 0.09f,
        center = Offset(w * 0.61f, h * 0.47f)
    )

    // 3D Head
    drawCircle(
        brush = sphereBrush(p, Offset(w * 0.62f, h * 0.34f), w * 0.14f),
        radius = w * 0.13f,
        center = Offset(w * 0.62f, h * 0.35f)
    )

    // Long slender needle beak
    drawLine(
        color = p.shadow,
        start = Offset(w * 0.72f, h * 0.35f),
        end = Offset(w * 0.94f, h * 0.30f),
        strokeWidth = w * 0.045f,
        cap = StrokeCap.Round
    )

    // Front fluttering wing
    rotate(degrees = -wingFlap * 0.8f - 12f, pivot = Offset(w * 0.48f, h * 0.46f)) {
        val frontWing = Path().apply {
            moveTo(w * 0.48f, h * 0.46f)
            cubicTo(w * 0.34f, h * 0.14f, w * 0.18f, h * 0.24f, w * 0.30f, h * 0.52f)
            close()
        }
        drawPath(frontWing, brush = Brush.linearGradient(listOf(p.highlight, p.primary)))
    }

    // Glossy eye
    drawCircle(color = p.eye, radius = w * 0.032f, center = Offset(w * 0.66f, h * 0.33f))
    drawCircle(color = Color.White, radius = w * 0.012f, center = Offset(w * 0.67f, h * 0.32f))
}

private fun DrawScope.draw3DSpringbok(p: AnimalPalette, motion: Float) {
    val w = size.width
    val h = size.height
    val legSwing = (motion - 0.5f) * 26f

    // Bounding slender legs
    rotate(legSwing, pivot = Offset(w * 0.34f, h * 0.60f)) {
        drawLine(p.shadow, Offset(w * 0.34f, h * 0.60f), Offset(w * 0.24f, h * 0.84f), strokeWidth = w * 0.055f, cap = StrokeCap.Round)
    }
    rotate(-legSwing, pivot = Offset(w * 0.64f, h * 0.58f)) {
        drawLine(p.primary, Offset(w * 0.64f, h * 0.58f), Offset(w * 0.76f, h * 0.82f), strokeWidth = w * 0.055f, cap = StrokeCap.Round)
    }

    // Sleek sculpted torso
    drawOval(
        brush = sphereBrush(p, Offset(w * 0.48f, h * 0.54f), w * 0.28f),
        topLeft = Offset(w * 0.22f, h * 0.42f),
        size = Size(w * 0.50f, h * 0.24f)
    )
    // Iconic Springbok white belly & dark flank stripe
    drawOval(
        color = p.secondary,
        topLeft = Offset(w * 0.28f, h * 0.54f),
        size = Size(w * 0.38f, h * 0.11f)
    )
    drawLine(
        color = p.accent,
        start = Offset(w * 0.30f, h * 0.54f),
        end = Offset(w * 0.64f, h * 0.54f),
        strokeWidth = w * 0.04f,
        cap = StrokeCap.Round
    )

    // Graceful neck
    drawLine(
        brush = Brush.verticalGradient(listOf(p.highlight, p.primary)),
        start = Offset(w * 0.62f, h * 0.48f),
        end = Offset(w * 0.72f, h * 0.28f),
        strokeWidth = w * 0.13f,
        cap = StrokeCap.Round
    )

    // Sculpted head
    drawOval(
        brush = sphereBrush(p, Offset(w * 0.75f, h * 0.28f), w * 0.14f),
        topLeft = Offset(w * 0.66f, h * 0.20f),
        size = Size(w * 0.22f, h * 0.14f)
    )

    // Sweeping lyre horns
    val horn = Path().apply {
        moveTo(w * 0.70f, h * 0.22f)
        cubicTo(w * 0.64f, h * 0.06f, w * 0.54f, h * 0.08f, w * 0.58f, h * 0.17f)
    }
    drawPath(horn, color = p.shadow, style = Stroke(width = w * 0.045f, cap = StrokeCap.Round))

    drawCircle(p.eye, radius = w * 0.028f, center = Offset(w * 0.79f, h * 0.26f))
    drawCircle(Color.White, radius = w * 0.01f, center = Offset(w * 0.80f, h * 0.25f))
}

private fun DrawScope.draw3DGorilla(p: AnimalPalette, motion: Float) {
    val w = size.width
    val h = size.height
    val chestExpand = 1f + motion * 0.07f

    // Powerful muscular arms
    drawRoundRect(
        brush = sphereBrush(p, Offset(w * 0.22f, h * 0.58f), w * 0.18f),
        topLeft = Offset(w * 0.12f, h * 0.36f),
        size = Size(w * 0.20f, h * 0.44f),
        cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
    )
    drawRoundRect(
        brush = sphereBrush(p, Offset(w * 0.78f, h * 0.58f), w * 0.18f),
        topLeft = Offset(w * 0.68f, h * 0.36f),
        size = Size(w * 0.20f, h * 0.44f),
        cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
    )

    // Broad sculpted torso with silverback shoulder sheen
    drawOval(
        brush = sphereBrush(p, Offset(w * 0.50f, h * 0.54f), w * 0.32f * chestExpand),
        topLeft = Offset(w * (0.50f - 0.31f * chestExpand), h * 0.30f),
        size = Size(w * 0.62f * chestExpand, h * 0.52f)
    )
    // Silverback saddle highlight across shoulders
    drawArc(
        color = p.secondary.copy(alpha = 0.75f),
        startAngle = 200f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = Offset(w * 0.22f, h * 0.30f),
        size = Size(w * 0.56f, h * 0.26f),
        style = Stroke(width = w * 0.07f, cap = StrokeCap.Round)
    )

    // Iconic Gorilla sagittal-crest head
    drawCircle(
        brush = sphereBrush(p, Offset(w * 0.50f, h * 0.26f), w * 0.18f),
        radius = w * 0.17f,
        center = Offset(w * 0.50f, h * 0.27f)
    )
    // Sculpted face mask
    drawOval(
        color = p.shadow,
        topLeft = Offset(w * 0.37f, h * 0.22f),
        size = Size(w * 0.26f, h * 0.19f)
    )
    // Expressive eyes + glowing ideal brow sheen
    drawCircle(p.eye, radius = w * 0.028f, center = Offset(w * 0.44f, h * 0.28f))
    drawCircle(p.eye, radius = w * 0.028f, center = Offset(w * 0.56f, h * 0.28f))
    // Sculpted chest plates
    drawOval(
        color = p.accent.copy(alpha = 0.32f),
        topLeft = Offset(w * 0.34f, h * 0.46f),
        size = Size(w * 0.32f, h * 0.18f)
    )
}

private fun DrawScope.draw3DBoar(p: AnimalPalette, motion: Float) {
    val w = size.width
    val h = size.height

    // Sturdy legs
    drawLine(p.shadow, Offset(w * 0.30f, h * 0.66f), Offset(w * 0.28f, h * 0.84f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
    drawLine(p.shadow, Offset(w * 0.64f, h * 0.66f), Offset(w * 0.68f, h * 0.84f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)

    // Bristled dorsal mane ridge
    val mane = Path().apply {
        moveTo(w * 0.26f, h * 0.38f)
        lineTo(w * 0.42f, h * 0.24f)
        lineTo(w * 0.58f, h * 0.26f)
        lineTo(w * 0.68f, h * 0.36f)
        close()
    }
    drawPath(mane, color = p.shadow)

    // Barrel-shaped 3D torso
    drawOval(
        brush = sphereBrush(p, Offset(w * 0.48f, h * 0.54f), w * 0.34f),
        topLeft = Offset(w * 0.16f, h * 0.32f),
        size = Size(w * 0.62f, h * 0.42f)
    )

    // Snout & head
    drawOval(
        brush = sphereBrush(p, Offset(w * 0.76f, h * 0.52f), w * 0.14f),
        topLeft = Offset(w * 0.66f, h * 0.40f),
        size = Size(w * 0.24f, h * 0.22f)
    )

    // Curved ivory tusk (subtle nod on motion)
    val tuskPath = Path().apply {
        moveTo(w * 0.76f, h * 0.58f)
        quadraticTo(w * 0.90f, h * (0.52f - motion * 0.04f), w * 0.86f, h * (0.38f - motion * 0.04f))
    }
    drawPath(tuskPath, color = p.secondary, style = Stroke(width = w * 0.055f, cap = StrokeCap.Round))

    drawCircle(p.eye, radius = w * 0.03f, center = Offset(w * 0.68f, h * 0.44f))
    drawCircle(Color.White, radius = w * 0.01f, center = Offset(w * 0.69f, h * 0.43f))
}

private fun DrawScope.draw3DWalrus(p: AnimalPalette, motion: Float) {
    val w = size.width
    val h = size.height

    // Plump sculpted 3D walrus body
    drawOval(
        brush = sphereBrush(p, Offset(w * 0.48f, h * 0.58f), w * 0.38f),
        topLeft = Offset(w * 0.12f, h * 0.34f),
        size = Size(w * 0.74f, h * 0.48f)
    )

    // Rounded flippers waving subtly
    rotate(-12f + motion * 20f, pivot = Offset(w * 0.30f, h * 0.74f)) {
        drawOval(
            color = p.shadow,
            topLeft = Offset(w * 0.14f, h * 0.70f),
            size = Size(w * 0.24f, h * 0.14f)
        )
    }

    // Round walrus head
    drawCircle(
        brush = sphereBrush(p, Offset(w * 0.64f, h * 0.36f), w * 0.20f),
        radius = w * 0.19f,
        center = Offset(w * 0.64f, h * 0.37f)
    )

    // Long downward iconic ivory tusks
    drawLine(p.secondary, Offset(w * 0.60f, h * 0.48f), Offset(w * 0.56f, h * 0.72f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
    drawLine(p.secondary, Offset(w * 0.72f, h * 0.48f), Offset(w * 0.74f, h * 0.72f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)

    // Sculpted whiskered muzzle pads
    drawCircle(color = p.highlight, radius = w * 0.085f, center = Offset(w * 0.59f, h * 0.45f))
    drawCircle(color = p.highlight, radius = w * 0.085f, center = Offset(w * 0.71f, h * 0.45f))

    // Eyes
    drawCircle(p.eye, radius = w * 0.028f, center = Offset(w * 0.58f, h * 0.33f))
    drawCircle(p.eye, radius = w * 0.028f, center = Offset(w * 0.70f, h * 0.33f))
}

private fun DrawScope.draw3DSeahorse(p: AnimalPalette, motion: Float) {
    val w = size.width
    val h = size.height

    // Fluttering dorsal fin
    rotate((motion - 0.5f) * 24f, pivot = Offset(w * 0.36f, h * 0.48f)) {
        drawOval(
            color = p.secondary,
            topLeft = Offset(w * 0.20f, h * 0.40f),
            size = Size(w * 0.18f, h * 0.16f)
        )
    }

    // S-curved sculpted seahorse spine & curled tail
    val bodyPath = Path().apply {
        moveTo(w * 0.54f, h * 0.22f)
        cubicTo(w * 0.34f, h * 0.34f, w * 0.68f, h * 0.54f, w * 0.48f, h * 0.72f)
        cubicTo(w * 0.36f, h * 0.84f, w * 0.58f, h * 0.88f, w * 0.58f, h * 0.76f)
    }
    drawPath(
        path = bodyPath,
        brush = Brush.verticalGradient(listOf(p.highlight, p.primary, p.shadow)),
        style = Stroke(width = w * 0.16f, cap = StrokeCap.Round)
    )

    // Head & tubular snout
    drawCircle(
        brush = sphereBrush(p, Offset(w * 0.54f, h * 0.24f), w * 0.14f),
        radius = w * 0.13f,
        center = Offset(w * 0.54f, h * 0.24f)
    )
    drawLine(
        color = p.primary,
        start = Offset(w * 0.64f, h * 0.24f),
        end = Offset(w * 0.82f, h * 0.27f),
        strokeWidth = w * 0.07f,
        cap = StrokeCap.Round
    )
    drawCircle(p.eye, radius = w * 0.03f, center = Offset(w * 0.58f, h * 0.22f))
    drawCircle(Color.White, radius = w * 0.01f, center = Offset(w * 0.59f, h * 0.21f))
}

private fun DrawScope.draw3DClownfish(p: AnimalPalette, motion: Float) {
    val w = size.width
    val h = size.height

    // Wagging tail fin
    rotate((motion - 0.5f) * 28f, pivot = Offset(w * 0.28f, h * 0.52f)) {
        val tail = Path().apply {
            moveTo(w * 0.30f, h * 0.52f)
            lineTo(w * 0.10f, h * 0.34f)
            lineTo(w * 0.10f, h * 0.70f)
            close()
        }
        drawPath(tail, color = p.primary)
    }

    // Dorsal & ventral fins
    drawOval(color = p.primary, topLeft = Offset(w * 0.38f, h * 0.24f), size = Size(w * 0.28f, h * 0.18f))
    drawOval(color = p.shadow, topLeft = Offset(w * 0.44f, h * 0.62f), size = Size(w * 0.20f, h * 0.14f))

    // Glossy 3D oval clownfish body
    drawOval(
        brush = sphereBrush(p, Offset(w * 0.56f, h * 0.52f), w * 0.34f),
        topLeft = Offset(w * 0.26f, h * 0.32f),
        size = Size(w * 0.58f, h * 0.40f)
    )

    // Iconic white reef bands with dark edge accents
    drawRoundRect(
        color = p.secondary,
        topLeft = Offset(w * 0.46f, h * 0.34f),
        size = Size(w * 0.09f, h * 0.36f),
        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
    )
    drawRoundRect(
        color = p.secondary,
        topLeft = Offset(w * 0.66f, h * 0.37f),
        size = Size(w * 0.075f, h * 0.30f),
        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
    )

    drawCircle(p.eye, radius = w * 0.036f, center = Offset(w * 0.76f, h * 0.47f))
    drawCircle(Color.White, radius = w * 0.014f, center = Offset(w * 0.77f, h * 0.46f))
}

private fun DrawScope.draw3DDolphin(p: AnimalPalette, motion: Float) {
    val w = size.width
    val h = size.height

    // Graceful arching 3D dolphin body
    val body = Path().apply {
        moveTo(w * 0.14f, h * 0.64f)
        cubicTo(w * 0.26f, h * 0.24f, w * 0.66f, h * 0.20f, w * 0.88f, h * 0.52f)
        cubicTo(w * 0.74f, h * 0.60f, w * 0.52f, h * 0.48f, w * 0.24f, h * 0.70f)
        close()
    }
    drawPath(body, brush = Brush.linearGradient(listOf(p.highlight, p.primary, p.shadow)))

    // Pearl underbelly arc
    val belly = Path().apply {
        moveTo(w * 0.32f, h * 0.58f)
        quadraticTo(w * 0.56f, h * 0.44f, w * 0.82f, h * 0.52f)
    }
    drawPath(belly, color = p.secondary, style = Stroke(width = w * 0.07f, cap = StrokeCap.Round))

    // Swept dorsal fin
    val dorsal = Path().apply {
        moveTo(w * 0.46f, h * 0.32f)
        quadraticTo(w * 0.42f, h * 0.12f, w * 0.56f, h * 0.30f)
        close()
    }
    drawPath(dorsal, color = p.primary)

    // Animated fluke tail
    rotate((motion - 0.5f) * 20f, pivot = Offset(w * 0.18f, h * 0.66f)) {
        val fluke = Path().apply {
            moveTo(w * 0.20f, h * 0.66f)
            lineTo(w * 0.06f, h * 0.58f)
            lineTo(w * 0.12f, h * 0.78f)
            close()
        }
        drawPath(fluke, color = p.shadow)
    }

    // Playful eye
    drawCircle(p.eye, radius = w * 0.03f, center = Offset(w * 0.74f, h * 0.44f))
    drawCircle(Color.White, radius = w * 0.012f, center = Offset(w * 0.75f, h * 0.43f))
}

private fun DrawScope.draw3DMantaRay(p: AnimalPalette, motion: Float) {
    val w = size.width
    val h = size.height
    val wingTipLift = (motion - 0.5f) * h * 0.16f

    // Whip tail
    drawLine(
        color = p.shadow,
        start = Offset(w * 0.50f, h * 0.66f),
        end = Offset(w * 0.50f, h * 0.90f),
        strokeWidth = w * 0.04f,
        cap = StrokeCap.Round
    )

    // Wide gliding 3D diamond wings
    val wings = Path().apply {
        moveTo(w * 0.50f, h * 0.24f)
        cubicTo(w * 0.70f, h * 0.26f, w * 0.92f, h * 0.40f + wingTipLift, w * 0.92f, h * 0.52f + wingTipLift)
        cubicTo(w * 0.74f, h * 0.56f, w * 0.62f, h * 0.68f, w * 0.50f, h * 0.72f)
        cubicTo(w * 0.38f, h * 0.68f, w * 0.26f, h * 0.56f, w * 0.08f, h * 0.52f + wingTipLift)
        cubicTo(w * 0.08f, h * 0.40f + wingTipLift, w * 0.30f, h * 0.26f, w * 0.50f, h * 0.24f)
        close()
    }
    drawPath(wings, brush = sphereBrush(p, Offset(w * 0.50f, h * 0.46f), w * 0.44f))

    // Glowing turquoise/light shoulder chevrons
    drawArc(
        color = p.secondary.copy(alpha = 0.7f),
        startAngle = 210f,
        sweepAngle = 120f,
        useCenter = false,
        topLeft = Offset(w * 0.30f, h * 0.32f),
        size = Size(w * 0.40f, h * 0.24f),
        style = Stroke(width = w * 0.045f, cap = StrokeCap.Round)
    )

    // Cephalic lobes
    drawLine(p.primary, Offset(w * 0.42f, h * 0.26f), Offset(w * 0.38f, h * 0.16f), strokeWidth = w * 0.05f, cap = StrokeCap.Round)
    drawLine(p.primary, Offset(w * 0.58f, h * 0.26f), Offset(w * 0.62f, h * 0.16f), strokeWidth = w * 0.05f, cap = StrokeCap.Round)
}

private fun DrawScope.draw3DBlueWhale(p: AnimalPalette, motion: Float) {
    val w = size.width
    val h = size.height

    // Animated water spout droplets above blowhole
    val spoutLift = motion * h * 0.08f
    drawLine(
        color = p.secondary.copy(alpha = 0.85f),
        start = Offset(w * 0.64f, h * 0.34f),
        end = Offset(w * 0.60f, h * (0.16f - spoutLift)),
        strokeWidth = w * 0.035f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = p.secondary.copy(alpha = 0.85f),
        start = Offset(w * 0.64f, h * 0.34f),
        end = Offset(w * 0.70f, h * (0.16f - spoutLift)),
        strokeWidth = w * 0.035f,
        cap = StrokeCap.Round
    )

    // Broad whale tail flukes
    val tail = Path().apply {
        moveTo(w * 0.24f, h * 0.54f)
        lineTo(w * 0.06f, h * 0.36f)
        lineTo(w * 0.16f, h * 0.56f)
        lineTo(w * 0.08f, h * 0.72f)
        close()
    }
    drawPath(tail, color = p.shadow)

    // Massive rounded 3D blue whale body
    drawRoundRect(
        brush = sphereBrush(p, Offset(w * 0.56f, h * 0.54f), w * 0.42f),
        topLeft = Offset(w * 0.20f, h * 0.34f),
        size = Size(w * 0.70f, h * 0.42f),
        cornerRadius = CornerRadius(w * 0.22f, w * 0.22f)
    )

    // Pleated light ventral belly
    drawOval(
        color = p.secondary,
        topLeft = Offset(w * 0.40f, h * 0.58f),
        size = Size(w * 0.46f, h * 0.17f)
    )

    // Pectoral flipper
    drawOval(
        color = p.shadow,
        topLeft = Offset(w * 0.46f, h * 0.62f),
        size = Size(w * 0.18f, h * 0.12f)
    )

    drawCircle(p.eye, radius = w * 0.03f, center = Offset(w * 0.76f, h * 0.50f))
    drawCircle(Color.White, radius = w * 0.012f, center = Offset(w * 0.77f, h * 0.49f))
}
