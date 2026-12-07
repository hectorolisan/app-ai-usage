package dev.hectorolisan.aiusage.goliat

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter

/** App icon: Goliat on a dark rounded square. */
class GoliatIcon : Painter() {
    override val intrinsicSize = Size(512f, 512f)

    override fun DrawScope.onDraw() {
        val side = size.minDimension
        drawRoundRect(Color(0xFF111111), size = Size(side, side), cornerRadius = CornerRadius(side / 5))
        val cells = BASE.flatMap { it.cells }
        val minX = cells.minOf { it.x }
        val minY = cells.minOf { it.y }
        val w = cells.maxOf { it.x + it.w } - minX
        val h = cells.maxOf { it.y + it.h } - minY
        val px = side * 0.7f / maxOf(w, h)
        val ox = (side - w * px) / 2 - minX * px
        val oy = (side - h * px) / 2 - minY * px
        BASE.forEach { layer ->
            val color = Color(layer.argb)
            layer.cells.forEach { c ->
                drawRect(color, Offset(ox + c.x * px, oy + c.y * px), Size(c.w * px, c.h * px))
            }
        }
    }
}
