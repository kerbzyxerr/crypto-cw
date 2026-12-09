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

## Expressive clock checks

Use the `Android Foundation` workflow dispatch with target `clock` for a focused emulator run. It tests HCT color contrast and chroma limits, size bucketing, all 12 clock styles at nine sizes and text width. `tools/capture-clock-lab.sh` then exports 24 full galleries and two compact contact sheets (`Graphite-contact-sheet.png` and `Harmony-contact-sheet.png`) to `app/build/reports/clock-lab/`. Use the normal PR workflow for the complete 16-widget checks and gallery near the end of the iteration.

Digital clocks use the system `TextClock` for live 12/24-hour time. Analog hands and bitmap metadata refresh on normal widget updates; Android enforces a minimum practical update period for `AppWidgetProvider`, so analog hands can lag. Wallpaper colors may be unavailable on some devices or launchers; Harmony falls back to the configured accent. Transparent widgets depend on wallpaper contrast, which cannot be guaranteed from an emulator screenshot. Visual parity with Samsung One UI requires an actual One UI launcher review.

## Core Engine checks and limits

Dispatch `Android Foundation` with `target=core` for `CoreEngineTest` and `tools/capture-core-lab.sh`. The script saves 25 galleries for five target families on dark, light, color, checker and transparent backgrounds, plus JSON plans, validation results, tokens, logs and one contact sheet. Use `target=full` or PR CI for the complete catalog. The APK is uploaded separately as `MonoPop-core-debug-apk`. A real One UI device is still required for final launcher and wallpaper behavior.

`CoreEngineTest` checks inheritance/isolation, palette limits, plan geometry, alpha and independent Focus timers. The test only covers sampled opacity values and emulator conditions. Plan validation currently checks the legacy content host, not every bitmap component. Fully transparent text cannot guarantee contrast over arbitrary wallpaper; the appearance controls permit a different theme or surface.

| Feature | Canvas bitmap | TextView in RemoteViews | TextClock in RemoteViews |
| --- | --- | --- | --- |
| System sans, condensed, serif, mono | Typeface API | XML font family | XML font family |
| Local static/variable font | Typeface resource where supported | XML font resource | XML font resource |
| Runtime weight, letter spacing, exact bounds | Paint APIs | Limited RemoteViews setters | Limited RemoteViews setters |
| Live time | Requires refresh | No | System managed 12/24 hour text |

Custom exact typography on `TextClock` needs XML resources and device verification; its runtime setter surface is limited. The current analog hands are bitmap content and can lag between updates. No claim is made that emulator screenshots establish Samsung One UI parity.
