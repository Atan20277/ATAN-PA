package com.atanpa.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.JsonReader
import android.util.JsonWriter
import androidx.compose.ui.geometry.Offset
import com.atanpa.app.canvas.RenderEngine
import com.atanpa.app.model.BrushPreset
import com.atanpa.app.model.BrushStyle
import com.atanpa.app.model.DrawItem
import com.atanpa.app.model.Layer
import com.atanpa.app.model.Project
import com.atanpa.app.model.ProjectSummary
import com.atanpa.app.model.ShapeItem
import com.atanpa.app.model.StrokeItem
import com.atanpa.app.model.TextItem
import com.atanpa.app.model.ToolMode
import java.io.File

class ProjectStore(context: Context) {

    private val root: File = File(context.filesDir, "projects").apply { mkdirs() }

    fun list(): List<ProjectSummary> {
        val dirs = root.listFiles { file -> file.isDirectory } ?: return emptyList()
        val result = ArrayList<ProjectSummary>()
        for (dir in dirs) {
            val jsonFile = File(dir, "project.json")
            if (!jsonFile.exists()) continue
            val project = readProject(jsonFile) ?: continue
            val preview = File(dir, "preview.png")
            result.add(
                ProjectSummary(
                    id = project.id,
                    name = project.name,
                    width = project.width,
                    height = project.height,
                    updatedAt = project.updatedAt,
                    previewPath = if (preview.exists()) preview.absolutePath else null,
                )
            )
        }
        return result.sortedByDescending { it.updatedAt }
    }

    fun load(id: String): Project? = readProject(File(File(root, id), "project.json"))

    fun delete(id: String) {
        File(root, id).deleteRecursively()
    }

    fun newId(): String = "p" + System.currentTimeMillis().toString(36)

    fun save(project: Project, makePreview: Boolean) {
        val dir = File(root, project.id).apply { mkdirs() }
        writeProject(File(dir, "project.json"), project)
        if (makePreview) {
            renderPreview(project, File(dir, "preview.png"))
        }
    }

    fun duplicate(id: String): Project? {
        val original = load(id) ?: return null
        val copy = original.copy(
            id = newId(),
            name = original.name + " copy",
            updatedAt = System.currentTimeMillis(),
        )
        save(copy, makePreview = true)
        return copy
    }

