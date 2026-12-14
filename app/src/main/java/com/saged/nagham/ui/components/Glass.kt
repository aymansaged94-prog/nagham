package com.saged.nagham.ui.components

import android.content.Context
import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saged.nagham.ui.theme.Accent
import com.saged.nagham.ui.theme.TextPrimary
import com.saged.nagham.ui.theme.TextSecondary

/**
 * The liquid glass layer.
 *
 * Every translucent surface in the app comes from here, so a card, a pill, a
 * button and the bottom bar all read the same way: a cool tint that fades
 * downwards, a hairline border that is bright along the lit edge and almost
 * gone along the other, a soft specular sheen across the face, and a blurred
 * glow layer underneath on Android 12 and newer.
 *
 * Android's real backdrop blur (a RenderEffect, through Modifier.blur) exists
 * only from API 31 up. Below that the same structure is drawn with the glow
 * layer unblurred but much fainter, which keeps the surface frosted rather
 * than flat, and avoids paying for a layer the platform cannot render.
 */

/** The violet behind the top of the home screen. */
val GlowViolet = Color(0xFF7B2BF0)

/** The warm rose that bleeds in from the top right. */
val GlowRose = Color(0xFFF0416A)

private val blurSupported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/** Bright at the lit edge, fading away: the rim of a real glass slab. */
fun glassBorderBrush(): Brush = Brush.linearGradient(
    0f to Color.White.copy(alpha = 0.40f),
    0.42f to Color.White.copy(alpha = 0.12f),
    1f to Color.White.copy(alpha = 0.04f),
)

/** The diagonal sheen that makes a flat rectangle read as a curved surface. */
private val glassSheen: Brush = Brush.linearGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.15f),
        Color.White.copy(alpha = 0.02f),
        Color.White.copy(alpha = 0.07f),
    ),
)

/**
 * A frosted glass surface, for cards, rows, pills and the bottom bar.
 *
 * [tint] colours the glass itself, not the content: pass the accent colour to
 * make a selected pill glow, white for a neutral one. The content sits in the
 * same box, so matchParentSize() and align() inside it work as expected.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    tint: Color = Color.White,
    borderWidth: Dp = 1.dp,
    blurRadius: Dp = 26.dp,
    showBorder: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(tint.copy(alpha = 0.15f), tint.copy(alpha = 0.045f)),
                ),
            )
            .then(
                if (showBorder) {
                    Modifier.border(BorderStroke(borderWidth, glassBorderBrush()), shape)
                } else {
                    Modifier
                },
            ),
    ) {
        // The frosted body: a soft wash, genuinely blurred where the platform
        // can do it and simply fainter where it cannot.
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer { alpha = if (blurSupported) 0.75f else 0.28f }
                .then(if (blurSupported) Modifier.blur(blurRadius) else Modifier)
                .background(
                    Brush.verticalGradient(
                        listOf(tint.copy(alpha = 0.22f), tint.copy(alpha = 0f)),
                    ),
                ),
        )
        // Specular sheen, brightest along the top edge.
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(glassSheen),
        )
        content()
    }
}

/** The glow that sits behind the top of the home screen. */
@Composable
fun AtmosphereGlow(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(GlowViolet.copy(alpha = 0.55f), Color.Transparent),
                center = Offset(w * 0.30f, h * 0.01f),
                radius = w * 1.05f,
            ),
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(GlowRose.copy(alpha = 0.34f), Color.Transparent),
                center = Offset(w * 0.96f, h * 0.05f),
                radius = w * 0.78f,
            ),
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(GlowViolet.copy(alpha = 0.18f), Color.Transparent),
                center = Offset(w * 0.85f, h * 0.45f),
                radius = w * 0.90f,
            ),
        )
    }
}

/** A small circular glass button, such as the queue button and the gear. */
@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 22.dp,
    tint: Color = TextPrimary,
    selected: Boolean = false,
) {
    GlassSurface(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        tint = if (selected) Accent else Color.White,
        blurRadius = 16.dp,
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (selected) Accent else tint,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

/** The little rounded label that marks the top of the home screen. */
@Composable
fun GlassLabel(text: String, modifier: Modifier = Modifier) {
    GlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        blurRadius = 14.dp,
    ) {
        Text(
            text = text,
            color = TextSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 1.6.sp,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        )
    }
}

/**
 * Shared motion. Short on purpose, 200 to 340 ms: anything longer and the app
 * feels like it is thinking about what you tapped.
 */
object NaghamMotion {
    const val FAST = 200
    const val BASE = 280
    const val SLOW = 340

    fun <T> smooth(durationMillis: Int): FiniteAnimationSpec<T> =
        tween(durationMillis = durationMillis)

    fun <T> settle(): FiniteAnimationSpec<T> =
        spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
}

/** A duration that collapses to zero when the phone asks for less motion. */
fun motionMs(millis: Int, reduced: Boolean): Int = if (reduced) 0 else millis

/**
 * True when the system animation scale is off, which is how Android asks apps
 * for reduced motion. Screens use it to run their transitions at zero length
 * rather than skipping the state change, so nothing jumps or gets stuck.
 */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    var scale by remember { mutableFloatStateOf(systemAnimationScale(context)) }

    DisposableEffect(context) {
        val uri = Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                scale = systemAnimationScale(context)
            }
        }
        context.contentResolver.registerContentObserver(uri, false, observer)
        scale = systemAnimationScale(context)
        onDispose { context.contentResolver.unregisterContentObserver(observer) }
    }

    return scale <= 0f
}

private fun systemAnimationScale(context: Context): Float = runCatching {
    Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
    )
}.getOrDefault(1f)
