package it.dnd.scheda.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

fun DrawScope.drawHeartTile(fillColor: Color, strokeColor: Color) {
    val w = size.width
    val h = size.height
    val pad = 2.dp.toPx()

    fun heartPath(l: Float, t: Float, r: Float, b: Float): Path {
        val pw = r - l
        val ph = b - t
        val cx = l + pw * 0.5f
        return Path().apply {
            moveTo(cx, t + ph * 0.22f)
            cubicTo(l + pw * 0.36f, t, l, t + ph * 0.04f, l, t + ph * 0.34f)
            cubicTo(l, t + ph * 0.60f, l + pw * 0.25f, t + ph * 0.78f, cx, b)
            cubicTo(l + pw * 0.75f, t + ph * 0.78f, r, t + ph * 0.60f, r, t + ph * 0.34f)
            cubicTo(r, t + ph * 0.04f, l + pw * 0.64f, t, cx, t + ph * 0.22f)
            close()
        }
    }

    val outer = heartPath(pad, pad, w - pad, h - pad)
    drawPath(outer, color = fillColor, style = Fill)
    drawPath(outer, color = strokeColor, style = Stroke(width = 2.dp.toPx()))

    val inset = 5.dp.toPx()
    val inner = heartPath(inset, inset, w - inset, h - inset)
    drawPath(inner, color = strokeColor.copy(alpha = 0.6f), style = Stroke(width = 1.dp.toPx()))
}

fun DrawScope.drawShieldTile(fillColor: Color, strokeColor: Color) {
    val w = size.width
    val h = size.height
    val pad = 2.dp.toPx()

    fun shieldPath(l: Float, t: Float, r: Float, b: Float): Path {
        val pw = r - l
        val ph = b - t
        val cx = l + pw * 0.5f
        return Path().apply {
            moveTo(cx, t)
            quadraticTo(l + pw * 0.72f, t + ph * 0.08f, l + pw * 0.86f, t + ph * 0.08f)
            quadraticTo(l + pw * 0.88f, t + ph * 0.22f, r, t + ph * 0.26f)
            cubicTo(r, t + ph * 0.64f, l + pw * 0.76f, t + ph * 0.86f, cx, b)
            cubicTo(l + pw * 0.24f, t + ph * 0.86f, l, t + ph * 0.64f, l, t + ph * 0.26f)
            quadraticTo(l + pw * 0.12f, t + ph * 0.22f, l + pw * 0.14f, t + ph * 0.08f)
            quadraticTo(l + pw * 0.28f, t + ph * 0.08f, cx, t)
            close()
        }
    }

    val outer = shieldPath(pad, pad, w - pad, h - pad)
    drawPath(outer, color = fillColor, style = Fill)
    drawPath(outer, color = strokeColor, style = Stroke(width = 2.dp.toPx()))

    val inset = 5.dp.toPx()
    val inner = shieldPath(inset, inset, w - inset, h - inset)
    drawPath(inner, color = strokeColor.copy(alpha = 0.6f), style = Stroke(width = 1.dp.toPx()))
}

fun DrawScope.drawChamferedBoxTile(fillColor: Color, strokeColor: Color) {
    val w = size.width
    val h = size.height
    val pad = 2.dp.toPx()
    val cut = 12.dp.toPx()

    val path = Path().apply {
        moveTo(pad + cut, pad)
        lineTo(w - pad - cut, pad)
        lineTo(w - pad, pad + cut)
        lineTo(w - pad, h - pad - cut)
        lineTo(w - pad - cut, h - pad)
        lineTo(pad + cut, h - pad)
        lineTo(pad, h - pad - cut)
        lineTo(pad, pad + cut)
        close()
    }

    drawPath(path, color = fillColor, style = Fill)
    drawPath(path, color = strokeColor, style = Stroke(width = 2.dp.toPx()))

    val innerPad = pad + 4.dp.toPx()
    drawRoundRect(
        color = strokeColor.copy(alpha = 0.55f),
        topLeft = Offset(innerPad, innerPad),
        size = Size(w - innerPad * 2, h - innerPad * 2),
        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
        style = Stroke(width = 1.dp.toPx())
    )
}

