# NEXUS-CLI Cybersecurity Toolkit — Change Log

## Added in this update

### New source file
- `app/src/main/java/nexusnet/NexusSecurityCommand.kt`
  - `nexus-sec headers <url>`: inspect common HTTP security headers.
  - `nexus-sec tls <host> [port]`: inspect negotiated TLS protocol, cipher suite, and X.509 certificate; hostname verification is enabled.
  - `nexus-sec sha256 <text>`: calculate a SHA-256 digest of text input.
  - `nexus-sec subnet <IPv4>/<prefix>`: calculate IPv4 subnet information locally.

### New test file
- `app/src/test/java/com/nexus/cli/nexusnet/NexusSecurityCommandTest.kt`
  - Tests `/24` subnet calculations, a known SHA-256 vector, and invalid subnet rejection.

### Existing files modified
- `app/src/main/java/com/nexus/cli/ShellEngine.kt`: registers `nexus-sec` and includes it in terminal help.
- `README.md`: documents the new toolkit and commands.
- `docs/NETWORK_SECURITY.md`: documents behavior, limitations, and examples.

### Existing files preserved
- `NexusNetCommand.kt`, Wi-Fi scanner/connector/service/database files, `NexusDiagCommand.kt`, terminal engine architecture, Android manifest, and Gradle dependencies were not replaced.

## Safety and scope

The added module performs bounded, observational checks only. It does not implement credential attacks, brute force, exploit delivery, stealth, persistence, or network-wide scanning. Network checks should only target systems for which the operator has authorization.

---

# NEXUS-CLI Toolkit Changelog

## Professional Cybersecurity Modules — 2026-11-29

### Added
- `scanner/NexusScanner.kt`: bounded private IPv4 host discovery (`/24`–`/30`) and fixed seven-port TCP check for one private IPv4 host.
- `analyzer/NexusAnalyzer.kt`: Android traffic counters and offline classic Ethernet PCAP packet-count parser.
- `web/NexusWebInspector.kt`: passive HTTP response inspection using the project's existing OkHttp dependency.
- `auditor/NexusAuditor.kt`: selected local app configuration checks and heuristic URL review.
- `report/NexusReportStore.kt`: local TXT/JSON report persistence, listing, viewing, and export-path lookup.
- `NexusCyberCommand.kt`: facade for the five new modules.
- `NexusScannerScopeTest.kt`: unit tests for private IPv4 and subnet scope restrictions.
- `docs/CYBERSECURITY_TOOLKIT.md`: module reference, architecture, limitations, and usage.

### Updated
- `app/src/main/java/com/nexus/cli/ShellEngine.kt`: routes `nexus-scan`, `nexus-analyze`, `nexus-web`, `nexus-audit`, and `nexus-report`; executes the modules on `Dispatchers.IO`; extends terminal help.
- `README.md`: adds quick-start command reference and points to the detailed toolkit documentation.

### Preserved
- Existing `nexus-net`, `nexus-diag`, `nexus-sec`, Wi-Fi database/service, UI, manifest, and Gradle dependencies are retained.
- No existing source file was deleted.
- No new Android permission or Gradle dependency was added.

### Notes
- The scanner is restricted to RFC1918 IPv4 and small subnet scopes.
- The analyzer does not implement live packet interception. It uses OS traffic counters and offline PCAP parsing; Android live capture requires a separate consent-driven `VpnService` design.
- Full Android Gradle build verification requires Android SDK/Gradle dependencies and must be completed in Android Studio.

## 2026-11-29 — UI Refresh
- Reworked the Nexus drawer into a modern dark-glass command-center layout.
- Added persistent accent presets (indigo, mint, amber, rose, sage) and a glassmorphism on/off setting.
- Softened the legacy View-based app palette, card surfaces, and root background to remove the high-saturation neon look.
- Preserved app-launching, launcher handling, terminal, command routing, and existing service/database behavior; no app-opening code was changed.
- Added `docs/UI_REDESIGN.md` describing appearance preferences and scope.
