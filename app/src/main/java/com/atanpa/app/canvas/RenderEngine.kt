package com.atanpa.app.canvas

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import androidx.compose.ui.geometry.Offset
import com.atanpa.app.model.BrushPreset
import com.atanpa.app.model.BrushSpec
import com.atanpa.app.model.DrawItem
import com.atanpa.app.model.GrainType
import com.atanpa.app.model.Layer
import com.atanpa.app.model.LayerBlend
import com.atanpa.app.model.ShapeItem
import com.atanpa.app.model.StrokeItem
import com.atanpa.app.model.TextItem
import com.atanpa.app.model.ToolMode
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

object RenderEngine {

    fun render(
        canvas: Canvas,
        width: Float,
        height: Float,
        layers: List<Layer>,
        items: List<DrawItem>,
        preview: DrawItem?,
        background: Int?,
    ) {
        render(
            canvas = canvas,
            width = width,
            height = height,
            layers = layers,
            items = items,
            preview = preview?.let { listOf(it) } ?: emptyList(),
            background = background,
        )
    }

    fun render(
        canvas: Canvas,
        width: Float,
        height: Float,
        layers: List<Layer>,
        items: List<DrawItem>,
        preview: List<DrawItem>,
        background: Int?,
    ) {
        if (width <= 0f || height <= 0f) return
        if (background != null) canvas.drawColor(background)

        val bounds = RectF(0f, 0f, width, height)
        for (layer in layers) {
            if (!layer.visible) continue
            val layerPaint = Paint().apply {
                alpha = (layer.opacity.coerceIn(0f, 1f) * 255f).toInt()
                val mode = layer.blend.toPorterDuff()
                if (mode != null) xfermode = PorterDuffXfermode(mode)
            }
            val save = canvas.saveLayer(bounds, layerPaint)
            for (item in items) {
                if (item.layerId == layer.id) drawItem(canvas, item)
            }
            for (item in preview) {
                if (item.layerId == layer.id) drawItem(canvas, item)
            }
            canvas.restoreToCount(save)
        }
    }

    private fun LayerBlend.toPorterDuff(): PorterDuff.Mode? = when (this) {
        LayerBlend.NORMAL -> null
        LayerBlend.MULTIPLY -> PorterDuff.Mode.MULTIPLY
        LayerBlend.SCREEN -> PorterDuff.Mode.SCREEN
        LayerBlend.OVERLAY -> PorterDuff.Mode.OVERLAY
        LayerBlend.DARKEN -> PorterDuff.Mode.DARKEN
        LayerBlend.LIGHTEN -> PorterDuff.Mode.LIGHTEN
        LayerBlend.ADD -> PorterDuff.Mode.ADD
    }

    private fun drawItem(canvas: Canvas, item: DrawItem) {
        when (item) {
            is StrokeItem -> drawStroke(canvas, item)
            is ShapeItem -> drawShape(canvas, item)
            is TextItem -> drawText(canvas, item)
        }
    }

    // ------------------------------------------------------------- brush engine

    private fun drawStroke(canvas: Canvas, item: StrokeItem) {
        val brush = item.brush
        if (brush != null) {
            drawBrushStroke(canvas, item, brush)
            return
        }
        drawLegacyStroke(canvas, item)
    }

