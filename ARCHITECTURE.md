# Architecture

`app` is a Java Android application. `Widgets` declares 16 AppWidgetProvider classes and selects a `RemoteViews` layout for each widget and size. `Quiet` and `Modular` render bitmap based widget compositions. `Design` resolves palettes and themes. `Data` stores state and reads Android services. `ControlActivity` handles widget actions. `MainActivity` presents the widget catalog and settings.

`DesignLab` inflates `Widgets.build` for nine size presets and exports the measured full gallery from Android's view hierarchy. Its isolated, read-only preference adapter supplies scenario values without touching user preferences. The gallery runs inside Android, so screenshots are captured from an emulator or device. Some values still come from live system services, including battery, network, time and media; these screenshots verify rendering rather than pixel-level stability for those widgets.

`DesignTokens` converts a restrained HCT seed into semantic colors and shared spacing, shape and type scales. `Design` selects Graphite, Harmony, Tonal or Custom, reads `WallpaperColors` for Harmony, handles light/dark hints and falls back to the saved accent. `MonoPopApp` watches color changes while the process runs; `RefreshReceiver` handles wallpaper broadcasts when it does not. Per-instance clock settings override global preferences.

`ClockFace` supplies 12 production clock compositions. Geometry is drawn to a bitmap at the actual requested dp size and digital time uses Android `TextClock` overlays. The analog hands are bitmap content and therefore advance on widget updates rather than every minute. The debug-only Design Lab and clock contact-sheet script use the same `Widgets.build` path.
