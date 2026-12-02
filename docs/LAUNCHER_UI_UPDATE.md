# NEXUS-CLI V2 — Launcher UI Update

## Changes
- Replaced the default Compose shell content with a dedicated launcher home screen.
- Added a live clock and localized Indonesian date.
- Added launcher shortcuts for Assistant, Terminal, Security Tools, cloud/account entry, Android Settings, and the existing system panel.
- Kept the existing ViewPager dashboard and terminal reachable through **Security Tools / Semua fitur** → system panel, with a return-to-home action.
- Added an expandable Appearance section on the home screen.
- Added six persisted theme presets: Midnight, Graphite, Ocean, Sage, Plum, and Light.
- Added eight muted accent colors. Theme and accent selections are stored in SharedPreferences through the existing ThemeManager.
- Updated the legacy theme aliases so previously saved Cyberpunk, Debian, and Matrix selections resolve to the softer palette rather than high-intensity neon.

## Main files
- `app/src/main/java/nexusdrawer/LauncherHome.kt` (new)
- `app/src/main/java/nexusdrawer/NexusShell.kt` (updated)
- `app/src/main/java/com/nexus/cli/NexusAppearance.kt` (updated)
- `app/src/main/java/core/ThemeManager.kt` (updated)

## Notes / validation
- This update changes the Compose launcher shell; it does not replace Android's system launcher outside NEXUS or grant special system privileges.
- Existing app features are retained and the legacy dashboard/terminal remain reachable from the launcher.
- Build verification could not be completed in this environment because the project's Gradle 9.6.0 distribution was not cached and `services.gradle.org` was unreachable. Run `:app:compileDebugKotlin` and `:app:assembleDebug` in Android Studio on the user's machine before installing.
