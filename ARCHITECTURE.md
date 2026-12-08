# Architecture

`app` is a Java Android application. `Widgets` declares 16 AppWidgetProvider classes and selects a `RemoteViews` layout for each widget and size. `Quiet` and `Modular` render bitmap based widget compositions. `Design` resolves palettes and themes. `Data` stores state and reads Android services. `ControlActivity` handles widget actions. `MainActivity` presents the widget catalog and settings.

`DesignLab` inflates `Widgets.build` for nine size presets. Its isolated preference adapter supplies deterministic scenario values for supported fields. The gallery runs inside Android, so screenshots should be captured from an emulator or device. Some values still come from live system services, including battery, network, time and media.
