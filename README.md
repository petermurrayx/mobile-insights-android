# Mobile Insights Android Sample

Hybrid showcase repo with selected Kotlin/Compose source from an Android palm-reading app.

Included:
- representative Kotlin source files under `sample/app/src/main/java/`
- Android manifest and Gradle configuration excerpts
- networking, billing, camera, and puzzle-flow code paths
- on-device ONNX Runtime palm-line detection for a YOLO-style model
- a two-stage palm-reading flow: upload to `/process-palm`, then send the processed image into `/analyze2` for AI-generated reading text

Technical highlights:
- `PhotoPickerScreen.kt` and `app/onnx/PalmLineDetector.kt` show the local detection path and palm-line overlay generation
- `repository/FortuneManager.kt` and `app/viewmodel/PalmFetcher.kt` show the preprocess-plus-analysis flow and paywall-aware state handling
- the export keeps the Compose architecture and API flow, while omitting model weights, branded assets, and private mobile config

Scope:
- this is a code showcase, not a complete buildable app
- licensed assets, ML weights, fonts, store assets, and private mobile config were intentionally omitted
