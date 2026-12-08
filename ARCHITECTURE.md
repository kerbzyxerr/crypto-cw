# Architecture

`app` is a Java Android application. `Widgets` declares 16 AppWidgetProvider classes and selects a `RemoteViews` layout for each widget and size. `Quiet` and `Modular` render bitmap based widget compositions. `Design` resolves palettes and themes. `Data` stores state and reads Android services. `ControlActivity` handles widget actions. `MainActivity` presents the widget catalog and settings.

`DesignLab` inflates `Widgets.build` for nine size presets and exports the measured full gallery from Android's view hierarchy. Its isolated, read-only preference adapter supplies scenario values without touching user preferences. The gallery runs inside Android, so screenshots are captured from an emulator or device. Some values still come from live system services, including battery, network, time and media; these screenshots verify rendering rather than pixel-level stability for those widgets.
