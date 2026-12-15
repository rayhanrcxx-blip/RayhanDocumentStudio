# Rayhan Document Studio
**Developer / Brand:** Rayhan Hossein  
**Stack:** Kotlin, Jetpack Compose, Material 3, CameraX, ML Kit (Text Recognition & Subject Segmentation), PDFBox-Android

## Build & Run Instructions (Android Studio)
1. Open `RayhanDocumentStudio` in **Android Studio Ladybug (2024.2+)** or newer.
2. Allow Gradle to sync dependencies (`compileSdk = 35`, `minSdk = 26`, JDK 17).
3. Connect an Android device (or launch an Emulator) and click **Run** or **Build > Build Bundle(s) / APK(s) > Build APK(s)**.

## Honest Feature Status
> **Note:** This project was generated in an environment without Android SDK/Gradle/network access, so it has **not** yet been compiled into an APK or tested on a physical Android device.

### Implemented in Source Code (Needs Gradle Sync & Device Verification)
- **App Branding & Localization:** Splash screen, adaptive vector app icon, Dark/Light Material 3 theme, English & Bengali (`values-bn` + in-app switcher).
- **Camera Scanner (`ScannerScreen.kt`):** CameraX preview, lens selector UI, flash toggle, zoom slider, exposure compensation, high-quality capture.
- **Image Processing Engine (`ImageProcessingEngine.kt`):** 4-corner perspective warp (`Matrix.setPolyToPoly`), 8 document filters, 12+ adjustment parameters (Brightness, Contrast, Exposure, Saturation, Vibrance, Sharpness, White Balance, Levels LUT, B&W threshold), 15 Magic Filters, 256-bin histogram, Layer compositing with BlendModes & opacity.
- **Photo Editor (`PhotoEditorScreen.kt`):** Interactive canvas, Undo/Redo stack, Layer duplication/visibility/flatten, Magic Filter intensity, Keyboard shortcuts (`Ctrl+Z`, `Ctrl+Shift+Z`, `Ctrl+J`, `Ctrl+S`, `Ctrl+T`, `Ctrl+D`).
- **A4 & Paper Studio (`A4LayoutEngine.kt`, `A4LayoutScreen.kt`):** A3, A4, A5, Letter, Legal, Custom, 150/200/300 DPI, Portrait/Landscape, margins/padding, multi-photo tiling, cutting lines.
- **Passport Photo Maker (`PassportEngine.kt`, `PassportScreen.kt`):** 1x1, 2x2, 35x45mm, offline ML Kit Subject Segmentation background replacement (without altering facial features), head/eye alignment guides, A4 multi-copy sheet.
- **PDF Manager (`PdfManagerEngine.kt`, `PdfToolsScreen.kt`):** Images-to-PDF, PDF-to-Images, Merge, Split, Rotate/Delete pages, Password encryption, Watermark, offline ML Kit OCR.
- **Offline Storage (`ProjectRepository.kt`):** Original image preservation, local project index, JPG/PNG export & Android Share intent.

### Incomplete / Requires Further Implementation
- **Interactive 4-Corner Drag Handles & Auto Edge Detection:** Perspective warp math is implemented, but interactive corner-dragging overlay & live OpenCV Canny edge detection are not yet wired to `ScannerScreen`.
- **Advanced Photoshop Brush/Selection Pixel Tools:** Tool enum & canvas workspace exist, but interactive finger-drawn Brush, Clone Stamp, Healing Brush, Magnetic Lasso, and Curves spline UI need interactive touch-path gesture handlers.
- **PDF Multi-file Picker UI:** `PdfManagerEngine` has Merge/Split/Password/Watermark/Rotate/Delete methods, while `PdfToolsScreen` currently exposes Image-to-PDF and OCR buttons (remaining PDF actions need file-picker UI wiring).
- **Gradle Wrapper JAR (`gradle-wrapper.jar`):** Let Android Studio generate/sync the wrapper on first open.