fun DrawScope.drawAbilityCardTile(fillColor: Color, strokeColor: Color) {
    val w = size.width
    val h = size.height
    val pad = 1.5.dp.toPx()
    val cut = 8.dp.toPx()

    val outer = Path().apply {
        moveTo(pad + cut, pad)
        lineTo(w - pad - cut, pad)
        lineTo(w - pad, pad + cut)
        lineTo(w - pad, h - pad - cut)
        lineTo(w - pad - cut, h - pad)
        lineTo(pad + cut, h - pad)
        lineTo(pad, h - pad - cut)
        lineTo(pad, pad + cut)
        close()
    }

    drawPath(outer, color = fillColor, style = Fill)
    drawPath(outer, color = strokeColor.copy(alpha = 0.75f), style = Stroke(width = 1.5.dp.toPx()))

    val innerPad = pad + 3.5.dp.toPx()
    val innerCut = 5.5.dp.toPx()
    val inner = Path().apply {
        moveTo(innerPad + innerCut, innerPad)
        lineTo(w - innerPad - innerCut, innerPad)
        lineTo(w - innerPad, innerPad + innerCut)
        lineTo(w - innerPad, h - innerPad - innerCut)
        lineTo(w - innerPad - innerCut, h - innerPad)
        lineTo(innerPad + innerCut, h - innerPad)
        lineTo(innerPad, h - innerPad - innerCut)
        lineTo(innerPad, innerPad + innerCut)
        close()
    }
    drawPath(inner, color = strokeColor.copy(alpha = 0.28f), style = Stroke(width = 1.dp.toPx()))
}

fun DrawScope.drawCircleTile(fillColor: Color, strokeColor: Color) {
    val radius = size.minDimension / 2f
    drawCircle(color = fillColor, radius = radius)
    drawCircle(
        color = strokeColor,
        radius = radius - 1.dp.toPx(),
        style = Stroke(width = 2.dp.toPx())
    )
    drawCircle(
        color = strokeColor.copy(alpha = 0.35f),
        radius = radius - 4.5.dp.toPx(),
        style = Stroke(width = 1.dp.toPx())
    )
}

