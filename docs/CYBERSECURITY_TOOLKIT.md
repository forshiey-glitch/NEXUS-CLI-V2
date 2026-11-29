# NEXUS-CLI Cybersecurity Toolkit — Professional Modules

## Overview

The toolkit adds five modular commands to the existing `nexus-net`, `nexus-diag`, and `nexus-sec` features. It is designed for defensive inventory, passive inspection, local configuration review, and offline analysis. Use it only on devices, networks, and websites that you own or are explicitly authorized to assess.

## Commands

### NEXUS-SCANNER

- `nexus-scan help`
- `nexus-scan discover <private-CIDR>` — host reachability checks for one RFC1918 IPv4 subnet, restricted to `/24` through `/30` (maximum 254 host addresses). It does not scan public address space. ICMP filtering and Android/network restrictions can cause false negatives.
- `nexus-scan ports <private-IPv4>` — checks a fixed list of seven common TCP ports on one RFC1918 IPv4 target: 22, 53, 80, 443, 445, 8080, 8443. It does not identify software versions or exploit services.

### NEXUS-ANALYZER

- `nexus-analyze traffic` — reads Android `TrafficStats` cumulative byte counters. These are device-level counters, not packet contents or per-app attribution.
- `nexus-analyze pcap <filename>` — parses a classic Ethernet PCAP file offline and reports packet counts for IPv4/TCP/UDP/ICMP. The parser does not print packet payloads, credentials, or application content. PCAP-NG and non-Ethernet link types are not supported. Input must be placed in the app-private `files/nexus-pcap/` directory and is limited to 64 MiB / 2 million packets.

Android does not expose unrestricted packet capture to ordinary apps. This release deliberately does not add a VPN-based packet interception service or root requirement. Live capture can be considered separately with explicit user consent and a clear Android `VpnService` disclosure.

### NEXUS-WEB

- `nexus-web inspect <http(s)-url>` — makes one bounded GET request with a small Range hint and no credentials. Redirects are not followed. Reports HTTP status, redirect location, selected security headers, server header disclosure, and presence of Secure/HttpOnly/SameSite cookie attributes. Uses the existing OkHttp dependency with 5-second connect/read timeouts. This is passive inspection, not crawling, fuzzing, authentication testing, or a full web application assessment.

### NEXUS-AUDITOR

- `nexus-audit local` — checks selected local application manifest flags: debuggable, backup allowed, and cleartext traffic setting.
- `nexus-audit url <http(s)-url>` — combines passive web inspection with a simple heuristic review score.

Scores are indicators for prioritizing manual review. They are not CVSS, not a vulnerability verdict, and not evidence of exploitability.

### NEXUS-REPORT

- `nexus-report list`
- `nexus-report latest`
- `nexus-report show <id>`
- `nexus-report export <id> [txt|json]`

Each successful scanner, analyzer, web, and auditor operation stores TXT and JSON reports in the app-private `files/nexus-reports/` directory. Reports are not uploaded. The export command prints the internal file path; it does not grant external storage access or share the file.

## Architecture

- `NexusCyberCommand` is a small facade that dispatches module commands.
- Each module is isolated in its own package under `com.nexus.cli.nexusnet`.
- `ShellEngine` routes the five command names and runs the work on `Dispatchers.IO`.
- `NexusReportStore` owns local report serialization and retrieval.
- Existing OkHttp 4.12.0 is reused; no new Gradle dependency or Android permission is introduced.

## Security and operational limits

- Active network checks accept RFC1918 IPv4 addresses only and use fixed targets/port lists.
- No brute force, password cracking, exploit execution, stealth, persistence, credential collection, or public-range scanning is included.
- Network timeouts and small scan bounds are applied to limit resource use.
- A port reported as open is not automatically vulnerable. A host that does not respond may still be online if ICMP is filtered.
- The tool should be run only within an approved scope.

## Build and verification

Open the project in Android Studio, run Gradle Sync, then run the app's unit tests and assemble a debug APK. This source bundle was structurally reviewed and Kotlin modules were checked for syntax where possible; a complete Android Gradle build still needs to be run in an Android SDK environment.
