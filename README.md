# ATAN PA 🎨

แอปวาดรูปสำหรับ Android เขียนด้วย **Kotlin + Jetpack Compose** — build เป็น APK อัตโนมัติด้วย **GitHub Actions**

> ทุกอย่าง build บน GitHub ไม่ต้องติดตั้ง Android SDK ในเครื่อง

## ดาวน์โหลด APK

โหลดจากหน้า Releases:

**https://github.com/Atan20277/ATAN-PA/releases/latest**

หรือโหลด artifact `ATAN-PA-debug-apk` จากแท็บ **Actions** ของ repo

## มีอะไรใหม่ใน v1.1.0 — "Glass Pro"

- ✨ ดีไซน์ใหม่ทั้งแอปแบบ **Glassmorphism** — พื้นหลังไล่สีเข้ม + แผงกระจกฝ้า
- 🖼️ หน้า **Gallery** สำหรับเก็บผลงาน: สร้าง / เปิดแก้ต่อ / ทำสำเนา / ลบ พร้อม thumbnail
- 📐 เลือกขนาดผ้าใบตอนสร้างงาน: แนวตั้ง 9:16, จัตุรัส 1:1, แนวนอน 16:9
- 🔍 **Zoom / Pan** — pinch ด้วยสองนิ้ว, ปุ่มซูม, ปุ่มพอดีจอ
- 🖌️ **พู่กัน 5 แบบ**: Pen, Pencil, Marker, Soft, Neon + รองรับแรงกดปากกา
- 💧 **Eyedropper** ดูดสีจากภาพ
- 💾 **Export PNG** พื้นหลังขาว / โปร่งใส / สีปัจจุบัน ได้ทั้ง 1x และ 2x
- 📤 **แชร์ภาพ** ไปยังแอปอื่นผ่าน Android share sheet
- 🌐 UI สองภาษา — ไทย / อังกฤษ ตามภาษาระบบ
- 🗂️ เลเยอร์พร้อม thumbnail, เรียงลำดับ, ซ่อน/แสดง, ปรับ opacity

## ฟีเจอร์ทั้งหมด

- 🖌️ พู่กันวาดเส้นอิสระ + เปลี่ยนสีแบบ HSV + ปรับความหนา
- 🧽 ยางลบ (ลบเฉพาะเลเยอร์ที่เลือก)
- ↩️ Undo / Redo (เก็บย้อนหลัง 60 ขั้น)
- 🗂️ ระบบเลเยอร์: เพิ่ม / ลบ / เรียงลำดับ / เปิด-ปิด / ปรับ opacity
- ▭ รูปทรง: เส้นตรง, สี่เหลี่ยม, วงรี (มี preview ระหว่างลาก)
- 🔤 ข้อความ: แตะตำแหน่งแล้วพิมพ์
- 🔍 ซูม/แพนผ้าใบ และบันทึกโปรเจกต์อัตโนมัติเมื่อออกจากหน้าแก้ไข
- 💾 บันทึก PNG ลง `Pictures/ATAN PA` หรือแชร์ออกได้ทันที

## วิธีใช้

1. หน้า Gallery แตะ **+** เพื่อสร้างผลงาน เลือกชื่อ ขนาดผ้าใบ และสีพื้นหลัง
2. แตะการ์ดผลงานเพื่อเปิดแก้ไขต่อ
3. เลือกเครื่องมือจากแถบลอยด้านล่าง (Brush / Eraser / Line / Rect / Oval / Text / Picker)
4. แตะวงกลมสีเพื่อเปิดจานสี HSV หรือปุ่มขนาดเพื่อเลือกความหนาและชุดพู่กัน
5. ใช้สองนิ้วซูม/แพน หรือปุ่มซูมด้านขวา
6. แตะ **Layers** เพื่อจัดการเลเยอร์
7. แตะ **Share** เพื่อ Export PNG หรือแชร์ภาพ

## เทคโนโลยี

| ส่วน | รายละเอียด |
|---|---|
| ภาษา | Kotlin 2.0.21 |
| UI | Jetpack Compose (Material 3) + Glassmorphism |
| Canvas | Custom `android.graphics.Canvas` renderer + `saveLayer` ต่อเลเยอร์ |
| Storage | JSON ผ่าน `JsonWriter`/`JsonReader` + preview PNG ภายในเครื่อง |
| Build | AGP 8.7.3 + Gradle 8.9 |
| SDK | compileSdk/targetSdk 35, minSdk 24 |
| CI/CD | GitHub Actions → APK artifact + Release |

## โครงสร้างโปรเจกต์

```
app/src/main/java/com/atanpa/app/
├─ MainActivity.kt
├─ model/Models.kt                  # Tool, BrushPreset, Layer, Stroke, Shape, Text, Project
├─ canvas/RenderEngine.kt           # วาดทุกอย่างลง Canvas (brush presets/ยางลบ/เลเยอร์)
├─ data/ProjectStore.kt             # บันทึก/โหลดโปรเจกต์ JSON + thumbnail
├─ viewmodel/AppViewModel.kt        # state, gallery, undo/redo, viewport, layers
├─ export/Exporter.kt               # บันทึกผ่าน MediaStore + แชร์ผ่าน FileProvider
└─ ui/
   ├─ AppRoot.kt                    # สลับ Gallery / Editor
   ├─ GalleryScreen.kt              # หน้า gallery + สร้างโปรเจกต์
   ├─ EditorScreen.kt               # ผ้าใบ, top bar, tool dock, zoom/pan
   ├─ Sheets.kt                     # สี, ขนาด/พู่กัน, เลเยอร์, export
   ├─ components/Glass.kt           # glass panel / button / chip
   └─ theme/Theme.kt                # สีและธีม Glassmorphism
```

## Build เอง (ในเครื่องที่มี Android SDK)

```bash
gradle assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

## การปล่อยเวอร์ชันใหม่

```bash
git tag v1.1.0
git push origin v1.1.0
```

Workflow จะ build APK และสร้าง GitHub Release ให้อัตโนมัติ

---

สร้างโดย [Atan20277](https://github.com/Atan20277)
