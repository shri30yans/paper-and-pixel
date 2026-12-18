# Photo Notes

Photo Notes is an offline Android app for turning a sequence of photos and captions into a PDF you can preview and share.

## The problem

Photos often end up scattered across a camera roll, while the details that give each image context live somewhere else. Combining them into a clear, ordered document can mean switching between several apps and repeating the same steps for every photo.

Photo Notes brings that workflow together: capture an image, crop it, add a caption, and continue to the next one. When the report is ready, arrange the photos, preview the PDF, and share it using any compatible app.

## App images

Portrait-format views of the landscape Android interface:

<img src="docs/images/reports.svg" alt="Photo Notes home screen and reports" width="340"> <img src="docs/images/capture.svg" alt="Photo Notes report screen" width="340">

## What it does

- Keeps multiple reports on the device for later editing.
- Captures photos with the phone's camera or imports them from the gallery.
- Adds a caption and an adjustable crop to each photo.
- Returns directly to the camera for the next photo, or finishes the capture session.
- Reorders photos in a thumbnail overview with drag and drop.
- Previews the resulting PDF before sharing.
- Works offline until you choose an app to share the PDF.

The interface is native Android; a Rust library assembles the PDF. PDF pages are rendered as images, so the text is visible but cannot be selected or searched. Reports are stored locally and are removed if the app is uninstalled or its data is cleared.

## Build and install

The current build supports 64-bit ARM devices running Android 8.0 or later. It targets Android 16.

You need Rust with the `aarch64-linux-android` target, a JDK, and an Android SDK containing platform 36, build tools 35.0.0, and NDK 27.2.12479018. On Linux set `ANDROID_HOME` or `ANDROID_SDK_ROOT` to the SDK location; on macOS the script defaults to `~/Library/Android/sdk`. Set `JAVA_HOME` if the JDK is not on your `PATH`.

```sh
rustup target add aarch64-linux-android
./build.sh
adb install -r build/PhotoNotes.apk
```

The script creates a local development signing key in `build/debug.keystore`. Keep that key if you want later builds to update an installation signed with it. This build is not signed for release distribution.
