# CYBER-SHIELD

Current Android app version: 1.7.0 (versionCode 8).

One main action: **SCAM MY DEVICE**.

## Features in this build
- Single primary scan action combining Android-visible app permission review, Android version/security patch/secure screen-lock posture, and network/VPN transport status.
- Local Scam History for recent scans and newly installed app events.
- Post-install package event review and optional notification alert (requires notification permission on Android 13+). This is after installation; it does not block the install.
- User-selected APK analysis: package/version metadata, requested permissions, debug flag, SHA-256 file hash and signing-certificate SHA-256 fingerprint when Android exposes it.
- User-selected general file check: filename pattern, double-extension warning, file header classification, size and SHA-256.
- Optional folder watch: owner selects a folder (for example Downloads) through Android's folder picker; WorkManager periodically reviews up to 3,000 files per run and alerts on suspicious executable names, double extensions or executable headers. Android may delay background runs; this is not instant full-device monitoring.
- Offline URL and QR destination heuristics.
- Shareable latest scan report.
- Optional user-consented DNS filtering VPN using CleanBrowsing Family Filter DNS. The provider states that Family Filter blocks adult/explicit domains and malicious/phishing domains, as well as some proxy/VPN domains and mixed-content sites. See https://cleanbrowsing.org/filters.
- Install alert and VPN state notifications.
- No payment/subscription flow.

## Important limitations
- This is not yet a full antivirus: no verified on-device malware signature engine, no continuously updated threat database, no quarantine, and no guaranteed malware detection.
- App permission requests are review signals, not proof of malware.
- The app declares QUERY_ALL_PACKAGES for its core device-security inventory. Android and Google Play policy still govern visibility and Play distribution approval. Other apps' private storage cannot be read.
- Package-added events occur after an app is installed; this receiver cannot stop installation before it happens.
- APK/file checks are static heuristics, not a malware verdict.
- Android does not expose a universal event for every file downloaded by every browser. The owner must select a folder for periodic review or choose individual files. The periodic folder worker may be deferred by Android battery/background policies.
- DNS filtering is not perfect. Browser Secure DNS/DoH, another VPN, direct-IP connections, encrypted application resolvers, unsupported DNS traffic or network restrictions may bypass or interfere with filtering. It blocks DNS resolution rather than forcing every page to navigate backward.
- When enabled, DNS queries are sent to CleanBrowsing Family Filter (185.228.168.168 / 185.228.169.168); the provider processes those queries to apply filtering. User must approve Android VPN permission. The VPN notification remains visible while active.
- Network status is not a router/security audit. URL checks are offline heuristics.
- No iOS build, cloud reputation service or production Play Store signing.

## Privacy
The app does not upload selected files, APK contents, scan history or reports. The optional DNS filter necessarily sends domain lookup requests to the selected DNS filtering provider. Camera access is used only for user-initiated QR scanning. App-install event history is stored locally. No account or payment is used.

## Build
- JDK 17
- Android Gradle Plugin 8.10.1
- Compile SDK 36 / Target SDK 36 / Minimum SDK 23
- Build: `gradle testDebugUnitTest assembleDebug --no-daemon`
- QA workflow: `.github/workflows/cyber-shield-original-qa.yml`

Payment/subscription is intentionally excluded.
