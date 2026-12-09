# ATAN PA 🎨

แอปวาดรูปสำหรับ Android เขียนด้วย **Kotlin + Jetpack Compose** — build เป็น APK อัตโนมัติด้วย **GitHub Actions**

> ทุกอย่าง build บน GitHub ไม่ต้องติดตั้ง Android SDK ในเครื่อง

## ดาวน์โหลด APK

โหลดจากหน้า Releases:

**https://github.com/Atan20277/ATAN-PA/releases/latest**

หรือโหลด artifact `ATAN-PA-debug-apk` จากแท็บ **Actions** ของ repo

## มีอะไรใหม่ใน v1.2.0 — "Brush & Canvas Pro"

- 🖌️ **Brush Studio** — ปรับแปรงได้ละเอียด: grain (กระดาษ/ผ้าใบ/นอยซ์/สเปรย์), scatter, jitter, spacing, softness, glow, dual brush, pressure/speed dynamics, smoothing พร้อม preview สด
- 🎨 **คลังแปรง 10 แบบ**: Pen, Pencil, Marker, Soft, Neon, Watercolor, Oil, Charcoal, Pastel, Chinese Ink
- 💾 **บันทึก/นำเข้า/ส่งออกแปรง** เป็นไฟล์ `.brush` (JSON) ผ่านระบบไฟล์ของ Android
- 🧪 นำเข้า `.abr` ของ Photoshop ได้แบบอ่านอย่างเดียว (ระยะทดลอง — ดึงเฉพาะขนาดปลายแปรง)
- 🪞 **Symmetry & Kaleidoscope** — แนวตั้ง, แนวนอน, 4 ด้าน, รัศมี 6/8/12 พร้อมคาไลโดสโคป
- 🧅 **Layer blend modes** — Multiply, Screen, Overlay, Darken, Lighten, Add (ยางลบยังทำงานถูกต้อง)
- 🌈 **Color harmony generator** — Analogous, Complementary, Triadic, Split, Tetradic
- 👁️ **Color-blind preview** — Protanopia / Deuteranopia / Tritanopia (แสดงผลบนจอเท่านั้น ไม่กระทบไฟล์ export)
- ⚡ **Performance** — composite cache, จำกัดจุดต่อเส้น, export เบื้องหลัง
- 🗂️ ยังคงระบบเลเยอร์, gallery, zoom/pan, undo/redo และ UI สองภาษาจาก v1.1.0

## ฟีเจอร์ทั้งหมด

- 🖌️ พู่กันวาดเส้นอิสระ + เปลี่ยนสีแบบ HSV + ปรับความหนา/แรงกด/ความเร็ว
- 🧽 ยางลบ (ลบเฉพาะเลเยอร์ที่เลือก)
- ↩️ Undo / Redo (เก็บย้อนหลัง 60 ขั้น)
- 🗂️ ระบบเลเยอร์: เพิ่ม / ลบ / เรียงลำดับ / เปิด-ปิด / ปรับ opacity / blend mode
- 🪞 สมมาตรแนวตั้ง/แนวนอน/4 ด้าน/รัศมี 6-8-12 + คาไลโดสโคป
- ▭ รูปทรง: เส้นตรง, สี่เหลี่ยม, วงรี (มี preview ระหว่างลาก)
- 🔤 ข้อความ: แตะตำแหน่งแล้วพิมพ์
- 🔍 ซูม/แพนผ้าใบ และบันทึกโปรเจกต์อัตโนมัติเมื่อออกจากหน้าแก้ไข
- 💾 บันทึก PNG ลง `Pictures/ATAN PA` หรือแชร์ออกได้ทันที

## วิธีใช้

