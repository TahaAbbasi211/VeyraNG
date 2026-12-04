# راهنمای ساخت نسخه‌ی امضاشدهٔ Veyra

این راهنما فقط برای ساخت release امضاشده است. هیچ رمزی داخل مخزن یا اسکریپت‌ها hardcode نشده؛
keystore را خودت می‌سازی و مسیر و رمزها را از طریق متغیرهای محیطی (یا یک فایل محلی git-ignored)
به بیلد می‌دهی.

## ۱) ساخت keystore

اگر keystore نداری، یکی بساز (یک بار، برای همیشه نگه‌اش دار):

```powershell
& "<path-to-jdk21>\bin\keytool.exe" -genkeypair `
  -keystore <path-to-keystore>\veyra.jks `
  -alias veyra `
  -keyalg RSA -keysize 4096 -validity 10000
```

- مسیر و رمزها را پیش خودت نگه دار. **فایل `*.jks` هرگز نباید commit شود** (در `.gitignore` هست).
- اگر keystore را گم کنی، هیچ‌وقت نمی‌توانی به‌روزرسانی‌ای با همان applicationId روی Play/سایر
  کانال‌ها منتشر کنی؛ از آن بکاپ بگیر.

## ۲) دادن ورودی‌های امضا به بیلد

دو راه — یکی را انتخاب کن:

**الف) متغیرهای محیطی (پیشنهادی برای CI):**

```powershell
$env:VEYRA_KEYSTORE_FILE     = "<path-to-keystore>\veyra.jks"
$env:VEYRA_KEYSTORE_PASSWORD = "..."
$env:VEYRA_KEY_ALIAS         = "veyra"
$env:VEYRA_KEY_PASSWORD      = "..."   # اگر با رمز keystore یکی است، ست نکن (از همان استفاده می‌شود)
```

**ب) فایل محلی `keystore.properties` در ریشهٔ پروژه (git-ignored):**

```properties
VEYRA_KEYSTORE_FILE=<path-to-keystore>\\veyra.jks
VEYRA_KEYSTORE_PASSWORD=...
VEYRA_KEY_ALIAS=veyra
```

اگر هیچ‌کدام ست نشود، بیلد همان‌طور ادامه می‌دهد و خروجی **unsigned** است
(`...-release-unsigned.apk`) — یعنی قابل نصب نیست ولی بیلد نمی‌شکند.

## ۳) بیلد

```powershell
cd <path-to-VeyraNG>
$env:JAVA_HOME = "<path-to-jdk21>"
.\scripts\build-release.ps1
```

یا دستی:

```powershell
.\gradlew.bat assembleRelease
```

خروجی‌ها به تفکیک ABI در `app\build\outputs\apk\release\`:

```text
app-arm64-v8a-release.apk        <- گوشی‌های معمول امروزی
app-armeabi-v7a-release.apk
app-x86-release.apk
app-x86_64-release.apk
```

## ۴) تأیید امضا و minify

```powershell
$apksigner = "<path-to-android-sdk>\build-tools\36.1.0\apksigner.bat"
& $apksigner verify --verbose app\build\outputs\apk\release\app-arm64-v8a-release.apk
```

- **R8/minify** از قبل فعال است (`isMinifyEnabled` + `isShrinkResources`).
- نقشهٔ de-obfuscation در `app\build\outputs\mapping\release\mapping.txt` ساخته می‌شود؛
  برای دیباگ کرش‌های release، آن را همراه هر تگ انتشار بایگانی کن و هرگز حذفش نکن.
- کلاس‌های `go.**` و `libv2ray.**` توسط قواعد consumer خودِ AAR و `app\proguard-rules.pro`
  از obfuscate خارج می‌شوند؛ ترافیک‌شمار و اندازه‌گیری تأخیر به JNI متصل‌اند و با R8
  بازنویسی نمی‌شوند.

## ۵) چک‌لیست پیش از انتشار

1. `assembleDebug`, `testDebugUnitTest`, `lintDebug` سبز باشند.
2. نسخهٔ release را روی گوشی واقعی نصب و **یک اتصال واقعی با اشتراک خودت** تست کن
   (این کارخانه/CI اشتراک واقعی ندارد؛ بیلد موفق به‌تنهایی اثبات اتصال نیست).
3. SHA-256 هر APK را ثبت کن و کنار تگ انتشار قرار بده.
4. نسخهٔ core را در صفحهٔ About چک کن که رشتهٔ درست نمایش داده می‌شود.
5. `NOTICE.md` و صفحهٔ About در اپ باقی بمانند (الزام LGPL-3.0 برای AndroidLibXrayLite).
