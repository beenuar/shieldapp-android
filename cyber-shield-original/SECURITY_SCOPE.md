# CYBER-SHIELD Android security scope

## Implemented in version 1.5.0
- Single primary **SCAM MY DEVICE** action.
- Combined device check: launcher-visible app permission review, Android version, security patch, secure screen lock, and network/VPN transport status.
- Local Scam History for recent scans and post-install app events.
- Receiver for Android package-added events, recording selected permission review signals after an app is installed.
- User-selected APK metadata inspection, requested permission summary, debug flag indicator, SHA-256 hash and signer certificate fingerprint where exposed by Android.
- Offline URL and QR destination pattern checks.
- Shareable text report and in-app privacy disclosure.
- No payment/subscription SDK.

## Not implemented / cannot be claimed
- Verified full malware signature scanning or guaranteed malware detection.
- Blocking/quarantining an app before it installs.
- Continuous inspection of all files or other apps' private storage.
- System-wide Chrome/other-browser adult-content blocking.
- VPN-based DNS/content filtering or a maintained adult-domain blocklist.
- Cloud threat-intelligence / URL reputation service.
- Guaranteed phishing / malware detection.
- Root, verified-boot, firmware integrity or full network encryption audit.
- iOS app.
- Production release signing, Play Store review, or physical-device QA.

## Android platform boundaries
An ordinary Android app runs in an application sandbox. It cannot freely read other apps' private files or continuously inspect their internal data. Package visibility, background execution, VPN activation and browser filtering are constrained by Android and require appropriate user consent. A post-install package event can be logged, but it does not prevent installation. A global adult-content filter would require a separately implemented, user-enabled VPN service and a maintained domain policy; this release does not include it.

## Release gate
Before public release: complete physical-device tests on supported Android versions; test QR camera permission flows, APK document-provider selection, app-settings deep links and package-install event handling; run Android lint and security review; add a production signing key held by the publisher; prepare store listing, support contact and hosted privacy notice. Do not distribute a debug-signed build as a production release.
