# PixieEdit

PixieEdit is an Android photo editor with a simple text design tool.

## Features

- Choose a photo from the gallery.
- Crop to a square and rotate by 90 degrees.
- Adjust brightness and contrast, or apply black and white and sepia filters.
- Add, edit, recolor, resize, move, and delete text layers.
- Style text with color palettes, font styles, outlines, alignment, rotation, backgrounds, and shadows.
- Remove a photo background with on-device subject segmentation, replace it with another photo, and save either result as a PNG.
- Save a flattened design as a PNG through Android's file picker.

## Build

Open this folder in Android Studio and use JDK 17 with Android SDK 34. The app requires Android 7.0 (API 24) or later. To build a debug APK from a terminal:

```sh
./gradlew assembleDebug
```

GitHub Actions also builds the APK on pushes to `main`. Download it from the workflow run's **Artifacts** section as `pixieedit-32bit-debug-apk`.

The app requests a 32-bit process and filters native libraries to `armeabi-v7a`. This project currently uses Kotlin and does not bundle native libraries, so the APK itself contains no architecture-specific native code; Android uses a 32-bit runtime where the device supports one.

Background removal uses the ML Kit subject-segmentation model delivered through Google Play services. Its first use may take longer while the model is downloaded.
