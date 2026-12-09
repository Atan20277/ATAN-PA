package com.atanpa.app.data

import android.content.Context
import com.atanpa.app.model.BrushPreset
import com.atanpa.app.model.BrushSpec
import com.atanpa.app.model.GrainType
import org.json.JSONObject
import java.io.File

/**
 * คลังแปรงที่ผู้ใช้บันทึกเอง + ตัวแปลงไฟล์ `.brush`
 * (รูปแบบ JSON ของแอป ไม่ใช่ ABR ของ Photoshop).
 */
class BrushStore(context: Context) {

    private val root: File = File(context.filesDir, "brushes").apply { mkdirs() }

    fun list(): List<BrushSpec> {
        val files = root.listFiles { file -> file.isFile && file.extension == "brush" }
            ?: return emptyList()
        return files.mapNotNull { file ->
            try {
                decode(file.readText())
            } catch (t: Throwable) {
                null
            }
        }
    }

    fun save(spec: BrushSpec) {
        val safe = safeId(spec.id)
        File(root, "$safe.brush").writeText(encode(spec))
    }

    fun delete(id: String) {
        File(root, "${safeId(id)}.brush").delete()
    }

    fun newId(): String = "u_" + System.currentTimeMillis().toString(36)

    companion object {
        fun encode(spec: BrushSpec): String = JSONObject().apply {
            put("format", "atanpa.brush")
            put("version", 1)
            put("id", spec.id)
            put("name", spec.name)
            put("preset", spec.preset.name)
            put("size", spec.size.toDouble())
            put("opacity", spec.opacity.toDouble())
            put("softness", spec.softness.toDouble())
            put("grain", spec.grain.name)
            put("grainScale", spec.grainScale.toDouble())
            put("grainStrength", spec.grainStrength.toDouble())
            put("scatter", spec.scatter.toDouble())
            put("jitter", spec.jitter.toDouble())
            put("spacing", spec.spacing.toDouble())
            put("pressureSize", spec.pressureSize.toDouble())
            put("velocitySize", spec.velocitySize.toDouble())
            put("dual", spec.dual)
            put("dualScale", spec.dualScale.toDouble())
            put("dualOffset", spec.dualOffset.toDouble())
            put("glow", spec.glow)
            put("smoothing", spec.smoothing.toDouble())
        }.toString(2)

        fun decode(text: String): BrushSpec? = try {
            val json = JSONObject(text)
            BrushSpec(
                id = json.optString("id").ifBlank { "imported" },
                name = json.optString("name").ifBlank { "Imported Brush" },
                preset = parsePreset(json.optString("preset")),
                size = json.optDouble("size", 12.0).toFloat(),
                opacity = json.optDouble("opacity", 1.0).toFloat(),
                softness = json.optDouble("softness", 0.0).toFloat(),
                grain = parseGrain(json.optString("grain")),
                grainScale = json.optDouble("grainScale", 1.0).toFloat(),
                grainStrength = json.optDouble("grainStrength", 0.0).toFloat(),
                scatter = json.optDouble("scatter", 0.0).toFloat(),
                jitter = json.optDouble("jitter", 0.0).toFloat(),
                spacing = json.optDouble("spacing", 0.18).toFloat(),
                pressureSize = json.optDouble("pressureSize", 0.6).toFloat(),
                velocitySize = json.optDouble("velocitySize", 0.0).toFloat(),
                dual = json.optBoolean("dual", false),
                dualScale = json.optDouble("dualScale", 0.45).toFloat(),
                dualOffset = json.optDouble("dualOffset", 0.6).toFloat(),
                glow = json.optBoolean("glow", false),
                smoothing = json.optDouble("smoothing", 0.3).toFloat(),
            ).sanitized()
        } catch (t: Throwable) {
            null
        }

        private fun parsePreset(name: String): BrushPreset = try {
            BrushPreset.valueOf(name)
        } catch (t: Throwable) {
            BrushPreset.PEN
        }

        private fun parseGrain(name: String): GrainType = try {
            GrainType.valueOf(name)
        } catch (t: Throwable) {
            GrainType.NONE
        }
    }

    private fun safeId(id: String): String =
        id.ifBlank { "brush" }.replace(Regex("[^A-Za-z0-9._-]"), "_").take(64)
}
