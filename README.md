# Veyra VPN

[English](README.md) · [فارسی (Persian)](README.fa.md) · [Changelog](CHANGELOG.md) · [Security](SECURITY.md)

**Veyra** (GitHub repository: **VeyraNG**) is an Android VPN client for V2Ray/Xray subscriptions
built for a private community. Kotlin + Jetpack Compose + Material 3, a real Android
`VpnService`, and a vendored Xray-core engine (AndroidLibXrayLite). No analytics, no
advertising, no tracking SDKs.

> **Naming note:** The Android application is branded **Veyra** (configured in
> `brand.properties`), while this GitHub repository is named **VeyraNG**.

## Download (`v0.2.1`)

Download the latest signed APK from **[GitHub Releases](https://github.com/TahaAbbasi211/VeyraNG/releases/latest)**:

- **`Veyra-v0.2.1-arm64-v8a.apk`** — recommended for most modern Android phones (64-bit ARM)
- **`Veyra-v0.2.1-armeabi-v7a.apk`** — older 32-bit ARM devices
- **`Veyra-v0.2.1-x86_64.apk`** / **`Veyra-v0.2.1-x86.apk`** — emulators and x86 tablets


## Screenshots

| Home (Disconnected) | Home (Connected) | Servers | Services | Settings |
| :---: | :---: | :---: | :---: | :---: |
| ![Home Disconnected](docs/screenshots/after/01-home-disconnected.png) | ![Home Connected](docs/screenshots/after/02-home-connected.png) | ![Servers](docs/screenshots/after/03-servers.png) | ![Services](docs/screenshots/after/04-services.png) | ![Settings](docs/screenshots/after/05-settings.png) |

> **Status:** the engine path (subscription → parse → persist → TUN → Xray → connect /
> disconnect), latency testing, per-app proxy, custom DNS, IPv6 routing, LAN bypass,
> auto-connect and system Always-on support are real and wired to the service. The old
> activation screen was removed — the app opens straight to Home (it can be re-added later
> once a real owner backend exists). Connection behavior on
> real networks must be verified with a real device and your own subscription — a green build
> alone does not prove connectivity. No subscription URL, server credential or private key is
> bundled in this repository.

## What Veyra does

- **Light neumorphic UI & 3D spinning dotted globe.** Soft-UI light theme (with an optional
  dark neumorphic theme), interactive 60 FPS spinning 3D dotted world map that focuses and
  highlights your selected server's country across all 249 ISO 3166-1 regions, offline country
  resolution (`CountryResolver`: flag emojis, ISO codes, English/Persian names and common cities),
  floating bottom dock with a center power dial, dedicated **Services** quota dashboard,
  **Quick Settings tile** in Android's notification shade (tap toggles VPN; long-press opens
  Veyra Home), and full English / Persian (`فارسی`, RTL + Persian digits) support.
- **Xray-core on Android.** The app bundles `app/libs/libv2ray.aar` (AndroidLibXrayLite
  **v26.11.26**, GNU LGPL-3.0 — byte-identical to the upstream release asset, see `NOTICE.md`)
  and starts it from a real foreground `VpnService`.
- **Subscription import.** Servers → *Subscription* accepts an `https://` URL, downloads it,
  decodes base64 or plain text and parses `vless://`, `vmess://`, `trojan://`, `ss://`
  (SIP002 and legacy) and `hysteria2://` / `hy2://` links. Cleartext HTTP is rejected at the
  fetcher, in the manifest and by the network security config.
- **Persistence.** The subscription URL, parsed servers, selected server and mode live in
  private app storage. Links are never shown in the UI or written to any log.
- **Add configurations manually** (Servers → **Add**): paste from the clipboard (auto-detects
  one link, many links, or a subscription URL), import a `.txt`/`.json` file via the system
  picker, or fill an explicit HTTP-proxy form. Manual entries live in a separate
  *Manual* group with rename/delete and are never touched by subscription refreshes.
  Supported manual schemes: `vless://`, `vmess://`, `trojan://`, `ss://`, `socks5://` /
  `socks://`, `http://` proxy links (explicit port, no path), `hysteria2://` / `hy2://`,
  `wireguard://` URIs and WireGuard `.conf` files. QR scanning is not included (the camera
  stack would add a heavy dependency). Every generated config is validated against the
  bundled Xray core by an instrumented test.
- **Real latency tests.** *Test all* opens a TCP connection per VLESS/VMess/Trojan/SS server
  (4 s timeout); Hysteria2 uses the Xray delay probe (QUIC). Nothing is hardcoded or random.
