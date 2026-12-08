# Testing

## Local and Codex Cloud

Set `JAVA_HOME` to JDK 17 and `ANDROID_HOME` to an SDK with Platform 35 and Build Tools 35.0.0. In Codex Cloud, place `GRADLE_USER_HOME` and Android user data in writable workspace directories. Run `tools/cloud-build.sh` for the full check. The underlying commands are:

```sh
python3 tools/check.py
./gradlew --no-daemon :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:assembleDebugAndroidTest
```

Unit tests check catalog invariants. Instrumented tests inflate every widget through production `RemoteViews` at nine sizes. These tests require a booted Android device. The Design Lab is launched with `adb shell am start -n io.senka.monopop/.DesignLab --es widget clock --es mode Graphite --es scenario sample`. Values for `widget` follow `Widgets.KEYS`. Scenarios include `sample`, `empty`, `long`, `boundary` and `light`. Run `tools/capture-design-lab.sh` on a booted emulator to write a capture manifest, launch logs and full-height PNG screenshots for every widget, palette and scenario to `app/build/reports/design-lab/`. Each PNG contains the nine size presets. `tools/validate-design-lab.py` rejects missing, clipped and suspiciously repeated captures.

## CI and signing

Pull requests run the build and emulator jobs. Build evidence contains APKs, unit results, Lint reports and build logs. Emulator evidence contains instrumentation results, screenshots and capture logs. To use a persistent test signing identity, configure GitHub Actions secrets `TEST_KEYSTORE_BASE64`, `TEST_KEYSTORE_PASSWORD`, `TEST_KEY_ALIAS` and `TEST_KEY_PASSWORD`. The workflow retains the ordinary debug APK when secrets are absent. GitHub does not expose secrets to untrusted fork PRs, so stable signing only runs where repository secrets are available.

GitHub hosted Linux runners expose KVM to the workflow: the API 35 emulator booted and ran the instrumentation test in PR CI. Codex Default environment has no `/dev/kvm`; a software emulator booted too slowly for routine use. Robolectric could speed up JVM tests of data and Android logic, but its simulated runtime does not verify actual launcher `RemoteViews` inflation. Paparazzi is useful for screenshot testing regular Android views, but these widgets use system `RemoteViews` plus bitmap rendering; Paparazzi would not replace the emulator. Neither is included until there is a specific unit-level rendering assertion they can reliably provide.
