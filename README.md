# trip treasurer

اپلیکیشن اندروید «حسابدار سفر» برای مدیریت خرج‌های سفر بین چند خانواده — کاملاً آفلاین و با رابط Material 3.

**Android trip expense splitter — completely offline.**

## دانلود و نصب | Download

آخرین نسخه APK را از صفحه Releases دانلود کنید:

**https://github.com/amirkhorasani08/trip-treasurer/releases/tag/latest**

فایل: `TripTreasurer.apk` (نسخه debug، مناسب نصب شخصی روی گوشی اندروید ۷ به بالا).

## امکانات | Features

- 🌐 **سه‌زبانه: فارسی، انگلیسی و عربی** — زبان پیش‌فرض همان زبان سیستم است و جهت رابط (RTL/LTR) خودکار تغییر می‌کند. زبان را می‌توانید از تنظیمات عوض کنید.
  - Trilingual UI: Persian, English, Arabic — defaults to the phone's system language, with automatic RTL/LTR direction. Change it any time in Settings.
- 🎨 **تنظیمات رنگ تم** — ۶ پالت رنگی (سبزابی، آبی اقیانوسی، بنفش، نارنجی مرجانی، صورتی سرخابی، خاکستری ذغالی) که فوراً روی کل برنامه اعمال می‌شود.
  - 6 selectable theme color palettes in Settings (Teal, Ocean, Violet, Coral, Rose, Slate).
- 🧳 **مدیریت چند سفر هم‌زمان + تاریخچه سفرها** — ساخت سفر جدید، جابه‌جایی بین سفرها، پایان و بایگانی سفر (تاریخچه)، بازگردانی، تغییر نام و حذف سفر. سفرهای بایگانی‌شده هم قابل مشاهده و اشتراک‌گذاری هستند.
  - Multi-trip management with active trips, archive / trip history, reopen, rename and delete.
- 👨‍👩‍👧 **خانواده‌ها** — نام خانواده، تعداد بزرگسال و کودک، ضریب کودک (مثلاً ۰٫۵ یا «همه کامل»)، تنظیم ضریب برای همه یا هر خانواده به‌تنهایی، و نمایش سهم مؤثر هر خانواده.
  - Families with adults/children counts and per-child share weights (global or per family).
- 📇 **افزودن از دفترچه تلفن** — «افزودن از مخاطبین» در تب خانواده‌ها یا داخل فرم خانواده: مخاطب را انتخاب کنید تا نام و شماره تماسش مستقیم وارد سفر شود. بدون نیاز به هیچ مجوزی (بدون READ_CONTACTS).
  - Import people straight from the phone's contacts picker (name + phone) — no contact permission needed. Tap a phone number on a family card to call.
- 🧾 **خریدها** — شرح خرید، مبلغ به تومان، پرداخت‌کننده، انتخاب همه خانواده‌ها یا خانواده‌های مشخص برای هر خرید، یادداشت و تاریخ شمسی.
  - Expense table: item, amount, payer, per-expense participants, note, date.
- ⚖️ **تسویه حساب** — سهم واقعی هر خانواده (بر اساس وزن سهم و مشارکت در هر خرید)، مانده حساب (طلبکار/بدهکار)، سهم هر بزرگسال/کودک، و «بده‌بستان نهایی» با کمترین انتقال‌ها.
  - Fair-share calculation, balances (creditor/debtor), and a minimal greedy settlement plan.
- 📤 **اشتراک‌گذاری گزارش** — متن خلاصه کامل سفر (خانواده‌ها، خریدها، مانده‌ها و بده‌بستان نهایی) را با هر برنامه‌ای ارسال کنید. روی کارت هر بدهی دکمه پیامک سریع هم هست.
  - Share a full plain-text report; one-tap SMS to a debtor if a phone number is saved.
- 📶 **۱۰۰٪ آفلاین** — همه داده‌ها روی خود گوشی (SharedPreferences/JSON) ذخیره می‌شود؛ بدون اینترنت و بدون هیچ مجوز خاصی.
  - 100% offline, all data stored locally.

## ساخت | Build

هر push روی شاخه `main` با GitHub Actions (`.github/workflows/build-apk.yml`) APK را می‌سازد و در Release با برچسب `latest` منتشر می‌کند:

- Gradle 8.9 + Android Gradle Plugin 8.5.2 + Kotlin 1.9.24
- `minSdk 24` / `targetSdk 34` / `compileSdk 34`
- Kotlin + Material 3 XML Views (بدون Compose)

```bash
gradle assembleDebug
# خروجی: app/build/outputs/apk/debug/app-debug.apk (در CI با نام TripTreasurer.apk کپی می‌شود)
```

## ساختار | Structure

- `app/src/main/java/com/amirkhorasani/triptreasurer/`
  - `data/` — مدل‌ها (`Trip`, `Family`, `Expense`) و `TripRepository` (ذخیره‌سازی JSON و محاسبات تسویه)
  - `ui/` — `MainActivity` (نوار بالا، سفرها، تنظیمات) و سه تب `FamiliesFragment`، `ExpensesFragment`، `SettlementFragment`
  - `util/` — قالب‌بندی اعداد و تاریخ، مدیریت تم، ساخت گزارش
- `app/src/main/res/values/` (انگلیسی — پیش‌فرض)، `values-fa/` (فارسی)، `values-ar/` (عربی)
