# Builds a signed (or unsigned) minified release APK for Veyra.
#
# Signing inputs are read from environment variables or an optional keystore.properties
# at the project root — nothing is hard-coded here:
#   VEYRA_KEYSTORE_FILE      path to your .jks / .keystore file
#   VEYRA_KEYSTORE_PASSWORD  keystore password
#   VEYRA_KEY_ALIAS          key alias inside the keystore
#   VEYRA_KEY_PASSWORD       key password (falls back to the keystore password)
#
# Usage (PowerShell):
#   cd <path-to-VeyraNG>
#   $env:JAVA_HOME = "<path-to-jdk21>"
#   $env:VEYRA_KEYSTORE_FILE = "<path-to-keystore>\veyra.jks"
#   $env:VEYRA_KEYSTORE_PASSWORD = "..."
#   $env:VEYRA_KEY_ALIAS = "veyra"
#   .\scripts\build-release.ps1
#
# Without those variables the script still builds an unsigned APK.

$ErrorActionPreference = "Stop"
Set-Location (Join-Path $PSScriptRoot "..")

Write-Host "==> Veyra release build" -ForegroundColor Cyan

if ($env:VEYRA_KEYSTORE_FILE) {
    Write-Host "Signing: enabled (keystore: $($env:VEYRA_KEYSTORE_FILE))"
    if (-not (Test-Path $env:VEYRA_KEYSTORE_FILE)) {
        throw "Keystore file not found: $($env:VEYRA_KEYSTORE_FILE)"
    }
    if (-not $env:VEYRA_KEY_ALIAS) { throw "VEYRA_KEY_ALIAS is set but empty" }
    if (-not $env:VEYRA_KEYSTORE_PASSWORD) { throw "VEYRA_KEYSTORE_PASSWORD is not set" }
} elseif (Test-Path "keystore.properties") {
    Write-Host "Signing: enabled via keystore.properties"
} else {
    Write-Warning "No signing inputs found - the release APK will be UNSIGNED."
}

Write-Host "==> assembleRelease (R8 minify + resource shrink)" -ForegroundColor Cyan
.\gradlew.bat assembleRelease
if ($LASTEXITCODE -ne 0) { throw "assembleRelease failed" }

$releaseDir = "app\build\outputs\apk\release"
Write-Host "`n==> Output APKs:" -ForegroundColor Cyan
Get-ChildItem $releaseDir -Filter "*.apk" | ForEach-Object {
    $sha = (Get-FileHash $_.FullName -Algorithm SHA256).Hash
    Write-Host ("{0}  ({1:N0} bytes)" -f $_.Name, $_.Length)
    Write-Host ("  SHA-256: {0}" -f $sha)
}

$signed = Get-ChildItem $releaseDir -Filter "*.apk" | Where-Object { $_.Name -notmatch "unsigned" } | Select-Object -First 1
if ($signed) {
    $sdkDir = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { $env:ANDROID_SDK_ROOT }
    $apksigner = if ($sdkDir) { Join-Path $sdkDir "build-tools\36.1.0\apksigner.bat" } else { $null }
    if ($apksigner -and (Test-Path $apksigner)) {
        Write-Host "`n==> apksigner verify" -ForegroundColor Cyan
        & $apksigner verify --verbose $signed.FullName | Select-Object -First 12
    } else {
        Write-Host "`nSet ANDROID_HOME (or ANDROID_SDK_ROOT) to verify the APK with apksigner automatically." -ForegroundColor Yellow
    }
}
Write-Host "`nDone. See docs\RELEASE.md for the full release checklist." -ForegroundColor Green
