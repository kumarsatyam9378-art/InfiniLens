# 📸 InfiniLens Pro — Android Camera App

> "Beyond Reality, Beyond Limits"

A professional AI-powered Android camera app featuring 100x hybrid zoom, night mode, RAW capture, pro manual controls, and on-device ML processing.

---

## 🚀 Quick Start

### Prerequisites
- Android Studio **Hedgehog (2023.1.1)** or newer
- JDK 17
- Android SDK **API 34**
- A physical Android device (API 26+) — camera features don't run on emulator

### Setup
```bash
git clone https://github.com/yourname/InfiniLens.git
cd InfiniLens
```

1. Open in Android Studio → **File > Open**
2. Let Gradle sync finish
3. Plug in your Android device (USB debugging ON)
4. Run → **▶ Run 'app'**

---

## 📁 Project Structure

```
InfiniLens/
├── app/src/main/java/com/infinilens/
│   ├── InfiniLensApp.kt          ← Application class, model init
│   ├── camera/
│   │   └── CameraController.kt   ← CameraX setup, capture, video
│   ├── ai/
│   │   ├── ModelLoader.kt        ← TFLite model loader (GPU delegate)
│   │   ├── SuperResolution.kt    ← ESRGAN 4x-8x upscaler
│   │   └── SceneDetection.kt     ← EfficientNet-B3 100-class classifier
│   ├── processing/
│   │   ├── HDREngine.kt          ← Multi-frame Mertens fusion + Reinhard
│   │   ├── NightModeProcessor.kt ← 40-frame stack + align + denoise
│   │   ├── NoiseReduction.kt     ← DnCNN / software bilateral fallback
│   │   ├── ColorGrading.kt       ← 3D LUT engine (trilinear interpolation)
│   │   └── RAWProcessor.kt       ← DngCreator wrapper for RAW saves
│   ├── ui/
│   │   ├── MainActivity.kt
│   │   ├── navigation/NavGraph.kt
│   │   ├── screens/
│   │   │   ├── CameraScreen.kt
│   │   │   ├── GalleryScreen.kt
│   │   │   └── SettingsScreen.kt
│   │   ├── components/
│   │   │   ├── CameraComponents.kt    ← All reusable Composables
│   │   │   └── ProControlsOverlay.kt  ← ISO / Shutter / WB / EV sliders
│   │   ├── viewmodels/
│   │   │   └── CameraViewModel.kt
│   │   └── theme/Theme.kt
│   └── utils/
│       ├── FileManager.kt
│       └── PermissionHandler.kt
└── app/src/main/assets/
    ├── models/           ← Place .tflite model files here
    └── luts/             ← Place .cube LUT files here
```

---

## 🧠 Adding AI Models

Place these files in `app/src/main/assets/models/`:

| File | Purpose | Recommended Model |
|------|---------|-------------------|
| `super_resolution.tflite` | 4x upscaling | ESRGAN (Real-ESRGAN) |
| `scene_detection.tflite` | Scene classifier | EfficientNet-B3 |
| `segmentation.tflite` | Portrait/object mask | DeepLabV3+ MobileNetV3 |
| `noise_reduction.tflite` | Denoise | DnCNN |

### Convert to TFLite
```python
import tensorflow as tf

# Convert SavedModel → TFLite
converter = tf.lite.TFLiteConverter.from_saved_model("saved_model_dir")
converter.optimizations = [tf.lite.Optimize.DEFAULT]
converter.target_spec.supported_types = [tf.float16]
tflite_model = converter.convert()

with open("model.tflite", "wb") as f:
    f.write(tflite_model)
```

---

## 🎨 Adding Color LUTs

Place `.cube` files in `app/src/main/assets/luts/`:
- `cinematic.cube`
- `vivid.cube`
- `natural.cube`
- `bw_contrast.cube`
- `golden_hour.cube`

Free LUTs: [FreeLUTs.com](https://freeluts.com) · [Lutify.me](https://lutify.me/free-luts/)

---

## 📷 Shooting Modes

| Mode | Description |
|------|-------------|
| **PHOTO** | Standard auto mode with AI scene detection |
| **VIDEO** | 1080p–4K recording with stabilization |
| **PRO** | Full manual: ISO · Shutter · WB · EV |
| **NIGHT** | 40-frame stack, shadow lift, AI denoise |
| **MACRO** | Close-focus optimized processing |
| **PORTRAIT** | AI subject isolation (needs segmentation.tflite) |

---

## 🔭 Zoom System

```
1x – 3x    → Optical zoom (hardware lens)
3x – 8x    → Digital zoom (sensor crop)
8x – 100x  → AI Super-Resolution (ESRGAN on ROI crop)
```

The `CameraController.setZoom()` method handles optical range; above the optical max, `SuperResolution.upscaleRegion()` is triggered.

---

## 🗺️ Roadmap

- [ ] Focus peaking overlay
- [ ] Histogram & waveform monitor
- [ ] Video LUT (real-time OpenGL ES shader)
- [ ] Macro focus stacking
- [ ] Star trail astrophotography mode
- [ ] External mic support
- [ ] DNG metadata embedding (GPS, lens info)
- [ ] Cloud backup integration
- [ ] Apple ProRes-style log video profile

---

## 🛠 Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose + Material3
- **Camera:** CameraX (camera2 interop for manual controls)
- **ML:** TensorFlow Lite + GPU delegate
- **Image loading:** Glide
- **Async:** Kotlin Coroutines + Flow
- **Navigation:** Compose Navigation
- **Min SDK:** API 26 (Android 8.0)

---

## 📜 License

MIT License — free to use, modify, and distribute.
