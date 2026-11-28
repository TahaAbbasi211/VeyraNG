# Veyra VPN — Milestone 2

Veyra is a private-community Android VPN client for V2Ray/Xray subscriptions. The UI is built
with Kotlin, Jetpack Compose and Material 3. Milestone 2 replaces the fake connection with a real
Android `VpnService` and a vendored Xray-core library.

> **Status:** the engine, subscription import, server persistence and latency testing are real.
> The activation screen is still a local preview (`VEYRA-2026`), not an owner backend. A live
> end-to-end connection needs a real HTTPS subscription from your provider and a physical device
> or emulator. No subscription URL, server credential or private key is bundled in this repository.

## What is real in this milestone

- **Xray-core on Android.** The app bundles `app/libs/libv2ray.aar` (AndroidLibXrayLite
  **v26.11.26**, GNU LGPL-3.0) and starts it from a real `VpnService`.
- **System VPN permission.** Connect calls `VpnService.prepare()` from the Activity, shows the
  Android consent dialog, and starts a foreground service with a persistent notification.
- **TUN interface.** The service creates a TUN device, routes IPv4 (and IPv6 when the device
  accepts it), sets DNS, excludes Veyra itself from the tunnel to avoid a routing loop, and
  passes the TUN file descriptor to Xray-core.
- **Subscription import.** Servers → *Subscription* accepts an `https://` subscription URL.
  The app downloads it, decodes base64 or plain text, and parses `vless://`, `vmess://`,
  `trojan://`, `ss://` (SIP002 and legacy) and `hysteria2://` / `hy2://` links.
- **Persistence.** The subscription URL, parsed links, selected server and auto/manual mode are
  stored in private app storage. Links are never shown in the UI or written to logs.
- **Real latency tests.** *Test all* opens a TCP connection to each VLESS/VMess/Trojan/SS server
  (4 s timeout). Hysteria2 is QUIC, so it uses the Xray core delay probe instead. No latency
  numbers are hardcoded or randomised.
- **Real connection state.** Home shows `Disconnected`, `Connecting`, `Connected`, `Disconnecting`
  or `Error` from the service, with the actual error message and actual traffic counters.
- **Activation is unchanged.** `VEYRA-2026` still unlocks the local preview. It is not a server
  login and is not sent anywhere.

## What is still missing or limited

- **No owner backend.** Activation, plans, quotas and remote account management are local
  simulations. A production release needs an authenticated backend.
- **TUIC is not supported.** Xray-core cannot run TUIC; the parser does not pretend it can.
  Hysteria2 is supported through Xray's `hysteria` outbound.
- **Shadowsocks plugins are not supported.** Links with `plugin=` are imported but marked
  unsupported, and Connect reports the exact reason.
- **Certificate pinning (`pinSHA256`) is not supported.** Such links are rejected instead of
  silently ignoring the pin.
- **Some transports are rejected.** TCP, WebSocket, gRPC, HTTP/2, HTTPUpgrade, XHTTP and mKCP are
  mapped. Unknown transports and QUIC transport are rejected with an explicit message.
- **Port hopping (`mport`) is not implemented.** The first port from the link is used.
- **Split tunneling, always-on, start-on-boot and auto-connect are UI settings only.** The
  current service does not yet apply them; all traffic from non-excluded apps uses the VPN.
- **No release signing.** `assembleRelease` builds an unsigned, minified APK for verification.
  A real release needs a private keystore and a documented signing procedure.
- **Not independently audited.** Do not describe this build as anonymity software or as a
  guarantee against censorship.

## Engine source and license

| Item | Value |
| --- | --- |
| Library | AndroidLibXrayLite |
| Version | v26.11.26 |
| Upstream | `https://github.com/2dust/AndroidLibXrayLite` |
| Artifact | `app/libs/libv2ray.aar` (vendored, offline) |
| Size | 60,475,995 bytes |
| SHA-256 | `7D428665A2C56F6F9BEEFE3B18E785AF1100CC0DC1DA39FBFC0691BFF7526859` |
| License | GNU Lesser General Public License v3.0 (LGPL-3.0) |

