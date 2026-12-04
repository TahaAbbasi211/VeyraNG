# Security Policy

## Supported Versions

Security fixes are applied to the `main` branch and the latest tagged release:

| Version | Supported |
| --- | --- |
| `main` (unreleased) | Yes |
| `v0.1` | Yes |

## Reporting a Vulnerability

**Please do not report security vulnerabilities, private subscription URLs, or server credentials
in public GitHub Issues or Pull Requests.**

If you discover a security or privacy vulnerability in Veyra (`VeyraNG`), please report it
privately through GitHub Security Advisories:

- **GitHub Private Vulnerability Reporting:**
  <https://github.com/TahaAbbasi211/VeyraNG/security/advisories/new>

When submitting a report, please include:

- A clear description of the issue and its security/privacy impact
- Steps to reproduce (using redacted or dummy data — **never** include real UUIDs, passwords,
  WireGuard keys, or live subscription URLs)
- Affected Android version(s), device model (if relevant), and app build/commit hash
- Any suggested fix or mitigation if available

You can expect an initial acknowledgment within **7 days** and status updates as the report is
triaged and patched.

## Privacy & Security Architecture

Veyra is designed with strict local-only data handling:

- **No telemetry or tracking:** No analytics, crash-reporting, or advertising SDKs are included.
- **No secret logging:** Subscription URLs, share links, UUIDs, passwords, and private keys are
  redacted by `SecretRedactor` before reaching logcat or the app-private error file.
- **HTTPS-only subscriptions:** Cleartext HTTP subscriptions and HTTPS→HTTP redirects are
  blocked at both `SubscriptionFetcher` and Android `network_security_config.xml`.
- **Offline country resolution:** Server country detection and 3D globe coordinates run 100%
  locally via `CountryResolver` with zero third-party GeoIP network calls.
- **Backup exclusion:** `android:allowBackup="false"`, `data_extraction_rules.xml`, and
  `backup_rules_legacy.xml` exclude app-private subscription and server storage from Android
  backups and device transfers.

> **Threat model reminder:** Veyra is a VPN client, not a multi-hop anonymity network. Your VPN
> server provider can still observe your connection metadata and exit traffic destinations. This
> codebase has not undergone an independent third-party security audit.
