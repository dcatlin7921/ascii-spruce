# ASCII Spruce · Android live wallpaper

A rotating 3D Christmas tree made of thousands of characters. Drag to turn the tree, tap to send light through the branches, or watch the snow fall.

**[Download the signed APK for Android](https://github.com/dcatlin7921/ascii-spruce/releases/download/v1.0.1/ASCII-Spruce-1.0.1.apk)** · [Release notes and SHA-256](https://github.com/dcatlin7921/ascii-spruce/releases/tag/v1.0.1) · [Build from source](#build)

Version 1.0.1 runs offline and requests no app permissions. It requires Android 10 or later, live wallpaper support and OpenGL ES 3.0.

[dcatlin7921](https://github.com/dcatlin7921) adapted the tree for Android with a native OpenGL renderer and layouts for both cover and unfolded screens. [Jesse C. Hale (JesseCHale)](https://github.com/JesseCHale) designed and programmed the original [HaleHound™ 3D ASCII Christmas Tree](https://github.com/JesseCHale/HaleHound-ASCII-Tree).

<img src="app/src/main/res/drawable-nodpi/spruce_preview.webp" alt="An evergreen made of letters and symbols, with a glowing star, strings of lights, presents and falling snow" width="320">

## Set the wallpaper

1. Download `ASCII-Spruce-1.0.1.apk` on your phone and open the file to install it.
2. Open **ASCII Spruce** or find it in your phone’s live wallpaper picker.
3. Tap **Set wallpaper** in the preview and choose a screen.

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

Use JDK 17, Android SDK Platform 36 and Build Tools 36.0.0. Set `ANDROID_HOME` to your SDK directory. The project includes the Gradle wrapper.

For a personal test build, run these commands in a terminal. In Windows PowerShell, use `.\gradlew.bat` in place of `./gradlew`.

```sh
git clone https://github.com/dcatlin7921/ascii-spruce.git
cd ascii-spruce
./gradlew :app:assembleDebug
```

The installable test APK is `app/build/outputs/apk/debug/app-debug.apk`. It uses a local debug key. If you already have the GitHub release installed, use an emulator or another device for testing because the signatures differ.

For a release build, run the following command from the project root.

```sh
./gradlew :app:assembleRelease :app:lintRelease
```

This creates `app/build/outputs/apk/release/app-release-unsigned.apk`. To distribute your own build, [sign the APK with your own key](https://developer.android.com/studio/publish/app-signing) and keep that key for future updates. Keep keystores and passwords outside the repository.

<details>
<summary><strong>Copyable AI prompts for building and troubleshooting</strong></summary>

### Build a test APK

> Help me build ASCII Spruce from https://github.com/dcatlin7921/ascii-spruce. Check my operating system, JDK 17, Android SDK Platform 36 and Build Tools 36.0.0. Use the included Gradle wrapper to run :app:assembleDebug. Keep the source and credits unchanged. Verify the debug APK signature with apksigner and tell me where the APK is. If you cannot run commands, give me the exact steps for my operating system.

### Sign my own release

> Walk me through building and signing my own ASCII Spruce APK in Android Studio. Use the release variant, run lint, and show me how to verify the signature and SHA-256 checksum. I will enter signing details locally. Keep keys and passwords out of chat and Git. Preserve Jesse C. Hale’s original credits and MIT license.

### Troubleshoot a build

> Help me find the first actionable error in my ASCII Spruce Gradle output. Compare my Java and Android SDK versions with the project requirements. Ask for the smallest relevant log excerpt with secrets removed. Suggest the smallest fix, explain why it works, and give me the command to check it.

</details>

## License and credits

The [MIT License](LICENSE) covers both the original tree and [dcatlin7921’s Android adaptation](https://github.com/dcatlin7921/ascii-spruce). Keep the copyright and permission notice with copies or substantial portions of the software.

The copyright line in `LICENSE` credits Jesse C. Hale (HaleHound™), who designed and developed the [original 3D ASCII Christmas Tree](https://github.com/JesseCHale/HaleHound-ASCII-Tree/tree/dad018a92e1cee3635d4f218f1364330cf6a5a8c). The repository and the [APK](app/src/main/assets/LICENSE.txt) preserve his [2026 MIT notice](https://github.com/JesseCHale/HaleHound-ASCII-Tree/blob/dad018a92e1cee3635d4f218f1364330cf6a5a8c/LICENSE) verbatim. The APK also includes [designer credits](app/src/main/assets/CREDITS.txt).

The Gradle wrapper used to build the app carries its own [Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0). The wrapper JAR contains that license in `META-INF/LICENSE`.

The HaleHound™ name and branding belong to Jesse C. Hale. See the [original trademark notice](https://github.com/JesseCHale/HaleHound-ASCII-Tree/blob/dad018a92e1cee3635d4f218f1364330cf6a5a8c/TRADEMARK.md). ASCII Spruce is an independent Android adaptation.
