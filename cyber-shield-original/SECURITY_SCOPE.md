# CYBER-SHIELD Android security scope — v1.7.0

## Implemented
- One primary **SCAM MY DEVICE** action.
- Android-visible app permission review, device security posture and network/VPN transport status.
- Local Scam History with recent scan records and newly installed app events.
- Post-install package-added receiver and optional notification alert.
- User-selected APK static inspection (package metadata, requested permissions, debug flag, SHA-256, signer certificate fingerprint where available).
- User-selected general file check (filename/double-extension heuristics, file signature/header, size, SHA-256).
- Optional owner-selected folder watcher using WorkManager periodic checks (minimum interval 15 minutes; Android may defer execution; bounded to 3,000 files per run).
- Offline URL and QR destination checks.
- Shareable report.
- Optional user-consented DNS VPN using CleanBrowsing Family Filter resolver IPs. DNS lookups are routed to 185.228.168.168 and 185.228.169.168. User-visible ongoing VPN notification.
- No payment/subscription.

## Not implemented / cannot be claimed
- Verified malware signature engine, cloud reputation API, automatic threat DB updates, quarantine, or guaranteed detection.
- Pre-install APK interception or blocking. Package-added receiver is post-install.
- Access to other apps' private data. QUERY_ALL_PACKAGES is declared for the core security use case, but Android and Google Play policy still govern package visibility and distribution approval.
- Automatic inspection of every browser download or all storage. Only the folder explicitly granted by the owner is periodically reviewed.
- Guaranteed adult-content blocking across all browsers. DoH/Secure DNS, other VPNs, direct IP and encrypted resolver paths can bypass DNS filters.
- Page-level content inspection or automatic browser back-navigation.
- Full network/router audit, iOS app or production release signing.

## Privacy and consent
The optional DNS VPN is off until the user taps Enable and approves Android's VPN consent dialog. When enabled, DNS queries go to CleanBrowsing Family Filter. The service does not proxy normal web traffic. User-selected files are processed locally; reports and history are stored locally. The VPN's external DNS provider processes requested domain lookups.

## Release gate
Run CI unit tests, emulator smoke tests and physical-device checks for install notifications, document picker/APK parsing, VPN consent, DNS packet forwarding, app restart and VPN disable. Test DoH bypass and network switching. Obtain production signing credentials through a secure process, never chat passwords. Review Google Play VPN and foreground-service policy before publishing.
