package com.atanpa.app.canvas

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import com.atanpa.app.model.BrushPreset
import com.atanpa.app.model.DrawItem
import com.atanpa.app.model.Layer
import com.atanpa.app.model.ShapeItem
import com.atanpa.app.model.StrokeItem
import com.atanpa.app.model.TextItem
import com.atanpa.app.model.ToolMode
import kotlin.math.cos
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
        if (width <= 0f || height <= 0f) return
        if (background != null) canvas.drawColor(background)

        val bounds = RectF(0f, 0f, width, height)
        for (layer in layers) {
            if (!layer.visible) continue
            val layerPaint = Paint().apply {
                alpha = (layer.opacity.coerceIn(0f, 1f) * 255f).toInt()
            }
            val save = canvas.saveLayer(bounds, layerPaint)
            for (item in items) {
                if (item.layerId == layer.id) drawItem(canvas, item)
            }
            if (preview != null && preview.layerId == layer.id) {
                drawItem(canvas, preview)
            }
            canvas.restoreToCount(save)
        }
    }

    private fun drawItem(canvas: Canvas, item: DrawItem) {
        when (item) {
            is StrokeItem -> drawStroke(canvas, item)
            is ShapeItem -> drawShape(canvas, item)
            is TextItem -> drawText(canvas, item)
        }
    }

    private fun drawStroke(canvas: Canvas, item: StrokeItem) {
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
            BrushPreset.PEN -> {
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
        points: List<androidx.compose.ui.geometry.Offset>,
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
        points: List<androidx.compose.ui.geometry.Offset>,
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
