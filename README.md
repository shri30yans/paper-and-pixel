# PDF Maker

PDF Maker is an offline Android app for scanning pages, marking them up, and sharing a finished PDF.

## The problem

Photos often end up scattered across a camera roll, while the details that give each image context live somewhere else. Combining them into a clear, ordered document can mean switching between several apps and repeating the same steps for every photo.

PDF Maker brings that workflow together: capture a page with live border detection, adjust the crop, mark up or caption the image, and continue to the next one. When the document is ready, arrange the pages, preview the PDF, and share it using any compatible app.

## Screenshots

### Scan and review

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/home.png" width="220" alt="Home screen with Scan, Import, and Unlock PDF actions" /><br /><sub>Home operations strip</sub></td>
    <td align="center"><img src="docs/screenshots/camera.png" width="220" alt="Full-screen camera with Scan mode selected" /><br /><sub>Camera capture</sub></td>
    <td align="center"><img src="docs/screenshots/crop.png" width="220" alt="Crop screen with detected page border and thumbnail strip" /><br /><sub>Capture and crop</sub></td>
    <td align="center"><img src="docs/screenshots/review-edit.png" width="220" alt="Review and Edit screen with circular tool strip" /><br /><sub>Review and Edit</sub></td>
  </tr>
</table>

### Markup studio

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/markup-pen.png" width="220" alt="Markup pen popover with width and opacity sliders" /><br /><sub>Pen width and opacity</sub></td>
    <td align="center"><img src="docs/screenshots/markup-color-grid.png" width="220" alt="Grid color picker with eyedropper and custom swatches" /><br /><sub>Grid color picker</sub></td>
    <td align="center"><img src="docs/screenshots/markup-color-ring.png" width="220" alt="Ring color picker with hue wheel and inscribed shade square" /><br /><sub>Ring color picker</sub></td>
    <td align="center"><img src="docs/screenshots/markup-shapes.png" width="220" alt="Shapes popover with line, rectangle, oval, and arrow tools" /><br /><sub>Shapes tools</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/markup-shape-handles.png" width="220" alt="Selected rectangle with trash, rotate, and resize handles" /><br /><sub>Shape handles</sub></td>
    <td align="center"><img src="docs/screenshots/markup-lasso.png" width="220" alt="Lasso selection with gold bounding box and Colour, Copy, Cut, Delete bar" /><br /><sub>Lasso selection</sub></td>
  </tr>
</table>

### Preview and export

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/pdf-preview.png" width="220" alt="PDF preview with Save, Compress, and Share PDF actions" /><br /><sub>PDF preview</sub></td>
    <td align="center"><img src="docs/screenshots/export-sheet.png" width="220" alt="Export size sheet with Original, Email, Under 2 MB, and Smallest presets" /><br /><sub>Compress and share</sub></td>
  </tr>
</table>

## What it does

- Keeps multiple documents on the device for later editing.
- Puts Scan, Import, Unlock PDF, Card Scan, and Compress PDF on a horizontal Home operations strip.
- Uses a full-screen in-app camera with real-time document border detection, flash modes, and a gallery picker.
- Offers Whiteboard, Scan, Business Card, and Photo capture modes.
- Opens the crop screen after every capture, with corner and edge handles, a Rotate / Retake / Reset rail, and a thumbnail strip for the current set of pages.
- Reviews pages on a dark editor with crop, filters, markup, movable captions, marks, rotate, reorder, and delete.
- Marks up a page with ballpoint pen, pencil, highlighter, fountain pen, and eraser. Each pen has width, opacity, and Reset.
- Picks colors from a Grid or Ring picker. The Ring picker keeps the shade square inside the hue wheel. An eyedropper samples the rendered page, and custom swatches persist.
- Draws Line, Rectangle, Oval, and Arrow shapes, then moves, rotates, resizes, or deletes them with on-canvas handles.
- Selects strokes and shapes with a lasso, then uses Colour, Copy, Cut, or Delete from the floating bar. Undo and Redo cover the whole markup session.
- Burns ink, shapes, captions, marks, and signatures into the preview and the exported PDF.
- Fits each page to portrait or landscape PDF pages without cutting off the image.
- Previews the resulting PDF with horizontal page swipes and pinch-to-zoom.
- Saves a PDF with the system file picker, shares it in one tap, or compresses it with Original, Email, Under 2 MB, or Smallest presets before sharing.
- Removes a PDF password offline.
- Supports ID card front/back pages, callouts, a saved signature vault, cover pages, page numbers, date stamps, and 2-up or 4-up layouts.
- Works offline until you choose an app to share the PDF.

Paper detection works best when the page contrasts with its surroundings; the corners are always adjustable. Scans are processed locally. This app does not perform OCR.

The interface is native Android; a Rust library assembles the PDF and removes passwords. PDF pages are rendered as images, so the text is visible but cannot be selected or searched. Documents are stored locally and are removed if the app is uninstalled or its data is cleared.

## Build and install

The current build supports 64-bit ARM devices running Android 8.0 or later. It targets Android 16.

