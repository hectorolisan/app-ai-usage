package dev.hectorolisan.aiusage.goliat

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.hectorolisan.aiusage.usage.AgentState
import kotlinx.coroutines.delay

data class Cell(
    val x: Int,
    val y: Int,
    val w: Int,
    val h: Int,
)

/** One color of the sprite; [path] uses the SVG subset `Mx yhWvHh-Wz` emitted by the generator. */
class Layer(
    val argb: Long,
    path: String,
) {
    val cells: List<Cell> = parseCells(path)
}

private val CELL = Regex("""M(\d+) (\d+)h(\d+)v(\d+)""")

fun parseCells(path: String): List<Cell> =
    CELL
        .findAll(path)
        .map { m ->
            val (x, y, w, h) = m.destructured
            Cell(x.toInt(), y.toInt(), w.toInt(), h.toInt())
        }.toList()

const val GRID = 36
private const val WARNING = 0xFFFFB900

private val BUBBLE by lazy { THINKING[0][0] }
private val BUBBLE_DOTS by lazy { THINKING[0][1] }
private val BLINK by lazy { THINKING[1].last() }

data class Frame(
    val layers: List<Layer>,
    val dy: Int = 0,
    val alpha: Float = 1f,
    val delayMs: Long,
)

/** Animation per agent state; `null` means no agent running. */
fun goliatFrame(
    state: AgentState?,
    tick: Int,
): Frame =
    when (state) {
        AgentState.Thinking -> {
            val i = tick % THINKING.size
            Frame(BASE + THINKING[i], delayMs = THINKING_MS[i])
        }

        AgentState.Working -> {
            val blink = tick % 8 == 7
            Frame(if (blink) BASE + BLINK else BASE, dy = if (tick % 2 == 0) 0 else -1, delayMs = 220)
        }

        AgentState.Waiting -> {
            val dots = if (tick % 2 == 0) listOf(Layer(WARNING, BUBBLE_DOTS.cells.toPath())) else emptyList()
            Frame(BASE + BUBBLE + dots, delayMs = 450)
        }

        AgentState.Done -> {
            Frame(if (tick % 10 == 9) BASE + BLINK else BASE, delayMs = 300)
        }

        AgentState.Idle, null -> {
            Frame(BASE + BLINK, alpha = 0.6f, delayMs = 1000)
        }
    }

private fun List<Cell>.toPath() = joinToString("") { "M${it.x} ${it.y}h${it.w}v${it.h}h-${it.w}z" }

private fun stateDescription(state: AgentState?) = "Goliat" + (state?.let { " · ${it.label.lowercase()}" } ?: "")

@Composable
fun Goliat(
    state: AgentState?,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier,
) {
    var tick by remember(state) { mutableIntStateOf(0) }
    val frame = goliatFrame(state, tick)
    LaunchedEffect(state, tick) {
        delay(frame.delayMs)
        tick++
    }
    Box(
        modifier
            .size(size)
            .background(Color(0xFF111111), RoundedCornerShape(size / 6))
            .semantics { contentDescription = stateDescription(state) },
    ) {
        Canvas(Modifier.fillMaxSize().alpha(frame.alpha)) {
            val px = this.size.width / GRID
            frame.layers.forEach { layer ->
                val color = Color(layer.argb)
                layer.cells.forEach { c ->
                    drawRect(color, Offset(c.x * px, (c.y + frame.dy) * px), Size(c.w * px, c.h * px))
                }
            }
        }
    }
}

/** State Goliat shows for several sessions: the one that needs attention first. */
fun headlineState(states: List<AgentState>): AgentState? =
    listOf(AgentState.Waiting, AgentState.Working, AgentState.Thinking, AgentState.Done).firstOrNull { it in states }