@Composable
fun NavIconCanvas(page: Int, color: Color, selected: Boolean, modifier: Modifier = Modifier.size(24.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(
            width = 2.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        when (page) {
            0 -> { // Personaggio
                drawCircle(
                    color = color,
                    radius = w * 0.17f,
                    center = Offset(w * 0.50f, h * 0.30f),
                    style = stroke
                )
                val body = Path().apply {
                    moveTo(w * 0.18f, h * 0.84f)
                    cubicTo(w * 0.18f, h * 0.56f, w * 0.82f, h * 0.56f, w * 0.82f, h * 0.84f)
                }
                drawPath(body, color = color, style = stroke)
            }
            1 -> { // Equipaggiamento (Spada e Scudo)
                drawLine(color, Offset(w * 0.16f, h * 0.84f), Offset(w * 0.82f, h * 0.18f), 2.dp.toPx(), StrokeCap.Round)
                drawLine(color, Offset(w * 0.22f, h * 0.60f), Offset(w * 0.40f, h * 0.78f), 2.dp.toPx(), StrokeCap.Round)

                val shield = Path().apply {
                    moveTo(w * 0.64f, h * 0.38f)
                    lineTo(w * 0.86f, h * 0.44f)
                    cubicTo(w * 0.86f, h * 0.68f, w * 0.76f, h * 0.82f, w * 0.64f, h * 0.88f)
                    cubicTo(w * 0.52f, h * 0.82f, w * 0.42f, h * 0.68f, w * 0.42f, h * 0.44f)
                    close()
                }
                drawPath(shield, color = if (selected) AppColors.CardLight else AppColors.Card, style = Fill)
                drawPath(shield, color = color, style = stroke)
            }
            2 -> { // Capacità (Albero dei talenti)
                val strokeWidth = 2.dp.toPx()
                val nodeRadius = 3.dp.toPx()
                val rootCenter = Offset(w * 0.50f, h * 0.78f)
                val leftCenter = Offset(w * 0.25f, h * 0.26f)
                val rightCenter = Offset(w * 0.75f, h * 0.26f)
                val fork = Offset(w * 0.50f, h * 0.52f)

                drawLine(color, Offset(w * 0.50f, h * 0.67f), fork, strokeWidth, StrokeCap.Round)
                drawLine(color, fork, Offset(w * 0.31f, h * 0.34f), strokeWidth, StrokeCap.Round)
                drawLine(color, fork, Offset(w * 0.69f, h * 0.34f), strokeWidth, StrokeCap.Round)

                drawCircle(color, radius = nodeRadius, center = rootCenter, style = Stroke(width = strokeWidth))
                drawCircle(color, radius = nodeRadius, center = leftCenter, style = Stroke(width = strokeWidth))
                drawCircle(color, radius = nodeRadius, center = rightCenter, style = Stroke(width = strokeWidth))
            }
            3 -> { // Incantesimi (Libro aperto)
                val book = Path().apply {
                    moveTo(w * 0.50f, h * 0.30f)
                    quadraticTo(w * 0.32f, h * 0.22f, w * 0.12f, h * 0.28f)
                    lineTo(w * 0.12f, h * 0.76f)
                    quadraticTo(w * 0.32f, h * 0.70f, w * 0.50f, h * 0.78f)
                    quadraticTo(w * 0.68f, h * 0.70f, w * 0.88f, h * 0.76f)
                    lineTo(w * 0.88f, h * 0.28f)
                    quadraticTo(w * 0.68f, h * 0.22f, w * 0.50f, h * 0.30f)
                    lineTo(w * 0.50f, h * 0.78f)
                }
                drawPath(book, color = color, style = stroke)
            }
            4 -> { // Companion (Volto di lupo)
                val head = Path().apply {
                    moveTo(w * 0.22f, h * 0.12f)
                    lineTo(w * 0.37f, h * 0.30f)
                    lineTo(w * 0.63f, h * 0.30f)
                    lineTo(w * 0.78f, h * 0.12f)
                    lineTo(w * 0.86f, h * 0.46f)
                    lineTo(w * 0.75f, h * 0.62f)
                    lineTo(w * 0.50f, h * 0.88f)
                    lineTo(w * 0.25f, h * 0.62f)
                    lineTo(w * 0.14f, h * 0.46f)
                    close()
                }
                if (selected) {
                    drawPath(head, color = color.copy(alpha = 0.14f), style = Fill)
                }
                drawPath(head, color = color, style = stroke)

                drawLine(
                    color = color,
                    start = Offset(w * 0.31f, h * 0.46f),
                    end = Offset(w * 0.41f, h * 0.50f),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = color,
                    start = Offset(w * 0.69f, h * 0.46f),
                    end = Offset(w * 0.59f, h * 0.50f),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )

                val nose = Path().apply {
                    moveTo(w * 0.44f, h * 0.66f)
                    lineTo(w * 0.56f, h * 0.66f)
                    lineTo(w * 0.50f, h * 0.74f)
                    close()
                }
                drawPath(nose, color = color, style = Fill)
            }
            5 -> { // Note (Foglio con righe)
                val topLeft = Offset(w * 0.22f, h * 0.14f)
                val rectSize = Size(w * 0.56f, h * 0.72f)
                val radius = CornerRadius(3.dp.toPx(), 3.dp.toPx())

                if (selected) {
                    drawRoundRect(
                        color = color.copy(alpha = 0.14f),
                        topLeft = topLeft,
                        size = rectSize,
                        cornerRadius = radius,
                        style = Fill
                    )
                }
                drawRoundRect(
                    color = color,
                    topLeft = topLeft,
                    size = rectSize,
                    cornerRadius = radius,
                    style = stroke
                )

                val lineStroke = 2.dp.toPx()
                drawLine(color, Offset(w * 0.34f, h * 0.34f), Offset(w * 0.66f, h * 0.34f), lineStroke, StrokeCap.Round)
                drawLine(color, Offset(w * 0.34f, h * 0.50f), Offset(w * 0.66f, h * 0.50f), lineStroke, StrokeCap.Round)
                drawLine(color, Offset(w * 0.34f, h * 0.66f), Offset(w * 0.54f, h * 0.66f), lineStroke, StrokeCap.Round)
            }
        }
    }
}

@Composable
fun CloseIconCanvas(color: Color, modifier: Modifier = Modifier.size(10.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeWidth = 1.7.dp.toPx()
        drawLine(
            color = color,
            start = Offset(w * 0.18f, h * 0.18f),
            end = Offset(w * 0.82f, h * 0.82f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(w * 0.82f, h * 0.18f),
            end = Offset(w * 0.18f, h * 0.82f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun ResetIconCanvas(color: Color, modifier: Modifier = Modifier.size(13.dp)) {
    Canvas(modifier = modifier) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val r = size.minDimension * 0.33f
        val strokeWidth = 1.7.dp.toPx()
        drawArc(
            color = color,
            startAngle = -135f,
            sweepAngle = 285f,
            useCenter = false,
            topLeft = Offset(cx - r, cy - r),
            size = Size(r * 2f, r * 2f),
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )
        val tip = Offset(cx - r * 0.7071f, cy - r * 0.7071f)
        val arrowLen = r * 0.58f
        val arrow = Path().apply {
            moveTo(tip.x, tip.y - arrowLen)
            lineTo(tip.x, tip.y)
            lineTo(tip.x + arrowLen, tip.y)
        }
        drawPath(
            path = arrow,
            color = color,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun SkullIconCanvas(
    color: Color,
    cutoutColor: Color,
    modifier: Modifier = Modifier.size(17.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawOval(
            color = color,
            topLeft = Offset(w * 0.12f, h * 0.06f),
            size = Size(w * 0.76f, h * 0.68f),
            style = Fill
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.28f, h * 0.58f),
            size = Size(w * 0.44f, h * 0.34f),
            cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx()),
            style = Fill
        )
        drawCircle(
            color = cutoutColor,
            radius = w * 0.115f,
            center = Offset(w * 0.35f, h * 0.43f),
            style = Fill
        )
        drawCircle(
            color = cutoutColor,
            radius = w * 0.115f,
            center = Offset(w * 0.65f, h * 0.43f),
            style = Fill
        )
        val nose = Path().apply {
            moveTo(w * 0.50f, h * 0.53f)
            lineTo(w * 0.44f, h * 0.64f)
            lineTo(w * 0.56f, h * 0.64f)
            close()
        }
        drawPath(path = nose, color = cutoutColor, style = Fill)
        val toothStroke = 1.2.dp.toPx()
        drawLine(
            color = cutoutColor,
            start = Offset(w * 0.42f, h * 0.77f),
            end = Offset(w * 0.42f, h * 0.93f),
            strokeWidth = toothStroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = cutoutColor,
            start = Offset(w * 0.58f, h * 0.77f),
            end = Offset(w * 0.58f, h * 0.93f),
            strokeWidth = toothStroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun SearchIconCanvas(color: Color, modifier: Modifier = Modifier.size(14.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeWidth = 1.7.dp.toPx()
        val radius = size.minDimension * 0.28f
        val center = Offset(w * 0.41f, h * 0.41f)
        drawCircle(
            color = color,
            radius = radius,
            center = center,
            style = Stroke(width = strokeWidth)
        )
        drawLine(
            color = color,
            start = Offset(center.x + radius * 0.7071f, center.y + radius * 0.7071f),
            end = Offset(w * 0.88f, h * 0.88f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun FilterIconCanvas(color: Color, modifier: Modifier = Modifier.size(14.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeWidth = 1.7.dp.toPx()
        drawLine(
            color = color,
            start = Offset(w * 0.12f, h * 0.26f),
            end = Offset(w * 0.88f, h * 0.26f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(w * 0.24f, h * 0.50f),
            end = Offset(w * 0.76f, h * 0.50f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(w * 0.38f, h * 0.74f),
            end = Offset(w * 0.62f, h * 0.74f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}
