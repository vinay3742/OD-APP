# AI Workflow — Offline Object Detection App

> Give this file to the AI (Claude, Cursor, Copilot, etc.) as project context before asking it to write any code. It defines what to build, in what order, and inside what boundaries. The AI is a builder inside this architecture — not the architect of it.

## 1. Goal

The app uses the phone's camera to detect objects in real time and speak their names, entirely on-device.

```
Camera
   ↓
YOLO11s (LiteRT)
   ↓
Laptop detected
   ↓
Text-to-Speech
   ↓
"Laptop"
```

## 2. Tech Stack

| Layer | Choice |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose (Material 3) |
| Camera | CameraX (`camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-view`) |
| On-device inference | **LiteRT** (`com.google.ai.edge.litert:litert`), using the **CompiledModel API** |
| Model | YOLO11s exported for LiteRT — still a `.tflite` file |
| Speech | Android `TextToSpeech` (framework API, no extra dependency) |
| Settings persistence | Jetpack DataStore (Preferences) |
| Dependency injection | Hilt, or a small manual container if you'd rather not add a library |
| Backend | None |
| Runtime | Fully offline — no `INTERNET` permission declared, anywhere |

> **Why LiteRT, not TensorFlow Lite:** Google renamed TensorFlow Lite to **LiteRT** in 2024, and by 2026 it's the actively developed runtime — new performance work (GPU/NPU acceleration, the `CompiledModel` API) ships under the LiteRT name only. `org.tensorflow:tensorflow-lite` and the classic `Interpreter` API still run, but they're now the legacy path. If you export the model yourself with Ultralytics, use `format="litert"` — `format="tflite"` is a deprecated alias that now silently produces a LiteRT export anyway. See Module 3 for the integration details.

These choices stay fixed unless explicitly changed (Rule 4).

## 3. Give the AI Project Context First

Before asking the AI to write implementation code, give it the full picture: `PROJECT_REQUIREMENTS.md`, `ARCHITECTURE.md`, `FOLDER_STRUCTURE.md`, `TECH_STACK.md`, `YOLO_MODEL.md`, `UI_DESIGN.md`, `NAMING_CONVENTIONS.md`, `CODING_RULES.md`, and this file.

Core constraints:

```
Language       → Kotlin
UI             → Jetpack Compose
Camera         → CameraX
ML runtime     → LiteRT (CompiledModel API)
Model          → YOLO11s (.tflite / LiteRT export)
Speech         → Android TTS
Backend        → None
Runtime        → Offline
```

## 4. Architecture

**What was wrong with the original layout:** it mixed a layer (`presentation/`) with flat feature packages (`camera/`, `detection/`, `speech/`) and left out two things the rest of the workflow actually needs — a persistence layer for Module 12's settings, and a place to wire dependencies together. It also named things ambiguously (`ModelProcessor` covering two distinct pipeline stages) and left `ObjectDetector`/`SpeechManager` as implied concrete classes, which quietly breaks Module 13's testing goals — you can't fake a concrete class cleanly.

Corrected structure:

```
presentation/
    ui/
        screens/        (CameraScreen, SettingsScreen)
        components/      (DetectionOverlay, PermissionRationale, ...)
        theme/
    viewmodel/
        CameraViewModel, SettingsViewModel
        CameraUiState (single state class — see Module 7)

camera/
    CameraController        (binds Preview + ImageAnalysis to the lifecycle)
    FrameAnalyzer            (ImageAnalysis.Analyzer implementation)

detection/
    ObjectDetector           (interface)
    LiteRtObjectDetector     (implementation — the only class that touches LiteRT)
    Detection                (data class: classId, label, confidence, boundingBox)
    ModelConfig              (input/output shape, labels, thresholds — read from the model, not assumed)
    preprocessing/
        ImagePreprocessor    (ImageProxy → model input tensor)
    postprocessing/
        DetectionPostProcessor (raw output → List<Detection>, includes NMS)

speech/
    SpeechController          (interface)
    AndroidTtsSpeechController (implementation)
    SpeechAnnouncementPolicy   (cooldown / dedup / priority — pure logic, no Android deps)

data/
    settings/
        SettingsRepository        (interface)
        DataStoreSettingsRepository (implementation)
        UserSettings               (data class)

di/
    AppModule, CameraModule, DetectionModule, SpeechModule   (Hilt bindings, or manual factories)

core/
    utilities/
    constants/

MainApplication.kt   (@HiltAndroidApp, if using Hilt)
MainActivity.kt        (single Activity; hosts Compose + NavHost if Settings is a separate screen)
```

