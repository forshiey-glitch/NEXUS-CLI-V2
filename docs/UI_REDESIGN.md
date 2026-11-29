# NEXUS-CLI UI Refresh

## Goals
- Replace the high-saturation neon-green look with a restrained dark navy / slate palette.
- Use translucent layered panels, subtle borders, rounded corners, and low-contrast highlights for a glassmorphism-inspired appearance.
- Add persistent appearance controls in the Nexus side drawer.
- Preserve all application-opening, launcher, terminal, command-routing, media, Wi-Fi, database, and voice behavior.

## Appearance customization
- Accent palette: indigo, mint, amber, rose, and sage.
- Glassmorphism toggle: switches drawer panels between translucent layered surfaces and solid surfaces.
- Preferences are stored locally in `SharedPreferences` under `nexus_appearance` (`accent_index`, `glass_enabled`).
- Defaults: indigo accent and glassmorphism enabled.

## Implementation scope
- `NexusShell.kt`: loads and persists appearance preferences and applies the selected accent to the Compose drawer theme.
- `NexusDrawer.kt`: refreshed drawer layout, status panel, assistant panel, quick actions, accent selector, and glass toggle. Existing robot and waveform composables remain in use.
- `Color.kt`: replaces neon green / black robot palette with softer mint and deep navy colors.
- `colors.xml`, `bg_root_gradient.xml`, `bg_glass_card.xml`, `bg_neon_button.xml`: updates the legacy View-based dashboard and terminal palette to the same restrained dark-glass visual direction.

## Functionality preservation
No changes were made to `MainActivity`, `AppRepository`, `NexusPagerAdapter`, `ShellEngine`, `CommandRegistry`, app launch intents, launcher-default handling, permissions, services, Room database, or command implementations. The existing settings quick action still opens Android Settings; the new appearance controls are separate controls inside the Nexus drawer.

## Notes
Android XML backgrounds use translucent fills and subtle strokes. True real-time backdrop blur is not added because it would require additional rendering cost and broader API/device validation; the glass effect is produced with layered translucent gradients and highlights.