    private fun drawBrushStroke(canvas: Canvas, item: StrokeItem, rawBrush: BrushSpec) {
        val points = item.points
        if (points.isEmpty()) return
        val brush = rawBrush
        val eraser = item.eraser
        val color = if (eraser) Color.BLACK else item.style.color
        val baseAlpha = (brush.opacity.coerceIn(0.05f, 1f) * 255f).toInt().coerceIn(1, 255)
        val spacing = (brush.size * brush.spacing).coerceAtLeast(0.6f)
        val pressures = item.pressures
        val speeds = item.speeds

        fun pressureAt(index: Int): Float =
            if (pressures.size == points.size) pressures[index].coerceIn(0.05f, 1f) else 1f

        fun speedAt(index: Int): Float =
            if (speeds.size == points.size) speeds[index].coerceIn(0f, 1f) else 0f

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            this.color = color
            isDither = true
            if (eraser) xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        }
        val haloPaint = if (!eraser && brush.glow) {
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                this.color = color
                isDither = true
            }
        } else {
            null
        }
        val dualColor = if (eraser) color else lighten(color, 0.35f)

        var stampIndex = 0

        fun emit(x: Float, y: Float, pressure: Float, speed: Float, dirX: Float, dirY: Float) {
            stampIndex++
            val pressureScale =
                1f - brush.pressureSize + brush.pressureSize * pressure.coerceIn(0.05f, 1f)
            val speedScale = 1f - brush.velocitySize * speed.coerceIn(0f, 1f)
            val radius = (brush.size / 2f) * pressureScale.coerceIn(0.05f, 1.3f) *
                speedScale.coerceIn(0.15f, 1f)
            if (radius <= 0.05f) return

            val spread = brush.size * (brush.jitter + brush.scatter)
            val n1 = hash01(stampIndex, 11)
            val n2 = hash01(stampIndex, 37)
            val dx = (n1 - 0.5f) * 2f * spread
            val dy = (n2 - 0.5f) * 2f * spread

            val grain = grainValue(brush.grain, x, y, stampIndex, brush.grainScale)
            val grainFactor = 1f - brush.grainStrength * grain
            val alpha = (baseAlpha * grainFactor).toInt().coerceIn(1, 255)

            if (haloPaint != null) {
                haloPaint.alpha = (alpha * 0.16f).toInt().coerceIn(1, 90)
                canvas.drawCircle(
                    x + dx,
                    y + dy,
                    radius * 3.1f,
                    haloPaint,
                )
            }

            if (!eraser && brush.dual) {
                val ox = -dirY * brush.size * brush.dualOffset
                val oy = dirX * brush.size * brush.dualOffset
                paint.color = dualColor
                paint.alpha = (alpha * 0.45f).toInt().coerceIn(1, 255)
                canvas.drawCircle(
                    x + dx + ox,
                    y + dy + oy,
                    (radius * brush.dualScale).coerceAtLeast(0.4f),
                    paint,
                )
                paint.color = color
            }

            if (brush.softness > 0.01f) {
                paint.alpha = (alpha * 0.24f).toInt().coerceIn(1, 255)
                canvas.drawCircle(x + dx, y + dy, radius, paint)
                paint.alpha = (alpha * 0.3f).toInt().coerceIn(1, 255)
                canvas.drawCircle(x + dx, y + dy, radius * 0.68f, paint)
                paint.alpha = (alpha * 0.42f).toInt().coerceIn(1, 255)
                canvas.drawCircle(x + dx, y + dy, radius * 0.4f, paint)
            } else {
                paint.alpha = alpha
                canvas.drawCircle(x + dx, y + dy, radius, paint)
            }
        }

        if (points.size == 1) {
            emit(points[0].x, points[0].y, pressureAt(0), speedAt(0), 1f, 0f)
            return
        }

        var carry = 0f
        var lastDirX = 1f
        var lastDirY = 0f
        emit(points[0].x, points[0].y, pressureAt(0), speedAt(0), 1f, 0f)

        for (i in 1 until points.size) {
            val a = points[i - 1]
            val b = points[i]
            val dx = b.x - a.x
            val dy = b.y - a.y
            val segLen = hypot(dx.toDouble(), dy.toDouble()).toFloat()
            if (segLen <= 0.0001f) continue
            val dirX = dx / segLen
            val dirY = dy / segLen
            lastDirX = dirX
            lastDirY = dirY

            var travelled = 0f
            while (carry + (segLen - travelled) >= spacing) {
                travelled += spacing - carry
                carry = 0f
                val f = (travelled / segLen).coerceIn(0f, 1f)
                val x = a.x + dx * f
                val y = a.y + dy * f
                val pressure = lerp(pressureAt(i - 1), pressureAt(i), f)
                val speed = lerp(speedAt(i - 1), speedAt(i), f)
                emit(x, y, pressure, speed, dirX, dirY)
            }
            carry += segLen - travelled
        }

        if (carry > spacing * 0.3f) {
            val lastIndex = points.lastIndex
            emit(
                points[lastIndex].x,
                points[lastIndex].y,
                pressureAt(lastIndex),
                speedAt(lastIndex),
                lastDirX,
                lastDirY,
            )
        }
    }

    private fun grainValue(
        type: GrainType,
        x: Float,
        y: Float,
        stamp: Int,
        scale: Float,
    ): Float = when (type) {
        GrainType.NONE -> 0f
        GrainType.PAPER -> {
            val gx = (x * scale / 7f).toInt()
            val gy = (y * scale / 7f).toInt()
            val mixed = (gx * 73856093) xor (gy * 19349663)
            0.25f + 0.55f * hash01(mixed, 5)
        }
        GrainType.CANVAS -> {
            val gx = (x * scale / 4f).toInt()
            val gy = (y * scale / 4f).toInt()
            val weave = if (((gx + gy) and 1) == 0) 0.7f else 0.3f
            (weave + 0.3f * hash01((gx * 83492791) xor (gy * 2971215073.toInt()), 3))
                .coerceIn(0f, 1f)
        }
        GrainType.NOISE -> hash01(stamp + (x * scale * 0.5f).toInt() + (y * scale).toInt(), 7)
        GrainType.SPRAY -> {
            val n = hash01(stamp + (x * scale).toInt(), 9)
            if (n < 0.4f) 1f else 0.12f
        }
    }

    private fun hash01(value: Int, salt: Int): Float {
        var h = value * 374761393 + salt * 668265263
        h = (h xor (h ushr 13)) * 1274126177
        h = h xor (h ushr 16)
        val positive = h and 0x7FFFFFFF
        return positive / 2147483647f
    }

    private fun lerp(from: Float, to: Float, t: Float): Float = from + (to - from) * t

    // ----------------------------------------------------------- legacy strokes

    private fun drawLegacyStroke(canvas: Canvas, item: StrokeItem) {
        val points = item.points
        if (points.isEmpty()) return
        val width = item.style.width.coerceAtLeast(1f)
        val color = item.style.color
        val pressures = item.pressures

        fun pressureAt(index: Int): Float =
            if (pressures.size == points.size) pressures[index].coerceIn(0.08f, 1f) else 1f

        if (item.eraser) {
            val paint = strokePaint(width, color, Paint.Cap.ROUND, 255)
            paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
            drawPolyline(canvas, points, paint, 0f) { width }
            return
        }

        when (item.preset) {
            BrushPreset.PEN,
            BrushPreset.WATERCOLOR,
            BrushPreset.OIL,
            BrushPreset.CHARCOAL,
            BrushPreset.PASTEL,
            BrushPreset.INK -> {
                val paint = strokePaint(width, color, Paint.Cap.ROUND, 255)
                drawPolyline(canvas, points, paint, 0f) { i -> width * pressureAt(i) }
            }

            BrushPreset.PENCIL -> {
                val paint = strokePaint(width * 0.85f, color, Paint.Cap.ROUND, 170)
                drawPolyline(canvas, points, paint, 1.1f) { i ->
                    width * 0.85f * pressureAt(i)
                }
            }

            BrushPreset.MARKER -> {
                val paint = strokePaint(width * 1.15f, color, Paint.Cap.SQUARE, 150)
                drawPolyline(canvas, points, paint, 0f) { i ->
                    width * 1.15f * pressureAt(i)
                }
            }

            BrushPreset.SOFT -> {
                drawSoft(canvas, points, width, color) { i -> pressureAt(i) }
            }

            BrushPreset.NEON -> {
                val halo = strokePaint(width * 3.2f, color, Paint.Cap.ROUND, 55)
                drawPolyline(canvas, points, halo, 0f) { i ->
                    width * 3.2f * pressureAt(i)
                }
                val coreColor = lighten(color, 0.55f)
                val core = strokePaint(width, coreColor, Paint.Cap.ROUND, 255)
                drawPolyline(canvas, points, core, 0f) { i ->
                    width * pressureAt(i)
                }
            }
        }
    }

    private fun drawPolyline(
        canvas: Canvas,
        points: List<Offset>,
        paint: Paint,
        jitter: Float,
        widthAt: (Int) -> Float,
    ) {
        paint.style = Paint.Style.STROKE
        paint.strokeJoin = Paint.Join.ROUND

        if (points.size == 1) {
            paint.style = Paint.Style.FILL
            canvas.drawCircle(points[0].x, points[0].y, widthAt(0) / 2f, paint)
            paint.style = Paint.Style.STROKE
            return
        }

        for (i in 1 until points.size) {
            val a = points[i - 1]
            val b = points[i]
            val jx = if (jitter > 0f) sin(i * 12.9898f) * jitter else 0f
            val jy = if (jitter > 0f) cos(i * 7.233f) * jitter else 0f
            paint.strokeWidth = widthAt(i).coerceAtLeast(0.5f)
            canvas.drawLine(a.x + jx, a.y + jy, b.x - jx, b.y - jy, paint)
        }
    }

    private fun drawSoft(
        canvas: Canvas,
        points: List<Offset>,
        width: Float,
        color: Int,
        pressureAt: (Int) -> Float,
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            this.color = color
            alpha = 14
            isDither = true
        }
        for (i in points.indices) {
            val p = points[i]
            canvas.drawCircle(p.x, p.y, width * 0.75f * pressureAt(i), paint)
        }
    }

    // ------------------------------------------------------------------ shapes

    private fun drawShape(canvas: Canvas, item: ShapeItem) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = item.style.width.coerceAtLeast(1f)
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = item.style.color
        }
        val left = minOf(item.start.x, item.end.x)
        val top = minOf(item.start.y, item.end.y)
        val right = maxOf(item.start.x, item.end.x)
        val bottom = maxOf(item.start.y, item.end.y)
        when (item.mode) {
            ToolMode.LINE -> canvas.drawLine(
                item.start.x, item.start.y, item.end.x, item.end.y, paint
            )
            ToolMode.RECT -> canvas.drawRect(left, top, right, bottom, paint)
            ToolMode.OVAL -> canvas.drawOval(left, top, right, bottom, paint)
            else -> Unit
        }
    }

    private fun drawText(canvas: Canvas, item: TextItem) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = item.color
            textSize = item.textSize
        }
        canvas.drawText(item.text, item.position.x, item.position.y, paint)
    }

    private fun strokePaint(width: Float, color: Int, cap: Paint.Cap, alpha: Int): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = width
            strokeCap = cap
            strokeJoin = Paint.Join.ROUND
            this.color = color
            this.alpha = alpha
        }

    private fun lighten(color: Int, amount: Float): Int {
        val a = Color.alpha(color)
        val r = Color.red(color)
        val g = Color.green(color)
        val b = Color.blue(color)
        val nr = (r + (255 - r) * amount).toInt().coerceIn(0, 255)
        val ng = (g + (255 - g) * amount).toInt().coerceIn(0, 255)
        val nb = (b + (255 - b) * amount).toInt().coerceIn(0, 255)
        return Color.argb(a, nr, ng, nb)
    }
}
