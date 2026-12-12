# CYBER-SHIELD

Current Android app version: 1.4.0 (versionCode 5).

An original Android security utility focused on clear, on-device checks. This project is intentionally not presented as a full antivirus product.

## Current features
- Launcher-visible installed-app permission review, showing selected sensitive permissions requested and currently granted.
- APK file inspection: package/version metadata, requested permissions, debug flag, SHA-256 file hash, and signing-certificate SHA-256 fingerprint when Android can read it.
- APK inspection has a 250 MB input limit to protect device storage.
- Offline URL and QR-content warning checks for malformed addresses, insecure HTTP, suspicious wording, deceptive user-info, raw IP hosts, URL shorteners, local-only hosts, deep subdomains and unusual ports.
- Basic active-network and VPN transport status using Android connectivity APIs.
- Device posture check for secure screen lock and Android security patch date.
- Local recent-check history with clear-history action.
- Shareable text report and an in-app privacy/data explanation.

## Important security limits
- This app does not currently include a malware signature engine, cloud reputation feed, automatic threat database updates, VPN, background monitoring, or real-time blocking.
- App inventory is limited to apps Android exposes through launcher-intent package visibility. It is not a complete installed-package inventory.
- Permission indicators are review prompts, not proof of malicious behavior.
- APK metadata, hashes and signer fingerprints do not prove that a file is safe or that its signer is trustworthy.
- URL checks are offline heuristics. No warning does not mean a website is safe.
- Network status is not a Wi-Fi/router security audit.
- Android restricts cross-app inspection and several security signals for ordinary apps.

## Privacy
The current implementation does not request Internet access and does not upload files, QR contents, URLs, scan results, contacts, messages or location. Scan history is stored locally in app-private preferences. Camera access is used only for user-initiated QR scanning.

## Build and tests
- Android Gradle Plugin 8.10.1
- JDK 17
- Compile SDK 36 / Target SDK 36
- Minimum SDK 23
- Build command: gradle testDebugUnitTest assembleDebug
- CI workflow: .github/workflows/cyber-shield-original-qa.yml

Payment and subscription features are intentionally excluded from this project at this stage.