    private fun renderPreview(project: Project, out: File) {
        val maxSide = 512f
        val scale = minOf(maxSide / project.width, maxSide / project.height, 1f)
        val w = maxOf(1, (project.width * scale).toInt())
        val h = maxOf(1, (project.height * scale).toInt())
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(w / project.width.toFloat(), h / project.height.toFloat())
        RenderEngine.render(
            canvas = canvas,
            width = project.width.toFloat(),
            height = project.height.toFloat(),
            layers = project.layers,
            items = project.items,
            preview = null,
            background = project.background,
        )
        out.outputStream().use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 90, stream)
        }
        bitmap.recycle()
    }

    private fun writeProject(file: File, project: Project) {
        file.outputStream().bufferedWriter().use { writer ->
            val json = JsonWriter(writer)
            json.setIndent("  ")
            json.beginObject()
            json.name("id").value(project.id)
            json.name("name").value(project.name)
            json.name("width").value(project.width.toLong())
            json.name("height").value(project.height.toLong())
            json.name("background").value(project.background.toLong())
            json.name("updatedAt").value(project.updatedAt)

            json.name("layers").beginArray()
            for (layer in project.layers) {
                json.beginObject()
                json.name("id").value(layer.id)
                json.name("name").value(layer.name)
                json.name("visible").value(layer.visible)
                json.name("opacity").value(layer.opacity.toDouble())
                json.endObject()
            }
            json.endArray()

            json.name("items").beginArray()
            for (item in project.items) writeItem(json, item)
            json.endArray()

            json.endObject()
            json.flush()
        }
    }

    private fun writeItem(json: JsonWriter, item: DrawItem) {
        when (item) {
            is StrokeItem -> {
                json.beginObject()
                json.name("type").value("stroke")
                json.name("layer").value(item.layerId)
                json.name("color").value(item.style.color.toLong())
                json.name("width").value(item.style.width.toDouble())
                json.name("eraser").value(item.eraser)
                json.name("preset").value(item.preset.name)
                json.name("points").beginArray()
                for (p in item.points) {
                    json.value(p.x.toDouble())
                    json.value(p.y.toDouble())
                }
                json.endArray()
                json.name("pressures").beginArray()
                for (pressure in item.pressures) json.value(pressure.toDouble())
                json.endArray()
                json.endObject()
            }

            is ShapeItem -> {
                json.beginObject()
                json.name("type").value("shape")
                json.name("layer").value(item.layerId)
                json.name("mode").value(item.mode.name)
                json.name("color").value(item.style.color.toLong())
                json.name("width").value(item.style.width.toDouble())
                json.name("start").beginArray()
                json.value(item.start.x.toDouble())
                json.value(item.start.y.toDouble())
                json.endArray()
                json.name("end").beginArray()
                json.value(item.end.x.toDouble())
                json.value(item.end.y.toDouble())
                json.endArray()
                json.endObject()
            }

            is TextItem -> {
                json.beginObject()
                json.name("type").value("text")
                json.name("layer").value(item.layerId)
                json.name("position").beginArray()
                json.value(item.position.x.toDouble())
                json.value(item.position.y.toDouble())
                json.endArray()
                json.name("text").value(item.text)
                json.name("color").value(item.color.toLong())
                json.name("textSize").value(item.textSize.toDouble())
                json.endObject()
            }
        }
    }

    private fun readProject(file: File): Project? {
        if (!file.exists()) return null
        return try {
            file.reader().use { reader ->
                val json = JsonReader(reader)
                var id = ""
                var name = ""
                var width = 1080
                var height = 1920
                var background = 0xFFFFFFFF.toInt()
                var updatedAt = 0L
                val layers = ArrayList<Layer>()
                val items = ArrayList<DrawItem>()

                json.beginObject()
                while (json.hasNext()) {
                    when (json.nextName()) {
                        "id" -> id = json.nextString()
                        "name" -> name = json.nextString()
                        "width" -> width = json.nextLong().toInt()
                        "height" -> height = json.nextLong().toInt()
                        "background" -> background = json.nextLong().toInt()
                        "updatedAt" -> updatedAt = json.nextLong()
                        "layers" -> {
                            json.beginArray()
                            while (json.hasNext()) layers.add(readLayer(json))
                            json.endArray()
                        }
                        "items" -> {
                            json.beginArray()
                            while (json.hasNext()) {
                                readItem(json)?.let { items.add(it) }
                            }
                            json.endArray()
                        }
                        else -> json.skipValue()
                    }
                }
                json.endObject()

                Project(
                    id = id,
                    name = name,
                    width = width,
                    height = height,
                    background = background,
                    layers = layers,
                    items = items,
                    updatedAt = updatedAt,
                )
            }
        } catch (t: Throwable) {
            null
        }
    }

    private fun readLayer(json: JsonReader): Layer {
        var id = 1L
        var name = "Layer"
        var visible = true
        var opacity = 1f
        json.beginObject()
        while (json.hasNext()) {
            when (json.nextName()) {
                "id" -> id = json.nextLong()
                "name" -> name = json.nextString()
                "visible" -> visible = json.nextBoolean()
                "opacity" -> opacity = json.nextDouble().toFloat()
                else -> json.skipValue()
            }
        }
        json.endObject()
        return Layer(id, name, visible, opacity)
    }

    private fun readItem(json: JsonReader): DrawItem? {
        var type = ""
        var layerId = 1L
        var color = 0xFF000000.toInt()
        var width = 8f
        var eraser = false
        var preset = BrushPreset.PEN
        var mode = ToolMode.LINE
        var text = ""
        var textSize = 32f
        var startX = 0f
        var startY = 0f
        var endX = 0f
        var endY = 0f
        var posX = 0f
        var posY = 0f
        val points = ArrayList<Offset>()
        val pressures = ArrayList<Float>()
        var startX2 = 0f

        json.beginObject()
        while (json.hasNext()) {
            when (json.nextName()) {
                "type" -> type = json.nextString()
                "layer" -> layerId = json.nextLong()
                "color" -> color = json.nextLong().toInt()
                "width" -> width = json.nextDouble().toFloat()
                "eraser" -> eraser = json.nextBoolean()
                "preset" -> preset = parsePreset(json.nextString())
                "mode" -> mode = parseTool(json.nextString())
                "text" -> text = json.nextString()
                "textSize" -> textSize = json.nextDouble().toFloat()
                "start" -> {
                    json.beginArray()
                    startX = json.nextDouble().toFloat()
                    startY = json.nextDouble().toFloat()
                    json.endArray()
                }
                "end" -> {
                    json.beginArray()
                    endX = json.nextDouble().toFloat()
                    endY = json.nextDouble().toFloat()
                    json.endArray()
                }
                "position" -> {
                    json.beginArray()
                    posX = json.nextDouble().toFloat()
                    posY = json.nextDouble().toFloat()
                    json.endArray()
                }
                "points" -> {
                    json.beginArray()
                    var index = 0
                    var x = 0f
                    while (json.hasNext()) {
                        val value = json.nextDouble().toFloat()
                        if (index % 2 == 0) {
                            x = value
                        } else {
                            points.add(Offset(x, value))
                        }
                        index++
                    }
                    json.endArray()
                }
                "pressures" -> {
                    json.beginArray()
                    while (json.hasNext()) pressures.add(json.nextDouble().toFloat())
                    json.endArray()
                }
                else -> json.skipValue()
            }
        }
        json.endObject()

        return when (type) {
            "stroke" -> StrokeItem(
                layerId = layerId,
                points = points,
                style = BrushStyle(color, width),
                eraser = eraser,
                preset = preset,
                pressures = pressures,
            )
            "shape" -> ShapeItem(
                layerId = layerId,
                mode = mode,
                start = Offset(startX, startY),
                end = Offset(endX, endY),
                style = BrushStyle(color, width),
            )
            "text" -> TextItem(
                layerId = layerId,
                position = Offset(posX, posY),
                text = text,
                color = color,
                textSize = textSize,
            )
            else -> null
        }
    }

    private fun parsePreset(name: String): BrushPreset = try {
        BrushPreset.valueOf(name)
    } catch (t: Throwable) {
        BrushPreset.PEN
    }

    private fun parseTool(name: String): ToolMode = try {
        ToolMode.valueOf(name)
    } catch (t: Throwable) {
        ToolMode.LINE
    }
}
