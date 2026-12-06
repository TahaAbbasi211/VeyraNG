# ویرا VPN (Veyra)

[English](README.md) · [فارسی](README.fa.md) · [تغییرات (Changelog)](CHANGELOG.md) · [امنیت (Security)](SECURITY.md)

**ویرا (Veyra)** (نام مخزن گیت‌هاب: **VeyraNG**) یک کلاینت اندروید برای اشتراک‌های V2Ray/Xray
است که با Kotlin، Jetpack Compose و Material 3، یک `VpnService` واقعی اندروید و هستهٔ
فروخته‌شدهٔ (vendored) Xray-core از طریق `AndroidLibXrayLite` ساخته شده است. بدون هیچ ابزار
تحلیل، تبلیغات یا ردیاب.

> **توضیح نام‌گذاری:** نام اپلیکیشن روی دستگاه **Veyra** است (تنظیم‌شده در
> `brand.properties`) و نام مخزن گیت‌هاب پروژه **VeyraNG** است.

## دانلود (`v0.2.1`)

آخرین فایل APK امضاشده را از بخش **[GitHub Releases](https://github.com/TahaAbbasi211/VeyraNG/releases/latest)** دریافت کنید:

- **`Veyra-v0.2.1-arm64-v8a.apk`** — پیشنهادی برای بیشتر گوشی‌های اندرویدی امروزی (ARM 64-bit)
- **`Veyra-v0.2.1-armeabi-v7a.apk`** — دستگاه‌های قدیمی‌تر ARM 32-bit
- **`Veyra-v0.2.1-x86_64.apk`** / **`Veyra-v0.2.1-x86.apk`** — شبیه‌سازها و تبلت‌های x86


## تصاویر برنامه

| خانه (قطع) | خانه (متصل) | سرورها | سرویس‌ها | تنظیمات |
| :---: | :---: | :---: | :---: | :---: |
| ![Home Disconnected](docs/screenshots/after/01-home-disconnected.png) | ![Home Connected](docs/screenshots/after/02-home-connected.png) | ![Servers](docs/screenshots/after/03-servers.png) | ![Services](docs/screenshots/after/04-services.png) | ![Settings](docs/screenshots/after/05-settings.png) |

> **وضعیت پروژه:** مسیر اصلی اتصال (دریافت اشتراک ← پارس ← ذخیره ← TUN ← Xray ← اتصال / قطع)،
> تست تأخیر واقعی، پروکسی هر برنامه، DNS دلخواه، مسیریابی IPv6، دور زدن شبکهٔ محلی،
> اتصال خودکار و پشتیبانی Always-on سیستم همگی واقعی و متصل به سرویس هستند. صفحهٔ فعال‌سازی
> قدیمی حذف شده و اپ مستقیم وارد صفحهٔ **خانه (Home)** می‌شود. عملکرد واقعی اتصال باید روی
> گوشی واقعی و با اشتراک خودتان آزمایش شود — سبز بودن بیلد به‌تنهایی نشانهٔ برقراری اتصال
> نیست. هیچ لینک اشتراک، اطلاعات سرور یا کلید خصوصی در این مخزن وجود ندارد.

## ویژگی‌های Veyra

- **رابط کاربری نورمورفیک روشن و کرهٔ سه‌بعدی ۶۰ فریم.** پوستهٔ روشن (همراه با پوستهٔ تیرهٔ
  اختیاری)، کرهٔ سه‌بعدی نقطه‌چین که کشور سرور انتخاب‌شده را در میان تمام ۲۴۹ کد ISO 3166-1
  نشانه‌گذاری و دنبال می‌کند، تشخیص کاملاً آفلاین کشور (`CountryResolver` از روی ایموجی پرچم،
  کد دوحرفی ISO، نام فارسی/انگلیسی و شهرهای پرتکرار)، نوار پایین شناور با دکمهٔ پاور مرکزی،
  داشبورد اختصاصی **سرویس‌ها (Services)**، **کاشی تنظیمات سریع (Quick Settings Tile)**
  (تک‌ضربه برای روشن/خاموش و نگهداشتن انگشت برای باز کردن صفحهٔ خانهٔ Veyra) و پشتیبانی کامل
  از انگلیسی و فارسی (RTL + ارقام فارسی).
- **هستهٔ Xray-core روی اندروید.** کتابخانهٔ `app/libs/libv2ray.aar` (`AndroidLibXrayLite`
  نسخهٔ **v26.11.26** تحت مجوز GNU LGPL-3.0، عیناً برابر فایل انتشار اصلی؛ جزئیات در
  `NOTICE.md`) همراه برنامه است و درون یک Foreground `VpnService` واقعی اجرا می‌شود.
- **وارد کردن اشتراک (Subscription).** بخش سرورها ← *لینک اشتراک* نشانی `https://` را دریافت،
  base64 یا متن ساده را رمزگشایی و لینک‌های `vless://`، `vmess://`، `trojan://`، `ss://`
  (SIP002 و قدیمی) و `hysteria2://` / `hy2://` را پارس می‌کند. HTTP غیررمزنگاری‌شده در
  Fetcher، مانیفست و Network Security Config مسدود است.
- **ذخیره‌سازی خصوصی.** نشانی اشتراک، سرورهای پارس‌شده، سرور انتخابی و تنظیمات در حافظهٔ
  خصوصی برنامه نگهداری می‌شوند. لینک‌ها و کلیدها هرگز در رابط کاربری یا گزارش‌ها نمایش داده
  نمی‌شوند.
- **افزودن دستی کانفیگ‌ها** (سرورها ← **`+`**): چسباندن از کلیپ‌بورد (تشخیص خودکار تک‌لینک،
  چند لینک یا نشانی اشتراک)، دریافت فایل `.txt`/`.json` از طریق فایل‌پیکر سیستم یا فرم
  پروکسی HTTP و فرم کامل ساخت/ویرایش دستی برای پروتکل‌ها. سرورهای دستی در گروه *دستی* ذخیره
  می‌شوند، قابلیت تغییر نام و حذف دارند و هنگام به‌روزرسانی اشتراک دست‌نخورده می‌مانند.
  پروتکل‌های پشتیبانی‌شده در بخش دستی: `vless://`، `vmess://`، `trojan://`، `ss://`،
  `socks5://`/`socks://`، پروکسی `http://` (با پورت مشخص و بدون path)، `hysteria2://`/`hy2://`،
  لینک `wireguard://` و فایل `.conf` وایرگارد. اسکنر QR به‌دلیل جلوگیری از سنگین شدن حجم
  برنامه اضافه نشده است.
- **تست پینگ واقعی.** دکمهٔ *تست همه* یک اتصال TCP واقعی به هر سرور VLESS/VMess/Trojan/SS
  برقرار می‌کند (تایم‌اوت ۴ ثانیه) و برای Hysteria2 از کاوشگر تأخیر خود Xray (QUIC) استفاده
  می‌شود. هیچ عددی تصادفی یا ساختگی نیست.
- **مصرف واقعی اشتراک.** کارت خانه و صفحهٔ **سرویس‌ها** میزان آپلود، دانلود، سهمیهٔ کل و
  تاریخ انقضا را از هدر `Subscription-Userinfo` و عنوان را از `Profile-Title` می‌خوانند و
  در نبود هدر، وضعیت خالی نشان داده می‌شود.
- **وضعیت‌های واقعی اتصال.** وضعیت‌های `Disconnected`، `Connecting`، `Connected`،
  `Disconnecting` و `Error` مستقیماً از سرویس همراه با شمارندهٔ زندهٔ ترافیک و متن خطای
  واقعی می‌آیند.
- **تنظیمات واقعی تونل** (در هر اتصال و جابه‌جایی شبکه بازخوانی می‌شوند):
  - **پروکسی هر برنامه (Split Tunneling)** — فهرست واقعی برنامه‌های نصب‌شده با سه حالت:
    همهٔ برنامه‌ها، فقط انتخاب‌شده‌ها و عبور از انتخاب‌شده‌ها. خود برنامهٔ Veyra همیشه از
    تونل مستثنا است.
  - **مبدل DNS** — خودکار، کلادفلر (1.1.1.1)، گوگل (8.8.8.8) و ادگارد؛ DNS انتخابی روی
    رابط TUN تنظیم می‌شود.
  - **مسیریابی IPv6** — به‌طور پیش‌فرض خاموش؛ در صورت روشن بودن، نشانی و مسیر پیش‌فرض IPv6
    به رابط TUN اضافه می‌شود.
  - **دور زدن شبکهٔ محلی (LAN Bypass)** — به‌طور پیش‌فرض روشن؛ آدرس‌های خصوصی و شبکهٔ
    داخلی از طریق outbound مستقیم Xray عبور می‌کنند.
  - **اتصال خودکار (Auto-connect)** — اگر سرور انتخاب شده و مجوز VPN قبلاً داده شده باشد،
    هنگام باز شدن اپ متصل می‌شود (هیچ‌وقت در شروع برنامه پنجرهٔ مجوز باز نمی‌کند).
  - **VPN همیشه روشن (Always-on)** — سرویس با `SUPPORTS_ALWAYS_ON` علامت‌گذاری شده و
    شروع مجدد سیستمی (null-intent) را هندل می‌کند؛ فعال‌سازی از تنظیمات VPN خود اندروید انجام
    می‌شود.

## پایداری اتصال

- **تغییر شبکه (Wi-Fi ⇄ دیتای موبایل):** `NetworkMonitor` شبکه‌های در دسترس را رصد کرده و پس
  از جابه‌جایی شبکه، هستهٔ Xray را بدون بستن رابط TUN دوباره بارگذاری و دامنه‌ها را مجدداً
  resolve می‌کند.
- **نگهبان اتصال (Watchdog):** اگر فرآیند شروع اتصال بیش از ۲۰ ثانیه طول بکشد، وضعیت به خطا
  منتقل می‌شود تا رابط کاربری در حالت *در حال اتصال* گیر نکند.
- **لغو مجوز یا توقف سرویس:** در صورت لغو مجوز VPN از سوی سیستم، UI به حالت قطع برمی‌گردد،
  هسته خارج از Main Thread متوقف و file descriptor رابط TUN بسته می‌شود.
- **نمایش خطا:** یک خلاصهٔ ساده به فارسی/انگلیسی بالای متن خام خطای هسته همراه با دکمهٔ کپی
  خطا نمایش داده می‌شود.

## موارد پشتیبانی‌نشده (عمدی و شفاف)

- **TUIC** — هستهٔ Xray-core از آن پشتیبانی نمی‌کند و لینک‌های TUIC رد می‌شوند.
- **پلاگین‌های Shadowsocks** — لینک‌های دارای `plugin=` وارد می‌شوند اما به‌عنوان
  پشتیبانی‌نشده علامت می‌خورند و هنگام اتصال دلیل دقیق نمایش داده می‌شود.
- **Pinning گواهی (`pinSHA256`)** — به‌جای نادیده گرفتن بی‌سروصدا، لینک رد می‌شود.
- **Port Hopping (`mport`)** — فقط اولین پورت لینک استفاده می‌شود.
- **شروع خودکار هنگام بوت (Start on boot)** — حذف شده؛ از قابلیت Always-on VPN خود اندروید
  استفاده کنید.
- **ترنسپورت QUIC** و ترنسپورت‌های ناشناخته با پیام مشخص رد می‌شوند.
- **بک‌اند اختصاصی / حساب کاربری ریموت** — صفحهٔ فعال‌سازی حذف شده و اطلاعات سهمیه از هدر
  `Subscription-Userinfo` ارائه‌دهنده خوانده می‌شود.

ترنسپورت‌های پشتیبانی‌شده: TCP، WebSocket، gRPC، HTTP/2، HTTPUpgrade، XHTTP، mKCP، به‌همراه
TLS، Reality (نیازمند `pbk`)، Vision flow و Hysteria2 (با obfs اختیاری Salamander).

## پیش‌نیازها

- ویندوز ۱۰/۱۱ (دستورهای PowerShell زیر) یا لینوکس/مک با Gradle Wrapper
- JDK 21 (مسیر `JAVA_HOME` به JDK 21 اشاره کند)
- Android SDK API 36 و Build Tools 36.1.0
- گوشی اندروید ۷.۰ به بالا (`minSdk = 24`) برای تست واقعی

فایل `local.properties` مسیر Android SDK را به Gradle می‌دهد و در `.gitignore` است؛ یک فایل
با این محتوا در ریشهٔ پروژه بسازید:

```properties
sdk.dir=<path-to-android-sdk>   # نمونه در ویندوز: C\:\\Android\\Sdk
```

## بیلد و نصب نسخهٔ Debug

```powershell
cd <path-to-VeyraNG>
$env:JAVA_HOME = "<path-to-jdk21>"
.\gradlew.bat assembleDebug
```

فایل‌های خروجی به تفکیک معماری پردازنده (ABI):

```text
app\build\outputs\apk\debug\app-arm64-v8a-debug.apk   <- بیشتر گوشی‌های جدید
app\build\outputs\apk\debug\app-armeabi-v7a-debug.apk
app\build\outputs\apk\debug\app-x86-debug.apk
app\build\outputs\apk\debug\app-x86_64-debug.apk
```

نصب و اجرا با ADB:

```powershell
$adb = "<path-to-android-sdk>\platform-tools\adb.exe"
& $adb install -r "app\build\outputs\apk\debug\app-arm64-v8a-debug.apk"
& $adb shell am start -n "com.veyra.vpn.debug/com.veyra.vpn.MainActivity"
```

شناسهٔ بستهٔ Debug برابر `com.veyra.vpn.debug` و Release برابر `com.veyra.vpn` است.

## بیلد نسخهٔ Release امضاشده

راهنمای کامل در **[docs/RELEASE.md](docs/RELEASE.md)** قرار دارد (ساخت keystore، دادن
متغیرهای `VEYRA_KEYSTORE_FILE` / `VEYRA_KEYSTORE_PASSWORD` / `VEYRA_KEY_ALIAS` از طریق
متغیر محیطی یا فایل محلی `keystore.properties` و اجرای `scripts\build-release.ps1`). بدون
اطلاعات امضا، خروجی Release به‌صورت unsigned ساخته می‌شود.

## تست‌ها و بررسی‌ها

```powershell
$env:JAVA_HOME = "<path-to-jdk21>"
.\gradlew.bat testDebugUnitTest   # تست‌های واحد JVM (مدل‌ها، CountryResolver، پارسر، config builder، حریم خصوصی)
.\gradlew.bat lintDebug           # بررسی Android Lint
.\gradlew.bat assembleRelease     # بیلد فشرده و R8-minified نسخهٔ Release
```

سرویس GitHub Actions در فایل [`.github/workflows/android-ci.yml`](.github/workflows/android-ci.yml)
روی هر `push` و `pull_request` هر سه دستور `testDebugUnitTest`، `lintDebug` و `assembleDebug`
را با JDK 21 اجرا می‌کند.

## شروع سریع

1. اپ Veyra را باز کنید (مستقیم وارد **خانه** می‌شود).
2. در تب **سرورها** روی `+` بزنید ← **لینک اشتراک** را انتخاب کنید و نشانی `https://` اشتراک
   خود را وارد و دریافت کنید.
3. دکمهٔ رفرش بالا را برای تست پینگ بزنید و یک سرور را انتخاب کنید یا روی **انتخاب خودکار** بگذارید.
4. در صفحهٔ **خانه** دکمهٔ پاور یا کارت وضعیت را لمس کرده و مجوز VPN اندروید را تأیید کنید.
5. از تب **سرویس‌ها** مصرف و انقضای اشتراک را ببینید و در **تنظیمات** پروکسی هر برنامه، DNS،
   IPv6، پوسته، زبان و کاشی Quick Settings را تنظیم کنید.

## امنیت و حریم خصوصی

برای گزارش آسیب‌پذیری‌های امنیتی فایل **[SECURITY.md](SECURITY.md)** را بخوانید.

- هیچ SDK تبلیغاتی، آماری یا ردیابی در برنامه وجود ندارد.
- تشخیص کشور و مختصات کرهٔ سه‌بعدی کاملاً آفلاین انجام می‌شوند و هیچ درخواستی به سرویس‌های
  GeoIP شخص ثالث ارسال نمی‌شود.
- نشانی اشتراک، UUIDها، رمزها و کانفیگ‌ها هرگز در گزارش داخل برنامه یا logcat ثبت نمی‌شوند.
- لینک‌ها و سرورها در حافظهٔ خصوصی اپ ذخیره می‌شوند و `android:allowBackup="false"` مانع
  بکاپ‌گیری ابری آن‌ها می‌شود.
- ترافیک HTTP ساده مسدود است و ریدایرکت اشتراک نیز باید HTTPS بماند.
- این نرم‌افزار یک کلاینت VPN است نه سرویس ناشناس‌سازی: ارائه‌دهندهٔ سرور شما همچنان متادیتا و
  مقصد ترافیک را می‌بیند.

## ساختار پروژه

```text
.github/workflows/android-ci.yml  ورک‌فلوی CI در GitHub Actions
app/
  libs/libv2ray.aar               کتابخانهٔ AndroidLibXrayLite نسخهٔ v26.11.26 (LGPL-3.0)
  src/main/java/com/veyra/vpn/
    data/
      preferences/                ذخیره‌سازی تنظیمات با DataStore
      repository/                 ریپازیتوری سرور/اشتراک، کنترلر VPN و گزارش‌ها
      settings/                   فهرست برنامه‌های نصب‌شده برای پروکسی هر برنامه
      subscription/               دریافت اشتراک، دیکودر، پارسر و سازندهٔ کانفیگ Xray
      vpn/                        لایهٔ XrayEngine، وضعیت زندهٔ VpnRuntime و NetworkMonitor
    di/                           ماژول تزریق وابستگی Koin
    domain/                       مدل‌ها، IsoCountries، CountryResolver، اعتبارسنج‌ها و سیاست‌ها
    service/                      VeyraVpnService (ساخت TUN، نوتیفیکیشن و watchdog)
    tile/                         VeyraTileService و TileStateMapper (کاشی Quick Settings)
    ui/                           about، account (سرویس‌ها)، common، components، home، logs،
                                  manual، navigation، servers، settings، theme
  src/test/                       تست‌های واحد JVM
  src/androidTest/                تست‌های ابزاری روی دستگاه اندروید
docs/RELEASE.md                   راهنمای ساخت نسخهٔ امضاشده
scripts/                          اسکریپت‌های بیلد و بررسی روی دستگاه
CHANGELOG.md                      تاریخچهٔ تغییرات نسخه‌ها
NOTICE.md                         فهرست کتابخانه‌های متن‌باز و مجوزها
README.md                         مستند انگلیسی پروژه
SECURITY.md                       سیاست امنیت و گزارش آسیب‌پذیری
brand.properties                  نام برند و رنگ‌های اصلی برنامه
```

## مجوزها (Licensing)

- کد اختصاصی Veyra برای یک انجمن خصوصی توسعه داده شده است (هنوز فایل `LICENSE` جداگانه‌ای
  برای مخزن انتخاب نشده است).
- `AndroidLibXrayLite v26.11.26` تحت مجوز **LGPL-3.0** است (فایل AAR بدون تغییر بوده و لینک
  نسخهٔ اصلی در [NOTICE.md](NOTICE.md) آمده است).
- هستهٔ `Xray-core` (کامپایل‌شده درون AAR) تحت مجوز **MPL-2.0** است.
- کتابخانه‌های Kotlin / AndroidX / Jetpack Compose / Koin تحت **Apache-2.0** و فونت‌های
  Inter و Vazirmatn تحت **SIL OFL 1.1** هستند.
