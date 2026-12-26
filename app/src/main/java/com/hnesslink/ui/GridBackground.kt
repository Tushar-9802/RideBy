package com.hnesslink.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.hnesslink.ui.theme.HnessColors

/** Screen background: a warm glow at the top and a dotted grid that fades out towards the bottom. */
fun Modifier.gridBackground(): Modifier = drawWithCache {
    val accent = HnessColors.Accent
    val ground = HnessColors.Background
    val glow = Brush.radialGradient(
        listOf(accent.copy(alpha = 0.16f), accent.copy(alpha = 0f)),
        center = Offset(size.width * 0.85f, 0f),
        radius = maxOf(size.width, size.height) * 0.6f,
    )
    val dots = Brush.verticalGradient(listOf(accent.copy(alpha = 0.45f), accent.copy(alpha = 0.10f)))
    val (width, height) = size
    val step = 20.dp.toPx()
    val points = buildList {
        var y = step / 2
        while (y < height) {
            var x = step / 2
            while (x < width) {
                add(Offset(x, y))
                x += step
            }
            y += step
        }
    }
    onDrawBehind {
        drawRect(ground)
        drawRect(glow)
        drawPoints(points, PointMode.Points, dots, strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round)
    }
}
