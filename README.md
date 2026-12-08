# ATAN PA 🎨

แอปวาดรูปสำหรับ Android เขียนด้วย **Kotlin + Jetpack Compose** — build เป็น APK อัตโนมัติด้วย **GitHub Actions**

> ทุกอย่าง build บน GitHub ไม่ต้องติดตั้ง Android SDK ในเครื่อง

## ดาวน์โหลด APK

โหลดจากหน้า Releases:

**https://github.com/Atan20277/ATAN-PA/releases/latest**

หรือโหลด artifact `ATAN-PA-debug-apk` จากแท็บ **Actions** ของ repo

## ฟีเจอร์

- 🖌️ พู่กันวาดเส้นอิสระ + เปลี่ยนสี + ปรับความหนา
- 🧽 ยางลบ (ลบเฉพาะเลเยอร์ที่เลือก)
- ↩️ Undo / Redo (เก็บย้อนหลัง 60 ขั้น)
- 🗂️ ระบบเลเยอร์: เพิ่ม / ลบ / เรียงลำดับ / เปิด-ปิด / ปรับ opacity
- ▭ รูปทรง: เส้นตรง, สี่เหลี่ยม, วงรี (มี preview ระหว่างลาก)
- 🔤 ข้อความ: แตะตำแหน่งแล้วพิมพ์
- 💾 บันทึกเป็น PNG ลง `Pictures/ATAN PA`

## วิธีใช้

1. เลือกเครื่องมือจากแถบล่าง (Brush / Eraser / Line / Rect / Oval / Text)
2. เลือกสีจากจานสี หรือเลื่อน Slider เพื่อปรับขนาด
3. แตะ **Layers** เพื่อจัดการเลเยอร์
4. แตะ **Save** เพื่อบันทึกภาพเป็น PNG
5. ใช้ **Undo / Redo** บนแถบด้านบน

## เทคโนโลยี

| ส่วน | รายละเอียด |
|---|---|
| ภาษา | Kotlin 2.0.21 |
| UI | Jetpack Compose (Material 3) |
| Canvas | Custom `android.graphics.Canvas` renderer + `saveLayer` ต่อเลเยอร์ |
| Build | AGP 8.7.3 + Gradle 8.9 |
| SDK | compileSdk/targetSdk 35, minSdk 24 |
| CI/CD | GitHub Actions → APK artifact + Release |

## โครงสร้างโปรเจกต์

```
app/src/main/java/com/atanpa/app/
├─ MainActivity.kt
├─ model/Models.kt              # Tool, Layer, Stroke, Shape, Text
├─ canvas/RenderEngine.kt       # วาดทุกอย่างลง Canvas (รองรับยางลบ/เลเยอร์)
├─ viewmodel/DrawingViewModel.kt# state, undo/redo, gesture, layers
├─ export/PngExporter.kt        # บันทึกผ่าน MediaStore
└─ ui/DrawingApp.kt             # หน้าจอ, toolbar, palette, layers sheet
```

## Build เอง (ในเครื่องที่มี Android SDK)

```bash
gradle assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

## การปล่อยเวอร์ชันใหม่

```bash
git tag v1.0.1
git push origin v1.0.1
```

Workflow จะ build APK และสร้าง GitHub Release ให้อัตโนมัติ

---

สร้างโดย [Atan20277](https://github.com/Atan20277)
