# Changelog

All notable changes to **Veyra** (**VeyraNG**) are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project
uses semantic-style versioning starting from `0.1`.

## [0.2.2] - 2026-12-08

### Added
- **Multi-country flag pins on the 3D globe**: All available server countries now appear on
  radial flagpoles across the globe (`GlobeMarkerLayout`, `GlobeCanvas`, `HomeViewModel`), with
  deterministic anti-overlap fanning, depth sorting, and tap-to-select country support.
- **Crisp vector country flags (`FlagRenderer` & `CountryFlag`)**: Replaced emoji-only flag
  badges with sharp 3:2 official-color vector flags cached as bitmaps for 60 FPS globe drawing
  and compact server cards.
- **Automatic latency ping on entering Servers**: Entering the **Servers** screen automatically
  measures all testable servers with smart cooldown and untested-server detection
  (`ServerAutoPingPolicy`, `ServersViewModel`), showing compact inline spinners without layout jumps.
- New unit test suites `ServerAutoPingPolicyTest` and `GlobeMarkerLayoutTest`, plus expanded
  `CountryResolverTest` coverage (`BE 1`, `IT 2`, `AT 01`, `NO 3`, `stripLeadingFlagEmoji`).

### Changed
- **Compact Servers UI (`ServersScreen`)**: Replaced verbose per-country group headers with a
  unified `Your servers` / `سرورهای شما` list, tighter 9 dp spacing, single-line rows, and inset
  pressed styling with blue checkmark indicators for the selected item.
- Improved `CountryResolver` accuracy for numbered ambiguous ISO tokens and leading flag emoji
  stripping.

## [0.2.1] - 2026-12-07

### Fixed
- **Live server switching while VPN is active**: Selecting a different server or switching to
  **Auto-select** while connected or connecting now tears down the active Xray core/TUN session
  cleanly and reconnects to the newly selected server immediately without needing a manual
  disconnect/reconnect cycle (`ServerSwitchPolicy`, `ServersViewModel`, `VpnControllerImpl`,
  `VeyraVpnService`, `HomeScreen`).

### Added
- Unit test suite `ServerSwitchPolicyTest` covering live switching across `CONNECTED`,
  `CONNECTING`, `DISCONNECTED`, `DISCONNECTING`, and `ERROR` states, `Auto-select` transitions,
  and unsupported server guards.

## [0.2] - 2026-12-07

### Fixed
- **Quick Settings Tile long-press (`QS_TILE_PREFERENCES`)**: Long-pressing the Veyra Quick
  Settings tile in Android's notification shade now opens **Veyra Home** instead of Android's
  App Info screen (`AndroidManifest.xml`, `MainActivity`, `VeyraApp`, `MainShell`). Single-tap
  VPN toggle behavior on Android 7–16 remains unchanged.
- **Country detection & flag display (`CountryResolver`)**: Replaced the limited 40-country
  substring matcher with a pure, offline, 4-tier `CountryResolver`:
  1. Regional-indicator flag emojis in server names/remarks (including UK subdivision tags).
  2. Two-letter ISO 3166-1 alpha-2 tokens with false-positive guards for common words, VPN
     acronyms (`WS`, `SS`, `CF`, `AS...`), and storage/latency units (`100 GB`, `45 ms`).
  3. English, native, and Persian country names, aliases/abbreviations (`Deutschland`, `Holland`,
     `UAE`, `UK`, `امارات`, `آلمان`, `انگلیس`), and major VPN datacenter cities with
     script-aware word boundaries.
  4. Safe unknown fallback (`ZZ`) rendered with a neutral globe icon instead of a wrong flag.
- **Full ISO 3166-1 coverage & 3D globe focus**: Added all 249 official ISO 3166-1 alpha-2
  countries (`IsoCountries`) with English/Persian display names and center coordinates so flags
  and 3D globe pins/focus work across all countries, including the Southern Hemisphere.
- **Existing stored server recovery**: Previously saved `"ZZ"` server entries resolve their
  country code dynamically for display, search, grouping, and 3D globe focus.
- **Center power dial VPN consent**: `MainShell`'s center power button now checks
  `VpnService.prepare` via `VpnTogglePolicy` before connecting, matching the Home status card.
- **Reconnect after error**: Selecting another server after a failed connection now connects to
  and displays the newly selected server (`HomeConnectionPolicy`).
- **Manual server search**: Search filtering in `ServersViewModel` now applies to manual servers
  alongside subscription groups (`ServerSearchFilter`).
- **Quick Settings tile disconnected subtitle**: Shows localized `"Not connected"` /
  `"متصل نیستید"` when disconnected with servers configured instead of `"Add a server"`.

### Added
- Unit test suites for `CountryResolver` (`CountryResolverTest`), Quick Settings preference
  intent routing (`TileStateMapperTest`), `VpnTogglePolicy`, `HomeConnectionPolicy`, and
  `ServerSearchFilter`.
- Persian documentation in [README.fa.md](README.fa.md) linked from [README.md](README.md).
- GitHub Actions CI workflow (`.github/workflows/android-ci.yml`) running `testDebugUnitTest`,
  `lintDebug`, and `assembleDebug` on JDK 21 with Gradle caching.
- Project [CHANGELOG.md](CHANGELOG.md) and [SECURITY.md](SECURITY.md).

### Changed
- Cleaned up [README.md](README.md) by replacing local machine paths with placeholders,
  updating the project layout, removing the duplicate TUIC bullet, and clarifying the
  `Veyra` (app) vs `VeyraNG` (repository) naming.
- Removed the obsolete `settings_device_bound` activation banner from `SettingsScreen`.
- Replaced local machine paths in `scripts/` and [docs/RELEASE.md](docs/RELEASE.md) with
  environment variables and placeholders.
- Purged legacy unlinked screenshots (`before/`, `after-fa/`, `after-light/`) and replaced
  `docs/screenshots/after/03-servers.png` with a sanitized demo screenshot.

## [0.1] - 2026-11-30

### Added
- Initial public release of **Veyra** for Android (minSdk 24, targetSdk 36):
  - Real `VpnService` backed by vendored `AndroidLibXrayLite v26.11.26` (Xray-core).
  - Support for VLESS (TLS, Reality, Vision), VMess, Trojan, Shadowsocks, Hysteria2, SOCKS,
    HTTP proxy, and WireGuard configurations (subscription import + manual add/edit forms).
  - Light & Dark neumorphic UI with 60 FPS interactive dotted 3D globe, Services quota
    dashboard, and English / Persian (`فارسی`, RTL + Persian digits) localization.
  - Per-app split tunneling, custom DNS resolvers, IPv6 routing, LAN bypass, auto-connect,
    Always-on VPN support, Quick Settings tile, network-handover core reload, and connect
    watchdog.
  - Privacy guarantees: zero analytics/tracking SDKs, HTTPS-only subscription fetching, in-memory
    and redacted error logging, and backup exclusion (`allowBackup=false`).