1. หน้า Gallery แตะ **+** เพื่อสร้างผลงาน เลือกชื่อ ขนาดผ้าใบ และสีพื้นหลัง
2. แตะการ์ดผลงานเพื่อเปิดแก้ไขต่อ
3. เลือกเครื่องมือจากแถบลอยด้านล่าง (Brush / Eraser / Line / Rect / Oval / Text / Picker)
4. แตะปุ่ม **Tune** เพื่อเปิด Brush Studio ปรับแปรงและบันทึกไว้ใช้ซ้ำ
5. แตะปุ่ม **Grid** เพื่อตั้งสมมาตร/คาไลโดสโคป และพรีวิวการมองเห็นสี
6. แตะวงกลมสีเพื่อเปิดจานสี HSV, ฮาร์โมนีสี และพาเลตต์
7. ใช้สองนิ้วซูม/แพน หรือปุ่มซูมด้านขวา
8. แตะ **Layers** เพื่อจัดการเลเยอร์ + blend mode
9. แตะ **Share** เพื่อ Export PNG หรือแชร์ภาพ

## ข้อจำกัดที่ตั้งใจ

- ไม่มี backend/cloud — ไฟล์ทั้งหมดอยู่ในเครื่อง
- ไม่รองรับ `.procreate` / `.clip` และไม่ได้เขียน Vulkan engine เอง
- `.abr` เป็นการอ่านแบบ subset (ขนาดปลายแปรงเท่านั้น) และยังไม่ได้ทดสอบกับไฟล์ Photoshop จำนวนมาก
- ความลื่นของแปรงขนาดใหญ่/เลเยอร์จำนวนมากขึ้นกับประสิทธิภาพเครื่อง
- Color-blind preview ใช้ ColorFilter แบบจำลองบนจอ ไม่เปลี่ยนข้อมูลภาพจริง

## เทคโนโลยี

| ส่วน | รายละเอียด |
|---|---|
| ภาษา | Kotlin 2.0.21 |
| UI | Jetpack Compose (Material 3) + Glassmorphism |
| Canvas | Custom `android.graphics.Canvas` renderer — stamped brush + `saveLayer` ต่อเลเยอร์ |
| Storage | JSON ผ่าน `JsonWriter`/`JsonReader` + preview PNG ภายในเครื่อง |
| Build | AGP 8.7.3 + Gradle 8.9 |
| SDK | compileSdk/targetSdk 35, minSdk 24 |
| CI/CD | GitHub Actions → APK artifact + Release |

## โครงสร้างโปรเจกต์

```
app/src/main/java/com/atanpa/app/
├─ MainActivity.kt
├─ model/
│  ├─ Models.kt                      # Tool, BrushPreset, Layer, Stroke, Shape, Text, Project
│  └─ BrushSpec.kt                   # ค่าทั้งหมดของแปรงหนึ่งอัน
├─ canvas/RenderEngine.kt            # stamped brush, grain, symmetry, blend modes
├─ data/
│  ├─ ProjectStore.kt                # บันทึก/โหลดโปรเจกต์ JSON + thumbnail
│  ├─ BrushLibrary.kt                # แปรงโรงงาน 10 แบบ
│  ├─ BrushStore.kt                  # บันทึก/อ่านไฟล์ .brush (JSON)
│  └─ AbrReader.kt                   # อ่าน .abr แบบ subset (ขนาดปลายแปรง)
├─ viewmodel/AppViewModel.kt         # state, gallery, undo/redo, viewport, layers, symmetry
├─ export/Exporter.kt                # บันทึกผ่าน MediaStore + แชร์ผ่าน FileProvider
└─ ui/
   ├─ AppRoot.kt                     # สลับ Gallery / Editor
   ├─ GalleryScreen.kt               # หน้า gallery + สร้างโปรเจกต์
   ├─ EditorScreen.kt                # ผ้าใบ, tool dock, zoom/pan, guide สมมาตร
   ├─ Sheets.kt                      # สี/ฮาร์โมนี, ขนาด, Brush Studio, ผ้าใบ, เลเยอร์, export
   ├─ components/Glass.kt            # glass panel / button / chip
   └─ theme/Theme.kt                 # สีและธีม Glassmorphism
```

## Build เอง (ในเครื่องที่มี Android SDK)

```bash
gradle assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

## การปล่อยเวอร์ชันใหม่

```bash
git tag v1.2.0
git push origin v1.2.0
```

Workflow จะ build APK และสร้าง GitHub Release ให้อัตโนมัติ

---

สร้างโดย [Atan20277](https://github.com/Atan20277)
