# CYBER-SHIELD

**Android app version: 2.0.0 (versionCode 12)**

A lightweight phone-safety dashboard with user-visible live monitoring and automatic activity history.

## What's included

- **Live Protection foreground service:** after the user grants notification permission, CYBER-SHIELD runs a persistent Android foreground service and checks Android-visible sensitive app-permission grants and network state. The service restarts after a normal reboot when the user has left protection enabled. Android may stop or defer background work because of battery, vendor, or system restrictions.
- **Automatic security history:** new app installs, detected sensitive permission-grant changes, network changes, supported link decisions and selected-folder APK findings are recorded locally. Notifications are sent for supported review-worthy events.
- **Phishing Shield:** CYBER-SHIELD can be selected as Android's default HTTP/HTTPS link handler. It checks incoming supported links before forwarding them to a browser. The offline analyzer checks suspicious URL patterns; it does not have a live reputation feed in this build.
- **QR link protection:** supported QR scanner apps that hand HTTP/HTTPS destinations to Android's link handler are reviewed before the browser opens. QR scanners that open links inside their own embedded webview, display QR text directly, or use custom schemes cannot be intercepted by this app.
- **Wi-Fi radar (basic):** monitors Android-reported connection changes and warns when Android reports a captive Wi-Fi sign-in portal. Android does not expose Wi-Fi password or encryption details to ordinary apps on many devices; this is not a router audit.
- **One-tap device scan:** checks installed-app permission metadata, Android security posture and network state exposed by the OS.
- **Optional selected-folder APK review:** the owner chooses a folder through Android's Storage Access Framework; WorkManager periodically checks up to 3,000 files per run for disguised executable names and suspicious file headers.
- **Optional adult-domain filtering:** Android Private DNS setup is user-controlled. Filtering can be bypassed by encrypted DNS, another VPN, direct-IP access and app-specific resolvers.
- **Shareable local report and activity history.**

## Important Android boundaries

CYBER-SHIELD is not a full-device antivirus and cannot silently control every other app.

- Android does not provide ordinary apps with a universal API to inspect every app's private storage, protected system partitions, internal browser/webview URLs, every QR scan, or every image being viewed.
- It cannot force-close an image, video, or page inside an unrelated app. It can block a supported link before handing it to a browser, or show an alert where Android exposes the event.
- A newly installed package event is delivered after installation; this receiver cannot stop installation before it happens.
- Permission monitoring is periodic and depends on package visibility and metadata exposed by Android. A permission request is a review signal, not proof of malware.
- The URL analyzer uses offline heuristics only. A URL with no warning is not guaranteed safe. There is no Google Safe Browsing, commercial threat-intelligence subscription, or live malware-signature engine connected in this version.
- The Wi-Fi monitor detects connection/captive-portal signals only; it cannot certify a hotspot or router as secure.
- Notification permission is required for alerts on Android 13+. The persistent foreground-service notification remains visible while live protection is active.
- Android 14+ requires the declared special-use foreground service capability. App-store distribution may require additional policy review and a clear justification for continuous monitoring.

## Privacy

Scan history and permission snapshots are stored locally. The service reads package metadata and network capabilities exposed by Android. The optional Private DNS filter sends DNS queries to the selected DNS provider. CYBER-SHIELD does not upload selected APK/file contents or scan history in this build.

## Build

- JDK 17
- Android Gradle Plugin 8.10.1
- Compile SDK 36 / Target SDK 36 / Minimum SDK 23
- Build: `gradle testDebugUnitTest assembleDebug --no-daemon`
- QA workflow: `.github/workflows/cyber-shield-original-qa.yml`

Payment/subscription is intentionally excluded.
