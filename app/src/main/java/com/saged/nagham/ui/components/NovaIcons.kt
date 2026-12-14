package com.saged.nagham.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The small line icons the boards draw by hand, at the weight they are drawn.
 *
 * Material's filled icons are heavier than the boards, so these are stroked
 * paths on the same 24 unit grid: heart, shuffle, repeat, more, the chevron and
 * the little playing-marker bars.
 */
enum class NovaGlyph {
    HEART,
    SHUFFLE,
    REPEAT,
    REPEAT_ONE,
    MORE,
    CHEVRON_DOWN,
    PLAYING,
    SPARKLE,
}

@Composable
fun NovaIcon(
    glyph: NovaGlyph,
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    filled: Boolean = false,
    strokeWidth: Dp = 1.6.dp,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(
            width = strokeWidth.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )

        when (glyph) {
            NovaGlyph.HEART -> {
                val heart = Path().apply {
                    moveTo(w * 0.5f, h * 0.84f)
                    cubicTo(w * 0.12f, h * 0.58f, w * 0.06f, h * 0.30f, w * 0.24f, h * 0.20f)
                    cubicTo(w * 0.36f, h * 0.13f, w * 0.46f, h * 0.20f, w * 0.5f, h * 0.30f)
                    cubicTo(w * 0.54f, h * 0.20f, w * 0.64f, h * 0.13f, w * 0.76f, h * 0.20f)
                    cubicTo(w * 0.94f, h * 0.30f, w * 0.88f, h * 0.58f, w * 0.5f, h * 0.84f)
                    close()
                }
                if (filled) drawPath(heart, tint, style = Fill) else drawPath(heart, tint, style = stroke)
            }

            NovaGlyph.SHUFFLE -> {
                drawLine(tint, Offset(w * 0.12f, h * 0.28f), Offset(w * 0.34f, h * 0.28f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.12f, h * 0.72f), Offset(w * 0.34f, h * 0.72f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.34f, h * 0.28f), Offset(w * 0.78f, h * 0.72f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.34f, h * 0.72f), Offset(w * 0.78f, h * 0.28f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.68f, h * 0.24f), Offset(w * 0.80f, h * 0.28f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.68f, h * 0.76f), Offset(w * 0.80f, h * 0.72f), stroke.width, StrokeCap.Round)
            }

            NovaGlyph.REPEAT, NovaGlyph.REPEAT_ONE -> {
                val loop = Path().apply {
                    moveTo(w * 0.20f, h * 0.62f)
                    lineTo(w * 0.20f, h * 0.42f)
                    cubicTo(w * 0.20f, h * 0.30f, w * 0.28f, h * 0.26f, w * 0.40f, h * 0.26f)
                    lineTo(w * 0.78f, h * 0.26f)
                }
                drawPath(loop, tint, style = stroke)
                drawLine(tint, Offset(w * 0.72f, h * 0.20f), Offset(w * 0.80f, h * 0.26f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.72f, h * 0.32f), Offset(w * 0.80f, h * 0.26f), stroke.width, StrokeCap.Round)

                val lower = Path().apply {
                    moveTo(w * 0.80f, h * 0.38f)
                    lineTo(w * 0.80f, h * 0.58f)
                    cubicTo(w * 0.80f, h * 0.70f, w * 0.72f, h * 0.74f, w * 0.60f, h * 0.74f)
                    lineTo(w * 0.22f, h * 0.74f)
                }
                drawPath(lower, tint, style = stroke)
                drawLine(tint, Offset(w * 0.28f, h * 0.68f), Offset(w * 0.20f, h * 0.74f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.28f, h * 0.80f), Offset(w * 0.20f, h * 0.74f), stroke.width, StrokeCap.Round)

                if (glyph == NovaGlyph.REPEAT_ONE) {
                    drawLine(tint, Offset(w * 0.5f, h * 0.42f), Offset(w * 0.5f, h * 0.58f), stroke.width, StrokeCap.Round)
                    drawLine(tint, Offset(w * 0.44f, h * 0.47f), Offset(w * 0.5f, h * 0.42f), stroke.width, StrokeCap.Round)
                }
            }

            NovaGlyph.MORE -> {
                val radius = w * 0.055f
                drawCircle(tint, radius, Offset(w * 0.5f, h * 0.22f))
                drawCircle(tint, radius, Offset(w * 0.5f, h * 0.5f))
                drawCircle(tint, radius, Offset(w * 0.5f, h * 0.78f))
            }

            NovaGlyph.CHEVRON_DOWN -> {
                drawLine(tint, Offset(w * 0.28f, h * 0.42f), Offset(w * 0.5f, h * 0.62f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.72f, h * 0.42f), Offset(w * 0.5f, h * 0.62f), stroke.width, StrokeCap.Round)
            }

            NovaGlyph.PLAYING -> {
                val barWidth = w * 0.14f
                val heights = listOf(0.32f, 0.56f, 0.42f)
                heights.forEachIndexed { index, heightFraction ->
                    val left = w * (0.22f + index * 0.24f)
                    val top = h * (0.5f - heightFraction / 2f)
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(left, top),
                        size = androidx.compose.ui.geometry.Size(barWidth, h * heightFraction),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth / 2f),
                    )
                }
            }

            NovaGlyph.SPARKLE -> {
                drawLine(tint, Offset(w * 0.5f, h * 0.18f), Offset(w * 0.5f, h * 0.82f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.18f, h * 0.5f), Offset(w * 0.82f, h * 0.5f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.28f, h * 0.28f), Offset(w * 0.72f, h * 0.72f), stroke.width / 1.6f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.72f, h * 0.28f), Offset(w * 0.28f, h * 0.72f), stroke.width / 1.6f, StrokeCap.Round)
            }
        }
    }
}
