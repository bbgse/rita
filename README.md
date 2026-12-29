![Rita](store/banner.png)

A drawing app for small children on Android tablets. Pen, fill, 14 colors, undo, hold-to-clear and dark mode. Works on phones too. No ads, accounts or internet access.

**[Download](https://bbgse.github.io/rita/)**

![Screenshot](docs/screenshot.png)

## Build

Needs JDK 17 and the Android SDK (`ANDROID_HOME`, or `sdk.dir` in `local.properties`).

    ./gradlew testReleaseUnitTest assembleRelease

The app file ends up in `app/build/outputs/apk/release/`.

## Release

Android only installs an update signed with the same key as the installed app. Set `ritaKeystore` and `ritaKeystorePassword` in `~/.gradle/gradle.properties`; without them the build uses a local debug key.

1. Raise `versionCode` and `versionName` in `app/build.gradle.kts`, and the version in `docs/index.html`.
2. Build, and copy the result to `rita.apk`.
3. `gh release create v<version> rita.apk`

The download page in `docs/` always links to the latest release.

[PUBLISHING.md](PUBLISHING.md) covers Google Play. The [privacy policy](https://bbgse.github.io/rita/privacy.html) is in `docs/privacy.html`, with a short version in `strings.xml`; keep them the same.