The AAR contains `classes.jar`, four `libgojni.so` ABIs (`armeabi-v7a`, `arm64-v8a`, `x86`,
`x86_64`) and the geo databases. It is committed locally so a build does not download native
code. Xray-core itself is copyright XTLS and contributors. The exact core build string is
available at runtime from `Libv2ray.checkVersionX()`.

The source and license notice are also shown in **About → Proxy engine notice**. If you
redistribute the APK, keep the LGPL notice and provide the corresponding library source or a
written offer as required by that license.

## Requirements

- Windows 10/11 with PowerShell (the commands below are copy-paste ready).
- JDK 21. This machine uses `C:\AndroidDev\jdk21`.
- Android SDK API 36 and Build Tools 36.1.0 at `C:\AndroidDev\sdk`.
- Android Studio (recommended) or `adb` and an Android 7.0+ device/emulator (minSdk 24).
- Internet access for the first Gradle dependency download.

`local.properties` points Gradle at this machine's SDK. On another machine, open the project in
Android Studio and let it create the file, or create it manually:

```properties
sdk.dir=C\:\\AndroidDev\\sdk
```

Use forward slashes or escaped backslashes, and change the path to your own SDK.

## Build and install

```powershell
cd E:\Projects\V2ray
$env:JAVA_HOME = "C:\AndroidDev\jdk21"
.\gradlew.bat assembleDebug
```

The debug build is split by ABI, so there is no single universal APK. Pick the file for the
phone (almost all current phones are `arm64-v8a`):

```text
app\build\outputs\apk\debug\app-arm64-v8a-debug.apk
app\build\outputs\apk\debug\app-armeabi-v7a-debug.apk
app\build\outputs\apk\debug\app-x86-debug.apk
app\build\outputs\apk\debug\app-x86_64-debug.apk
```

Install the arm64 build on a USB-debugging device:

```powershell
$adb = "C:\AndroidDev\sdk\platform-tools\adb.exe"
& $adb devices
& $adb install -r "app\build\outputs\apk\debug\app-arm64-v8a-debug.apk"
& $adb shell am start -n "com.veyra.vpn.debug/com.veyra.vpn.MainActivity"
```

If you are not sure which ABI the phone uses:

```powershell
& $adb shell getprop ro.product.cpu.abi
```

The debug application ID is `com.veyra.vpn.debug`; the release ID is `com.veyra.vpn`.
Uninstall the debug build with `& $adb uninstall com.veyra.vpn.debug`.

## First run

1. Enter `VEYRA-2026` on the activation screen. This is a local preview code, not a network
   login. Spaces, dashes and letter case are ignored.
2. Open **Servers** and paste your provider's `https://` subscription URL into the Subscription
   card. Tap **Import**. The list shows the real imported servers and their protocols.
3. Tap a server, or leave automatic selection on. Tap **Test all** to measure real latency.
4. Return to **Home**, tap the large connect button, and allow the Android VPN request.
5. Check the notification shade for the Veyra foreground notification. **Disconnect** is
   available there and in the app.

The app only accepts `https://` subscription URLs. Cleartext HTTP is disabled in the manifest.

## Subscription behavior

- A typical provider response is a base64-encoded list of share links. Plain-text lists are also
  accepted, and blank lines/comments are skipped.
- Links are parsed locally. A malformed link is skipped; a provider's unsupported plugin or
  variant is imported but marked **Unsupported link variant**, with the reason shown when
  Connect is attempted.
- Each server gets a stable, non-reversible 24-character ID derived from its link. The raw link
  stays in private storage because Xray needs it to build the outbound.
- Import replaces the current list only after the download and parse succeed. A failed download
  leaves the previous list untouched.
- **Refresh** re-downloads the stored URL. **Clear** removes the URL and all imported servers.

Supported links:

| Scheme | Notes |
| --- | --- |
| `vless://` | TCP/WS/gRPC/H2/HTTPUpgrade/XHTTP/mKCP; TLS, Reality, Vision flow |
| `vmess://` | Base64 JSON (v2rayN format); WS/gRPC/TLS and the usual fields |
| `trojan://` | TLS by default; WS/gRPC and other mapped transports |
| `ss://` | SIP002 AEAD and legacy base64; no plugins |
| `hysteria2://`, `hy2://` | Xray `hysteria` outbound, v2, TLS; Salamander obfs |

