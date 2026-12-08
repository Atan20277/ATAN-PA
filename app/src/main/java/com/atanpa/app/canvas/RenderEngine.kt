package com.atanpa.app.canvas

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import com.atanpa.app.model.DrawItem
import com.atanpa.app.model.Layer
import com.atanpa.app.model.ShapeItem
import com.atanpa.app.model.StrokeItem
import com.atanpa.app.model.TextItem
import com.atanpa.app.model.ToolMode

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
            is StrokeItem -> {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = item.style.width
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    color = item.style.color
                    if (item.eraser) {
                        xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
                    }
                }
                canvas.drawPath(item.path, paint)
            }

            is ShapeItem -> {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = item.style.width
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

            is TextItem -> {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = item.color
                    textSize = item.textSize
                }
                canvas.drawText(item.text, item.position.x, item.position.y, paint)
            }
        }
    }
}
