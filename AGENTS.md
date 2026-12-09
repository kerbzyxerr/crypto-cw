# MonoPop development

Use Java 17, Gradle Wrapper 8.9, Android Gradle Plugin 8.7.3, compile SDK 35 and Build Tools 35.0.0. Work in a branch and open a PR. Do not merge into main without user direction.

Run `python3 tools/check.py` and `./gradlew --no-daemon :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:assembleDebugAndroidTest`. Run `:app:connectedDebugAndroidTest` on a booted API 35 emulator or device. Report `NO-SOURCE` accurately. Keep Lint enabled and attach its reports.

Widgets render through `Widgets.build`. Preserve this path in Design Lab and tests. Verify 16 widget types and all nine lab sizes. Test on a real Samsung One UI launcher before claiming One UI visual parity. Do not commit credentials or signing keys.

Clock designs render through `ClockFace.build`, which is selected by `Widgets.build`. Keep `TextClock` for live digital time and use bitmap layers for geometry and analog hands. Use `DesignTokens` for new widget colors and spacing. Run the `clock` workflow dispatch while developing clocks; the full PR workflow still validates all widgets. Design Lab is registered only in debug builds.

For Core Engine work, keep `WidgetAppearance`, `HarmonyEngine`, `LayoutResolver`, `RenderPlan`, and `CorePipeline` on the single production path. Do not fork Design Lab renderers. Run the `core` workflow dispatch while developing these layers. Plans currently wrap legacy bitmap content; report this limit until individual elements move into the plan. Preserve IDs and user preferences, and validate on One UI before claiming visual parity.