TUIC, Shadowsocks plugins, certificate pinning and port hopping are intentionally unsupported.

## Test and verify

Unit tests (30 tests cover models, formatting, activation, link parsing, base64 subscription
decoding and Xray JSON generation):

```powershell
cd E:\Projects\V2ray
$env:JAVA_HOME = "C:\AndroidDev\jdk21"
.\gradlew.bat testDebugUnitTest
```

Android lint:

```powershell
.\gradlew.bat lintDebug
```

Signed debug APK check:

```powershell
$aapt = "C:\AndroidDev\sdk\build-tools\36.1.0\aapt2.exe"
$signer = "C:\AndroidDev\sdk\build-tools\36.1.0\apksigner.bat"
$apk = "app\build\outputs\apk\debug\app-arm64-v8a-debug.apk"
& $aapt dump badging $apk | Select-String "package:|native-code:|uses-permission:"
& $signer verify --verbose $apk
```

Release build (unsigned, R8 and resource shrinking enabled):

```powershell
.\gradlew.bat assembleRelease
```

Output: per-ABI unsigned files such as
`app\build\outputs\apk\release\app-arm64-v8a-release-unsigned.apk`. They cannot be installed
until a signing configuration is added.

> **Device limitation:** this workspace can build and unit-test the APK, but it has no
> subscription credential and no attached phone/emulator. A successful build is not proof that
> your provider's server is reachable. Test with your own subscription on a real device and
> check the in-app error text before treating a connection as verified.

## Troubleshooting

| Symptom | What to check |
| --- | --- |
| Import says the URL must start with `https://` | Use the HTTPS subscription URL from your provider, not an HTTP one. |
| Import says no supported links were found | The response may be HTML or an expired subscription; open the URL in a browser and ask the provider for a V2Ray/Xray subscription. |
| Import succeeds but no server connects | Run **Test all**. Unsupported variants are labelled; an unreachable server has no latency. |
| Android shows no VPN permission dialog | Another VPN may own the consent flow. Disable it, then tap Connect again. |
| Connect reports `Xray-core could not attach...` | The device refused the TUN interface or the ABI is wrong. Install the APK matching `ro.product.cpu.abi`. |
| Connect reports a core error | The server's link/transport is rejected by Xray. The exact message is shown on Home and is not a generic placeholder. |
| Notification does not appear | Allow notifications for Veyra (Android 13+), or check that the service was not stopped by battery optimization. |

## Project layout

```text
app/
  libs/libv2ray.aar              vendored Xray/AndroidLibXrayLite
  src/main/java/com/veyra/vpn/
    data/subscription/           fetcher, decoder, parser, Xray config builder
    data/vpn/                    Xray engine wrapper, shared runtime state
    data/repository/             server/subscription and VPN controller implementations
    service/                     VeyraVpnService (TUN + foreground notification)
    domain/                      models, validators, repository contracts
    di/                          Koin module
    ui/                          activation, home, servers, settings, logs, account, about
  src/test/                      JVM unit tests
gradle/                          version catalog and wrapper
brand.properties                 app name and brand colors
```

## Security and privacy notes

- No analytics, advertising, tracking or third-party telemetry SDK is included.
- No subscription URL or share link is displayed in the UI or written to the app log.
- Server links are stored in private app storage. A rooted device or a backup can still read
  them; treat a subscription as a secret.
- Cleartext HTTP is disabled (`usesCleartextTraffic=false`), and subscription redirects must
  remain HTTPS.
- The app excludes its own package from the TUN route so Xray's own outbound traffic does not
  loop back into the tunnel.
- This is a client, not an anonymity service. Your provider can see metadata and the destination
  of your traffic. Review the provider's privacy policy before trusting it.

## Milestone status

Milestone 2 delivers the real engine path: subscription → parse → persist → TUN → Xray →
connect/disconnect, real latency probes and real error messages. Remaining work is the owner
backend and activation API, split tunneling/always-on, release signing, an end-to-end device
test matrix, and an independent security review.
