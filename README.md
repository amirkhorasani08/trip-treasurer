<a id="top"></a>

<div align="center">

<a href="https://github.com/amirkhorasani08/trip-treasurer/releases/tag/latest"><img src="https://img.shields.io/badge/tt-trip%20treasurer-0F766E?style=for-the-badge&amp;labelColor=115E59" alt="tt · trip treasurer" height="40"></a>

# trip treasurer

**Split trip costs fairly for families and groups — fully offline, no account, no internet.**

[English](#english) · [فارسی](#persian) · [العربية](#arabic)

[**⬇ Download TripTreasurer-v1.2.4.apk**](https://github.com/amirkhorasani08/trip-treasurer/releases/download/latest/TripTreasurer-v1.2.4.apk) · [Releases page](https://github.com/amirkhorasani08/trip-treasurer/releases/tag/latest)

<sub>Android 7.0+ (API 24+) · ~5.5 MB · no permissions requested</sub>

</div>

---

## English

**Tags:** `#Android` `#ExpenseSplitter` `#TripExpenses` `#Roommates` `#Dorm` `#Budget` `#OfflineApp` `#Material3` `#SplitBills` `#Kotlin` `#MultiCurrency` `#Treasurer` `#PDF` `#Tablet` `#StoreReady`

**trip treasurer** is an offline Android app for splitting trip expenses between families and groups. Record what everyone buys, weight each family by its adults and children, and see exactly who owes whom when the trip ends — with no internet, no account and no runtime permission. It works just as well for a **dormitory, a shared apartment or a group of roommates** splitting rent, groceries and monthly bills.

### Highlights

- 📶 **Fully offline & private** — no internet, no sign-up, no ads, no analytics; the app declares no permissions at all.
- 🧳 **Multiple trips & trip history** — keep several trips side by side, archive a finished trip with *Finish & archive*, browse archived reports read-only, and reopen, rename or delete any trip.
- 🏠 **Dorms, roommates & shared apartments** — not just family trips: add each roommate as 1 adult / 0 children, untick anyone who did not share a specific expense, treat each month or billing cycle as its own trip, archive past months for history, and share the monthly settlement text or screenshot straight to the group chat.
- 👨‍👩‍👧 **Families with flexible share weights** — each family has a name, a number of adults and a number of children. A child counts as a configurable share weight (e.g. `0.5`, any value above 0 up to 1), set once for all families or per family, and each family can also switch on *count all members as full*. When a family has more than one child, **each child gets its own weight row** (1st child, 2nd child, 3rd child, …) so a baby can count 0.25 and an older child 0.75; the family card shows one value when all children match and the individual list when they differ. A live preview shows the resulting share units while you type.
- 💱 **Multi-currency trips** — list any number of currencies per trip (comma-separated, e.g. `لیر ترکیه، دلار امریکا، فرانک سویس` or `USD, EUR, CHF`; the default follows the app language). Each expense has a currency control right under the amount: a dropdown when the trip uses 2+ currencies, or a read-only `Currency: Toman` field when it has only one. The Settlement tab switches between **per currency** (separate balances and transfers for every currency) and **unified in base currency** (pick the base currency, enter one exchange rate per other currency, and watch the total converted into the base currency update live together with a per-currency breakdown).
- 👑 **Trip treasurer (مادرخرج) & editable initial fund** — mark one family as the trip’s **treasurer** right in the add/edit family dialog (only one per trip; turning it on for another family moves the badge). Every other family can record how much money it handed to the treasurer at the **start of the trip** — one field per currency, editable at any time (from the family card, the edit-family dialog, or the Settlement tab) even after expenses are entered. Anyone — treasurer or not — can still pay any expense as usual. The math stays exact: a family’s *effective paid* is its direct expenses plus its initial fund; the treasurer’s effective paid is its direct expenses minus the total pool received. Net balance = effective paid − fair share, and the balances still sum to exactly zero (so if the pool is larger than the trip cost the treasurer automatically ends up refunding the leftover). The Settlement tab shows a pool summary card per currency, each family’s initial fund and effective paid, the treasurer badge, and lets you tap the fund row to edit it right there.
- 🛠️ **v1.2.x fixes** — the **Calculation table** dialog now opens near full-screen (96% width) and **fills the full width** with no blank half: the vertical `ScrollView` wraps a full-width `HorizontalScrollView`, the table wrapper never collapses below its summed column width, and in Persian/Arabic it starts flush at the `# / expense` (right) edge; a fixed bottom action bar carries a proper 48dp **Export / Share** button (it had been squeezed into a thin sliver) plus a 48dp **Close** button, and the scrollable body can never steal their height. Table columns were tightened (`# / expense` 132dp, each family 96dp) so 2–3 families fit on screen while horizontal scrolling reveals the rest, and the **exported PNG** is rendered from a fresh off-screen container with **no width constraint at all** (measured `UNSPECIFIED` so every column and every row — including the new **Initial fund** row — appears side by side as if on an infinitely wide screen; only the bitmap resolution is capped for memory). The subtitle separator is now an em-dash (`%1$s — %2$s` → **`ترکیه — ۹ دی ۱۴۰۵`**) because the old bullet `•` looked like a Persian zero glued to `۹`; dates are also wrapped in an explicit RTL embedding (RLE…PDF) and never zero-pad the day, applied to Jalali, Hijri and Gregorian dates across the app.
- 📇 **Contacts integration without the contact permission** — the system contact picker (`ACTION_PICK`) is used both from the **Pick from contacts** button inside the add/edit family dialog and from the direct **Import from contacts** button on the Families tab, filling in the name and phone number. No `READ_CONTACTS` permission is requested. The phone number is optional: tap it on a family card to open the dialer (`ACTION_DIAL`), and use the SMS button beside a settlement to open a pre-filled message for the debtor (`ACTION_SENDTO`).
- 🧾 **Expenses / shopping table with a date picker** — record every purchase with what was bought, the amount and its currency, who paid, whether all families share it or only a selected subset, an optional note, and a tappable **date field with a date picker** (pre-filled with today for new expenses). Dates are entered and shown in the active calendar — **Solar Hijri (Jalali)**, **Lunar Hijri (Islamic)** or **Gregorian** — chosen in Settings; the default follows the app language (Persian → Jalali, Arabic → Hijri, English/other → Gregorian).
- ⚖️ **End-of-trip settlement** — total trip cost, total share units, cost per full share, and for every family: paid, fair share, balance and creditor / debtor / settled status, plus the per-adult and per-child cost. The final settlement is a greedy minimum-transfer plan (largest debtor pays largest creditor until everything is even, at most one payment fewer than the number of families involved). Balances are rounded to whole units with the largest-remainder method so they still add up to exactly zero. With several currencies, settlement works either **per currency** or **unified in the base currency** using your exchange rates. When a trip has a treasurer, each family’s card also shows **initial fund given** (or **fund received** for the treasurer) and **effective paid** so every number is 100% transparent.
- 📤 **Share as text, image or PDF** — on the Settlement tab, *Share report* opens a clean choice dialog: the whole trip (families, expenses, balances and the final settlement) as a plain-text report, or a crisp PNG **full Settlement page screenshot** — brand header, the hero **Total trip cost** card (total, shares, cost per full unit), per-family balances and minimal transfers. In multi-currency per-currency mode every currency gets its own complete block with its own hero card; in unified mode the converted total and exchange rates are shown. When a treasurer exists, the report and the screenshot also include the treasurer badge, a pool-received line per currency, and each family’s initial fund and effective paid. The export forces the correct RTL/LTR direction and arrow orientation off-screen (arrows are no longer flipped) and uses the Estedad font in Persian. A third **Report PDF** option exports the same layout as a paginated A4 portrait PDF with the new `tt` logo badge.
- 🧮 **Detailed calculation table with PNG, Excel and PDF export** — right below *Share report*, the **Calculation table** button opens a scrollable (horizontal & vertical) matrix with one clearly titled table per currency: first column `#` and expense (with payer and amount), every family as a column, and in each expense row every family's **share** plus the **signed impact** (`+` green when they paid more than their share, `−` red when they owe), and bottom rows for **Total paid**, **Initial fund** (when a treasurer exists: `+deposit` for contributors and `−pool` for the treasurer, so every column visibly adds up to the Net balance), **Fair share** and **Net balance**. *Export / Share* offers three checkboxes — **Image (PNG)**, **Excel (.xlsx)** and **Table PDF** — tick one or more: the PNG is rendered off-screen with explicit RTL/LTR and the Estedad font, measured **unconstrained** so the whole table (all families and all rows) is exported unclipped; and the `.xlsx` is a real workbook built in pure Kotlin (no library) with one worksheet per currency, bold headers, numeric cells so Excel can sum and format them, the same Initial fund row, and a right-to-left sheet view for Persian/Arabic; the **Table PDF** uses Android's built-in `PdfDocument` on a custom page fitted to the full unconstrained table, so no family column is clipped.
- 🆕 **What's new in v1.2.4** — **7 new languages (10 total):** complete translations for **Español, Deutsch, Svenska, Français, 简体中文, 한국어 and 日本語** cover every one of the 320 UI strings, the three month arrays and every label in the calculation table, text report, Report PDF, Table PDF and Excel `.xlsx`; the Settings language picker is now a compact **dropdown menu** showing the current language and listing System default + all 10 languages by native name, and `locales_config.xml` registers them for Android 13+ per-app language settings. The new locales use Gregorian calendars and LTR layout by default and rely on Android's built-in CJK fonts (no huge bundled font files; Estedad stays for Persian only). **Live 3-digit thousand separators:** a reusable `ThousandsTextWatcher` formats money inputs as you type — Expense amount, Initial fund contributions (add/edit family & quick edit dialogs, single and multi-currency) and Settlement exchange rates — grouping the integer part (`1000000` → `1,000,000`) while keeping the caret in place, preserving the decimal point and trailing decimals (`1234.` → `1,234.`), accepting comma-decimal keyboards, and normalizing Persian/Arabic-Indic/full-width digits and separators (`۰۱۲۳۴۵۶۷۸۹`, `٠١٢٣٤٥٦٧٨٩`, `１２３４`) so stored numbers and all displayed amounts, reports, PNG/PDF exports and Excel sheets keep consistent 3-digit grouping. Privacy policy: [PRIVACY.md](PRIVACY.md) · store copy: [store/LISTING.md](store/LISTING.md).
- 🆕 **What's new in v1.2.3** — **Report PDF now includes the full text report:** underneath the last visual settlement card the PDF adds a divider + heading (*Full Text Report* / «متن کامل گزارش» / «النص الكامل للتقرير») and then renders the **exact same plain text as the *Text report* share option** with Android `StaticLayout` (Estedad font for Persian, RTL direction for فارسی/العربية, LTR for English, ~10.5 pt, 1.15 line spacing, same margins), paginating automatically line by line across as many A4 pages as needed without ever cutting a line in half. **Per-member exclusions inside a family for any expense:** in the add/edit expense dialog every included family now shows a compact chip (*Exclude members* / «مستثنی کردن فرد خاص» / «استثناء أفراد») that turns into a summary badge once active (e.g. `−۱ بزرگسال`, `−کودک ۲`); tapping it opens a clean dialog with an excluded-adults stepper strictly bounded `0 … family.adults`, one checkbox per child (each labelled with that child's own share weight), a live effective-share preview (`سهم مؤثر: ۲٫۵ از ۳٫۵`), a Clear action and a clear note when every member is excluded. Excluded members drop out of that expense's weight math while the rest of the family keeps its normal share (weight `0.0` when everyone is excluded; if every participating family ends up at `0.0` the payer bears the whole amount so sums stay exact: `sum(fairShares) == amount` and `sum(netBalances) == 0`). Stale values are clamped automatically after a family is edited, saved trips load unchanged (the new JSON fields are optional with defaults), and a compact exclusion note is shown on the expense card, the calculation-table cells (e.g. `−۱ب −ک۲`), the text report, the Report PDF, the calculation-table PNG/PDF and the Excel `.xlsx` labels. Privacy policy: [PRIVACY.md](PRIVACY.md) · store copy: [store/LISTING.md](store/LISTING.md).
- 🆕 **What's new in v1.2.2** — the Calculation table's `# / Expense` payer/amount subtitle now wraps cleanly over **two lines** with a wider first column; both **Share report** and **Export calculation table** now offer a third **PDF** option (Report PDF in A4 portrait, paginated by card with the Estedad font and RTL support; Table PDF on a custom full-width page), and checking 2–3 formats shares them together; the new teal-cyan `tt` two-way-arrow **logo** is used for the launcher (adaptive + round), the app toolbar and exported headers, with a 512×512 store icon in `store/icon-512.png`; **tablets and wide screens** keep the main content centered at up to 720dp wide while the Calculation table dialog still uses 96% of the screen. Privacy policy: [PRIVACY.md](PRIVACY.md) · store copy: [store/LISTING.md](store/LISTING.md).
- 🌐 **10-language UI with proper RTL** — English, فارسی, العربية, Español, Deutsch, Svenska, Français, 简体中文, 한국어 and 日本語, picked from a compact **dropdown menu** in Settings (System default + all 10 languages by native name). By default the app follows the phone's language, switches the layout direction (RTL/LTR) automatically, and uses the Gregorian calendar for the 7 new languages.
- 🎨 **Six Material 3 theme presets** — Teal, Ocean, Violet, Coral, Rose and Slate, applied instantly from Settings, plus a *delete all trips and data* reset that starts you with a fresh empty trip.

### Download & install

1. Download the latest APK: [**TripTreasurer-v1.2.4.apk**](https://github.com/amirkhorasani08/trip-treasurer/releases/download/latest/TripTreasurer-v1.2.4.apk) (about 5.5 MB — 5,727,401 bytes).
2. Open it on a phone running **Android 7.0 (API 24) or newer**.
3. If Android asks, allow installation from this source and confirm.

The APK is built automatically on every push to `main` and published on the [`latest` release page](https://github.com/amirkhorasani08/trip-treasurer/releases/tag/latest). v1.2.4 is signed with the same permanent release key (store-ready) as v1.2.3, v1.2.2, v1.2.1, v1.2.0, v1.1.0 and v1.0.1, so it updates cleanly on top of v1.2.3, v1.2.2, v1.2.1, v1.2.0, v1.1.0 or v1.0.1 without losing any data. If an earlier debug-signed v1.0.0 is still installed, uninstall it once before installing v1.2.4.

### How the split is calculated

1. **Share units per family** — every adult is worth 1 unit; every child is worth its own weight (or the family / global default, e.g. `0.5`). With *count all as full* on, every member counts as 1.
2. **Fair share per expense** — each expense is split among the families that share it (all families by default, or only the selected ones) in proportion to their share units.
3. **Initial fund (treasurer)** — families that hand money to the trip treasurer at the start record it per currency. For a non-treasurer family, *effective paid = direct expenses paid + initial fund given*; for the treasurer, *effective paid = direct expenses paid − total pool received*. In unified mode each contribution is converted with its currency’s exchange rate into the base currency.
4. **Balance per family** — `effective paid − fair share`, rounded to whole units with the largest-remainder method so the balances still sum to exactly zero.
5. **Final settlement** — the largest debtor always pays the largest creditor, repeated until every balance is zero. This greedy pairing settles the trip in as few transfers as possible.
6. **Multi-currency** — in per-currency mode every currency is calculated and settled on its own; in unified mode each expense is converted with its currency's exchange rate into the base currency and the whole calculation, including the minimum-transfer plan, is done in the base currency.
7. **Report** — the same numbers are exported as plain text: families, expenses, balances (with initial fund and pool lines when a treasurer exists) and the payment list.

### Tech stack

| Part | Details |
| --- | --- |
| Language & UI | Native Kotlin, Material 3 XML views with ViewBinding (no Compose) |
| SDK | `minSdk 24` (Android 7.0) · `targetSdk 34` · `compileSdk 34` · Java 17 |
| Build | Gradle 8.9 · Android Gradle Plugin 8.5.2 · Kotlin 1.9.24 · `gradle assembleRelease` (release-signed via GitHub Actions secrets) / `gradle assembleDebug` |
| Storage | `SharedPreferences` + `org.json` — one local JSON document, no database, no network |
| Libraries | AndroidX Core KTX 1.13.1 · AppCompat 1.7.0 · Material Components 1.12.0 · RecyclerView 1.3.2 · ConstraintLayout 2.1.4 · ConstraintLayout 2.1.4 |
| Localization | `res/values` (English, default) · `values-fa` (فارسی) · `values-ar` (العربية) · `values-es` (Español) · `values-de` (Deutsch) · `values-sv` (Svenska) · `values-fr` (Français) · `values-zh-rCN` (简体中文) · `values-ko` (한국어) · `values-ja` (日本語) |
| Persian font | [Estedad](https://github.com/aminabedi68/Estedad) (استعداد) by Amin Abedi — SIL Open Font License 1.1, bundled as static Regular/Medium/Bold weights and applied to the Persian theme |

### Build & CI

The GitHub Actions workflow [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml) runs on every push to `main` (and on manual dispatch):

1. Sets up JDK 17 and Gradle 8.9
2. Runs `gradle assembleRelease`, signed with the release key from the GitHub Actions secrets (falls back to `gradle assembleDebug` when the secrets are not configured)
3. Copies the APK to `dist/TripTreasurer-v<version>.apk` (for v1.2.4: `dist/TripTreasurer-v1.2.4.apk`)
4. Publishes it to the [`latest`](https://github.com/amirkhorasani08/trip-treasurer/releases/tag/latest) GitHub Release

To build locally:

```bash
git clone https://github.com/amirkhorasani08/trip-treasurer.git
cd trip-treasurer
gradle assembleDebug
# output: app/build/outputs/apk/debug/app-debug.apk
```

### Privacy

All data stays strictly on the device. Trips, families, expenses, any phone numbers you enter and your settings are stored only in the app's private `SharedPreferences` file. Nothing is uploaded, the app declares no permissions and makes no network requests. Read the full bilingual policy in [PRIVACY.md](PRIVACY.md).

### Project structure

```text
app/src/main/
├── java/com/amirkhorasani/triptreasurer/
│   ├── data/          Models (Trip, Family, Expense) and TripRepository (JSON storage + settlement maths)
│   ├── ui/            MainActivity and the Families, Expenses, Settlement tabs, PdfExports (offline PdfDocument report/table export)
│   └── util/          Fmt (number formats), CalendarUtil (Jalali / Hijri / Gregorian dates), Texts (report builder), ThemeManager, XlsxWriter (pure-Kotlin .xlsx export)
└── res/
    ├── values/        English (default)
    ├── values-fa/     فارسی
    ├── values-ar/     العربية
    ├── values-es/     Español
    ├── values-de/     Deutsch
    ├── values-sv/     Svenska
    ├── values-fr/     Français
    ├── values-zh-rCN/ 简体中文
    ├── values-ko/     한국어
    └── values-ja/     日本語
```

[↑ Back to top](#top)

---

<a id="persian"></a>

<div dir="rtl">

## فارسی

**برچسب‌ها:** `#اندروید` `#دنگ` `#مدیریت_خرج` `#سفر` `#خوابگاه` `#همخونه` `#تسویه_حساب` `#بودجه` `#آفلاین` `#اپلیکیشن` `#مادرخرج` `#چند_ارزی` `#خروجی_PDF` `#تبلت` `#آماده_فروشگاه`

**trip treasurer** یک اپلیکیشن اندرویدی کاملاً آفلاین برای تقسیم خرج‌های سفر بین چند خانواده یا گروه است. هر خرید را ثبت می‌کنید، سهم هر خانواده را بر اساس تعداد بزرگسال و کودکش حساب می‌کنید و در پایان سفر دقیقاً می‌بینید چه کسی به چه کسی چقدر بدهکار است — بدون اینترنت، بدون حساب کاربری و بدون نیاز به هیچ مجوزی. برای **خوابگاه، خانه دانشجویی و هم‌خانه‌ای‌ها** هم که اجاره و خرج ماهانه را تقسیم می‌کنند به‌خوبی کار می‌کند.

### امکانات

- 📶 **کاملاً آفلاین و خصوصی** — بدون اینترنت، بدون ثبت‌نام، بدون تبلیغات و بدون تحلیل داده؛ برنامه هیچ مجوزی از اندروید درخواست نمی‌کند.
- 🧳 **چند سفر هم‌زمان و تاریخچه سفرها** — چند سفر را کنار هم مدیریت کنید؛ سفر تمام‌شده را با «پایان و بایگانی» به تاریخچه بفرستید، گزارش سفرهای بایگانی‌شده را فقط‌خواندنی ببینید و هر سفر را بازگردانی، تغییر نام یا حذف کنید.
- 🏠 **خوابگاه، هم‌خونه‌ای‌ها و خانه مشترک** — نه فقط سفر خانوادگی: هر هم‌خانه را به‌صورت ۱ بزرگسال / ۰ کودک اضافه کنید، هر کس در خریدی شریک نبوده را از همان خرید کنار بگذارید، هر ماه یا دوره را یک سفر جدا حساب کنید، ماه‌های گذشته را بایگانی کنید و متن یا عکس تسویه هر ماه را مستقیم در گروه بفرستید.
- 👨‍👩‍👧 **خانواده‌ها با ضریب سهم انعطاف‌پذیر** — هر خانواده نام، تعداد بزرگسال و تعداد کودک دارد. هر کودک با ضریبی که خودتان تعیین می‌کنید حساب می‌شود (مثلاً ۰٫۵؛ هر عددی بزرگ‌تر از ۰ تا ۱)، هم به‌صورت یکجا برای همه خانواده‌ها و هم جداگانه برای هر خانواده؛ هر خانواده هم می‌تواند «همه اعضا کامل حساب شوند» را روشن کند. اگر خانواده‌ای چند کودک داشته باشد، **سهم هر کودک جداگانه پرسیده می‌شود** (کودک اول، کودک دوم، کودک سوم و…) تا مثلاً برای نوزاد ۰٫۲۵ و برای کودک بزرگ‌تر ۰٫۷۵ بگذارید؛ کارت خانواده وقتی همه ضریب‌ها یکسان باشند یک مقدار و در غیر این صورت فهرست ضریب‌ها را نشان می‌دهد. پیش‌نمایش زنده، تعداد سهم حاصل را همان‌طور که تایپ می‌کنید نشان می‌دهد.
- 💱 **چند ارزی برای هر سفر** — هر تعداد واحد پولی را برای سفر بنویسید (با ویرگول جدا کنید؛ مثلاً «لیر ترکیه، دلار امریکا، فرانک سویس» یا `USD, EUR, CHF`؛ پیش‌فرض از زبان برنامه پیروی می‌کند). هر خرید زیر فیلد مبلغ یک انتخابگر واحد پولی دارد: منوی کشویی وقتی سفر دو ارز یا بیشتر دارد، یا متن فقط‌خواندنی «واحد: تومان» وقتی فقط یک ارز دارد. تب تسویه حساب بین دو حالت جابه‌جا می‌شود: **جداگانه برای هر ارز** (محاسبه و بده‌بستان مستقل برای هر واحد پولی) یا **یکپارچه بر اساس ارز اصلی** (ارز اصلی را انتخاب کنید، نرخ هر ارز دیگر را وارد کنید و مبلغ کل تبدیل‌شده به ارز اصلی همراه با تفکیک هر ارز را همان لحظه ببینید).
- 👑 **مادرخرج سفر و پول اولیهٔ قابل ویرایش** — در فرم افزودن/ویرایش خانواده می‌توانید یک خانواده را به‌عنوان **مادرخرج** سفر مشخص کنید (فقط یک مادرخرج در هر سفر؛ روشن‌کردن آن برای خانوادهٔ دیگر نشان را جابه‌جا می‌کند). هر خانوادهٔ دیگر مبلغی را که در **ابتدای سفر** به مادرخرج داده ثبت می‌کند — برای هر واحد پولی یک فیلد جدا — و هر زمان (از کارت خانواده، فرم ویرایش خانواده یا خود تب تسویه حساب) حتی پس از ثبت خریدها قابل ویرایش است. هر کسی، مادرخرج یا بقیه، مثل قبل می‌تواند هر خریدی را پرداخت کند. محاسبه دقیق می‌ماند: «پرداختی مؤثر» هر خانوادهٔ غیر از مادرخرج برابر پرداخت مستقیم به‌علاوهٔ پول اولیه است و برای مادرخرج برابر پرداخت مستقیم منهای کل صندوق دریافتی؛ تراز = پرداختی مؤثر − سهم واقعی و جمع ترازها همیشه دقیقاً صفر می‌شود (اگر صندوق از کل هزینه بیشتر باشد، مادرخرج خودبه‌خود باید باقی پول هر خانواده را پس بدهد). تب تسویه حساب برای هر ارز کارت خلاصهٔ صندوق، پول اولیه و پرداختی مؤثر هر خانواده و نشان مادرخرج را نشان می‌دهد و با لمس ردیف پول اولیه می‌توانید همان‌جا ویرایشش کنید.
- 🛠️ **اصلاحات نسخه‌های ۱٫۲٫x** — پنجرهٔ **جدول محاسبات** حالا تقریباً تمام‌صفحه (۹۶٪ عرض) باز می‌شود و **کل عرض را پر می‌کند** و دیگر نیمهٔ خالی ندارد: `ScrollView` عمودی بیرون و `HorizontalScrollView` تمام‌عرض داخل آن قرار گرفته، عرض پوشش جدول هرگز از مجموع عرض ستون‌ها کمتر نمی‌شود و در فارسی/عربی اسکرول افقی دقیقاً از ستون `# / شرح خرید` (لبهٔ راست) شروع می‌شود؛ نوار دکمهٔ ثابت پایین یک دکمهٔ ۴۸dp **«اشتراک‌گذاری / خروجی»** (که قبلاً به یک نوار باریک له شده بود) و دکمهٔ ۴۸dp **«بستن»** دارد و بدنهٔ قابل اسکرول هیچ‌وقت جای آن‌ها را نمی‌خورد. ستون‌ها جمع‌وجورتر شدند (`# / شرح خرید` ۱۳۲dp و هر خانواده ۹۶dp) تا ۲ تا ۳ خانواده هم‌زمان روی صفحه جا شوند و بقیه با اسکرول افقی روان دیده شوند؛ **تصویر خروجی PNG** از یک ظرف تازه و خارج از صفحه **بدون هیچ محدودیت عرض** رندر می‌شود (اندازه‌گیری `UNSPECIFIED` تا همهٔ ستون‌ها و همهٔ ردیف‌ها — از جمله ردیف جدید **پول اولیه** — کنار هم و کامل باشند؛ فقط رزولوشن تصویر برای حافظه محدود می‌شود). جداکنندهٔ زیرنویس حالا خط تیرهٔ بلند است (`%1$s — %2$s` ← **«ترکیه — ۹ دی ۱۴۰۵»**) چون نقطهٔ `•` قبلی کنار `۹` شبیه صفر فارسی `۰` دیده می‌شد؛ تاریخ‌ها داخل محدودهٔ راست‌به‌چپ صریح (RLE…PDF) هم قرار می‌گیرند و روز هرگز با صفر پیشوند نوشته نمی‌شود؛ این اصلاح برای تاریخ‌های شمسی، قمری و میلادی در سراسر برنامه اعمال شده است.
- 📇 **افزودن از مخاطبین، بدون مجوز مخاطبین** — انتخابگر مخاطبین خود اندروید (`ACTION_PICK`) هم از دکمه «انتخاب از مخاطبین» داخل فرم افزودن/ویرایش خانواده استفاده می‌شود و هم از دکمه مستقیم «افزودن از مخاطبین» در تب خانواده‌ها؛ نام و شماره تماس مستقیم در فرم پر می‌شوند و برنامه به مجوز `READ_CONTACTS` نیازی ندارد. شماره تماس اختیاری است: با لمس شماره روی کارت خانواده صفحه تماس باز می‌شود (`ACTION_DIAL`) و دکمه پیامک کنار هر تسویه، پیام ازپیش‌نوشته برای بدهکار آماده می‌کند (`ACTION_SENDTO`).
- 🧾 **جدول خریدها با انتخابگر تاریخ** — برای هر خرید ثبت کنید: شرح کالا، مبلغ و واحد پولی آن، پرداخت‌کننده، اینکه همه خانواده‌ها در آن شریک باشند یا فقط چند خانواده انتخاب‌شده، یادداشت اختیاری و یک **فیلد تاریخ قابل لمس با انتخابگر تاریخ** (برای خرید جدید، امروز). تاریخ‌ها با تقویم فعال وارد و نمایش داده می‌شوند — **شمسی (هجری خورشیدی)**، **قمری (هجری قمری)** یا **میلادی** — که از تنظیمات انتخاب می‌شود؛ پیش‌فرض از زبان برنامه پیروی می‌کند (فارسی ← شمسی، عربی ← قمری، انگلیسی/سایر ← میلادی).
- ⚖️ **تسویه حساب پایان سفر** — مجموع هزینه سفر، مجموع سهم‌ها، هزینه هر سهم کامل و برای هر خانواده: پرداخت‌شده، سهم واقعی، مانده حساب و وضعیت طلبکار / بدهکار / تسویه‌شده، به‌همراه سهم هر بزرگسال و هر کودک. «بده‌بستان نهایی» با روش حریصانه و کمترین تعداد انتقال ساخته می‌شود (بزرگ‌ترین بدهکار به بزرگ‌ترین طلبکار می‌پردازد تا همه حساب‌ها صفر شود؛ حداکثر یک انتقال کمتر از تعداد خانواده‌های درگیر). مانده‌ها به روش بزرگ‌ترین باقیمانده به واحد صحیح گرد می‌شوند تا جمعشان دقیقاً صفر بماند. در حالت چندارزی، تسویه حساب به دو صورت «جداگانه برای هر ارز» یا «یکپارچه بر اساس ارز اصلی» با نرخ‌های ارز شما انجام می‌شود. وقتی سفر مادرخرج دارد، کارت هر خانواده **پول اولیهٔ داده‌شده** (برای مادرخرج: **صندوق دریافتی**) و **پرداختی مؤثر** را هم نشان می‌دهد تا همهٔ اعداد شفاف باشند.
- 📤 **اشتراک‌گذاری به‌صورت متن، عکس یا PDF** — در تب تسویه حساب، دکمه «اشتراک‌گذاری گزارش» یک پنجره انتخاب تمیز باز می‌کند: کل سفر (خانواده‌ها، خریدها، مانده‌ها و بده‌بستان نهایی) به‌صورت متن ساده، یا **تصویر کامل صفحه تسویه حساب**: سربرگ برند، کارت خلاصه **کل هزینه سفر** (مبلغ کل، مجموع سهم‌ها، هزینه هر سهم کامل)، وضعیت هر خانواده و بده‌بستان نهایی. در حالت چندارزیِ جداگانه، هر ارز بلوک کامل خودش را با کارت خلاصه مخصوص خود دارد و در حالت یکپارچه، مبلغ کل تبدیل‌شده و نرخ‌ها هم نمایش داده می‌شوند. در تصویر خروجی جهت راست‌به‌چپ/چپ‌به‌راست و جهت فلش‌ها صریحاً اعمال می‌شود (فلش‌ها دیگر برعکس نمی‌شوند) و در فارسی فونت استعداد استفاده می‌شود. گزینهٔ سوم **PDF گزارش** همان صفحه را به‌صورت PDF عمودی A4 و صفحه‌بندی‌شده با لوگوی جدید `tt` خروجی می‌گیرد. وقتی مادرخرج وجود دارد، گزارش متنی و تصویر خروجی هم نشان مادرخرج، خط صندوق دریافتی برای هر ارز و پول اولیه و پرداختی مؤثر هر خانواده را نشان می‌دهند.
- 🧮 **جدول محاسبات با خروجی عکس، اکسل و PDF** — دکمه «جدول محاسبات» زیر دکمه اشتراک‌گذاری، ماتریسی قابل اسکرول (افقی و عمودی) باز می‌کند: برای هر واحد پولی یک جدول با عنوان مشخص؛ ستون اول `#` و شرح خرید (با پرداخت‌کننده و مبلغ)، هر خانواده یک ستون، و در هر خرید سهم هر خانواده به‌همراه اثر علامت‌دار آن (سبز `+` وقتی بیش از سهمش پرداخته و قرمز `−` وقتی بدهکار است) و ردیف‌های پایانی **پرداختی**، **پول اولیه** (وقتی مادرخرج وجود دارد: `+` مبلغ داده‌شده برای هر خانواده و `−` کل صندوق برای مادرخرج تا جمع هر ستون به‌طور دیداری به **تراز** برسد)، **سهم واقعی** و **تراز**. دکمه «اشتراک‌گذاری / خروجی» سه گزینه دارد و می‌توانید یک یا چند مورد را تیک بزنید: **عکس (PNG)** که با جهت RTL/LTR صریح و فونت استعداد و **بدون محدودیت عرض** رندر می‌شود تا کل جدول (همهٔ خانواده‌ها و همهٔ ردیف‌ها) بدون بُرش باشد، و **فایل اکسل (.xlsx)** که یک ورک‌بوک واقعی (ساخته‌شده با Kotlin خالص و بدون کتابخانه) است: برای هر واحد پولی یک برگه، سربرگ پررنگ، خانه‌های عددی برای جمع‌زدن در اکسل، همان ردیف **پول اولیه** و نمایش برگه راست‌به‌چپ در فارسی و عربی؛ **PDF جدول** با `PdfDocument` داخلی اندروید و صفحه‌ای هم‌اندازهٔ جدول کامل و بدون محدودیت عرض ساخته می‌شود تا هیچ ستون خانواده‌ای بریده نشود.
- 🆕 **تغییرات نسخهٔ ۱٫۲٫۴** — **هفت زبان جدید (مجموعاً ۱۰ زبان):** ترجمهٔ کامل **اسپانیایی (Español)، آلمانی (Deutsch)، سوئدی (Svenska)، فرانسوی (Français)، چینی ساده‌شده (简体中文)، کره‌ای (한국어) و ژاپنی (日本語)** برای همهٔ ۳۲۰ رشتهٔ رابط کاربری، هر سه آرایهٔ نام ماه‌ها و همهٔ برچسب‌های جدول محاسبات، گزارش متنی، PDF گزارش، PDF جدول و فایل اکسل (`.xlsx`) اضافه شد؛ انتخابگر زبان در تنظیمات حالا یک **منوی کشویی** جمع‌وجور است که زبان فعلی را نشان می‌دهد و پیش‌فرض سیستم + هر ۱۰ زبان را با نام بومی هر زبان فهرست می‌کند، و فایل `locales_config.xml` این زبان‌ها را برای تنظیم زبان هر برنامه در اندروید ۱۳ به بالا ثبت می‌کند. زبان‌های جدید به‌طور پیش‌فرض تقویم میلادی و چیدمان چپ‌به‌راست دارند و از فونت‌های بومی اندروید برای چینی/کره‌ای/ژاپنی استفاده می‌شود (هیچ فونت بزرگی به APK اضافه نشده و استعداد فقط برای فارسی می‌ماند). **جداکنندهٔ سه رقم زنده:** کلاس `ThousandsTextWatcher` مبلغ‌ها را همان‌طور که تایپ می‌کنید قالب‌بندی می‌کند — مبلغ خرید، پول اولیهٔ داده‌شده به مادرخرج (در فرم افزودن/ویرایش خانواده و پنجرهٔ ویرایش سریع، تک‌ارزی و چندارزی) و فیلدهای نرخ ارز در تسویه — قسمت صحیح را سه‌رقمی جدا می‌کند (`1000000` ← `1,000,000`) و نشانگر تایپ را سر جایش نگه می‌دارد، نقطهٔ اعشار و رقم‌های اعشاری را حفظ می‌کند (`1234.` ← `1,234.`)، صفحه‌کلیدهای با ممیز اعشار ویرگولی را می‌پذیرد و رقم‌ها و جداکننده‌های فارسی/عربی/تمام‌عرض (`۰۱۲۳۴۵۶۷۸۹`، `٠١٢٣٤٥٦٧٨٩`، `۱۲۳۴`) را نرمال می‌کند تا اعداد ذخیره‌شده و همهٔ مبلغ‌های نمایشی، گزارش‌ها، خروجی‌های PNG/PDF و برگه‌های اکسل جداکنندهٔ سه‌رقمی یکسان داشته باشند. سیاست حریم خصوصی: [PRIVACY.md](PRIVACY.md) · متن فروشگاه: [store/LISTING.md](store/LISTING.md).
- 🆕 **تغییرات نسخهٔ ۱٫۲٫۳** — **PDF گزارش حالا متن کامل گزارش را هم دارد:** زیر آخرین کارت تصویریِ صفحهٔ تسویه حساب، یک خط جداکننده و عنوان «متن کامل گزارش» اضافه می‌شود و بعد **دقیقاً همان متنی که گزینهٔ «متن گزارش» اشتراک می‌گذارد** با `StaticLayout` اندروید (فونت استعداد برای فارسی، جهت راست‌به‌چپ برای فارسی/عربی و چپ‌به‌راست برای انگلیسی، قلم حدود ۱۰٫۵pt، فاصلهٔ خطوط ۱٫۱۵ و همان حاشیه‌ها) نوشته می‌شود و به‌صورت خط‌به‌خط در هر تعداد صفحهٔ A4 که لازم باشد ادامه پیدا می‌کند؛ هیچ خطی از وسط بریده نمی‌شود. **مستثنی کردن افراد خاص داخل یک خانواده برای هر خرید:** در پنجرهٔ افزودن/ویرایش خرید، کنار هر خانوادهٔ انتخاب‌شده یک دکمهٔ کوچک («مستثنی کردن فرد خاص») دیده می‌شود که بعد از انتخاب، به خلاصه‌ای مثل `−۱ بزرگسال` یا `−کودک ۲` تبدیل می‌شود؛ با لمس آن پنجره‌ای تمیز باز می‌شود با شمارندهٔ بزرگسالان مستثنی‌شده (فقط از ۰ تا تعداد بزرگسالان همان خانواده)، یک چک‌باکس برای هر کودک (با نمایش ضریب سهم همان کودک)، پیش‌نمایش زندهٔ سهم مؤثر (`سهم مؤثر: ۲٫۵ از ۳٫۵`)، دکمهٔ «پاک کردن» و یادآوری وقتی همهٔ اعضا مستثنی شده‌اند. اعضای مستثنی از محاسبهٔ وزن آن خرید کنار گذاشته می‌شوند و بقیهٔ خانواده سهم عادی خود را دارند (اگر همه مستثنی شوند وزن ۰ می‌شود و اگر همهٔ خانواده‌های شریک به ۰ برسند، پرداخت‌کننده کل مبلغ را می‌پذیرد تا جمع‌ها دقیق بمانند: `sum(fairShares) == amount` و `sum(netBalances) == 0`). اگر بعداً اعضای خانواده ویرایش شود، مقدارهای قدیمی خودکار محدود می‌شوند، سفرهای ذخیره‌شده بدون تغییر باز می‌شوند (فیلدهای جدید JSON اختیاری‌اند و مقدار پیش‌فرض دارند) و خلاصهٔ مستثنی‌ها روی کارت خرید، خانه‌های جدول محاسبات (مثل `−۱ب −ک۲`)، گزارش متنی، PDF گزارش، PNG/PDF جدول محاسبات و فایل اکسل (`.xlsx`) نمایش داده می‌شود. سیاست حریم خصوصی: [PRIVACY.md](PRIVACY.md) · متن فروشگاه: [store/LISTING.md](store/LISTING.md).
- 🆕 **تغییرات نسخهٔ ۱٫۲٫۲** — زیرنویس پرداخت‌کننده و مبلغ در ستون `# / شرح خرید` جدول محاسبات حالا **دوخطی** نمایش داده می‌شود و ستون اول پهن‌تر شده است؛ پنجره‌های **اشتراک‌گذاری گزارش** و **خروجی جدول محاسبات** هر دو گزینهٔ سوم **PDF** دارند («PDF گزارش» به‌صورت A4 عمودی و صفحه‌بندی‌شده با فونت استعداد و پشتیبانی راست‌به‌چپ، و «PDF جدول» با صفحهٔ اختصاصی هم‌عرض جدول کامل)؛ با تیک زدن ۲ یا ۳ قالب، فایل‌ها با هم به اشتراک گذاشته می‌شوند. لوگوی جدید **سبزآبی `tt` با فلش دوطرفه** در آیکون برنامه (ساده، گرد و تطبیقی)، نوار بالای برنامه و سربرگ خروجی‌ها اعمال شد و آیکون ۵۱۲×۵۱۲ فروشگاه در `store/icon-512.png` قرار دارد. **تبلت و نمایشگر عریض:** محتوای اصلی روی صفحه‌های عریض در ستونی وسط‌چین با حداکثر عرض ۷۲۰dp نمایش داده می‌شود و پنجرهٔ جدول محاسبات همچنان ۹۶٪ عرض صفحه را می‌گیرد. سیاست حریم خصوصی: [PRIVACY.md](PRIVACY.md) · متن فروشگاه: [store/LISTING.md](store/LISTING.md).
- 🌐 **رابط ۱۰زبانه با راست‌به‌چپ درست** — انگلیسی، فارسی، عربی، اسپانیایی، آلمانی، سوئدی، فرانسوی، چینی ساده‌شده، کره‌ای و ژاپنی که از **منوی کشویی** جمع‌وجور تنظیمات انتخاب می‌شوند (پیش‌فرض سیستم + هر ۱۰ زبان با نام بومی). زبان پیش‌فرض از زبان گوشی پیروی می‌کند، جهت چیدمان (RTL/LTR) خودکار عوض می‌شود و تقویم پیش‌فرض هفت زبان جدید میلادی است.
- 🎨 **شش رنگ‌بندی Material 3** — سبزابی، آبی اقیانوسی، بنفش، نارنجی مرجانی، صورتی سرخابی و خاکستری ذغالی که بلافاصله از تنظیمات اعمال می‌شوند، به‌همراه گزینه «حذف همه سفرها و داده‌ها» برای شروع دوباره با یک سفر خالی.

### دانلود و نصب

1. آخرین نسخه را دانلود کنید: [**TripTreasurer-v1.2.4.apk**](https://github.com/amirkhorasani08/trip-treasurer/releases/download/latest/TripTreasurer-v1.2.4.apk) (حدود ۵٫۵ مگابایت — ۵٬۷۲۷٬۴۰۱ بایت).
2. فایل را روی گوشی‌ای با **اندروید ۷٫۰ (API 24) یا جدیدتر** باز کنید.
3. اگر اندروید اجازه خواست، نصب از این منبع را تأیید کنید.

این فایل APK با هر push روی شاخه `main` به‌طور خودکار ساخته و در [صفحه انتشار `latest`](https://github.com/amirkhorasani08/trip-treasurer/releases/tag/latest) منتشر می‌شود. نسخهٔ ۱٫۲٫۴ با همان کلید دائمی (release key) نسخه‌های ۱٫۲٫۳، ۱٫۲٫۲، ۱٫۲٫۱، ۱٫۲٫۰، ۱٫۱٫۰ و ۱٫۰٫۱ امضا شده و آمادهٔ انتشار در مارکت است؛ بنابراین مستقیم روی ۱٫۲٫۳، ۱٫۲٫۲، ۱٫۲٫۱، ۱٫۲٫۰، ۱٫۱٫۰ یا ۱٫۰٫۱ نصب می‌شود و همهٔ داده‌ها حفظ می‌شوند. اگر نسخهٔ قدیمی ۱٫۰٫۰ با امضای debug هنوز روی گوشی نصب است، پیش از نصب ۱٫۲٫۴ یک‌بار آن را حذف کنید.

### سهم‌ها چگونه حساب می‌شود؟

1. **واحد سهم هر خانواده** — هر بزرگسال ۱ واحد است و هر کودک به‌اندازه ضریب خودش (یا ضریب پیش‌فرض خانواده / کل، مثلاً ۰٫۵). با روشن بودن «همه اعضا کامل حساب شوند»، هر نفر ۱ واحد کامل دارد.
2. **سهم هر خرید** — هر خرید بین خانواده‌هایی که در آن شریک‌اند (همه خانواده‌ها یا فقط خانواده‌های انتخاب‌شده) به نسبت واحد سهمشان تقسیم می‌شود.
3. **پول اولیه (مادرخرج)** — خانواده‌هایی که ابتدای سفر به مادرخرج پول داده‌اند آن را برای هر ارز ثبت می‌کنند. برای هر خانوادهٔ غیر از مادرخرج «پرداختی مؤثر = پرداخت مستقیم + پول اولیهٔ داده‌شده» و برای مادرخرج «پرداختی مؤثر = پرداخت مستقیم − کل صندوق دریافتی». در حالت یکپارچه هر سهم اولیه با نرخ ارز خودش به ارز اصلی تبدیل می‌شود.
4. **مانده هر خانواده** — «پرداختی مؤثر − سهم واقعی»، که به روش بزرگ‌ترین باقیمانده به واحد صحیح گرد می‌شود تا جمع مانده‌ها دقیقاً صفر بماند.
5. **بده‌بستان نهایی** — بزرگ‌ترین بدهکار همیشه به بزرگ‌ترین طلبکار می‌پردازد و این کار تا صفر شدن همه مانده‌ها ادامه پیدا می‌کند؛ نتیجه، تسویه با کمترین تعداد انتقال است.
6. **چندارزی** — در حالت «جداگانه برای هر ارز» هر واحد پولی مستقل حساب و تسویه می‌شود؛ در حالت «یکپارچه بر اساس ارز اصلی» هر خرید (و هر سهم اولیه) با نرخ ارز خودش به ارز اصلی تبدیل و کل محاسبه و بده‌بستان به ارز اصلی انجام می‌شود.
7. **گزارش** — همین اعداد به‌صورت متن ساده برای اشتراک‌گذاری آماده می‌شوند: خانواده‌ها، خریدها، مانده‌ها (با خط صندوق و پول اولیه وقتی مادرخرج هست) و فهرست پرداخت‌ها.

### مشخصات فنی

| بخش | جزئیات |
| --- | --- |
| زبان و رابط کاربری | Kotlin بومی، ویوهای Material 3 با ViewBinding (بدون Compose) |
| SDK | `minSdk 24` (اندروید ۷٫۰) · `targetSdk 34` · `compileSdk 34` · Java 17 |
| ساخت | Gradle 8.9 · Android Gradle Plugin 8.5.2 · Kotlin 1.9.24 · `gradle assembleRelease` (با امضای دائمی از GitHub Actions secrets) / `gradle assembleDebug` |
| ذخیره‌سازی | `SharedPreferences` + `org.json` — یک سند JSON محلی، بدون پایگاه داده و بدون شبکه |
| کتابخانه‌ها | AndroidX Core KTX 1.13.1 · AppCompat 1.7.0 · Material Components 1.12.0 · RecyclerView 1.3.2 · ConstraintLayout 2.1.4 · ConstraintLayout 2.1.4 |
| چندزبانه | `res/values` (انگلیسی، پیش‌فرض) · `values-fa` (فارسی) · `values-ar` (عربی) · `values-es` (اسپانیایی) · `values-de` (آلمانی) · `values-sv` (سوئدی) · `values-fr` (فرانسوی) · `values-zh-rCN` (چینی ساده‌شده) · `values-ko` (کره‌ای) · `values-ja` (ژاپنی) |
| فونت فارسی | [استعداد (Estedad)](https://github.com/aminabedi68/Estedad) از امین عابدی — مجوز SIL OFL 1.1، همراه وزن‌های ثابت Regular/Medium/Bold و اعمال‌شده روی تم فارسی |

### ساخت و CI

ورک‌فلوی GitHub Actions در [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml) با هر push روی شاخه `main` (و با اجرای دستی) اجرا می‌شود:

1. JDK 17 و Gradle 8.9 را نصب می‌کند
2. `gradle assembleRelease` را با کلید امضای دائمی از GitHub Actions secrets اجرا می‌کند (اگر secretها تنظیم نشده باشند، `gradle assembleDebug`)
3. فایل APK را به `dist/TripTreasurer-v<version>.apk` کپی می‌کند (برای نسخهٔ ۱٫۲٫۴: `dist/TripTreasurer-v1.2.4.apk`)
4. آن را در انتشار [`latest`](https://github.com/amirkhorasani08/trip-treasurer/releases/tag/latest) گیت‌هاب قرار می‌دهد

برای ساخت روی سیستم خودتان:

```bash
git clone https://github.com/amirkhorasani08/trip-treasurer.git
cd trip-treasurer
gradle assembleDebug
# خروجی: app/build/outputs/apk/debug/app-debug.apk
```

### حریم خصوصی

همه داده‌ها فقط روی خود گوشی می‌مانند. سفرها، خانواده‌ها، خریدها، شماره‌هایی که وارد می‌کنید و تنظیمات، تنها در فایل خصوصی `SharedPreferences` برنامه ذخیره می‌شوند؛ هیچ داده‌ای جایی ارسال نمی‌شود و برنامه هیچ مجوزی اعلام نکرده و هیچ درخواست شبکه‌ای ندارد. متن کامل دوزبانه در [PRIVACY.md](PRIVACY.md) در دسترس است.

### ساختار پروژه

```text
app/src/main/
├── java/com/amirkhorasani/triptreasurer/
│   ├── data/          مدل‌ها (Trip، Family، Expense) و TripRepository (ذخیره‌سازی JSON و محاسبات تسویه)
│   ├── ui/            MainActivity و سه تب خانواده‌ها، خریدها و تسویه حساب، PdfExports (خروجی PDF گزارش و جدول)
│   └── util/          Fmt (قالب اعداد)، CalendarUtil (تاریخ شمسی/قمری/میلادی)، Texts (ساخت گزارش)، ThemeManager، XlsxWriter (خروجی ‎.xlsx با Kotlin خالص)
└── res/
    ├── values/        انگلیسی (پیش‌فرض)
    ├── values-fa/     فارسی
    ├── values-ar/     عربی
    ├── values-es/     اسپانیایی
    ├── values-de/     آلمانی
    ├── values-sv/     سوئدی
    ├── values-fr/     فرانسوی
    ├── values-zh-rCN/ چینی ساده‌شده
    ├── values-ko/     کره‌ای
    └── values-ja/     ژاپنی
```

[↑ بازگشت به بالا](#top)

</div>

---

<a id="arabic"></a>

<div dir="rtl">

## العربية

**الوسوم:** `#أندرويد` `#تقسيم_المصاريف` `#مصاريف_السفر` `#السكن_الجامعي` `#زملاء_السكن` `#تصفية_الحسابات` `#ميزانية` `#بدون_إنترنت` `#أمين_الصندوق` `#تعدد_العملات` `#PDF` `#الأجهزة_اللوحية`

**trip treasurer** تطبيق أندرويد يعمل دون إنترنت بالكامل لتقسيم مصاريف الرحلات بين العائلات والمجموعات. سجّل كل ما يُشترى، واحسب حصة كل عائلة بحسب عدد البالغين والأطفال فيها، وفي نهاية الرحلة ترى بالضبط من يدين لمن وبكم — بلا إنترنت، وبلا حساب مستخدم، وبلا أي إذن تشغيل. وهو مناسب أيضًا لـ**السكن الجامعي وزملاء السكن والشقق المشتركة** الذين يقسمون الإيجار والمشتريات والفواتير الشهرية.

### أبرز الميزات

- 📶 **يعمل دون إنترنت ويحمي خصوصيتك** — لا إنترنت، ولا تسجيل، ولا إعلانات ولا تتبّع؛ والتطبيق لا يعلن أي أذونات على الإطلاق.
- 🧳 **عدة رحلات وسجل للرحلات** — أدِر عدة رحلات في الوقت نفسه، وأنهِ الرحلة المنتهية بخيار «إنهاء وأرشفة» لتنقلها إلى سجل الرحلات، واطّلع على تقارير الرحلات المؤرشفة للقراءة فقط، وأعِد تنشيط أي رحلة أو أعد تسميتها أو احذفها.
- 🏠 **السكن الجامعي وزملاء السكن والشقق المشتركة** — ليس للرحلات العائلية فقط: أضف كل زميل سكن كبالغ واحد / ٠ أطفال، وأزل من لم يشارك في مشترى معين من ذلك المشترى، واجعل كل شهر أو دورة فاتورة رحلة مستقلة، وأرشف الأشهر السابقة، وأرسل نص أو صورة تسوية الشهر مباشرة إلى مجموعة السكن.
- 👨‍👩‍👧 **العائلات بأوزان حصص مرنة** — لكل عائلة اسم وعدد البالغين وعدد الأطفال. يُحسب كل طفل بوزن تحدده أنت (مثل ٠٫٥؛ أي قيمة أكبر من ٠ وحتى ١)، سواء مرة واحدة لجميع العائلات أو لكل عائلة على حدة، ويمكن لكل عائلة تشغيل «احسب جميع الأعضاء كاملين». وإذا كان للعائلة أكثر من طفل فـ**يُسأل عن وزن كل طفل على حدة** (الطفل الأول، الطفل الثاني، الطفل الثالث…) فيمكن جعل وزن الرضيع ٠٫٢٥ ووزن الطفل الأكبر ٠٫٧٥؛ وتعرض بطاقة العائلة قيمة واحدة عندما تتساوى الأوزان وقائمة الأوزان عند اختلافها. وتعرض المعاينة الفورية وحدات الحصص الناتجة أثناء الكتابة.
- 💱 **رحلات متعددة العملات** — اكتب أي عدد من العملات للرحلة (مفصولة بفواصل، مثل «دولار، ليرة تركية، فرنك سويسري» أو `USD, EUR, CHF`؛ والافتراضي يتبع لغة التطبيق). ولكل مشترى تحت حقل المبلغ منتقي عملة: قائمة منسدلة عندما تستخدم الرحلة عملتين أو أكثر، أو حقل للقراءة فقط «العملة: تومان» عندما تكون بعملة واحدة. ويبدّل تبويب التسوية بين وضعين: **لكل عملة منفردة** (حساب وتسوية مستقلة لكل عملة) أو **موحّد بالعملة الأساسية** (اختر العملة الأساسية وأدخل سعر صرف كل عملة أخرى لترى فورًا الإجمالي المحوَّل بالعملة الأساسية مع تفصيل كل عملة).
- 👑 **أمين الصندوق (مادرخرج) والمبلغ الأولي القابل للتعديل** — حدّد عائلة واحدة كـ**أمين صندوق** الرحلة من نموذج إضافة/تعديل العائلة (أمين واحد فقط لكل رحلة؛ وتشغيل الخيار لعائلة أخرى ينقل الشارة). وتسجّل كل عائلة أخرى ما دفعته لأمين الصندوق في **بداية الرحلة** — حقل لكل عملة — ويمكن تعديله في أي وقت (من بطاقة العائلة أو نموذج تعديل العائلة أو تبويب التسوية) حتى بعد إدخال المشتريات. وما زال بإمكان الجميع، أمين الصندوق وغيره، دفع أي مشترى كالمعتاد. والحساب يبقى دقيقًا: «المدفوع الفعلي» للعائلة غير أمين الصندوق يساوي مصاريفها المباشرة زائد مبلغها الأولي، ولأمين الصندوق يساوي مصاريفه المباشرة ناقص إجمالي ما استلمه من صندوق العائلات؛ وصافي الرصيد = المدفوع الفعلي − الحصة العادلة، ويبقى مجموع الأرصدة صفرًا تمامًا (فإذا زاد الصندوق على تكلفة الرحلة يظهر أمين الصندوق تلقائيًا مدينًا بردّ الفائض لكل عائلة). ويعرض تبويب التسوية بطاقة ملخص للصندوق لكل عملة، والمبلغ الأولي والمدفوع الفعلي لكل عائلة، وشارة أمين الصندوق، ويُفتح تعديل المبلغ الأولي بالضغط على صفّه هناك.
- 🛠️ **إصلاحات الإصدارين 1.2.x** — نافذة **جدول الحسابات** تُفتح الآن شبه ملء الشاشة (٩٦٪ من العرض) و**تملأ العرض كله** بلا نصف فارغ: `ScrollView` عمودي في الخارج و`HorizontalScrollView` بعرض كامل في الداخل، وعرض غلاف الجدول لا يقلّ أبدًا عن مجموع أعرض الأعمدة، وفي العربية والفارسية يبدأ التمرير الأفقي تمامًا من عمود `# / المشترى` عند الحافة اليمنى؛ وشريط الأزرار الثابت في الأسفل يحمل زر **«تصدير / مشاركة»** بارتفاع ٤٨dp (كان قد انسحق إلى شريط رفيع) وزر **«إغلاق»** بارتفاع ٤٨dp، ولا يستطيع جسم الجدول القابل للتمرير سلب المساحة منهما. وضُيّقت الأعمدة (`# / المشترى` ١٣٢dp وكل عائلة ٩٦dp) لتظهر عائلتان إلى ثلاث على الشاشة مع تمرير أفقي سلس يكشف الباقي؛ و**صورة التصدير PNG** تُرسم من حاوية جديدة خارج الشاشة **وبلا أي تقييد للعرض** (قياس `UNSPECIFIED` لتظهر جميع الأعمدة وكل الصفوف — بما فيها صف **المبلغ الأولي** الجديد — متجاورة وكاملة كما لو فُتحت على شاشة عريضة بلا حدود؛ ولا يُحدّ إلا دقة الصورة للحفاظ على الذاكرة). وفاصل العنوان الفرعي أصبح شرطة طويلة (`%1$s — %2$s` ← **«ترکیه — ۹ دی ۱۴۰۵»**) لأن النقطة `•` القديمة بجانب `۹` كانت تبدو كصفر فارسي `۰`؛ كما أصبحت التواريخ داخل نطاق RTL صريح (RLE…PDF) واليوم لا يُكتب بصفر بادئ أبدًا، ويُطبَّق ذلك على التواريخ الهجرية الشمسية والقمرية والميلادية في كل أنحاء التطبيق.
- 📇 **إضافة من جهات الاتصال دون إذن جهات الاتصال** — يُستخدم منتقي جهات الاتصال الخاص بالنظام (`ACTION_PICK`) من زر «اختيار من جهات الاتصال» داخل نموذج إضافة/تعديل العائلة ومن زر «إضافة من جهات الاتصال» المباشر في تبويب العائلات، فيُملأ الاسم ورقم الهاتف مباشرة، دون طلب إذن `READ_CONTACTS`. رقم الهاتف اختياري: المسّه على بطاقة العائلة لفتح شاشة الاتصال (`ACTION_DIAL`)، واستخدم زر الرسالة النصية بجانب كل تسوية لفتح رسالة جاهزة للمدين (`ACTION_SENDTO`).
- 🧾 **جدول المشتريات مع منتقي تاريخ** — سجّل كل عملية شراء مع الوصف والمبلغ وعملته والدافع، وسواء اشتركت فيها جميع العائلات أم مجموعة مختارة فقط، وملاحظة اختيارية و**حقل تاريخ قابل للنقر مع منتقي تاريخ** (مملوء بتاريخ اليوم للمشتريات الجديدة). تُدخل التواريخ وتُعرض بالتقويم النشط — **هجري شمسي** أو **هجري قمري** أو **ميلادي** — المختار من الإعدادات؛ والافتراضي يتبع لغة التطبيق (الفارسية ← شمسي، العربية ← قمري، الإنجليزية/غيرها ← ميلادي).
- ⚖️ **تسوية نهاية الرحلة** — إجمالي تكلفة الرحلة، ومجموع وحدات الحصص، وتكلفة كل حصة كاملة، ولكل عائلة: المدفوع والحصة العادلة والرصيد والحالة (دائن / مدين / مسوّى)، إضافةً إلى تكلفة كل بالغ وكل طفل. وتُبنى «التسوية النهائية» بطريقة جشعة بأقل عدد من التحويلات (أكبر مدين يدفع لأكبر دائن حتى تتساوى جميع الأرصدة؛ بعدد تحويلات يقل بواحد على الأكثر عن عدد العائلات المشتركة). وتُقرَّب الأرصدة إلى وحدة صحيحة بطريقة أكبر باقٍ بحيث يبقى مجموعها صفرًا تمامًا. وفي وضع تعدد العملات تتوفر التسوية لكل عملة منفردة أو موحّدة بالعملة الأساسية بأسعار الصرف التي تدخلها. وعندما يكون في الرحلة أمين صندوق، تعرض بطاقة كل عائلة أيضًا **المبلغ الأولي المدفوع** (ولأمين الصندوق: **ما استلمه الصندوق**) و**المدفوع الفعلي** لتكون كل الأرقام واضحة تمامًا.
- 📤 **المشاركة كنص أو صورة أو PDF** — في تبويب التسوية يفتح زر «مشاركة التقرير» نافذة اختيار أنيقة: الرحلة كاملة (العائلات، المشتريات، الأرصدة والتسوية النهائية) كنص عادي، أو **صورة كاملة لصفحة التسوية**: ترويسة التطبيق، وبطاقة **إجمالي تكلفة الرحلة** (الإجمالي، مجموع الحصص، تكلفة كل حصة كاملة)، وأرصدة العائلات والتحويلات النهائية. في وضع العملات المنفردة تحصل كل عملة على كتلة كاملة ببطاقة إجمالي خاصة بها، وفي الوضع الموحّد يظهر الإجمالي المحوَّل وأسعار الصرف. تُفرض على الصورة جهة RTL/LTR واتجاه الأسهم صراحةً (فلا تنعكس الأسهم بعد الآن) ويُستخدم خط استعداد في الفارسية. وعند وجود أمين صندوق، يتضمن التقرير النصي وصورة التصدير أيضًا شارة أمين الصندوق، وسطر ما استلمه الصندوق لكل عملة، والمبلغ الأولي والمدفوع الفعلي لكل عائلة. ويضيف الخيار الثالث **ملف PDF للتقرير** الصفحة نفسها كملف PDF عمودي بمقاس A4 ومقسّم إلى صفحات، مع شعار `tt` الجديد.
- 🧮 **جدول الحسابات بتصدير صورة وإكسل وPDF** — يفتح زر «جدول الحسابات» أسفل زر المشاركة مصفوفة قابلة للتمرير أفقيًا وعموديًا: جدول بعنوان واضح لكل عملة؛ العمود الأول `#` ووصف المشترى (مع الدافع والمبلغ)، وكل عائلة عمود، وفي كل مشترى حصة كل عائلة مع أثرها الموقَّع (أخضر `+` إذا دفع أكثر من حصته وأحمر `−` إذا كان مدينًا)، وصفوف أخيرة **المدفوع** و**المبلغ الأولي** (عند وجود أمين صندوق: `+` مبلغ العائلة المساهم و`−` إجمالي الصندوق لأمين الصندوق ليجمع كل عمود بصريًا إلى **صافي الرصيد**) و**الحصة العادلة** و**صافي الرصيد**. زر «تصدير / مشاركة» يعرض ثلاثة خيارات يمكن تيك واحد أو أكثر منها: **صورة (PNG)** تُرسم باتجاه RTL/LTR صريح وخط استعداد **وبلا تقييد للعرض** لتظهر كل العائلات وكل الصفوف بلا بتر، و**ملف إكسل (.xlsx)** وهو مصنّف حقيقي (مبني بـ Kotlin خالص بلا مكتبات): ورقة عمل لكل عملة، وترويسة عريضة، وخلايا رقمية تجمعها إكسل بسهولة، ونفس صف **المبلغ الأولي**، وعرض ورقة من اليمين إلى اليسار للفارسية والعربية؛ ويُبنى **ملف PDF للجدول** بمكوّن `PdfDocument` المدمج في أندرويد وصفحة مخصّصة بعرض الجدول الكامل غير المقيَّد حتى لا يُقتطع أي عمود عائلة.
- 🆕 **ما الجديد في الإصدار 1.2.4** — **سبع لغات جديدة (المجموع ١٠ لغات):** ترجمات كاملة لـ**الإسبانية (Español) والألمانية (Deutsch) والسويدية (Svenska) والفرنسية (Français) والصينية المبسطة (简体中文) والكورية (한국어) واليابانية (日本語)** تغطي جميع سلاسل الواجهة البالغ عددها ٣٢٠ سلسلة، ومصفوفات أسماء الأشهر الثلاث، وكل تسميات جدول الحسابات والتقرير النصي وملف PDF للتقرير وملف PDF للجدول وملف إكسل (`.xlsx`)؛ وأصبح منتقي اللغة في الإعدادات **قائمة منسدلة** أنيقة تعرض اللغة الحالية وتسرد افتراضي النظام وجميع اللغات العشر بأسمائها الأصلية، ويسجّل ملف `locales_config.xml` هذه اللغات لإعداد لغة كل تطبيق في أندرويد 13 وما بعده. تستخدم اللغات الجديدة افتراضيًا التقويم الميلادي واتجاه LTR وتعتمد على خطوط أندرويد المدمجة للصينية والكورية واليابانية (دون إضافة خطوط كبيرة إلى الـ APK؛ ويبقى استعداد للفارسية فقط). **فواصل الآلاف الثلاثية الفورية:** يقوم `ThousandsTextWatcher` بتنسيق حقول المبالغ أثناء الكتابة — مبلغ المشترى، والمبلغ الأولي المدفوع لأمين الصندوق (في نموذج إضافة/تعديل العائلة ونافذة التعديل السريع، بعملة واحدة أو عدة عملات) وحقول أسعار الصرف في التسوية — فيفصل الجزء الصحيح بفواصل ثلاثية (`1000000` ← `1,000,000`) ويُبقي مؤشر الكتابة في موضعه، ويحافظ على الفاصلة العشرية والأرقام بعدها (`1234.` ← `1,234.`)، ويقبل لوحات المفاتيح ذات الفاصلة العشرية، ويوحّد الأرقام والفواصل الفارسية/العربية/العريضة (`۰۱۲۳۴۵۶۷۸۹`، `٠١٢٣٤٥٦٧٨٩`، `۱۲۳۴`) لتبقى الأرقام المحفوظة وكل المبالغ المعروضة والتقارير وتصديرات PNG/PDF وملفات إكسل بفواصل آلاف ثلاثية متسقة. سياسة الخصوصية: [PRIVACY.md](PRIVACY.md) · نص المتجر: [store/LISTING.md](store/LISTING.md).
- 🆕 **ما الجديد في الإصدار 1.2.3** — **ملف PDF للتقرير أصبح يحتوي النص الكامل للتقرير:** أسفل آخر بطاقة مرئية في صفحة التسوية يُضاف خط فاصل وعنوان «النص الكامل للتقرير»، ثم يُكتب **نفس النص الذي يشاركه خيار «التقرير النصي» تمامًا** باستخدام `StaticLayout` في أندرويد (خط استعداد للفارسية، واتجاه من اليمين إلى اليسار للفارسية والعربية ومن اليسار إلى اليمين للإنجليزية، بحجم نحو ١٠٫٥pt وتباعد أسطر ١٫١٥ ونفس الهوامش)، ويتوزّع تلقائيًا سطرًا بسطر على أي عدد من صفحات A4 مطلوب دون قطع أي سطر من منتصفه. **استثناء أفراد معيّنين داخل العائلة لأي مشترى:** في نافذة إضافة/تعديل المشترى تظهر بجانب كل عائلة مشاركة شريحة صغيرة («استثناء أفراد») تتحول عند التفعيل إلى ملخص مثل `−١ بالغ` أو `−طفل ٢`؛ بالضغط عليها تُفتح نافذة أنيقة فيها عدّاد للبالغين المستثنين (من ٠ إلى عدد بالغي العائلة فقط)، ومربع اختيار لكل طفل (يظهر بجانبه وزن حصة ذلك الطفل)، ومعاينة فورية للحصة الفعلية (`الحصة الفعلية: ٢٫٥ من ٣٫٥`)، وزر «مسح»، وتنبيه عندما يُستثنى جميع الأفراد. يُستبعد الأفراد المستثنون من حساب وزن ذلك المشترى بينما تحتفظ بقية العائلة بحصتها العادية (الوزن ٠٫٠ إذا استُثنوا جميعًا، وإذا صارت أوزان كل العائلات المشاركة ٠٫٠ يتحمّل الدافع المبلغ كاملًا لتبقى المجاميع دقيقة: `sum(fairShares) == amount` و`sum(netBalances) == 0`). تُقيَّد القيم القديمة تلقائيًا بعد تعديل أعضاء العائلة، وتُفتح الرحلات المحفوظة كما هي (حقول JSON الجديدة اختيارية وبقيم افتراضية)، وتظهر ملاحظة مختصرة للاستثناءات على بطاقة المشترى وخلايا جدول الحسابات (مثل `−١ب −ط٢`) والتقرير النصي وملف PDF للتقرير وصورة/ملف PDF لجدول الحسابات وتسميات ملف إكسل (`.xlsx`). سياسة الخصوصية: [PRIVACY.md](PRIVACY.md) · نص المتجر: [store/LISTING.md](store/LISTING.md).
- 🆕 **ما الجديد في الإصدار 1.2.2** — أصبح العنوان الفرعي للدافع والمبلغ في عمود `# / المشترى` بجدول الحسابات يلتف على **سطرين** مع عمود أول أوسع؛ وتضيف نافذتا **مشاركة التقرير** و**تصدير جدول الحسابات** خيارًا ثالثًا **PDF** (تقرير PDF بمقاس A4 عمودي ومقسّم حسب البطاقات بخط استعداد ودعم RTL، وجدول PDF بصفحة مخصّصة بعرض الجدول الكامل)، وعند تيك 2–3 صيغ تُشارَك الملفات معًا؛ ويُستخدم شعار `tt` الجديد **باللون الأخضر المزرق وسهم ذي اتجاهين** في أيقونة التطبيق (عادية ودائرية وتكيّفية) وشريط التطبيق وترويسات التصدير، مع أيقونة متجر 512×512 في `store/icon-512.png`؛ وعلى **الأجهزة اللوحية والشاشات العريضة** يبقى المحتوى الرئيسي في منتصف الشاشة بعرض أقصى 720dp بينما تستفيد نافذة جدول الحسابات من 96% من عرض الشاشة. سياسة الخصوصية: [PRIVACY.md](PRIVACY.md) · نص المتجر: [store/LISTING.md](store/LISTING.md).
- 🌐 **واجهة بعشر لغات ودعم صحيح للاتجاه** — العربية والإنجليزية والفارسية والإسبانية والألمانية والسويدية والفرنسية والصينية المبسطة والكورية واليابانية، تُختار من **قائمة منسدلة** أنيقة في الإعدادات (افتراضي النظام + كل اللغات العشر بأسمائها الأصلية). تتبع اللغة الافتراضية لغة الهاتف ويتغيّر اتجاه الواجهة (RTL/LTR) تلقائيًا، والتقويم الافتراضي للغات السبع الجديدة ميلادي.
- 🎨 **ستة ألوان Material 3 جاهزة** — أخضر مزرق، وأزرق محيطي، وبنفسجي، وبرتقالي مرجاني، ووردي داكن، ورمادي فحمي، تُطبَّق فورًا من الإعدادات، مع خيار «حذف جميع الرحلات والبيانات» للبدء برحلة فارغة جديدة.

### التنزيل والتثبيت

1. نزّل أحدث نسخة: [**TripTreasurer-v1.2.4.apk**](https://github.com/amirkhorasani08/trip-treasurer/releases/download/latest/TripTreasurer-v1.2.4.apk) (نحو ٥٫٥ ميغابايت — ٥٬٧٢٧٬٤٠١ بايت).
2. افتح الملف على هاتف يعمل بـ **أندرويد 7.0 (API 24) أو أحدث**.
3. إذا طلب أندرويد السماح بالتثبيت من هذا المصدر، فاقبل وأكمل التثبيت.

يُبنى ملف APK تلقائيًا مع كل عملية push إلى الفرع `main` ويُنشر في [صفحة الإصدار `latest`](https://github.com/amirkhorasani08/trip-treasurer/releases/tag/latest). الإصدار 1.2.4 موقّع بنفس مفتاح الإصدار الدائم للإصدارات 1.2.3 و1.2.2 و1.2.1 و1.2.0 و1.1.0 و1.0.1 وجاهز للنشر، لذا يُثبَّت مباشرة فوق 1.2.3 أو 1.2.2 أو 1.2.1 أو 1.2.0 أو 1.1.0 أو 1.0.1 مع الحفاظ على جميع البيانات. إذا كانت نسخة 1.0.0 القديمة الموقّعة بمفتاح debug ما زالت مثبّتة، فاحذفها مرة واحدة قبل تثبيت 1.2.4.

### كيف تُحسب الحصص؟

1. **وحدات الحصة لكل عائلة** — كل بالغ يساوي وحدة واحدة، وكل طفل يساوي وزنه الخاص (أو الوزن الافتراضي للعائلة / للجميع، مثل ٠٫٥). وعند تشغيل «احسب جميع الأعضاء كاملين» يُحسب كل فرد بوحدة كاملة.
2. **الحصة العادلة لكل مصروف** — يُقسَّم كل مصروف بين العائلات المشاركة فيه (جميع العائلات افتراضيًا، أو المختارة فقط) بنسبة وحدات حصصها.
3. **المبلغ الأولي (أمين الصندوق)** — تسجّل العائلات التي دفعت لأمين الصندوق في بداية الرحلة مبلغها لكل عملة. وللعائلة غير أمين الصندوق: «المدفوع الفعلي = المصاريف المدفوعة مباشرة + المبلغ الأولي»، ولأمين الصندوق: «المدفوع الفعلي = المصاريف المدفوعة مباشرة − إجمالي ما استلمه الصندوق». وفي الوضع الموحّد يُحوَّل كل مبلغ أولي بسعر صرف عملته إلى العملة الأساسية.
4. **رصيد كل عائلة** — «المدفوع الفعلي − الحصة العادلة»، ويُقرَّب إلى وحدة صحيحة بطريقة أكبر باقٍ بحيث يبقى مجموع الأرصدة صفرًا تمامًا.
5. **التسوية النهائية** — أكبر مدين يدفع دائمًا لأكبر دائن، ويتكرر ذلك حتى تصبح جميع الأرصدة صفرًا؛ فتُسوَّى الرحلة بأقل عدد ممكن من التحويلات.
6. **تعدد العملات** — في وضع العملات المنفردة تُحسب كل عملة وتُسوّى على حدة؛ وفي الوضع الموحّد يُحوَّل كل مشترى (وكل مبلغ أولي) بسعر صرف عملته إلى العملة الأساسية وتُجرى التسوية كلها بالعملة الأساسية.
7. **التقرير** — تُصدَّر الأرقام نفسها نصًا عاديًا: العائلات، والمشتريات، والأرصدة (مع سطر الصندوق والمبلغ الأولي عند وجود أمين صندوق)، وقائمة المدفوعات.

### المواصفات التقنية

| الجزء | التفاصيل |
| --- | --- |
| اللغة والواجهة | Kotlin أصلية، وواجهات Material 3 بملفات XML مع ViewBinding (بلا Compose) |
| SDK | `minSdk 24` (أندرويد 7.0) · `targetSdk 34` · `compileSdk 34` · Java 17 |
| البناء | Gradle 8.9 · Android Gradle Plugin 8.5.2 · Kotlin 1.9.24 · `gradle assembleRelease` (موقّع بمفتاح دائم عبر GitHub Actions secrets) / `gradle assembleDebug` |
| التخزين | `SharedPreferences` + `org.json` — مستند JSON محلي واحد، بلا قاعدة بيانات وبلا شبكة |
| المكتبات | AndroidX Core KTX 1.13.1 · AppCompat 1.7.0 · Material Components 1.12.0 · RecyclerView 1.3.2 · ConstraintLayout 2.1.4 · ConstraintLayout 2.1.4 |
| تعدد اللغات | `res/values` (الإنجليزية، الافتراضية) · `values-fa` (الفارسية) · `values-ar` (العربية) · `values-es` (الإسبانية) · `values-de` (الألمانية) · `values-sv` (السويدية) · `values-fr` (الفرنسية) · `values-zh-rCN` (الصينية المبسطة) · `values-ko` (الكورية) · `values-ja` (اليابانية) |
| الخط الفارسي | خط [Estedad (استعداد)](https://github.com/aminabedi68/Estedad) لأمين عابدي — رخصة SIL OFL 1.1، مضمّن بأوزان ثابتة Regular/Medium/Bold ومطبَّق على سمة اللغة الفارسية |

### البناء والتكامل المستمر (CI)

يعمل سير عمل GitHub Actions في [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml) مع كل push إلى الفرع `main` (وعند التشغيل اليدوي):

1. يهيّئ JDK 17 وGradle 8.9
2. يشغّل `gradle assembleRelease` موقّعًا بمفتاح الإصدار الدائم من GitHub Actions secrets (أو `gradle assembleDebug` إذا لم تُضبط الـ secrets)
3. ينسخ ملف APK إلى `dist/TripTreasurer-v<version>.apk` (للإصدار 1.2.4: `dist/TripTreasurer-v1.2.4.apk`)
4. ينشره في إصدار [`latest`](https://github.com/amirkhorasani08/trip-treasurer/releases/tag/latest) على GitHub

وللبناء على جهازك:

```bash
git clone https://github.com/amirkhorasani08/trip-treasurer.git
cd trip-treasurer
gradle assembleDebug
# الملف الناتج: app/build/outputs/apk/debug/app-debug.apk
```

### الخصوصية

تبقى جميع البيانات على الهاتف حصرًا. الرحلات والعائلات والمشتريات وأي أرقام هواتف تدخلها والإعدادات تُحفظ فقط في ملف `SharedPreferences` الخاص بالتطبيق؛ لا يُرسل أي شيء، والتطبيق لا يعلن أي أذونات ولا يجري أي اتصال بالشبكة. النص الكامل باللغتين متاح في [PRIVACY.md](PRIVACY.md).

### بنية المشروع

```text
app/src/main/
├── java/com/amirkhorasani/triptreasurer/
│   ├── data/          النماذج (Trip، Family، Expense) وTripRepository (تخزين JSON وحسابات التسوية)
│   ├── ui/            MainActivity وتبويبات العائلات والمشتريات والتسوية، وPdfExports (تصدير تقرير وجدول PDF)
│   └── util/          Fmt (تنسيق الأرقام)، CalendarUtil (التواريخ الهجرية الشمسية/القمرية/الميلادية)، Texts (بناء التقرير)، ThemeManager، XlsxWriter (تصدير ‎.xlsx بـ Kotlin خالص)
└── res/
    ├── values/        الإنجليزية (الافتراضية)
    ├── values-fa/     الفارسية
    ├── values-ar/     العربية
    ├── values-es/     الإسبانية
    ├── values-de/     الألمانية
    ├── values-sv/     السويدية
    ├── values-fr/     الفرنسية
    ├── values-zh-rCN/ الصينية المبسطة
    ├── values-ko/     الكورية
    └── values-ja/     اليابانية
```

[↑ العودة إلى الأعلى](#top)

</div>
