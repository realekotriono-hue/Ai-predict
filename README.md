# AI Dice Prediction — Android MVP

A live-camera Android experiment for physical dice (up to three dice).

## Current MVP
- CameraX live preview.
- Lightweight frame-difference motion indicator.
- Explicit uncalibrated prediction state.

## Important limitation
This build does not yet recognize custom symbol faces or predict hidden dice outcomes. Motion score is not a trained prediction model. A die hidden by an opaque cup cannot be visually inspected. Do not treat the app as a reliable prediction or gambling tool.

## Build
GitHub Actions builds a debug APK on every push to main and allows manual runs. Download the artifact named `ai-dice-prediction-debug-apk` from the workflow run.

## Local build
Use Android Studio with JDK 17 and Android SDK 35, then run `gradle assembleDebug`.