# CYBER-SHIELD Privacy Notice (Android MVP)

Version 1.3.0

## Data processed
The current Android build performs selected checks locally on the device:
- Reads the permission declarations of launchable installed apps exposed by Android.
- Reads metadata and requested permissions from an APK file only after the user selects that file.
- Parses a URL or QR destination locally for basic warning patterns.
- Reads basic network transport and device security-patch / screen-lock status.

## Data sharing and collection
This build does not upload scan results, selected APK files, QR contents, URLs, contacts, messages, location, or device identifiers to a CYBER-SHIELD server. It has no account, analytics, advertising SDK, cloud reputation API, or payment flow.

Scan history is stored in the app's private local preferences. Android app data is removed when the user uninstalls the app or clears its storage.

## Permissions
Camera permission is requested only for the user-initiated QR scanner. No location, SMS, contacts, call-log, microphone, or storage-wide permission is requested by CYBER-SHIELD.

## Important security limitations
This MVP is not a full antivirus product. It does not perform real-time malware blocking, cloud reputation checks, signature updates, VPN filtering, boot integrity checks, or guaranteed malware detection. A requested app permission is not proof of malicious behavior. A URL with no warning patterns is not proven safe.

## Contact
Before public release, the publisher must add a monitored support email and publish this notice at a permanent public HTTPS URL. Do not publish with placeholder contact details.
