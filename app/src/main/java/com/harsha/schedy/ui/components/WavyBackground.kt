package com.harsha.schedy.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

/**
 * Soft, tightly packed wavy line texture used behind screen headers (Monthly progress, People,
 * Notes). Port of the Flutter WavyBackgroundPainter: sine-wave lines tilted -0.05 rad, colour
 * lerp [startColor] -> [endColor] down the height, and a per-line alpha fade between
 * [fadeStart] and [fadeEnd] of the height (no offscreen layer needed).
 *
 * The line paths are built once per size in [drawWithCache], so scrolling the screen on top of it
 * costs nothing extra. The values of [waveHeight], [lineSpacing] and [strokeWidth] are in dp.
 */
@Composable
fun WavyBackground(
    startColor: Color,
    endColor: Color,
    modifier: Modifier = Modifier,
    waveHeight: Float = 8f,
    wavesPerLine: Float = 4f,
    lineSpacing: Float = 3.5f,
    strokeWidth: Float = 0.6f,
    fadeStart: Float = 0.55f,
    fadeEnd: Float = 1.0f,
) {
    Spacer(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val waveLength = w / wavesPerLine
            val tiltDegrees = -0.05f * (180f / PI.toFloat())
            val amp = waveHeight.dp.toPx()
            val spacing = lineSpacing.dp.toPx()
            val step = 6.dp.toPx()
            val extra = w * 0.3f
            val stroke = Stroke(width = strokeWidth.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

            val lines = ArrayList<Pair<Path, Color>>()
            if (w > 0f && h > 0f) {
                var y = -extra
                while (y < h + extra) {
                    val t = (y / h).coerceIn(0f, 1f)
                    val fade = 1f - ((y / h - fadeStart) / (fadeEnd - fadeStart)).coerceIn(0f, 1f)
                    if (fade > 0.01f) {
                        val base = lerp(startColor, endColor, t)
                        val path = Path().apply {
                            var x = -extra
                            moveTo(x, y)
                            while (x <= w + extra) {
                                lineTo(x, y + sin((x / waveLength) * 2 * PI).toFloat() * amp)
                                x += step
                            }
                        }
                        lines += path to base.copy(alpha = base.alpha * fade)
                    }
                    y += spacing
                }
            }

            onDrawBehind {
                withTransform({
                    rotate(tiltDegrees, pivot = Offset(w / 2f, h / 2f))
                }) {
                    lines.forEach { (path, color) -> drawPath(path, color, style = stroke) }
                }
            }
        },
    )
}

/**
 * Start colour of the header waves: deep forest green in dark mode, bright mint green in light mode.
 * Dark/light comes from the active theme's surface (not the system setting), because the app lets
 * the user force a mode.
 */
@Composable
fun wavyHeaderStartColor(): Color {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return if (dark) Color(0xFF194F31) else Color(0xFF83F28F)
}
