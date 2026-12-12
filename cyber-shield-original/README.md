# CYBER-SHIELD

Current Android app version: 1.5.0 (versionCode 6).

A compact Android security utility with one primary action: **SCAM MY DEVICE**.

## Current features
- Single-action device check combining Android-visible installed-app permission review, Android version/security patch/secure-lock posture, and active network/VPN transport status.
- Local Scam History containing recent user-initiated checks and newly installed app events.
- Post-install package event review: records a newly installed app and selected high-sensitivity permission requests in local history. This is post-install visibility, not install blocking.
- User-selected APK inspection: package/version metadata, requested permissions, debug flag, SHA-256 file hash, and signing-certificate SHA-256 fingerprint when Android can read it.
- Offline URL and QR-content warning checks for malformed addresses, insecure HTTP, suspicious wording, deceptive user-info, raw IP hosts, URL shorteners, local-only hosts, deep subdomains and unusual ports.
- Shareable text report and in-app privacy/data explanation.
- No payment or subscription flow.

## Important security limits
- This is not yet a full antivirus product. It has no verified malware signature engine, no maintained live threat feed, and no guaranteed malware detection.
- Newly installed apps are recorded after Android reports installation; the app cannot stop an install before it happens.
- Android package visibility limits which installed apps can be inspected. The scanner does not access other apps' private data.
- APK inspection is static metadata/hash/signing information, not a malware verdict.
- Files must be explicitly selected by the user through Android's document picker. This build does not silently scan every file on storage.
- No system-wide adult-content blocking in Chrome or other browsers is implemented in this build. Such filtering requires an explicitly consented VPN and a maintained adult-domain blocklist; this release must not claim to block pages.
- URL checks are offline heuristics. No warning does not mean a website is safe.
- Network status is not a Wi-Fi/router security audit.
- Android restricts cross-app inspection and background execution.

## Privacy
The current implementation does not request Internet access and does not upload files, QR contents, URLs or scan results. Scan history is stored locally in app-private preferences. Camera access is used only for user-initiated QR scanning. The package-install receiver records package name/permission review information locally after an installation event.

## Build and tests
- Android Gradle Plugin 8.10.1
- JDK 17
- Compile SDK 36 / Target SDK 36
- Minimum SDK 23
- Build command: gradle testDebugUnitTest assembleDebug
- CI workflow: .github/workflows/cyber-shield-original-qa.yml

Payment and subscription features are intentionally excluded from this project at this stage.
