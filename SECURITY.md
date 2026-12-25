# Security Policy

## Supported Versions
Only the latest tagged release on [`MasterTeniment/otg-flasher-v4`](https://github.com/MasterTeniment/otg-flasher-v4/releases) receives security fixes and updates.

## Reporting a Vulnerability
Please report security issues privately by opening a **GitHub Security Advisory** (preferred) in the repository's **Security** tab, or via GitHub Issues only for non-sensitive bugs. Do **not** include private keys, device serials/IMEIs, or personal customer data in public reports.

We aim to acknowledge valid security reports within **72 hours**.

## Release Signing & Immutability
- Official public release APKs published from `v*` tags must be signed with the developer's permanent production release keystore (verified via SHA-256 certificate digest in the Release Notes).
- Tagged releases are treated as **immutable** — updates are published under a new `versionName` and `versionCode` rather than overwriting an existing tag.
- Core USB flashing, PIT inspection, ADB, and Fastboot operations run locally over USB OTG. Optional update checks and driver-manifest refreshes use HTTPS and are opt-in (`autoCheckUpdates` defaults to `false`).

## Driver Manifest & User Firmware Responsibility
- Remote driver core definitions (`driver-cores.json`) are declarative JSON only (no executable code) and are strictly validated for `schemaVersion`, USB VID/PID range (`0x0001`–`0xFFFF`), duplicate conflicts, and approved HTTPS package hosts.
- Always verify firmware checksums (`MD5` / `SHA-256`) and device model/binary compatibility before flashing. Flashing firmware carries inherent risk of data loss or bricking.
