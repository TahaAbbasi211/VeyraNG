# NOTICE — Third-party components in Veyra

This file lists every third-party component shipped inside the Veyra APK, with its version,
source and license. The same information is shown inside the app on **Settings → About →
Open-source licenses**.

## Proxy engine

### AndroidLibXrayLite — v26.11.26

| Item | Value |
| --- | --- |
| Role | Go/JNI wrapper around Xray-core that Veyra calls through `libv2ray` |
| Version | v26.11.26 (tag) |
| Source | <https://github.com/2dust/AndroidLibXrayLite/tree/v26.11.26> |
| Artifact | `app/libs/libv2ray.aar` — the official release asset from the same tag |
| Artifact SHA-256 | `7D428665A2C56F6F9BEEFE3B18E785AF1100CC0DC1DA39FBFC0691BFF7526859` (matches the upstream release digest) |
| License | GNU Lesser General Public License v3.0 ([LGPL-3.0](https://github.com/2dust/AndroidLibXrayLite/blob/v26.11.26/LICENSE)) |
| Local modification | None — the vendored AAR is byte-identical to the upstream release asset |

Under LGPL-3.0 the library may be linked from an otherwise proprietary app, provided users are
pointed to the (LGPL-licensed) library source and can replace the library. Veyra satisfies this
by publishing this notice, linking the exact upstream tag and keeping the artifact unmodified;
if you redistribute the APK, keep this notice and the source links intact.

### Xray-core — v1.260327.1-0.20261109 (pinned by AndroidLibXrayLite)

| Item | Value |
| --- | --- |
| Role | The proxy core itself (compiled into `libgojni.so` inside the AAR) |
| Version | `github.com/xtls/xray-core v1.260327.1-0.20261109052709-676eaf66f8f0` (pinned in AndroidLibXrayLite `go.mod` at tag v26.11.26) |
| Source | <https://github.com/XTLS/Xray-core> |
| License | Mozilla Public License 2.0 ([MPL-2.0](https://github.com/XTLS/Xray-core/blob/main/LICENSE)) |
| Copyright | XTLS and contributors |

The exact build string of the running engine is available at runtime via
`Libv2ray.checkVersionX()` and is shown on the in-app About screen (no hard-coded version).

## Runtime dependencies (Apache License 2.0 unless noted)

| Component | License | Source |
| --- | --- | --- |
| Kotlin Standard Library & Coroutines | Apache 2.0 | <https://github.com/JetBrains/kotlin>, <https://github.com/Kotlin/kotlinx.coroutines> |
| Jetpack Compose, Material 3, AndroidX (core, appcompat, activity, lifecycle, navigation, splashscreen, DataStore) | Apache 2.0 | <https://android.googlesource.com/platform/frameworks/support> |
| Material Icons Extended | Apache 2.0 | part of Jetpack Compose |
| Koin (koin-android, koin-androidx-compose) | Apache 2.0 | <https://github.com/InsertKoinIO/koin> |

## Fonts

| Component | License | Source |
| --- | --- | --- |
| Inter | SIL Open Font License 1.1 | <https://github.com/rsms/inter> |
| Vazirmatn | SIL Open Font License 1.1 | <https://github.com/rastikerdar/vazirmatn> |

## Test-only dependencies (not shipped in the APK)

| Component | License | Source |
| --- | --- | --- |
| JUnit 4 | EPL 1.0 | <https://github.com/junit-team/junit4> |
| kotlinx-coroutines-test | Apache 2.0 | <https://github.com/Kotlin/kotlinx.coroutines> |
| org.json (JVM backport for unit tests) | Apache 2.0 / public domain per upstream | <https://github.com/stleary/JSON-java> |

## Veyra itself

Veyra's own code (everything outside `app/libs/libv2ray.aar`) is developed privately for a
closed community. No analytics, advertising or tracking SDK is included.
