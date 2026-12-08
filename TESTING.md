# Testing

## Local and Codex Cloud

Set `JAVA_HOME` to JDK 17 and `ANDROID_HOME` to an SDK with Platform 35 and Build Tools 35.0.0. In Codex Cloud, place `GRADLE_USER_HOME` and Android user data in writable workspace directories. Run `tools/cloud-build.sh` for the full check. The underlying commands are:

```sh
python3 tools/check.py
./gradlew --no-daemon :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:assembleDebugAndroidTest
```

Unit tests check catalog invariants. Instrumented tests inflate every widget through production `RemoteViews` at nine sizes. These tests require a booted Android device. The Design Lab is launched with `adb shell am start -n io.senka.monopop/.DesignLab --es widget clock --es mode Graphite --es scenario sample`. Values for `widget` follow `Widgets.KEYS`. Scenarios include `sample`, `empty`, `long`, `boundary` and `light`. Run `tools/capture-design-lab.sh` on a booted emulator to write a capture manifest, launch logs and PNG screenshots for every widget, palette and scenario to `app/build/reports/design-lab/`. Each PNG shows the nine size presets.

## CI and signing

Pull requests run the build and emulator jobs. Build evidence contains APKs, unit results and Lint reports. Emulator evidence contains instrumentation results. To use a persistent test signing identity, configure GitHub Actions secrets `TEST_KEYSTORE_BASE64`, `TEST_KEYSTORE_PASSWORD`, `TEST_KEY_ALIAS` and `TEST_KEY_PASSWORD`. The workflow retains the ordinary debug APK when secrets are absent.

GitHub hosted Linux runners may expose KVM. The emulator job verifies this by actually booting API 35 and running instrumentation. Codex Default environment has no `/dev/kvm`. A software emulator was observed to boot slowly and did not complete before the audit ended. Use a device or KVM runner for reliable screenshots. Robolectric can help test Android logic and Paparazzi can test static views, but neither establishes launcher or `RemoteViews` behavior on a device.
