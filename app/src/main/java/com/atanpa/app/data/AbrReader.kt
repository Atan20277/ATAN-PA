package com.atanpa.app.data

import com.atanpa.app.model.BrushPreset
import com.atanpa.app.model.BrushSpec
import com.atanpa.app.model.GrainType
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * ตัวอ่านไฟล์ .abr ของ Photoshop แบบอ่านอย่างเดียว (subset)
 *
 * รองรับเฉพาะโครงสร้างแบบ ABR v6/v10 (Photoshop CS ขึ้นไป) และดึงได้แค่
 * "ขนาดปลายแปรง" จากบล็อก `samp` เท่านั้น ไม่รองรับ texture/dual brush/
 * dynamics ของ Photoshop. ถ้าอ่านไม่ได้จะคืน null แทนการโยน exception.
 */
object AbrReader {

    fun decode(bytes: ByteArray): List<BrushSpec>? {
        if (bytes.size < 24) return null
        return try {
            val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.BIG_ENDIAN)
            val version = buffer.getShort(0).toInt() and 0xFFFF
            if (version != 6 && version != 10) return null
            val sizes = readSampledSizes(buffer)
            if (sizes.isEmpty()) return null
            sizes.take(48).mapIndexed { index, size ->
                BrushSpec(
                    id = "abr_$index",
                    name = "ABR Tip ${index + 1}",
                    preset = if (size >= 30f) BrushPreset.SOFT else BrushPreset.PEN,
                    size = size.coerceIn(1f, 160f),
                    opacity = 1f,
                    softness = if (size >= 30f) 0.6f else 0.1f,
                    grain = GrainType.NONE,
                    spacing = 0.08f,
                    pressureSize = 0.7f,
                    smoothing = 0.25f,
                ).sanitized()
            }
        } catch (t: Throwable) {
            null
        }
    }

    private fun readSampledSizes(buffer: ByteBuffer): List<Float> {
        val result = ArrayList<Float>()
        val limit = buffer.limit()
        var index = 0
        while (index + 12 <= limit && result.size < 48) {
            val isSampleKey =
                buffer.get(index) == 's'.code.toByte() &&
                    buffer.get(index + 1) == 'a'.code.toByte() &&
                    buffer.get(index + 2) == 'm'.code.toByte() &&
                    buffer.get(index + 3) == 'p'.code.toByte()
            if (!isSampleKey) {
                index++
                continue
            }

            val length = buffer.getInt(index + 4)
            val dataStart = index + 8
            if (length <= 0 || dataStart + 4 > limit || length > limit - dataStart) {
                index++
                continue
            }
            val count = buffer.getInt(dataStart)
            if (count !in 1..256) {
                index++
                continue
            }

            val end = dataStart + length
            var cursor = dataStart + 4
            var parsed = 0
            for (brush in 0 until count) {
                if (cursor + 8 > end) break
                val entryLength = buffer.getInt(cursor)
                val entryStart = cursor + 4
                if (entryLength < 8 || entryStart + entryLength > end) break
                // uint32 type, uint32 diameter (pixels)
                val diameter = buffer.getInt(entryStart + 4).toFloat()
                if (diameter >= 0.5f && diameter <= 5000f) {
                    result.add(diameter)
                }
                cursor = entryStart + entryLength
                parsed++
            }

            index = if (parsed > 0) end else index + 4
        }
        return result
    }
}
