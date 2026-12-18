# Paper & Pixel

Paper & Pixel is an offline Android app for turning a sequence of photos and captions into a PDF you can preview and share.

## The problem

Photos often end up scattered across a camera roll, while the details that give each image context live somewhere else. Combining them into a clear, ordered document can mean switching between several apps and repeating the same steps for every photo.

Paper & Pixel brings that workflow together: capture an image, scan or crop it, optionally add a caption, and continue to the next one. When the report is ready, arrange the photos, preview the PDF, and share it using any compatible app.

## App images

Portrait-format views of the landscape Android interface:

<img src="docs/images/reports.svg" alt="Paper & Pixel home screen and reports" width="340"> <img src="docs/images/capture.svg" alt="Paper & Pixel report screen" width="340">

## What it does

- Keeps multiple reports on the device for later editing.
- Uses a lightweight in-app camera or imports images from the gallery.
- Detects a paper page after capture, lets you adjust all four corners, and straightens and brightens the scan.
- Offers Photo and Document capture modes; Document opens page detection automatically.
- Adds an optional caption and an adjustable crop to each photo.
- Fits caption-free images to portrait or landscape PDF pages without cutting off the image.
- Returns directly to the camera for the next photo, or finishes the capture session.
- Reorders photos in a thumbnail overview with drag and drop.
- Previews the resulting PDF before sharing.
- Works offline until you choose an app to share the PDF.

Paper detection works best when the page contrasts with its surroundings; the corners are always adjustable. Scans are processed locally. The cleaned scan is grayscale, and the original photo is retained for editing. This app does not perform OCR.

The interface is native Android; a Rust library assembles the PDF. PDF pages are rendered as images, so the text is visible but cannot be selected or searched. Reports are stored locally and are removed if the app is uninstalled or its data is cleared.

## Build and install

The current build supports 64-bit ARM devices running Android 8.0 or later. It targets Android 16.

You need Rust with the `aarch64-linux-android` target, a JDK, and an Android SDK containing platform 36, build tools 35.0.0, and NDK 27.2.12479018. On Linux set `ANDROID_HOME` or `ANDROID_SDK_ROOT` to the SDK location; on macOS the script defaults to `~/Library/Android/sdk`. Set `JAVA_HOME` if the JDK is not on your `PATH`.

```sh
rustup target add aarch64-linux-android
./build.sh
adb install -r build/PaperAndPixel.apk
```

The script creates a local development signing key in `build/debug.keystore`. Keep that key if you want later builds to update an installation signed with it. This build is not signed for release distribution.

## Check page detection

```sh
mkdir -p /tmp/photo-notes-tests
javac -d /tmp/photo-notes-tests android/src/com/photonotes/PaperDetector.java tests/PaperDetectorTest.java
java -cp /tmp/photo-notes-tests com.photonotes.PaperDetectorTest
```
