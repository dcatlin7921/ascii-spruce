# ASCII Spruce

An Android live wallpaper adapted from [HaleHound™ — 3D ASCII Christmas Tree](https://github.com/JesseCHale/HaleHound-ASCII-Tree), **originally designed and programmed by [Jesse C. Hale (JesseCHale)](https://github.com/JesseCHale)**.

<img src="app/src/main/res/drawable-nodpi/spruce_preview.webp" alt="An evergreen made of letters and symbols, with a glowing star, strings of lights, presents and falling snow" width="320">

## Set the wallpaper

Install the signed APK and open **ASCII Spruce**. In the Android preview, tap **Set wallpaper** and choose a screen. You can also find **ASCII Spruce** in the system live wallpaper picker.

- Tap an empty spot to send a wave of light up the branches.
- Drag sideways to spin the tree. It gradually returns to its usual speed.
- Double-tap to rebuild the scene from the snow up.

The launcher decides which gestures reach a live wallpaper. Try them in the system preview if your launcher uses a gesture itself.

## How it works

The Android renderer follows [Jesse C. Hale’s original browser implementation](https://github.com/JesseCHale/HaleHound-ASCII-Tree/blob/dad018a92e1cee3635d4f218f1364330cf6a5a8c/index.html). It keeps the seeded seven-tier spruce, spiral tinsel, 320 lights, 48 ornaments, seven gifts, snow, stardust, code rain and star. The Android version uses unbranded glyphs and leaves the web page controls out of the scene.

[SpruceModel](app/src/main/java/com/dave/asciispruce/SpruceModel.java) constructs the 3D points. [Scene](app/src/main/java/com/dave/asciispruce/Scene.java) rotates and projects them for the current display. [Sprites](app/src/main/java/com/dave/asciispruce/Sprites.java) draws the projected characters with OpenGL ES 3.0. The picker thumbnail above is a frame from that renderer.

[SpruceWallpaper](app/src/main/java/com/dave/asciispruce/SpruceWallpaper.java) keeps the preview and each active display independent. It reframes the scene when the display changes and stops scheduling animation frames while hidden. The app works offline and requests no permissions.

In 1.0.1, a visible wallpaper retries automatically if the drawing surface becomes unavailable during a display change. Retries start after 125 ms and back off to once every four seconds. Hiding the wallpaper or removing its surface cancels pending retries. When Android requests a redraw, the service waits up to one second for a frame so a slow graphics driver cannot hold up the preview indefinitely.

## Build

Use JDK 17, Android SDK Platform 36 and Build Tools 36.0.0. Set `ANDROID_HOME` to the SDK directory. The project includes the Gradle wrapper. The app requires Android 10 or later, live wallpaper support and OpenGL ES 3.0.

```sh
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease :app:lintRelease
```

The debug APK is in `app/build/outputs/apk/debug/`. The unsigned release APK is in `app/build/outputs/apk/release/`. Use Android Build Tools `apksigner` to sign a release with the existing private release key for in-place updates. The signing key, passwords and APKs stay outside version control.

## Original work and license

Copyright © 2026 Jesse C. Hale (HaleHound™). The original source is available under the [MIT License](LICENSE). The APK includes the [original copyright and license](app/src/main/assets/LICENSE.txt) and [designer credit](app/src/main/assets/CREDITS.txt).

The HaleHound™ name and branding belong to Jesse C. Hale. See the [original trademark notice](https://github.com/JesseCHale/HaleHound-ASCII-Tree/blob/dad018a92e1cee3635d4f218f1364330cf6a5a8c/TRADEMARK.md). ASCII Spruce is an independent Android adaptation.
