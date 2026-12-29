package com.uiui.calculator.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import com.uiui.calculator.theme.AppearanceMode

@Composable
fun BackspaceGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val outline = Path().apply {
            moveTo(w * 0.34f, h * 0.22f)
            lineTo(w * 0.86f, h * 0.22f)
            quadraticTo(w * 0.94f, h * 0.22f, w * 0.94f, h * 0.32f)
            lineTo(w * 0.94f, h * 0.68f)
            quadraticTo(w * 0.94f, h * 0.78f, w * 0.86f, h * 0.78f)
            lineTo(w * 0.34f, h * 0.78f)
            lineTo(w * 0.10f, h * 0.50f)
            close()
        }
        drawPath(outline, color = color, style = stroke)
        drawLine(
            color = color,
            start = Offset(w * 0.48f, h * 0.38f),
            end = Offset(w * 0.74f, h * 0.62f),
            strokeWidth = w * 0.085f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(w * 0.74f, h * 0.38f),
            end = Offset(w * 0.48f, h * 0.62f),
            strokeWidth = w * 0.085f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun PlusMinusGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = w * 0.09f
        drawLine(color, Offset(w * 0.14f, h * 0.28f), Offset(w * 0.44f, h * 0.28f), sw, StrokeCap.Round)
        drawLine(color, Offset(w * 0.29f, h * 0.13f), Offset(w * 0.29f, h * 0.43f), sw, StrokeCap.Round)
        drawLine(color, Offset(w * 0.76f, h * 0.16f), Offset(w * 0.24f, h * 0.84f), sw, StrokeCap.Round)
        drawLine(color, Offset(w * 0.56f, h * 0.74f), Offset(w * 0.86f, h * 0.74f), sw, StrokeCap.Round)
    }
}

@Composable
fun CalculatorModeGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = w * 0.08f
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.18f, h * 0.10f),
            size = Size(w * 0.64f, h * 0.80f),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
            style = Stroke(width = sw)
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.30f, h * 0.22f),
            size = Size(w * 0.40f, h * 0.16f),
            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
        )
        val cols = listOf(0.35f, 0.50f, 0.65f)
        val rows = listOf(0.54f, 0.72f)
        val radius = w * 0.048f
        for (ry in rows) {
            for (cx in cols) {
                drawCircle(color = color, radius = radius, center = Offset(w * cx, h * ry))
            }
        }
    }
}

@Composable
fun HistoryListGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = w * 0.095f
        val ys = listOf(0.24f, 0.50f, 0.76f)
        for (y in ys) {
            drawCircle(color = color, radius = w * 0.06f, center = Offset(w * 0.18f, h * y))
            drawLine(
                color = color,
                start = Offset(w * 0.34f, h * y),
                end = Offset(w * 0.88f, h * y),
                strokeWidth = sw,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun AppearanceGlyph(mode: AppearanceMode, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = w * 0.09f
        when (mode) {
            AppearanceMode.Light -> {
                drawCircle(color = color, radius = w * 0.21f, center = center, style = Stroke(sw))
                val inner = w * 0.32f
                val outer = w * 0.43f
                for (i in 0 until 8) {
                    val angle = i * (Math.PI / 4.0)
                    val dx = kotlin.math.cos(angle).toFloat()
                    val dy = kotlin.math.sin(angle).toFloat()
                    drawLine(
                        color = color,
                        start = Offset(center.x + dx * inner, center.y + dy * inner),
                        end = Offset(center.x + dx * outer, center.y + dy * outer),
                        strokeWidth = sw,
                        cap = StrokeCap.Round
                    )
                }
            }
            AppearanceMode.Dark -> {
                val moonPath = Path().apply {
                    moveTo(w * 0.58f, h * 0.16f)
                    cubicTo(w * 0.32f, h * 0.22f, w * 0.26f, h * 0.62f, w * 0.48f, h * 0.78f)
                    cubicTo(w * 0.64f, h * 0.88f, w * 0.82f, h * 0.80f, w * 0.86f, h * 0.66f)
                    cubicTo(w * 0.62f, h * 0.72f, w * 0.46f, h * 0.46f, w * 0.58f, h * 0.16f)
                    close()
                }
                drawPath(moonPath, color = color, style = Stroke(sw, join = StrokeJoin.Round))
            }
        }
    }
}

@Composable
fun CloseGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val sw = size.width * 0.11f
        drawLine(color, Offset(size.width * 0.24f, size.height * 0.24f), Offset(size.width * 0.76f, size.height * 0.76f), sw, StrokeCap.Round)
        drawLine(color, Offset(size.width * 0.76f, size.height * 0.24f), Offset(size.width * 0.24f, size.height * 0.76f), sw, StrokeCap.Round)
    }
}

@Composable
fun CheckmarkGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val path = Path().apply {
            moveTo(size.width * 0.18f, size.height * 0.54f)
            lineTo(size.width * 0.42f, size.height * 0.76f)
            lineTo(size.width * 0.84f, size.height * 0.26f)
        }
        drawPath(path, color = color, style = Stroke(size.width * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun TrashGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = w * 0.09f
        drawLine(color, Offset(w * 0.18f, h * 0.26f), Offset(w * 0.82f, h * 0.26f), sw, StrokeCap.Round)
        drawLine(color, Offset(w * 0.38f, h * 0.16f), Offset(w * 0.62f, h * 0.16f), sw, StrokeCap.Round)
        val body = Path().apply {
            moveTo(w * 0.26f, h * 0.26f)
            lineTo(w * 0.32f, h * 0.84f)
            lineTo(w * 0.68f, h * 0.84f)
            lineTo(w * 0.74f, h * 0.26f)
        }
        drawPath(body, color = color, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun SearchGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = w * 0.105f
        drawCircle(
            color = color,
            radius = w * 0.29f,
            center = Offset(w * 0.44f, h * 0.44f),
            style = Stroke(width = sw)
        )
        drawLine(
            color = color,
            start = Offset(w * 0.66f, h * 0.66f),
            end = Offset(w * 0.88f, h * 0.88f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun CopyGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = w * 0.09f
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.34f, h * 0.30f),
            size = Size(w * 0.50f, h * 0.56f),
            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
            style = Stroke(width = sw)
        )
        val backPath = Path().apply {
            moveTo(w * 0.34f, h * 0.68f)
            lineTo(w * 0.24f, h * 0.68f)
            quadraticTo(w * 0.16f, h * 0.68f, w * 0.16f, h * 0.60f)
            lineTo(w * 0.16f, h * 0.22f)
            quadraticTo(w * 0.16f, h * 0.14f, w * 0.24f, h * 0.14f)
            lineTo(w * 0.58f, h * 0.14f)
            quadraticTo(w * 0.66f, h * 0.14f, w * 0.66f, h * 0.22f)
            lineTo(w * 0.66f, h * 0.30f)
        }
        drawPath(backPath, color = color, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun MinusCircleGlyph(
    circleColor: Color,
    minusColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawCircle(color = circleColor, radius = w * 0.46f, center = center)
        drawLine(
            color = minusColor,
            start = Offset(w * 0.28f, h * 0.50f),
            end = Offset(w * 0.72f, h * 0.50f),
            strokeWidth = w * 0.11f,
            cap = StrokeCap.Round
        )
    }
}