Key rule that makes this work: **the presentation layer depends on `ObjectDetector`, `SpeechController`, and `SettingsRepository` — never on `LiteRtObjectDetector`, `CompiledModel`, `TextToSpeech`, or `DataStore` directly.** That's what Rule 9 ("keep ML isolated") actually requires in code, and it's what lets Module 13 fake these components instead of standing up real camera/TTS/disk access in a unit test.

(`CameraController` is deliberately not named `CameraManager` — that collides in spirit with `android.hardware.camera2.CameraManager`, a real platform class, and Android Studio's autocomplete will happily import the wrong one.)

AI must not:
- invent a different architecture while implementing a feature
- move existing files without reason
- add libraries beyond what's listed above without asking
- replace CameraX, LiteRT, or YOLO11s
- introduce a backend or cloud inference
- change Compose to XML views
- create duplicate managers/controllers for something that already has one
- modify unrelated modules
- have the presentation layer or ViewModel call LiteRT, `TextToSpeech`, or DataStore APIs directly instead of going through the interfaces above

## 5. AI Development Cycle

Every module follows the same cycle, and the AI should never assume the previous module works without checking:

```
Understand → Inspect existing code → Plan → Implement → Compile → Test → Fix → Review → Next module
```

```
Previous module → Build successful? → Runtime tested? → Expected behavior? → YES → Next module
```

## 6. Module 1 — Project Setup

**Goal:** a clean, empty application ready for CameraX integration.

AI tasks:
- Configure Kotlin, Compose, and Gradle using a **version catalog** (`libs.versions.toml`), not inline version strings.
- Set `minSdk` to 24+ (CameraX and Compose both support lower, but 24+ avoids most device-fragmentation issues); `target`/`compileSdk` to the latest stable.
- Add only the dependencies listed in the Tech Stack table.
- Create the package structure from Section 4, including `di/`.
- Declare `<uses-permission android:name="android.permission.CAMERA"/>` and `<uses-feature android:name="android.hardware.camera.any" android:required="true"/>`.
- **Do not declare `android.permission.INTERNET`** anywhere in the manifest — this makes "offline" a compile-time guarantee, not just a runtime promise (ties to Rule 10).
- Place the `.tflite` model in `app/src/main/assets/`, and mark it uncompressed:
  ```
  android {
      androidResources { noCompress += "tflite" }
  }
  ```
  Without this, the model is zip-compressed inside the APK and has to be copied out to a temp file at startup — wasted time and storage.
- Set up dependency injection (Hilt or a manual container) now, before any other module — retrofitting it later means touching every class.
- Create the initial Activity and Compose theme.

AI should verify:
```
✓ Project builds
✓ App installs and launches
✓ Compose UI renders
✓ No unnecessary dependencies
✓ Architecture directories exist (including di/ and data/)
✓ No INTERNET permission present
```

## 7. Module 2 — CameraX

**Goal:** a reliable live camera pipeline.

```
Camera Permission (Activity Result API)
      ↓
ProcessCameraProvider
      ↓
Preview + ImageAnalysis, bound to the lifecycle owner
```

AI should:
- Request the camera permission via `ActivityResultContracts.RequestPermission`, not a manual flow.
- Bind use cases to `LocalLifecycleOwner.current` in Compose so the camera opens/closes with the screen's lifecycle automatically.
- Use `ResolutionSelector` to pick the analysis resolution — not the deprecated `setTargetResolution`.
- Explicitly set `.setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)`. This is what "a reasonable frame-analysis strategy" actually means in code — without it, slow inference builds a growing backlog of stale frames and latency climbs over time.
- Consider `.setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)` — on supporting devices CameraX does the YUV→RGB conversion for you, simplifying Module 4. Keep a YUV_420_888 fallback path for devices that don't support it.
- Run the analyzer on a single dedicated background `Executor` — never the main executor, never an unbounded pool.
- Close every `ImageProxy` you receive.
- Update `imageAnalysis.targetRotation` on rotation instead of rebuilding the whole use case.

**Important:** do not integrate LiteRT yet. First verify the camera opens, frames arrive and are released correctly, and the app survives rotation/lifecycle changes.

## 8. Module 3 — YOLO11s Model Integration (LiteRT)

**Goal:** run YOLO11s locally on camera frames using LiteRT.

Inspect the actual exported model before writing code against it — don't assume:
```
Input shape, input dtype, input dims
Output shape, output dtype
Quantization
Class/label information
Bounding-box format
NMS baked into the graph, or not
```

Then implement:
```
Camera Frame → Image Preprocessing → LiteRT CompiledModel → Raw Model Output
```

Use the **CompiledModel API**, Google's current recommended path for new Android LiteRT integrations (the classic `Interpreter` API still works but is the legacy fallback):
```kotlin
val compiledModel = CompiledModel.create(
    modelPath,
    CompiledModel.Options(Accelerator.CPU) // or GPU/NPU once profiled
)
val inputBuffers = compiledModel.createInputBuffers()
val outputBuffers = compiledModel.createOutputBuffers()
// fill inputBuffers, then:
compiledModel.run(inputBuffers, outputBuffers)
```
`CompiledModel` handles accelerator selection and reusable I/O buffers for you — don't hand-roll delegate creation.

Keep the detector abstraction from Section 4: `ObjectDetector` interface, `LiteRtObjectDetector` implementation. Nothing outside `detection/` should import a LiteRT class.

Run inference on a single dedicated background `CoroutineDispatcher` — LiteRT model objects aren't safe to call from multiple threads concurrently.

## 9. Module 4 — Image Preprocessing

**Goal:** convert CameraX frames into exactly what the model expects.

```
ImageProxy → (YUV → RGB, if not using RGBA output) → Rotation correction → Resize / Letterbox → Normalization / Quantization → Model Tensor
```

- If Module 2 used `OUTPUT_IMAGE_FORMAT_RGBA_8888`, this step shrinks to resize/letterbox/normalize — no manual YUV math. Keep the YUV fallback path for devices without RGBA support.
- Reuse a preallocated buffer across frames instead of allocating a new one every frame — a common source of GC pauses in real-time camera pipelines.
- Preserve the letterbox scale + padding values — Module 6 needs them to map boxes back to screen coordinates correctly.

Watch: aspect ratio, rotation, color format, tensor dtype, normalization, letterboxing, unnecessary bitmap allocation.

## 10. Module 5 — YOLO Post-Processing

**Goal:** convert raw model output into meaningful detections.

```
Raw Output → Decode predictions → Confidence filtering → NMS (if not already in the graph) → List<Detection>
```

`Detection` = `classId`, `label`, `confidence`, `boundingBox`.

Check whether NMS is already baked into the model's export graph before implementing it again — some YOLO11 LiteRT exports include it. Base the implementation on the actual model output, not generic YOLO code copied from elsewhere.

## 11. Module 6 — Detection Overlay

**Goal:** display detections on top of the camera feed, correctly aligned.

For every detection, draw a box + label + confidence.

**The part the original spec under-specified:** `PreviewView`'s default `scaleType` (`FILL_CENTER`) crops and scales the camera feed for display. The overlay must apply the *same* transform the preview uses (or set `scaleType = FIT_CENTER` to make the math simpler) — otherwise boxes drift off the object they're meant to label. This is the single most common bug in apps like this.

- Build the overlay with a Compose `Canvas` driven by a `State<List<Detection>>` so only the overlay redraws each frame, not the whole screen.
- Map model coordinates → letterboxed tensor coordinates → screen coordinates, accounting for rotation, aspect ratio, and the scale/crop above.

**Critical test:** the bounding box must actually surround the object shown by the camera, at multiple distances and orientations.

## 12. Module 7 — Detection State

**Goal:** connect the ML pipeline to the UI cleanly.

```
LiteRtObjectDetector → Detection Results → ViewModel → Compose State → UI
```

- Expose **one** `CameraUiState` data class (camera status, detections, processing flag, error — all in one place) as a single `StateFlow`, not four independent states. Independent states updating at camera frame-rate is a common source of UI inconsistency (an error state and a detection list disagreeing about what's currently true) and extra recompositions.
- Collect it with `collectAsStateWithLifecycle()` (from `androidx.lifecycle:lifecycle-runtime-compose`), not plain `collectAsState()` — paired with `repeatOnLifecycle(Lifecycle.State.STARTED)` upstream, this is what actually pauses camera/inference work when the app isn't in the foreground (see Module 10).

## 13. Module 8 — Text-to-Speech

**Goal:** make the application speak detected objects.

```
Detection → SpeechAnnouncementPolicy → SpeechController → Android TextToSpeech → "Laptop"
```

AI should implement:
- TTS initialization and language configuration.
- An `UtteranceProgressListener` — this is how the app knows an announcement *finished*, which Module 9's controller needs before deciding to speak the next one, instead of guessing with a fixed delay.
- An explicit choice of `QUEUE_FLUSH` vs `QUEUE_ADD`, driven by Module 9's policy — otherwise multiple simultaneous detections queue up a backlog of announcements.
- `tts.shutdown()` called from the ViewModel's `onCleared()` (or a `DisposableEffect`), not left unmanaged.
- Error handling for TTS-unavailable devices.

Without a control layer, every frame re-announces the same object — that's what Module 9 solves.

## 14. Module 9 — Smart Speech Controller

**Goal:** prevent repeated or overlapping announcements.

Concepts to implement, in `SpeechAnnouncementPolicy` (pure logic, no Android dependency — this is what makes it unit-testable):
- **Cooldown** — don't repeat the same object immediately.
- **Deduplication** — don't announce an object every frame just because it's still visible.
- **Confidence threshold** — only speak detections above the configured bar.
- **Multi-object policy** — if several objects appear at once, decide a sensible order/priority instead of speaking all of them simultaneously.

## 15. Module 10 — Performance Optimization

Only after the full pipeline works end to end:

```
Camera → LiteRT → Detection → UI → TTS
```

Measure: camera FPS, inference time, preprocessing/post-processing time, memory, CPU, battery impact.

Optimize:
- Frame analysis frequency, buffer reuse, tensor allocation, coroutine/thread usage, UI recomposition, detection frequency, TTS frequency.
- **Pause the analyzer/detector when the app is backgrounded** (via `repeatOnLifecycle`, tied into Module 7's state collection) — this isn't just a nice-to-have optimization, a camera+ML pipeline that keeps running in the background drains battery fast and can trip Play Console's background-activity checks.
- Rely on `CompiledModel`'s automatic accelerator selection rather than hand-rolled delegate switching.

## 16. Module 11 — Error Handling

Handle gracefully, without crashing: camera permission denied, camera unavailable, model failed to load, invalid image, inference failure, TTS unavailable, unsupported device configuration, lifecycle changes.

Model errors as part of the single `CameraUiState` from Module 7 (a sealed `Error` case), not as a separate parallel state.

## 17. Module 12 — Settings & UX

After the core system is stable, add optional controls — confidence threshold, detection frequency, speech enable/disable, cooldown, language.

Persist them through Jetpack **DataStore (Preferences)**, behind the `SettingsRepository` interface in `data/settings/` (Section 4) — the Settings screen and ViewModel never touch DataStore directly, which keeps them testable and makes the storage mechanism swappable later.

Keep the first version simple.

## 18. Module 13 — Testing

This module only works because Modules 3, 8, and 12 expose interfaces (`ObjectDetector`, `SpeechController`, `SettingsRepository`) instead of concrete classes — tests fake these, and only the concrete `LiteRtObjectDetector` / `AndroidTtsSpeechController` / `DataStoreSettingsRepository` need real, on-device instrumented tests.

**Unit tests** (`src/test/`): post-processing, NMS, confidence filtering, coordinate conversion, `SpeechAnnouncementPolicy` deduplication — all pure logic, no Android framework needed.

**Integration tests** (`src/androidTest/`): Camera → Detector, Detector → ViewModel, ViewModel → UI, Detection → Speech.

**Real-device testing:** good/low lighting, different distances, moving objects, multiple objects at once, different orientations, a low-end device, a mid-range device.

## 19. Final Module — Release Optimization

Before release:
```
Remove debug code
    ↓
Check APK size
    ↓
Confirm the .tflite asset is in the noCompress list
    ↓
Confirm no INTERNET permission in the merged manifest
    ↓
Add R8/ProGuard keep rules for LiteRT's JNI-backed classes if shrinking is on
    ↓
Test with Wi-Fi and mobile data both disabled
    ↓
Profile the release build specifically, not just debug
    ↓
Final APK
```

The application should work with:
```
Wi-Fi        ❌
Mobile Data  ❌
Backend      ❌

Camera       ✅
LiteRT/YOLO11s ✅
TTS          ✅
Detection    ✅
```

## 20. AI Rules Throughout Development

**Rule 1 — Inspect before modifying.** Never modify a file without understanding its current role.

**Rule 2 — Don't over-engineer.** Use the simplest implementation that satisfies the requirement.

**Rule 3 — Don't invent requirements.** If something isn't specified, don't silently add it as a product feature.

**Rule 4 — Don't change the stack.** Kotlin, Compose, CameraX, LiteRT, YOLO11s, on-device inference, Android TTS remain fixed unless explicitly changed.

**Rule 5 — One module at a time.** Finish and verify one module before starting the next.

**Rule 6 — Explain important decisions.** When a technical choice is needed: What? Why? Alternative? Why this one? — briefly, before implementing.

**Rule 7 — Preserve working code.** Don't rewrite working modules unnecessarily when implementing a new one.

**Rule 8 — Test after changes.** Compile → fix errors → run → verify behavior.

**Rule 9 — Keep ML isolated.** The rest of the app shouldn't care about LiteRT's internal tensor processing.
```
❌ UI → LiteRT tensor code
✅ UI → ViewModel → ObjectDetector (interface) → LiteRtObjectDetector
```

**Rule 10 — Offline means truly offline.** No runtime API calls, cloud inference, remote model downloads, or required analytics — and no `INTERNET` permission in the manifest at all.

**Rule 11 — Depend on interfaces, not concretions.** ViewModels and the presentation layer depend on `ObjectDetector`, `SpeechController`, `SettingsRepository` — never directly on `LiteRtObjectDetector`, `CompiledModel`, `TextToSpeech`, or `DataStore`.

## 21. Overall AI Development Sequence

```
┌───────────────────────────┐
│  Project Context           │
│  + Architecture             │
│  + Requirements              │
└──────────────┬──────────────┘
               ↓
        Project Setup + DI
               ↓
             CameraX
               ↓
     LiteRT / YOLO11s Model
               ↓
       Image Preprocessing
               ↓
      YOLO Post-processing
               ↓
       Detection Objects
               ↓
        Compose Overlay
               ↓
        ViewModel / State
               ↓
        Text-to-Speech
               ↓
     Smart Speech Logic
               ↓
   Settings + DataStore
               ↓
        Optimization
               ↓
           Testing
               ↓
           Release
```

The key principle stays the same: the AI is not the architect of this project. You define the architecture, constraints, and module boundaries; the AI implements, explains, tests, and debugs within those boundaries.