# CYBER-SHIELD Android security scope

## Implemented in version 1.3.0
- Local audit of selected sensitive permissions requested by visible launchable apps.
- Display of currently granted selected permissions where Android exposes the flag.
- Shortcut to the Android app-permissions page for each flagged app.
- User-selected APK metadata inspection, requested permission summary, debug flag indicator and SHA-256 hash.
- Offline URL and QR destination pattern checks.
- Basic Wi-Fi / mobile / VPN transport visibility.
- Android version, security patch date and secure-screen-lock posture checks.
- Local scan history and shareable text report.
- In-app privacy disclosure.
- No INTERNET permission, no analytics, no ads, no payment SDK.

## Not implemented / cannot be claimed
- Malware signature scanning or YARA engine.
- Real-time file-system monitoring or blocking other apps.
- Cloud threat-intelligence / URL reputation service.
- Automatic threat database updates.
- VPN-based web filtering.
- Guaranteed phishing / malware detection.
- Root, verified-boot, firmware integrity or full network encryption audit.
- iOS app.
- Production release signing, Play Store review, or physical-device QA.

## Android platform boundaries
An ordinary Android app runs in an application sandbox. It cannot freely read other apps' private files or continuously inspect their internal data. Android also restricts installed-package visibility and background execution. Any future real-time or cloud service must be designed around these platform rules and must disclose data handling.

## Release gate
Before public release: complete physical-device tests on supported Android versions; test QR camera permission flows, APK document-provider selection, app-settings deep links, and app visibility; run Android lint and security review; add a production signing key held by the publisher; prepare store listing, support contact, and hosted privacy notice. Do not distribute a debug-signed build as a production release.
