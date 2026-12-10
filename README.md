# Zuno Launcher

A native Android launcher focused on a customizable, Liquid Glass-inspired home-screen experience.

## Product principles

- No login, registration, or account requirement.
- Core launcher functionality works locally and offline.
- No root access required.
- Premium, Minimal, and Adaptive glass styles can be enabled independently and combined.
- Platform capabilities are respected; a third-party launcher cannot replace protected Android system interfaces.

## Current foundation

- Kotlin + Jetpack Compose.
- Android HOME and launcher entry points.
- Installed-app discovery and searchable app drawer.
- Basic home screen and app launching.
- Local persistence for glass-style preferences.
- Master glass-effects switch.
- Premium, Minimal, and Adaptive settings with expandable options.

## Build

Requirements: JDK 17 and Gradle 8.9.

```bash
gradle :app:assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

## Development status

This repository contains the initial launcher foundation. Advanced features such as Android AppWidgetHost integration, wallpaper picker, icon-pack support, gestures, backup/restore, and deeper accessibility/performance testing are planned follow-up milestones. They are not represented as completed yet.
