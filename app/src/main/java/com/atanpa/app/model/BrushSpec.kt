package com.atanpa.app.model

/**
 * Snapshot ของแปรงที่ใช้กับเส้นหนึ่งเส้น.
 *
 * เก็บค่าทั้งหมดไว้ใน StrokeItem เพื่อให้ undo/redo และการเปิดไฟล์เก่า
 * ได้ผลลัพธ์เหมือนเดิมแม้ผู้ใช้จะแก้ brush ในคลังภายหลัง.
 */
data class BrushSpec(
    val id: String,
    val name: String,
    val preset: BrushPreset,
    val size: Float = 12f,
    val opacity: Float = 1f,
    val softness: Float = 0f,
    val grain: GrainType = GrainType.NONE,
    val grainScale: Float = 1f,
    val grainStrength: Float = 0f,
    val scatter: Float = 0f,
    val jitter: Float = 0f,
    val spacing: Float = 0.18f,
    val pressureSize: Float = 0.6f,
    val velocitySize: Float = 0f,
    val dual: Boolean = false,
    val dualScale: Float = 0.45f,
    val dualOffset: Float = 0.6f,
    val glow: Boolean = false,
    val smoothing: Float = 0.3f,
) {
    fun sanitized(): BrushSpec = copy(
        size = size.coerceIn(1f, 200f),
        opacity = opacity.coerceIn(0.05f, 1f),
        softness = softness.coerceIn(0f, 1f),
        grainScale = grainScale.coerceIn(0.2f, 4f),
        grainStrength = grainStrength.coerceIn(0f, 1f),
        scatter = scatter.coerceIn(0f, 1f),
        jitter = jitter.coerceIn(0f, 1f),
        spacing = spacing.coerceIn(0.03f, 0.9f),
        pressureSize = pressureSize.coerceIn(0f, 1f),
        velocitySize = velocitySize.coerceIn(0f, 1f),
        dualScale = dualScale.coerceIn(0.1f, 1f),
        dualOffset = dualOffset.coerceIn(0f, 2f),
        smoothing = smoothing.coerceIn(0f, 0.85f),
    )
}
