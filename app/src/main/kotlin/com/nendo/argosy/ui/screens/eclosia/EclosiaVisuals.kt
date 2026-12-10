package com.nendo.argosy.ui.screens.eclosia

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.nendo.argosy.ui.theme.generated.ColorTokens
import com.nendo.argosy.ui.theme.generated.ComponentDefaults
import com.nendo.argosy.ui.theme.generated.DimensionTokens
import com.nendo.argosy.ui.theme.scaled

@Composable
internal fun EclosiaFocusCorners(modifier: Modifier = Modifier) {
    val color = ColorTokens.Domain.Eclosia.focus
    val outset = DimensionTokens.Layout.eclosiaFocusOutset.dp.scaled()
    val span = DimensionTokens.Layout.eclosiaFocusLength.dp.scaled()
    val glow = DimensionTokens.Layout.eclosiaFocusGlow.dp.scaled()
    val stroke = DimensionTokens.Layout.eclosiaFocusStroke.dp.scaled()
    Canvas(modifier) {
        val length = span.toPx().coerceAtMost(size.minDimension / 3)
        val radius = length / 2
        for (sx in listOf(1f, -1f)) for (sy in listOf(1f, -1f)) {
            val x = if (sx > 0) -outset.toPx() else size.width + outset.toPx()
            val y = if (sy > 0) -outset.toPx() else size.height + outset.toPx()
            val path = Path().apply {
                moveTo(x, y + sy * length)
                lineTo(x, y + sy * radius)
                quadraticBezierTo(x, y, x + sx * radius, y)
                lineTo(x + sx * length, y)
            }
            drawPath(path, color.copy(alpha = ComponentDefaults.Eclosia.focusGlowOpacity),
                style = Stroke(glow.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(path, color.copy(alpha = ComponentDefaults.Eclosia.focusGlowOpacity),
                style = Stroke(glow.toPx() / 2, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(path, color, style = Stroke(stroke.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
internal fun EclosiaStageBackdrop(modifier: Modifier = Modifier) {
    val slugs = listOf("nds", "genesis", "psx", "psp", "gba", "gc", "n3ds", "wiiu", "switch", "nes", "n64", "wii")
    BoxWithConstraints(modifier) {
        val columns = ComponentDefaults.Eclosia.backdropColumns
        val iconSize = maxWidth * ComponentDefaults.Eclosia.backdropIconRatio
        slugs.forEachIndexed { index, slug ->
            val x = maxWidth * index.mod(columns) / columns - iconSize / 2
            val y = if (index < columns) iconSize / 3 else maxHeight - iconSize
            AsyncImage("file:///android_asset/eclosia/platforms/$slug/icon.png", null,
                Modifier.offset(x, y).size(iconSize).alpha(ComponentDefaults.Eclosia.backdropOpacity),
                contentScale = ContentScale.Fit)
        }
        val pitch = DimensionTokens.Layout.eclosiaDotPitch.dp.scaled()
        val radius = DimensionTokens.Layout.eclosiaDotRadius.dp.scaled()
        Canvas(Modifier.fillMaxSize()) {
            for (x in 0..(size.width / pitch.toPx()).toInt()) for (y in 0..(size.height / pitch.toPx()).toInt()) {
                drawCircle(ColorTokens.Domain.Eclosia.dots, radius.toPx(), Offset(x * pitch.toPx(), y * pitch.toPx()))
            }
        }
    }
}
