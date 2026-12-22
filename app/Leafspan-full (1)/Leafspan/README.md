# Leafspan (Android, Kotlin + Jetpack Compose)

Frontend for the Leafspan early plant disease detector.

## Open and run
1. Android Studio Ladybug (2024.2) or newer.
2. File > Open > select this `Leafspan` folder. Wait for Gradle sync (needs internet the first time).
3. Pick an emulator or a USB-connected phone and press Run.

## What is built
- Splash, Home, How to Use (4-step guide), Scan Result with warning banner
- Bottom navigation: Home, History, Library, Settings (History, Library, Settings, Warning Alerts and Care Guides are placeholders)
- Camera: opens the phone's own camera app (full-size photo saved through FileProvider). Gallery photos work the same way.
- Crop (`ui/screens/CropScreen.kt`): after taking or picking a photo, drag and pinch so the leaf fills the square. The square is cropped, then resized to 224x224 for the model. Before the camera opens, Home explains why it is needed and asks for camera permission; if denied, a dialog offers to open Settings.
- Gallery button also returns a photo to the result screen

## Animations
- Logo intro (`ui/screens/SplashScreen.kt`): circle pops in, leaf spins into place, ring ripples out, name rises in (about 2.2 s).
- Buttons and cards shrink with a small bounce when pressed (`pressScale` in `ui/components/Components.kt`).
- Main scan button breathes gently; the leaf on the home banner sways.
- Home, guide and result content fades and slides in one item after another (`FadeSlideIn`).
- Page transitions fade and slide; the bottom bar slides up after the splash.
- Result screen: confidence counts up from 0, and the warning icon pulses.

Colours are in `ui/theme/Theme.kt`. Change `LeafGreen` to make the green lighter or darker.

## Where the AI model plugs in
`data/LeafClassifier.kt` holds the `LeafClassifier` interface. The app currently uses
`SampleClassifier`, which always returns "Early Blight, 82%".
When the teammate's `.tflite` model and labels file are ready:
1. Put them in `app/src/main/assets/`.
2. Write `TfliteLeafClassifier : LeafClassifier` (LiteRT / TensorFlow Lite).
3. In `ui/LeafspanApp.kt`, replace `SampleClassifier()` with it.

`prepareForModel()` already crops the centre square and resizes to 224x224.
Confirm with the teammate: input size, pixel scaling (0..1 or -1..1) and label order.

## Known prototype limits
- The app is locked to portrait to keep the layout simple.
- Confidence rules (75% / 65%) live in `data/ScanResult.kt`.
- Scan history and the disease library still need to be built.
