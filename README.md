# PixieEdit

PixieEdit is an Android photo editor with a simple text design tool.

## Features

- Choose a photo from the gallery.
- Crop to a square, rotate by 90 degrees, and flip horizontally or vertically.
- Adjust brightness and contrast, or apply black and white and sepia filters.
- Add, edit, recolor, resize, move, and delete text layers.
- Style text with color palettes, font styles, outlines, alignment, rotation, backgrounds, and shadows.
- Add emoji stickers or import image stickers, then move, resize, and rotate them on the canvas.
- Draw on photos with a 10-color brush and clear the drawing.
- Remove a photo background with on-device subject segmentation, replace it with another photo, and save either result as a PNG.
- Export cropped photos, filtered photos, and flattened designs as PNG files through Android's file picker.

## Remaining work

Continue in this order:

1. Check the GitHub Actions run for the latest crop flip changes and fix any build error if one appears.
2. Add undo for the last freehand stroke, then add brush size and an eraser.
3. Add more useful filter presets with adjustable intensity.
4. Add crop aspect ratio presets and a freeform crop option.
5. Improve layer editing with front/back ordering and undo/redo.
6. Add solid-color background choices and improve background edge cleanup.
7. Review the editor on different screen sizes and fix layout issues.

## Build

Open this folder in Android Studio and use JDK 17 with Android SDK 34. The app requires Android 7.0 (API 24) or later. To build a debug APK from a terminal:

```sh
./gradlew assembleDebug
```

GitHub Actions also builds the APK on pushes to `main`. Download it from the workflow run's **Artifacts** section as `pixieedit-32bit-debug-apk`.

The app requests a 32-bit process and filters native libraries to `armeabi-v7a`. This project currently uses Kotlin and does not bundle native libraries, so the APK itself contains no architecture-specific native code; Android uses a 32-bit runtime where the device supports one.

Background removal uses the ML Kit subject-segmentation model delivered through Google Play services. Its first use may take longer while the model is downloaded.