- **Real subscription usage.** The Home card and the **Services** screen show upload/download/
  total/expiry parsed from the provider's `Subscription-Userinfo` header plus the
  `Profile-Title`; when the provider sends no header the card shows an empty state instead
  of invented numbers.
- **Real connection states.** `Disconnected`, `Connecting`, `Connected`, `Disconnecting`,
  `Error` come from the service, with live traffic counters and real error text.
- **Tunnel settings that actually apply** (read fresh at every connect and network reload):
  - **Per-app proxy** — real installed apps; modes: tunnel all (default), only selected
    (whitelist), bypass selected. Veyra itself is always excluded from the tunnel.
  - **DNS resolver** — Automatic (1.1.1.1/8.8.8.8), Cloudflare, Google, AdGuard; the chosen
    resolvers are set on the TUN interface.
  - **IPv6 routing** — off by default; when on, the TUN interface gets IPv6 address, default
    route and matching DNS servers.
  - **Bypass local network** — on by default; when on, private/LAN ranges are routed to the
    direct outbound inside Xray instead of the proxy.
  - **Auto-connect** — connects on app open when a server is selected and VPN consent was
    already granted (never prompts on launch).
  - **Always-on VPN** — Veyra declares `SUPPORTS_ALWAYS_ON` and handles the system's
    null-intent restart; the in-app row opens Android's VPN settings where the feature is
    controlled. Enable it there (Settings → Network → VPN → Veyra → Always-on).

## Connection stability

- **Network changes** (Wi-Fi ⇄ cellular): a `NetworkMonitor` watches usable networks and
  reloads the core on the same TUN descriptor after a debounced handover, re-resolving server
  domains. If the reload fails, Home shows a clear Error state.
- **Connect watchdog**: a start that does not finish within 20 s becomes an Error — the UI
  cannot stay stuck in *Connecting*.
- **Revoke / kill**: if Android revokes the VPN or the service is destroyed, the UI returns to
  *Disconnected*; the core is stopped off the main thread and the TUN fd is always closed.
- **Error display**: a plain-language one-liner (localized EN/FA) above the preserved raw core
  message, plus a *Copy error* button.

## Not supported (by design — the app says so instead of pretending)

- **TUIC** — Xray-core cannot run it; TUIC links are rejected with an explicit message.
- **Shadowsocks plugins** — links with `plugin=` import but are marked unsupported and Connect
  reports the exact reason.
- **Certificate pinning (`pinSHA256`)** — such links are rejected instead of silently dropping
  the pin.
- **Port hopping (`mport`)** — only the first port of the link is used.
- **Start on boot** — removed (no receiver); use the system Always-on VPN instead, which
  covers boot restarts.
- **QUIC transport**, unknown transports — rejected with an explicit message.
- **Owner backend / remote accounts** — the activation flow was removed; the traffic/quota
  card on Home comes from the provider's `Subscription-Userinfo` response header.

Supported transports per protocol: TCP, WebSocket, gRPC, HTTP/2, HTTPUpgrade, XHTTP, mKCP;
TLS, Reality (requires `pbk`), Vision flow. Hysteria2 via Xray's `hysteria` outbound v2 with
optional Salamander obfs.

## Requirements

- Windows 10/11 (PowerShell commands below) or Linux/macOS with the Gradle wrapper.
- JDK 21 (set `JAVA_HOME` to your JDK 21 directory).
- Android SDK API 36 + Build Tools 36.1.0.
- An Android 7.0+ device (minSdk 24) for real testing.

`local.properties` points Gradle at the Android SDK and is git-ignored; create your own at the
project root:

```properties
sdk.dir=<path-to-android-sdk>   # Windows example: C\:\\Android\\Sdk
```

## Build and install (debug)

```powershell
cd <path-to-VeyraNG>
$env:JAVA_HOME = "<path-to-jdk21>"
.\gradlew.bat assembleDebug
```

Debug builds are split by ABI:

```text
app\build\outputs\apk\debug\app-arm64-v8a-debug.apk   <- most phones
app\build\outputs\apk\debug\app-armeabi-v7a-debug.apk
app\build\outputs\apk\debug\app-x86-debug.apk
app\build\outputs\apk\debug\app-x86_64-debug.apk
```

```powershell
$adb = "<path-to-android-sdk>\platform-tools\adb.exe"
& $adb install -r "app\build\outputs\apk\debug\app-arm64-v8a-debug.apk"
& $adb shell am start -n "com.veyra.vpn.debug/com.veyra.vpn.MainActivity"
```

The debug application ID is `com.veyra.vpn.debug`; release is `com.veyra.vpn`.

## Build a signed release

