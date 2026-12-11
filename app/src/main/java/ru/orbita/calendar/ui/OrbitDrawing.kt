package ru.orbita.calendar.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp

internal enum class Glyph { ORBIT, SEARCH, MENU, LEFT, RIGHT, PLUS, CLOSE, CHECK, PIN, DOWN }

@Composable
internal fun Symbol(glyph: Glyph, color: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier) {
        val u = size.minDimension / 24f
        val weight = 1.65f * u
        fun line(x: Float, y: Float, x2: Float, y2: Float) {
            drawLine(color, Offset(x * u, y * u), Offset(x2 * u, y2 * u), weight, StrokeCap.Round)
        }
        when (glyph) {
            Glyph.ORBIT -> {
                drawCircle(color, 4.6f * u, style = Stroke(weight))
                rotate(-28f) {
                    drawOval(color, Offset(2 * u, 8 * u), Size(20 * u, 8 * u), style = Stroke(weight))
                }
                drawCircle(Peach, 1.8f * u, Offset(20 * u, 5 * u))
            }
            Glyph.SEARCH -> {
                drawCircle(color, 5.5f * u, Offset(10f * u, 10f * u), style = Stroke(weight))
                line(14f, 14f, 20f, 20f)
            }
            Glyph.MENU -> listOf(6f, 12f, 18f).forEach { y -> drawCircle(color, 1.4f * u, Offset(12 * u, y * u)) }
            Glyph.LEFT -> {
                line(14.5f, 6f, 8.5f, 12f)
                line(8.5f, 12f, 14.5f, 18f)
            }
            Glyph.RIGHT -> {
                line(9.5f, 6f, 15.5f, 12f)
                line(15.5f, 12f, 9.5f, 18f)
            }
            Glyph.PLUS -> {
                line(12f, 5f, 12f, 19f)
                line(5f, 12f, 19f, 12f)
            }
            Glyph.CLOSE -> {
                line(6f, 6f, 18f, 18f)
                line(18f, 6f, 6f, 18f)
            }
            Glyph.CHECK -> {
                line(5f, 12f, 10f, 17f)
                line(10f, 17f, 19f, 7f)
            }
            Glyph.PIN -> {
                drawCircle(color, 5f * u, Offset(12 * u, 9 * u), style = Stroke(weight))
                line(8.5f, 12.5f, 12f, 20f)
                line(15.5f, 12.5f, 12f, 20f)
            }
            Glyph.DOWN -> {
                line(6f, 9f, 12f, 15f)
                line(12f, 15f, 18f, 9f)
            }
        }
    }
}

@Composable
internal fun OrbitPlanet(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val origin = Offset(size.width * .57f, size.height * .48f)
        val radius = size.minDimension * .25f
        listOf(
            Triple(.15f, .23f, .9f), Triple(.31f, .73f, 1.1f), Triple(.48f, .15f, .8f),
            Triple(.87f, .24f, 1.7f), Triple(.93f, .75f, .9f), Triple(.67f, .89f, 1.3f),
            Triple(.20f, .52f, .7f), Triple(.79f, .63f, .7f), Triple(.08f, .79f, .8f)
        ).forEach { (x, y, width) ->
            drawCircle(Lilac.copy(alpha = .67f), width.dp.toPx(), Offset(size.width * x, size.height * y))
        }
        val ovalOrigin = origin - Offset(radius * 1.88f, radius * .52f)
        val ovalSize = Size(radius * 3.76f, radius * 1.04f)
        rotate(-28f, origin) {
            drawOval(Lilac.copy(alpha = .45f), ovalOrigin, ovalSize, style = Stroke(1.dp.toPx()))
            drawOval(Blue.copy(alpha = .24f), origin - Offset(radius * 2.16f, radius * .67f),
                Size(radius * 4.32f, radius * 1.34f), style = Stroke(.75.dp.toPx()))
        }
        drawCircle(
            Brush.radialGradient(
                listOf(Color(0xFFE7CAFF), Color(0xFF9778E5), Color(0xFF4B3C99)),
                center = origin - Offset(radius * .45f, radius * .55f),
                radius = radius * 1.85f
            ),
            radius, origin
        )
        rotate(-28f, origin) {
            drawArc(Lilac, 0f, 180f, false, ovalOrigin, ovalSize, style = Stroke(1.2.dp.toPx()))
            drawArc(Blue.copy(alpha = .42f), 0f, 180f, false,
                origin - Offset(radius * 2.16f, radius * .67f), Size(radius * 4.32f, radius * 1.34f),
                style = Stroke(.75.dp.toPx()))
        }
        drawCircle(Peach, 2.dp.toPx(), Offset(size.width * .87f, size.height * .24f))
    }
}