You need a current stable Rust toolchain with the `aarch64-linux-android` target, a JDK, and an Android SDK containing platform 36, build tools 35.0.0, and NDK 27.2.12479018. On Linux set `ANDROID_HOME` or `ANDROID_SDK_ROOT` to the SDK location; on macOS the script defaults to `~/Library/Android/sdk`. Set `JAVA_HOME` if the JDK is not on your `PATH`.

```sh
rustup target add aarch64-linux-android
./build.sh
adb install -r build/PdfMaker.apk
```

The script creates a local development signing key in `build/debug.keystore`. Keep that key if you want later builds to update an installation signed with it. This build is not signed for release distribution.

The Android package remains `com.photonotes` so existing installs keep their local documents.

## Tests

```sh
mkdir -p /tmp/pdf-maker-tests
javac -d /tmp/pdf-maker-tests android/src/com/photonotes/PaperDetector.java tests/PaperDetectorTest.java
java -cp /tmp/pdf-maker-tests com.photonotes.PaperDetectorTest
javac -d /tmp/pdf-maker-tests android/src/com/photonotes/InkCodec.java tests/InkCodecTest.java
java -cp /tmp/pdf-maker-tests com.photonotes.InkCodecTest
javac -d /tmp/pdf-maker-tests android/src/com/photonotes/InkCodec.java android/src/com/photonotes/QuadMath.java tests/QuadMathTest.java
java -cp /tmp/pdf-maker-tests com.photonotes.QuadMathTest
javac -d /tmp/pdf-maker-tests android/src/com/photonotes/InkCodec.java android/src/com/photonotes/CaptionMath.java tests/CaptionMathTest.java
java -cp /tmp/pdf-maker-tests com.photonotes.CaptionMathTest
javac -d /tmp/pdf-maker-tests android/src/com/photonotes/InkCodec.java android/src/com/photonotes/MarkCodec.java tests/MarkCodecTest.java
java -cp /tmp/pdf-maker-tests com.photonotes.MarkCodecTest
javac -d /tmp/pdf-maker-tests android/src/com/photonotes/InkCodec.java android/src/com/photonotes/StampCodec.java tests/StampCodecTest.java
java -cp /tmp/pdf-maker-tests com.photonotes.StampCodecTest
javac -d /tmp/pdf-maker-tests android/src/com/photonotes/ExportPreset.java tests/ExportPresetTest.java
java -cp /tmp/pdf-maker-tests com.photonotes.ExportPresetTest
javac -d /tmp/pdf-maker-tests android/src/com/photonotes/QuadSmoother.java tests/QuadSmootherTest.java
java -cp /tmp/pdf-maker-tests com.photonotes.QuadSmootherTest
javac -d /tmp/pdf-maker-tests android/src/com/photonotes/YuvFrames.java tests/YuvFramesTest.java
java -cp /tmp/pdf-maker-tests com.photonotes.YuvFramesTest
javac -d /tmp/pdf-maker-tests android/src/com/photonotes/PageSwipe.java tests/PageSwipeTest.java
java -cp /tmp/pdf-maker-tests com.photonotes.PageSwipeTest
javac -d /tmp/pdf-maker-tests android/src/com/photonotes/ColorMath.java tests/ColorMathTest.java
java -cp /tmp/pdf-maker-tests com.photonotes.ColorMathTest
javac -d /tmp/pdf-maker-tests android/src/com/photonotes/EyedropperMath.java tests/EyedropperMathTest.java
java -cp /tmp/pdf-maker-tests com.photonotes.EyedropperMathTest
javac -d /tmp/pdf-maker-tests android/src/com/photonotes/InkCodec.java android/src/com/photonotes/InkHistory.java tests/InkHistoryTest.java
java -cp /tmp/pdf-maker-tests com.photonotes.InkHistoryTest
javac -d /tmp/pdf-maker-tests android/src/com/photonotes/MarkupPresets.java tests/MarkupPresetsTest.java
java -cp /tmp/pdf-maker-tests com.photonotes.MarkupPresetsTest
javac -d /tmp/pdf-maker-tests android/src/com/photonotes/InkCodec.java android/src/com/photonotes/MarkupSession.java tests/MarkupSessionTest.java
java -cp /tmp/pdf-maker-tests com.photonotes.MarkupSessionTest
javac -d /tmp/pdf-maker-tests android/src/com/photonotes/InkCodec.java android/src/com/photonotes/ShapeCodec.java tests/ShapeCodecTest.java
java -cp /tmp/pdf-maker-tests com.photonotes.ShapeCodecTest
javac -d /tmp/pdf-maker-tests android/src/com/photonotes/InkCodec.java android/src/com/photonotes/ShapeCodec.java android/src/com/photonotes/LassoMath.java tests/LassoMathTest.java
java -cp /tmp/pdf-maker-tests com.photonotes.LassoMathTest
javac -d /tmp/pdf-maker-tests android/src/com/photonotes/InkCodec.java android/src/com/photonotes/ShapeCodec.java android/src/com/photonotes/InkHistory.java android/src/com/photonotes/MarkupHistory.java tests/MarkupHistoryTest.java
java -cp /tmp/pdf-maker-tests com.photonotes.MarkupHistoryTest
cargo test
cargo clippy --all-targets -- -D warnings
```