See **[docs/RELEASE.md](docs/RELEASE.md)** for the full procedure (create a keystore, provide
`VEYRA_KEYSTORE_FILE` / `VEYRA_KEYSTORE_PASSWORD` / `VEYRA_KEY_ALIAS` via environment
variables or a git-ignored `keystore.properties`, then run `scripts\build-release.ps1`).
Nothing is hard-coded; without signing inputs the release APK builds unsigned.

R8 minify and resource shrinking are enabled for release. `go.**` / `libv2ray.**` JNI
entry points are kept by the AAR's consumer rules and `app/proguard-rules.pro`. Archive
`app/build/outputs/mapping/release/mapping.txt` with each release for crash de-obfuscation.

## Tests and checks

```powershell
$env:JAVA_HOME = "<path-to-jdk21>"
.\gradlew.bat testDebugUnitTest   # JVM unit tests (models, CountryResolver, parser, config builder,
                                  # tunnel planner, error classifier, privacy guarantees)
.\gradlew.bat lintDebug           # Android lint
.\gradlew.bat assembleRelease     # minified release build
```

GitHub Actions CI ([`.github/workflows/android-ci.yml`](.github/workflows/android-ci.yml))
runs `testDebugUnitTest`, `lintDebug`, and `assembleDebug` on every `push` and `pull_request`
using JDK 21.

## First run

1. Open Veyra (it opens straight to **Home**).
2. **Servers** → tap `+` → **Subscription link** (or paste directly if empty) → paste your provider's `https://` subscription URL → **Import subscription**.
3. Tap the refresh icon on **Servers** for real latencies, pick a server or leave **Auto-select** on.
4. **Home** → tap the status card or center power button → allow the Android VPN prompt.
5. **Services** → track remaining quota, expiry, and subscription details; **Settings** → tune per-app proxy / DNS / IPv6 / LAN bypass / Theme / Language (or add the Quick Settings tile).

## Security and privacy notes

See **[SECURITY.md](SECURITY.md)** for the vulnerability disclosure policy.

- No analytics, advertising, tracking or third-party telemetry SDK is included.
- Country detection and 3D globe coordinates run 100% offline with zero third-party GeoIP
  requests.
- The app never logs (in-app or logcat) subscription URLs, UUIDs, passwords or full configs;
  unit tests enforce the in-app log contract and the fetcher's redaction.
- Subscription URL and server links stay in private app storage; `android:allowBackup="false"`
  keeps them out of Android backups and device-to-device transfers.
- Cleartext HTTP is disabled; subscription redirects must remain HTTPS.
- This is a client, not an anonymity service: your provider sees metadata and destinations.
  Not independently audited.

## Project layout

```text
.github/workflows/android-ci.yml  GitHub Actions CI workflow
app/
  libs/libv2ray.aar               vendored AndroidLibXrayLite v26.11.26 (LGPL-3.0)
  src/main/java/com/veyra/vpn/
    data/
      preferences/                DataStore preferences repository
      repository/                 server/subscription, VPN controller, log repository
      settings/                   installed-apps loader for per-app proxy
      subscription/               fetcher, decoder, parser, Xray config builder
      vpn/                        Xray engine wrapper, VpnRuntime, NetworkMonitor
    di/                           Koin dependency injection module
    domain/                       models, IsoCountries, CountryResolver, validators, policies
    service/                      VeyraVpnService (TUN + notification + watchdog)
    tile/                         VeyraTileService & TileStateMapper (Quick Settings tile)
    ui/                           about, account (Services), common, components, home, logs,
                                  manual, navigation, servers, settings, theme
  src/test/                       JVM unit tests
  src/androidTest/                Android instrumented tests
docs/RELEASE.md                   signed-release guide (Persian)
scripts/                          release build & verification scripts
CHANGELOG.md                      release notes and changelog
NOTICE.md                         third-party components, versions, licenses
README.fa.md                      Persian README
SECURITY.md                       security & vulnerability reporting policy
brand.properties                  app name and brand colors
```

## Licensing

- Veyra's own code is developed for a private/closed community (no separate `LICENSE` file has
  been chosen yet).
- AndroidLibXrayLite v26.11.26 is **LGPL-3.0**; the vendored AAR is unmodified and the exact
  upstream tag is linked in [NOTICE.md](NOTICE.md). Keep that notice and the source links when
  redistributing the APK, as the license requires.
- Xray-core (compiled inside the AAR) is **MPL-2.0**, copyright XTLS and contributors.
- Kotlin/AndroidX/Koin are Apache-2.0; Inter and Vazirmatn fonts are SIL OFL 1.1.

The same notices are shown inside the app on **Settings → About**.
