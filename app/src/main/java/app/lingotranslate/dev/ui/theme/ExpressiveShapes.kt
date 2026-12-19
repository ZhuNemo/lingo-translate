package app.lingotranslate.dev.ui.theme

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * M3 Expressive style motion springs (Material motion physics system).
 * Spatial springs may overshoot slightly (position/size/scale/shape); effects springs never do.
 */
object LingoMotion {
    fun <T> spatial(dampingRatio: Float = 0.78f, stiffness: Float = 360f): SpringSpec<T> =
        spring(dampingRatio = dampingRatio, stiffness = stiffness)

    fun <T> spatialFast(): SpringSpec<T> = spring(dampingRatio = 0.62f, stiffness = 780f)

    fun <T> spatialSlow(): SpringSpec<T> = spring(dampingRatio = 0.82f, stiffness = 200f)

    fun <T> effects(dampingRatio: Float = 1f, stiffness: Float = 1500f): SpringSpec<T> =
        spring(dampingRatio = dampingRatio, stiffness = stiffness)
}

private abstract class PathShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Generic(buildPath(size))

    protected abstract fun buildPath(size: Size): Path
}

/**
 * Scalloped cookie/flower silhouette: alternating outer and inner radii joined by quadratic curves.
 * `waves` controls the number of lobes (MD3 Expressive cookie/sunny families use 7–12 lobes).
 */
private class WaveShape(
    private val waves: Int = 9,
    private val innerRatio: Float = 0.84f,
    private val phaseRadians: Float = 0f
) : PathShape() {
    override fun buildPath(size: Size): Path {
        val path = Path()
        // Odd wave counts alternate outer/inner on opposite sides, which shifts the visual
        // centre and makes badges look like their icons are off-centre. Always use even lobes.
        val lobes = waves.coerceAtLeast(3).let { if (it % 2 == 0) it else it + 1 }
        val count = lobes * 2
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rx = size.width / 2f
        val ry = size.height / 2f
        val points = List(count) { index ->
            val angle = (2.0 * PI * index / count + phaseRadians).toFloat()
            val factor = if (index % 2 == 0) 1f else innerRatio
            Offset(cx + cos(angle) * rx * factor, cy + sin(angle) * ry * factor)
        }
        fun mid(a: Offset, b: Offset) = Offset((a.x + b.x) / 2f, (a.y + b.y) / 2f)
        val start = mid(points.last(), points.first())
        path.moveTo(start.x, start.y)
        for (i in points.indices) {
            val point = points[i]
            val nextMid = mid(point, points[(i + 1) % points.size])
            path.quadraticTo(point.x, point.y, nextMid.x, nextMid.y)
        }
        path.close()
        return path
    }
}

/** Four- or eight-lobed clover built as the union of overlapping circles. */
private class CloverShape(private val lobes: Int = 4) : PathShape() {
    override fun buildPath(size: Size): Path {
        val path = Path()
        val base = min(size.width, size.height)
        val cx = size.width / 2f
        val cy = size.height / 2f
        val count = if (lobes >= 8) 8 else 4
        val orbit = base * if (count == 8) 0.24f else 0.20f
        val lobeRadius = base * if (count == 8) 0.19f else 0.26f
        val centerRadius = base * 0.27f
        for (i in 0 until count) {
            val angle = (2.0 * PI * i / count - PI / 2.0).toFloat()
            val x = cx + cos(angle) * orbit
            val y = cy + sin(angle) * orbit
            // Rect(left, top, right, bottom): the circle must be centred on (x, y).
            // Passing Offset(x - r, y - r) to Rect(center, radius) would shift it up-left by r.
            path.addOval(
                androidx.compose.ui.geometry.Rect(
                    left = x - lobeRadius,
                    top = y - lobeRadius,
                    right = x + lobeRadius,
                    bottom = y + lobeRadius
                )
            )
        }
        path.addOval(
            androidx.compose.ui.geometry.Rect(
                left = cx - centerRadius,
                top = cy - centerRadius,
                right = cx + centerRadius,
                bottom = cy + centerRadius
            )
        )
        return path
    }
}

/** MD3 Expressive-inspired shape families used across LingoTranslate. */
object ExpressiveShapes {
    val cookie: Shape = WaveShape(waves = 9, innerRatio = 0.86f)
    val cookie7: Shape = WaveShape(waves = 7, innerRatio = 0.84f)
    val flower: Shape = WaveShape(waves = 6, innerRatio = 0.78f)
    val sunny: Shape = WaveShape(waves = 12, innerRatio = 0.80f)
    val clover: Shape = CloverShape(4)
    val clover8: Shape = CloverShape(8)
    val arch: Shape = RoundedCornerShape(
        topStartPercent = 50,
        topEndPercent = 50,
        bottomStartPercent = 12,
        bottomEndPercent = 12
    )
    val booth: Shape = RoundedCornerShape(
        topStart = 32.dp,
        topEnd = 32.dp,
        bottomEnd = 8.dp,
        bottomStart = 32.dp
    )

    /** Picks a decorative shape deterministically, e.g. for word tiles. */
    fun byHash(hash: Int): Shape = when ((hash and 0x7fffffff) % 5) {
        0 -> cookie
        1 -> clover
        2 -> sunny
        3 -> flower
        else -> clover8
    }

    /** Speech-bubble like card silhouette with one tighter corner. */
    fun card(mirror: Boolean = false, radius: Dp = 28.dp): Shape {
        val tight = radius * 0.34f
        return if (mirror) {
            RoundedCornerShape(topStart = radius, topEnd = radius, bottomEnd = tight, bottomStart = radius)
        } else {
            RoundedCornerShape(topStart = radius, topEnd = radius, bottomEnd = radius, bottomStart = tight)
        }
    }
}
