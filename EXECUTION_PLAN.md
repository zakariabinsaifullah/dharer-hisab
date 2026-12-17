# ধারের হিসাব (Dharer Hisab): Execution Plan

**Source:** `dharer-hisab-basic-requirements.md`
**Target:** Google Play Store release (native Android)
**Status:** Draft v1. Items marked **[DECISION]** need your answer before or during Phase 0.
**Date:** 2026-12-15

> Note: Google Play policy dates and API-level deadlines change every year. Check every item marked **(verify)** in the Play Console and on developer.android.com in the week you submit.

---

## 0. Summary

| Item | Plan |
|---|---|
| Platform | Native Android, Kotlin, Jetpack Compose, Material 3 |
| Architecture | Single-activity app, MVVM, unidirectional data flow, repositories, pure-Kotlin domain layer |
| Data | Room (SQLite), money stored as `Long` minor units, DataStore for preferences |
| Background | WorkManager (reminders), notification channels |
| Languages | English (`values`) and Bangla (`values-bn`), per-app language API |
| Network | **None in v1.** No INTERNET permission, no third-party SDKs, no account |
| Permissions | `POST_NOTIFICATIONS` only, requested when the user first turns on a reminder |
| Distribution | Android App Bundle (AAB), Play App Signing, Internal test, then Closed test, then Production (staged rollout) |
| Estimated duration | About 12 to 14 weeks for one developer, including the closed test |

---

## 1. Google Play and Android compliance baseline

These rules apply to the whole build, not only the release phase.

### 1.1 Technical requirements

| Requirement | What we do |
|---|---|
| **Target API level** | Set `targetSdk` and `compileSdk` to the latest stable API. As of late 2026, new apps must target **at least API 36 (Android 16)** **(verify)**. |
| **minSdk** | **Decided: 26 (Android 8.0)**. It gives native `java.time` without desugaring and covers almost all active devices in Bangladesh. |
| **App Bundle** | Publish `.aab` only. Turn on Play App Signing. Keep the upload key in a password manager plus one offline backup. |
| **16 KB page size** | Required for apps targeting Android 15+. We ship no native `.so` libraries in v1, so we pass automatically. If SQLCipher or another native library is added later, check 16 KB alignment. |
| **Edge-to-edge** | Enforced when targeting API 35+. Use `enableEdgeToEdge()` and handle insets in every screen (`Scaffold`, `WindowInsets`, IME insets on forms). |
| **Predictive back** | On by default when targeting API 36. Use `BackHandler` and Navigation back handling; never intercept back without a reason. |
| **Large screens** | On Android 16+, the system ignores orientation and resizability locks on tablets and foldables (sw ≥ 600dp). Build adaptive layouts from the start (see §6.4). |
| **Notifications** | Ask for `POST_NOTIFICATIONS` (API 33+) in context, at the moment the user turns on a reminder. Never ask at app launch. |
| **Exact alarms** | Do **not** use `SCHEDULE_EXACT_ALARM` or `USE_EXACT_ALARM`. Play restricts them to alarm and calendar apps. Day-level reminders through WorkManager are accurate enough. |
| **Photos (attachments, person photo)** | Use the **Android Photo Picker** (`PickVisualMedia`). No `READ_MEDIA_IMAGES` permission, which Play heavily restricts. |
| **Contacts** | No `READ_CONTACTS`. Optional "pick from contacts" uses `ACTION_PICK` on the contact picker, which needs no permission. Manual entry is always available. |
| **Files (export/backup)** | Storage Access Framework (`CreateDocument` / `OpenDocument`). No storage permissions. |
| **Internet** | Leave out the `INTERNET` permission in v1. This is the strongest proof of "offline and private" for users and reviewers. |
| **App size and performance** | R8 full mode, resource shrinking, Baseline Profile. Target an install size under 10 MB (mobile data in Bangladesh is expensive). |
| **Android vitals** | Stay well below Play's "bad behaviour" thresholds: user-perceived crash rate about 1.09% and ANR rate about 0.47% **(verify)**. No database or disk work on the main thread. |

### 1.2 Play policy and Play Console requirements

| Item | Action |
|---|---|
| **Developer account** | **Decided: new personal account.** **Personal accounts created after 13 Nov 2023 must run a closed test with at least 12 opted-in testers for 14 consecutive days** before they can apply for production access **(verify current number)**. This step is in the timeline. |
| **Identity verification** | Finish developer identity and contact verification early. It can take days. |
| **Privacy policy** | Required. Host it on a public, non-PDF, non-editable URL (GitHub Pages or Google Sites), in English and Bangla. Link it in the Play listing **and** inside the app (Settings → Privacy policy). |
| **Data safety form** | With no SDKs and no network, the answer is "No data collected" and "No data shared". Note that export happens only when the user chooses it, through the system file picker. Check how Android Auto Backup is treated against the current Data safety help page **(verify)**. |
| **Financial features declaration** | Play Console → App content → Financial features. Declare honestly. This app **does not provide loans**. It is a personal record book. Choose the option that fits "none of the listed financial features" or the closest match. |
| **Personal loan policy risk** | ⚠️ The highest review risk. Reviewers may read words like "loan" or "lending" as a **loan app**, which has strict country-specific rules. Mitigation: describe the app as a "personal ledger / record book for money lent and borrowed between people" in the title, description and screenshots. Never use "get a loan" or "instant cash", never show APR or interest, and keep the "this app does not lend, transfer or collect money" sentence in the description and on the About screen. |
| **Content rating** | Complete the IARC questionnaire. Expected rating: Everyone or 3+. |
| **Target audience** | Set to **18+**. This keeps the app outside the Families policy, which fits a finance tool. |
| **Ads declaration** | "No ads" in v1. |
| **App access** | No login, so reviewers need no credentials. |
| **Category** | Finance. Tags: personal finance, budget, ledger. |
| **Store listing** | Default language English (en-US), plus a **Bangla (bn-BD)** translated listing. Includes a 512×512 icon, a 1024×500 feature graphic, at least 2 phone screenshots (plan 6 to 8 per language), 7" and 10" tablet screenshots (needed for large-screen visibility), a short description (80 characters max) and a full description (4,000 characters max). |
| **Metadata policy** | No keyword stuffing, no "best", "#1" or "free" in the title, no emoji spam, no misleading claims. |
| **Contact details** | A public support email is required. Use a dedicated address, not your personal one. |
| **Deceptive behaviour** | The app does what the listing says, and screenshots show the real UI. |

### 1.3 Quality guidelines to meet

- Android **Core App Quality** guidelines: visual design, functionality, performance, stability, privacy.
- **Large screen app quality** (Tier 3 "large screen ready" minimum, aim for Tier 2 "optimized").
- **Material 3** components and accessibility guidance.
- **Accessibility:** TalkBack labels, touch targets of at least 48dp, WCAG AA contrast, support for 200% font scale (Android 14+ nonlinear scaling), and no meaning shown by colour alone (receive and pay also use an icon and a label, not only green and red).

---

## 2. Scope

### 2.1 MVP (v1.0): from requirements §9

1. English and Bangla UI
2. Dashboard
3. Add, edit and archive people
4. Record money lent or borrowed
5. Partial and full repayments
6. Automatic outstanding balances and statuses
7. Person profile with full history
8. Search and filters
9. Optional due dates and local reminders
10. Local offline database
11. Settings: language, default currency, theme, notifications
12. Backup and restore (JSON file) and CSV export

### 2.2 Conflicts in the requirements that need a decision

| Conflict | Recommendation |
|---|---|
| §2.3 lists **receipt or attachment** as an optional field, but §11 lists **receipt attachments** as a future feature. | **[DECISION]** Recommended: create the attachment table in v1 but ship the UI in **v1.1**. Attachments make backup harder (it has to become a ZIP with images) and grow app storage. |
| §2.8 lists **data export**, but §11 lists **CSV statements** as a future feature. | Include a simple **CSV export** in v1. It costs little and helps users trust the app. Leave PDF and shareable statements for later. |
| §4 places **Add** as a bottom navigation destination. Material 3 guidance says navigation items should be places, not actions. | **Decided:** 4 tabs (Home, People, History, Settings) plus a large "Add" FAB on Home, People and History. On tablets the FAB sits at the top of the navigation rail. |
| §3 terminology: "Amount → **টাকার পরিমাণ**" and "Remaining balance → **বাকি টাকা**". | These are wrong when the currency is not BDT ("টাকা" means taka). Use **পরিমাণ** and **বাকি** (or **বাকি পরিমাণ**) as general labels, and keep "টাকা" only for BDT-specific text. |

### 2.3 Not in v1

Cloud sync, accounts, AI, social features, charts and analytics, ads, biometric lock, widgets, PDF statements, currency conversion, interest calculation.

---

## 3. Architecture

### 3.1 Layers

```
ui (Compose screens + ViewModels, UiState via StateFlow)
   ↓ calls
domain (pure Kotlin: Money, BalanceCalculator, DebtStatus rules, validators, use-cases)
   ↓ calls
data (Repositories → Room DAOs, DataStore, WorkManager scheduler, Backup serializer)
```

- **Single module to start** (`:app`) with strict packages: `ui/`, `domain/`, `data/`, `core/`. The `domain` package must not import Android classes, so it can be unit-tested on the JVM. Split into Gradle modules only if build times become a problem.
- **Dependency injection:** Hilt.
- **Navigation:** type-safe Navigation Compose (or Navigation 3 if it is stable and fits by kickoff). Single activity.
- **State:** each screen gets one immutable `UiState` data class plus one-off events. Room `Flow` feeds `stateIn(WhileSubscribed(5000))`.
- **Concurrency:** coroutines. Room runs on its own dispatcher. Nothing blocking on Main (StrictMode on in debug builds).

### 3.2 Tech stack

Pin all versions in `gradle/libs.versions.toml` at kickoff, using the **latest stable** releases (no alpha or beta in release builds).

| Area | Library |
|---|---|
| Language | Kotlin 2.x (K2), KSP |
| Build | Android Gradle Plugin (latest stable), Gradle version catalog |
| UI | Compose BOM, Material 3, Material 3 Adaptive (`NavigationSuiteScaffold`, list-detail) |
| DI | Hilt + `hilt-navigation-compose` |
| DB | Room (KSP, schema export on) |
| Prefs | DataStore (Preferences, or Proto for typed settings) |
| Background | WorkManager |
| Localization | AppCompat per-app locales (`AppCompatDelegate.setApplicationLocales`), `generateLocaleConfig = true` |
| Serialization | kotlinx.serialization (backup JSON) |
| Images (v1.1) | Coil 3 |
| Testing | JUnit, Truth or AssertK, Turbine, kotlinx-coroutines-test, Room testing (`MigrationTestHelper`), Compose UI test, Roborazzi (screenshot tests), Macrobenchmark + Baseline Profile |
| Code quality | Android Lint (warnings treated as errors for release), ktlint or Spotless, Detekt |
| Licences | AboutLibraries or `oss-licenses-plugin` for the "Open-source licences" screen |

**Deliberately left out of v1:** Firebase, Crashlytics, Analytics, any ads SDK, any network library. **Decided:** no crash SDK; crashes and ANRs are tracked through Play Console Android vitals.

---

## 4. Data model and financial integrity

### 4.1 Money

```kotlin
@JvmInline value class MinorUnits(val value: Long)
data class Money(val minor: Long, val currency: CurrencyCode)
```

- Store **`Long` minor units** plus an **ISO-4217 currency code**. Get the fraction digits from `java.util.Currency.defaultFractionDigits` (BDT = 2, JPY = 0, KWD = 3). Never use `Double` or `Float` anywhere in the money path.
- Parse user input with `BigDecimal`, which accepts **both Bangla digits (০-৯) and ASCII digits**, then convert exactly to minor units. Reject input with more decimals than the currency allows.
- Use `Math.addExact` and `Math.subtractExact` so overflow causes an error, not a silent wrap. Set a sensible maximum, for example 999,999,999,999.99.
- Format with `NumberFormat` for the active locale. Bangla shows **৳ ১,২৩,৪৫৬.০০** (lakh/crore grouping, Bengali digits). English shows ৳1,23,456.00 or 123,456.00 depending on the grouping setting **[DECISION]**.
- **Balances by currency are never added together.** Every aggregate is `Map<CurrencyCode, Long>`.

### 4.2 Entities (Room)

IDs are **UUID strings**, so a future sync or merge restore does not hit ID collisions.

**Person**
`id, name, phone?, email?, photoPath?, notes?, isArchived, createdAt, updatedAt`

**Debt**
`id, personId (FK), direction {LENT, BORROWED}, amountMinor: Long, currencyCode, transactionDate: LocalDate(epochDay), dueDate?: LocalDate, description?, categoryKey?, notes?, isArchived, deletedAt?, createdAt, updatedAt`

**Repayment**
`id, debtId (FK), amountMinor: Long, date: LocalDate, method?: {CASH, BKASH, NAGAD, ROCKET, BANK, OTHER}, note?, deletedAt?, createdAt, updatedAt`

**Reminder**
`id, debtId (FK), type {BEFORE_DUE, ON_DUE, OVERDUE, CUSTOM}, offsetDays?, customDate?, timeOfDay, isEnabled, lastFiredDate?`

**Attachment** (table in v1, UI in v1.1)
`id, ownerType {DEBT, REPAYMENT}, ownerId, internalFileName, mimeType, createdAt`

**Category**: stored as a **stable key** (`family`, `business`, `medical`, `education`, `emergency`, `personal`, `other`) and translated at display time. **Never store translated text**, so switching language never changes data.

### 4.3 Rules

| Rule | Implementation |
|---|---|
| Remaining = original − Σ repayments | Computed in SQL (`amount - COALESCE(SUM(r.amount),0)`) **and** checked again in the domain `BalanceCalculator`. Unit tests cover both. |
| Status is **derived**, never stored | `SETTLED` if remaining == 0. `OVERDUE` if dueDate < today and remaining > 0. `PARTIALLY_PAID` if 0 < repaid < original. Otherwise `ACTIVE`. `today` comes from an injected `Clock` so it can be tested. |
| No overpayment | Repayment ≤ remaining, checked in the use-case **inside the same DB transaction** as the insert. A "Pay full remaining" shortcut button fills the exact amount. |
| Editing the original amount | Allowed only if new amount ≥ total repaid. |
| Changing currency or direction | Allowed only while the debt has no repayments. |
| Dates | Repayment date ≥ debt transaction date. Due date ≥ transaction date. Dates stored as `LocalDate` (epoch day), **not** timestamps, so changing time zones never moves a date. |
| Preserve history | The original debt and each repayment are separate rows. Archiving hides a record but keeps all its children. Deletion is a soft delete with an **Undo** snackbar, plus a confirmation dialog for destructive actions. |
| Archive person | Hides the person from lists. Their debts stay in totals until they are settled. **[DECISION]** whether archived people's open balances still count on the dashboard (recommended: yes, with a note). |
| Transactions | Every multi-row change (add repayment + reschedule reminders, delete debt + its repayments, restore) runs in `withTransaction {}`. |
| Migrations | `exportSchema = true`, schemas committed to git, **no `fallbackToDestructiveMigration`** ever in release, and a `MigrationTestHelper` test for every version. |

---

## 5. Feature specification by screen

### 5.1 First-run onboarding (3 short screens, skippable)
1. Language choice: বাংলা / English, with a live preview.
2. Default currency (BDT preselected).
3. Privacy and backup notice: "Your records stay only on this phone. Uninstalling or losing the phone can erase them unless you back up." It has a "Remind me to back up monthly" toggle.

There is no permission prompt here.

### 5.2 Home (Dashboard)
- Two clearly different summary cards **for each currency**: **I will receive / আমি পাব** and **I need to pay / আমাকে দিতে হবে**. Each has an icon, colour and label, and shows the count of active records.
- An "Overdue" section (red outline with icon), then "Upcoming (next 7 days)".
- Recent activity (last 10 debts or repayments).
- Helpful empty state with a "Add your first record" button.

### 5.3 People
- List with search, showing each person's balances by currency (receive and pay shown separately). **[DECISION]** whether to also show a *net* figure per person per currency.
- Sort by name, highest balance or recent activity. Filter: active, settled, archived.
- **Person detail:** header with balances, a "Lent / Borrowed / All" segmented filter, a debt list, and "Add record for this person" with the person prefilled.
- **Add/Edit person:** only the name is required. Phone (validated loosely), email, photo (Photo Picker, copied into internal storage), notes. Duplicate-name warning (not a block).

### 5.4 Add record (the most important flow: aim for under 10 seconds)
Bottom sheet or full screen on one page:
1. Direction toggle: **আমি ধার দিয়েছি / I lent** · **আমি ধার নিয়েছি / I borrowed** (large, coloured, with icons).
2. Person: searchable dropdown with recent people first and an inline "+ New person: \<typed name\>".
3. Amount: large numeric field, accepts Bangla and English digits, currency chip (default currency).
4. Date: defaults to today.
5. "More details" expander: due date (quick chips: 1 week, 1 month, custom), reminder, category, description, notes.
6. Save. Inline validation messages in the active language.

### 5.5 Debt detail
Original amount, total repaid, remaining (largest text), a progress bar, status chip, dates, notes, and repayment history (newest first, each one editable or deletable with confirmation). Actions: **Add repayment**, **Pay in full**, Edit, Set reminder, Archive, Delete.

### 5.6 Add repayment
Amount (prefilled with nothing; a "Full remaining" chip), date (today), optional method (Cash, bKash, Nagad, Rocket, Bank, Other), note. Shows "Remaining after this payment: ৳ X" live. Overpayment is blocked with a clear message.

### 5.7 History
- One timeline of debts and repayments.
- Search by person name, description or notes (Room FTS4 table, or `LIKE` on normalized text; works for Bangla text).
- Filter chips: Lent, Borrowed, Repayments, Active, Overdue, Settled, plus a currency filter and date range.
- Sort: newest or oldest. Grouped under sticky month headers in the locale's format.
- Paging 3 if lists may exceed a few thousand rows.

### 5.8 Reminders
- Per-debt options: N days before due (default 1), on due date, overdue follow-up (every N days until settled, default 3, capped), or a custom date.
- **Implementation:** one `PeriodicWorkRequest` daily digest plus `OneTimeWorkRequest`s per reminder with unique names. Reschedule when a debt or repayment changes. WorkManager survives reboot on its own.
- **Notification channels:** "Due reminders", "Overdue", "Backup reminders". Each can be turned off in system settings.
- **Lock-screen privacy:** `VISIBILITY_PRIVATE` with a public version that does not show the person's name or the amount ("You have a payment reminder").
- **Notification language:** create notification text from a context configured with the user's selected locale (from AppCompat's stored locales). This matters below API 33, where workers would otherwise use the system language.
- Tapping a notification opens that debt (deep link). Actions on the notification: "Mark as paid…" (opens the repayment screen) and "Snooze 1 day".
- The app **never** contacts the other person.
- If notifications are denied, show an in-app banner with a "Turn on" button that opens system settings. Reminders still appear on the dashboard.

### 5.9 Settings
Language (in-app picker, and Android 13+ system per-app language), default currency, number format (Bangla digits / English digits; lakh or international grouping), theme (System / Light / Dark), notifications (default reminder time, follow-up frequency), **Backup & restore**, **Export CSV**, "Hide content in recent apps" (`FLAG_SECURE`, optional privacy toggle), Privacy policy (opens in-app text plus a hosted URL), About (version, "this app does not lend or collect money"), Open-source licences, Rate the app (opens the Play listing; no in-app review API in v1).

### 5.10 Backup, restore and export
- **Backup:** versioned JSON (`schemaVersion`, `appVersion`, `exportedAt`, all entities, a SHA-256 checksum), saved through SAF as `dharer-hisab-backup-YYYY-MM-DD.json`. **[DECISION]** optional password encryption (AES-GCM, PBKDF2 or Argon2 key). Recommended for v1.1.
- **Restore:** validate the checksum and schema version, show a preview ("42 people, 118 records, 260 repayments"), then **Replace all** (with confirmation and an automatic safety backup to app-private storage first). "Merge" comes later.
- **CSV export:** UTF-8 **with BOM** so Bangla shows correctly in Excel. Two files (or one ZIP): `debts.csv`, `repayments.csv`. Amounts as decimal strings with ASCII digits, so they can be read by other programs.
- **Android Auto Backup:** enable it with `dataExtractionRules` (API 31+) and `fullBackupContent` (older versions) that include the DB and DataStore and exclude caches. This gives free Google-account backup with no network code in the app. **[DECISION]**: tell users about it plainly in the privacy policy.
- Optional monthly "Back up your records" reminder.

---

## 6. Design system and UX

### 6.1 Visual identity
- Material 3 with a **custom brand colour scheme**. Do not rely on dynamic colour for the receive and pay meaning. Offer dynamic colour only for surfaces, or not at all.
- Semantic tokens: `receive` (teal or green family) and `pay` (amber or red family), each with on-colour and container variants for light and dark, all checked for AA contrast.
- Money text uses tabular figures (`fontFeatureSettings = "tnum"`) so digits line up in columns.

### 6.2 Bangla typography
- Bundle **Noto Sans Bengali** (or Hind Siliguri; both SIL OFL) as a downloadable or bundled font family for Bangla, with Roboto or the system font for Latin. Test conjuncts (ক্ষ, ঙ্গ, ন্ত্র, স্ত্র), hasanta and ৳.
- Bangla needs more line height. Use about 1.4–1.5× for body text, and test that text never clips in buttons, chips or tabs at 200% font scale.

### 6.3 Content
- Plain words and short labels. Final English and Bangla string tables come out of Phase 1. A native-speaker review of all Bangla strings is a release gate.
- Every list has an empty state, every field has a validation message, and every destructive action has a confirmation dialog in both languages.
- Plurals use `<plurals>` and dates use `DateTimeFormatter.ofLocalizedDate` with the active locale, so the Bangla month names (জানুয়ারি…) come from the locale.

### 6.4 Adaptive layout
- `NavigationSuiteScaffold`: bottom bar on phones, navigation rail on tablets and foldables, drawer on desktop-size windows.
- List-detail layout for People → Person and History → Debt on wide screens.
- Test sizes: small phone (360×640dp), normal phone, foldable, 10" tablet; portrait and landscape; split screen.

### 6.5 Deliverables (Phase 1)
Low-fidelity wireframes for all screens, then high-fidelity mock-ups in Figma for the main flows, in **both languages and both themes**.

---

## 7. Localization implementation

- All UI text in `res/values/strings.xml` and `res/values-bn/strings.xml`. Lint rule `HardcodedText` treated as an error. `MissingTranslation` treated as an error.
- `res/xml/locales_config.xml` (or `generateLocaleConfig`) plus `AppCompatDelegate.setApplicationLocales()`, using `autoStoreLocales` for older Android versions.
- Changing the language recreates the activity. The ViewModel and DB are unaffected, and a test proves stored records are identical before and after.
- Domain enums (`direction`, `status`, `category`, `method`) map to string resources only in the UI layer.
- Use pseudo-locales (`en-XA`, `ar-XB`) in debug to find hardcoded and clipped strings.
- Test numbers and dates in `bn-BD` and `en` (with `en-BD` or `en-IN` grouping as decided).

---

## 8. Security and privacy

- No network, no SDKs, no analytics, so nothing leaves the device unless the user exports it.
- `android:allowBackup` set on purpose, with explicit rules (see §5.10).
- Photos and attachments are copied to `filesDir` (private), never kept as external URIs.
- Debug logging stripped from release builds (no amounts or names in Logcat).
- R8 obfuscation on.
- Database encryption (SQLCipher) **not in v1**: Android file-based encryption already protects data at rest on modern devices, and SQLCipher adds native libraries and size. Planned along with the **biometric app lock in v1.1** (`BiometricPrompt`, device credential fallback).

---

## 9. Testing strategy

| Level | What | Tools |
|---|---|---|
| Unit (domain) | Money parsing (Bangla and ASCII digits, too many decimals, overflow), formatting by locale, balance calculation, status derivation (edge dates: due today, due yesterday, settled after overdue), validators, overpayment rejection | JUnit, property-based tests for sums |
| Data | DAO queries and aggregates by currency, transactions roll back fully on failure, soft-delete or undo, **every migration** | Room in-memory DB, `MigrationTestHelper` |
| ViewModel | State changes, error and validation events | Turbine, coroutines-test, fake repositories |
| UI | Key flows: add person → lend → borrow from the same person → 3 partial repayments → settled; overpayment blocked; language switch; backup → wipe → restore | Compose UI tests on an emulator |
| Screenshot | Every screen × {en, bn} × {light, dark} × {100%, 200% font} × {phone, tablet} | Roborazzi |
| Workers | Reminder scheduling and cancellation | `work-testing` |
| Accessibility | TalkBack walkthrough, Accessibility Scanner, contrast checks | Manual + `AccessibilityChecks` in Espresso |
| Performance | Cold start under 1 s on a mid-range device, no jank on a list of 5,000 records | Macrobenchmark, Baseline Profile |
| Devices | At least one low-end device (2–3 GB RAM, Android 8–10), one modern phone, one tablet or foldable emulator | Physical devices + Firebase Test Lab (optional) + Play **pre-launch report** |

The acceptance criteria in requirements §10 become a written QA checklist (Appendix A) that must pass on a release candidate build.

---

## 10. Phased execution plan

Estimates are for one experienced developer. Adjust for your situation.

### Phase 0: Decisions and setup (Week 1)

> **Status (2026-12-15): engineering setup done.** Project skeleton, version catalog, Hilt, Compose + Material 3,
> adaptive navigation shell (4 tabs + Add FAB), DataStore settings, in-app language switch (en/bn), light/dark/system
> theme, splash screen, backup rules, StrictMode, lint rules for untranslated text, 7 unit tests, CI workflow.
> Checked on an Android 15 emulator. Room and WorkManager are in the version catalog and get added in Phases 2 and 4.
> **Still open:** package name, Play Console account and identity verification, tester recruitment,
> pushing the repo to GitHub, ktlint/detekt.
- Settle all **[DECISION]** items.
- Choose the **package name** (permanent after the first upload), e.g. `com.<yourbrand>.dharerhisab`.
- Create the Play Developer account and start identity verification **now** (it can take time).
- Create a git repo with CI (GitHub Actions: lint, detekt, unit tests, debug build on every PR, signed release AAB on tags). Keep keystore secrets in CI secrets.
- Project skeleton: version catalog, Hilt, Compose, Room, DataStore, theme, navigation shell, strings in both languages, StrictMode in debug.
- Recruit **12 or more closed testers** (friends, family, local community). You will need them in Phase 7.

**Exit:** the app builds and runs with an empty nav shell in both languages and both themes; CI is green.

### Phase 1: UX and design system (Weeks 1–2, overlaps with Phase 0)
- Wireframes → high-fidelity Figma mock-ups for all screens, in en and bn, light and dark.
- Final string table (English + Bangla), first native-speaker review.
- Compose design system: colours, type (with Bangla font), spacing, `MoneyText`, `AmountField`, `StatusChip`, `PersonAvatar`, `EmptyState`, `ConfirmDialog`.

**Exit:** design signed off; components shown in Compose previews.

### Phase 2: Domain and data core (Weeks 3–4)

> **Status (2026-12-15): done.** Money parsing and formatting (Bangla and ASCII digits, lakh or international
> grouping, 0/2/3-decimal currencies), balance and status rules, validators, Room schema v1 (people, debts,
> repayments) exported to `app/schemas`, and person and ledger repositories that validate and write inside one
> transaction with soft delete and undo. 86 unit tests pass (25 of them run a real database through Robolectric).
> Line coverage of the Phase 2 code is 91.9%. Decisions applied as defaults: archived people's balances still count;
> only settled debts can be archived; dates cannot be in the future. Reminder and attachment tables are added in
> their own phases. Until the first release the schema stays at version 1; after release every change needs a migration.
- `Money`, parsing and formatting, `BalanceCalculator`, status rules, validators, and **complete unit tests**.
- Room entities, DAOs, aggregate queries, repositories, transactional use-cases (AddDebt, AddRepayment, EditDebt, DeleteDebt with undo, ArchivePerson).
- Schema v1 exported.

**Exit:** over 90% coverage on domain and data packages; all calculation cases from §4.3 tested.

### Phase 3: Core screens (Weeks 5–7)

> **Status (2026-12-15): done.** Dashboard (receive/pay cards per currency, overdue, due soon, recent), People list
> (search, archived filter, balances), person page (balances, lent/borrowed filter, archive, delete), add/edit person,
> add/edit record (new person typed inline, Bangla or English digits, currency, dates, category, notes), record detail
> (progress, repayment history, archive, delete with Undo), add/edit repayment (live "remaining after", full-amount
> shortcut, bKash/Nagad/Rocket/Bank/Cash). All text in English and Bangla with Bengali digits in the Bangla UI.
> Tests: 113 unit tests (27 new ViewModel tests on a real in-memory database) plus an end-to-end UI test
> (`connectedDebugAndroidTest`) covering requirements §10 items 1–6. Fixed during testing: the extended "Add record"
> button had no screen-reader label; status labels were invisible on same-coloured cards.
> **Moved to Phase 6:** list-detail two-pane layout on tablets (content is width-limited for now). The end-to-end
> test needs an emulator, so CI runs only the unit tests for now.
- People list, detail and add/edit.
- Add record flow (polished, fast).
- Debt detail, add, edit and delete repayment.
- Dashboard.
- Adaptive navigation (bar, rail, list-detail).

**Exit:** requirements §10 items 1–6 pass manually; UI tests for the main flow pass.

> **UI redesign (2026-12-15).** The look now follows the clean style the owner chose from a reference app:
> emerald green brand (#0B7D5A), white sections on a light grey ground, mint tints, Hind Siliguri font
> (bundled, OFL), centred top bars, list rows with mint icon circles, thin progress bars, grey filled fields, and a
> mint hero with a repayment ring on Home. Bottom bar: Home, People, green round "+", History, Settings.
> Home extras the owner asked for: net balance, language switch, Remind (share sheet, user-initiated only),
> monthly chart, recent activity including repayments.

### Phase 4: History, search and reminders (Weeks 8–9)

> **Status (2026-12-15): done.** History tab: every record and repayment grouped by month, search (name,
> description, notes; Bangla or ASCII digits), filter chips (lent, borrowed, repayments, active, overdue, settled,
> currency), newest/oldest. Reminders: per record (N days before, on the due date, every N days while overdue,
> custom follow-up); one daily WorkManager check at a user-chosen time (default 9:00) that catches up missed days
> and never notifies twice a day; private notifications in the app language (lock screen hides names and amounts)
> with "Add repayment" and "Remind tomorrow" actions; permission asked only when a reminder is turned on; Home
> banner when notifications are blocked. Database upgraded to version 2 with a tested migration (verified on a
> device with existing data). Play-related: language splits disabled in the bundle (in-app language switch needs
> both languages); WorkManager's unused foreground service removed (no FGS declaration needed). Tests: 146 unit
> tests + end-to-end test. In-memory search is fine for thousands of records; FTS can come later if needed.
- History timeline, FTS search, filters, sort.
- Reminders: settings per debt, WorkManager scheduling, channels, deep links, in-context notification permission, localized notification text.

**Exit:** reminders fire on a real device after reboot and in Doze (allowing for WorkManager's inexact timing); search works for Bangla and English text.

### Phase 5: Settings, backup and localization finish (Weeks 9–10)
- Settings screens, per-app language, digits and grouping options, theme.
- Backup, restore and CSV export, Auto Backup rules.
- Onboarding.
- In-app privacy policy, About, licences.
- Second Bangla language review in the actual running app (context matters).

**Exit:** backup → uninstall → reinstall → restore gives identical data (automated test plus a manual check).

> **Phase 5 status (2026-12-15): done.** Settings: main currency, digits (follow language / Bangla / English),
> grouping (lakh / international), applied to amounts, dates, times and notifications. Backup: checksummed JSON
> saved through the system file picker (no storage permission); restore validates format, version, checksum and
> every ledger rule, shows a preview, asks to confirm, keeps a private safety copy, and replaces data in one
> transaction (verified on the emulator). CSV export: ZIP of debts.csv and repayments.csv, UTF-8 with BOM,
> formula-safe. First-run welcome: language, currency, privacy and backup notice. Privacy policy in-app (en/bn) and
> as a web page (docs/privacy-policy.html, generated from the same strings); open-source licences with full Apache
> 2.0 and OFL texts. Tests: 168 unit tests + end-to-end test (now including the welcome).
> **Before release:** replace `[SUPPORT EMAIL]` (res/values/untranslatable.xml and docs/privacy-policy.html) and
> host the privacy page. Not done: monthly "back up now" reminder, merge restore (only replace-all).

### Phase 6: Hardening (Week 11)

> **Status (2026-12-15): done, except two manual checks.** Accessibility: Google's automatic checks (touch target,
> contrast, labels) now run on every step of the end-to-end test and pass; field outlines raised to 3.3:1 contrast.
> Test orchestrator clears app data before each UI test. Checked by screenshot: dark mode, 200% font (bottom-bar labels
> and big amounts now shrink to fit, the home ring grows with the font), tablet portrait and landscape (navigation rail,
> centred content). Heavy totals and filters run off the main thread. Large data: 300 people, 5,000 records and
> 5,100 repayments; this found and fixed a History crash (duplicate list keys when two repayments were saved at the
> same moment, now keyed by their own ids, with a regression test). Scrolling stays smooth (under 3% slow frames on
> the debug build). R8 release build signed and tested on the emulator: start, add, repay, settle, history and a
> backup file whose JSON field names survived shrinking. Baseline Profile + startup profile generated by the new
> `:baselineprofile` module and bundled in the AAB. Battery-saver help screen for Xiaomi, Oppo/Realme, Vivo and
> Samsung. 170 unit tests + 1 end-to-end test pass; lint has 0 errors.
> **Still manual:** a TalkBack walk-through on a real phone, and a real-phone check on one aggressive-battery brand.
> Tablet list-detail (two panes) is not done; the app is usable on tablets with a rail and centred content.

- Accessibility pass, 200% font, TalkBack, contrast.
- Screenshot test matrix, small and large screens, landscape.
- Baseline Profile, R8 release build tested (watch for serialization or reflection problems when minified), StrictMode clean.
- Edge cases: 10k records, very long names, a zero-decimal currency, the device date changed backwards.

**Exit:** QA checklist (Appendix A) fully green on the **release** build.

### Phase 7: Play Console preparation and testing tracks (Weeks 11–14)

> **Status (2026-12-17): app-side work done; Play Console in progress.** Package name is final:
> `com.devzakaria.dharerhisab` (all sources, Room schema folder and baseline profile renamed; 170 unit tests and
> the end-to-end test pass). Version 1.0.0 (code 1). Support email zbinsaifullah@gmail.com. Privacy policy,
> guide and contact pages live at https://dharer-hisab.devzakaria.com (Astro site in `website/`).
> Store listing text en-US + bn-BD (`store-assets/listing/`, within Play limits), 8 store screenshots per language
> at 1080×1920 with captions and a real reminder notification (`store-assets/screenshots/`), feature graphic
> 1024×500. All form answers (content rating, target audience 18+, Data safety "no data collected", financial
> features, internal → closed test → production steps) in `store-assets/PLAY_CONSOLE.md`.
> WorkManager's ACCESS_NETWORK_STATE removed (permissions now: notifications, boot, wake lock only).
> Fixed a flaky ViewModel test teardown race. Developer account: personal, name "Zakaria Apps", stopped at the
> payments-profile/identity step for the owner. **Still to do by the owner:** payments profile + US$25 fee +
> identity verification, create the upload key (`keytool`, see PLAY_CONSOLE.md §1), then upload to internal testing.
>
> **Update 2026-12-17 (later):** developer account verified; app created in Play Console ("Dharer Hisab: Lending
> Ledger", com.devzakaria.dharerhisab). Upload key created by the owner (~/keys, keystore.properties, both
> git-ignored); signed AAB verified. All 10 App content declarations saved (privacy policy, no ads, no sign-in,
> IARC rating Everyone/PEGI 3, 18+, Data safety "no data collected/shared", no advertising ID, not government,
> no financial features, no health features). Store settings: Finance, email + website. Store listing en-US and
> bn-BD with 8 localized screenshots each, icon and feature graphic; short description changed to drop "No ads"
> (Google flags it as promotional). Version 1.0.0 (1) published to **internal testing** (tester list "Owner");
> opt-in link https://play.google.com/apps/internaltest/4699343194235691214. Download size 2.95 MB. One
> non-blocking warning: no native debug symbols for library .so files.
> **Next:** install from the opt-in link, read the pre-launch report, then set up the closed test (12+ testers × 14 days).
> **1.0.1 (2), 2026-12-17:** fixed unreadable welcome-screen text in dark mode (the screen drew its background
> without a Surface, so text fell back to black; also added a root Surface for every screen). Checked on the
> emulator (debug + signed release, en + bn, dark + light), 170 unit tests + UI test pass; published to internal
> testing. The "no native debug symbols" warning stays: the only .so files are pre-stripped AndroidX libraries.
> **1.0.2 (3), published to internal testing 2026-12-17 3:48 PM:** Add record shows an optional phone field when the person is
> new (validated like Edit person; Bangla digits stored as ASCII). "Pick from contacts" on Add record and Add person
> uses the system contact picker (ACTION_PICK on phone numbers): no READ_CONTACTS permission, only the chosen
> contact's name and number are read; an existing person with the same name is reused. Privacy policy updated in
> the app, on the website and in docs/ (dated 17 December 2026). 176 unit tests + UI test pass; checked on debug
> and signed release builds.
> **Closed test set up 2026-12-17:** track "Closed testing - Alpha" with 1.0.2 (3), all 177 countries, tester email
> list "Closed testers" (owner only so far), feedback link https://dharer-hisab.devzakaria.com/contact/. All 16 pending
> changes (closed release, store listings, declarations, category) sent to Google for review. Join links:
> https://play.google.com/apps/testing/com.devzakaria.dharerhisab (web) and the store page (Android). Website has a
> /test page (en + bn) with the steps, buttons and a build-time QR code (verified to decode to the web join link).
> **Next:** add 15-20 tester Gmails to "Closed testers"; once review passes, keep 12+ opted in for 14 days.

1. Host the privacy policy (en + bn).
2. Store listing en-US + bn-BD, screenshots (real UI, both languages), feature graphic, icon (adaptive icon + **themed monochrome icon**).
3. App content: privacy policy, ads (no), app access, content rating, target audience (18+), Data safety, **Financial features**, government apps (no), news (no).
4. Upload the signed AAB to the **Internal testing** track. Read the **pre-launch report** and fix crashes, accessibility and security warnings.
5. Promote to **Closed testing** with 12 or more testers for **14 consecutive days** (personal accounts). Collect feedback with a simple Google Form. Ship fixes as new builds on the same track.
6. Apply for production access (answer Google's questions about the closed test honestly and specifically).

**Exit:** production access granted.

### Phase 8: Production launch (after the closed test)
- Production release with a **staged rollout**: 10% → 25% → 50% → 100% over about 1 week, watching Android vitals and reviews.
- Release notes in both languages.
- Reply to reviews in the reviewer's language.

---

## 11. Release engineering

- `versionCode` = monotonically increasing integer (e.g. `YYMMDDNN` or CI build number). `versionName` = SemVer `1.0.0`.
- Build types: `debug` (applicationIdSuffix `.debug`, StrictMode, leak detection), `release` (R8, shrink, signed with the upload key).
- Store the upload keystore plus passwords in two separate safe places. Losing the upload key can be fixed through Play support, but it is slow.
- Tag every release in git and keep the R8 `mapping.txt` (Play uploads it automatically with the bundle, so de-obfuscated vitals stack traces work).
- Before each release: lint clean, all tests pass, Room schema committed, migration test added if the schema changed, strings complete in both languages.

---

## 12. Risks

| Risk | Impact | Mitigation |
|---|---|---|
| Reviewed as a "personal loan app" | Rejection or suspension | Ledger framing everywhere, honest Financial features declaration, disclaimer, no loan or interest wording |
| Closed-test requirement (12 testers × 14 days) | Launch delay | Recruit testers in Week 1. Keep them active (testers must stay opted in) |
| Data loss (uninstall, phone loss) | Users lose trust | Onboarding notice, Auto Backup, manual backup, monthly backup reminder |
| Bangla rendering or wording issues | Poor reviews | Bundled font, screenshot tests, two native-speaker reviews |
| Money calculation bug | Critical loss of trust | `Long` only, domain tests, property tests, DB transactions, no overpayment |
| Reminders not firing on aggressive OEM ROMs (Xiaomi, Oppo, Vivo, Realme, common in BD) | Missed reminders | Dashboard always shows due and overdue items; an optional help screen on battery optimisation for those brands; WorkManager instead of exact alarms |
| Destructive migration in a future update | Data wiped | Destructive fallback banned, migration tests required in CI |

---

## 13. Post-MVP roadmap (suggested order)

- **v1.1:** receipt and photo attachments (backup becomes ZIP), biometric or PIN app lock, encrypted backups, in-app review prompt, in-app updates.
- **v1.2:** PDF and shareable person statements (user-initiated share only), home-screen widget (Glance) showing totals, "waive / forgive remaining" (মাফ করে দেওয়া) as an explicit adjustment record, merge restore.
- **v1.3:** optional Bengali calendar (বঙ্গাব্দ) date display, reports and charts, multi-currency conversion with explicit rate and date.
- **v2:** optional cloud backup or sync (Google Drive app-data folder), consent screen, updated Data safety form. Ads only if needed, never in entry or repayment flows.

---

## Appendix A: Release QA checklist (from requirements §10, expanded)

**QA run, 2026-12-17, release (R8) build on the emulator:** passed: add person + lent; borrowed from the same person on
one page; totals split by currency (BDT net + USD section); 3 partial repayments 10,000 → 7,000 → 5,000 → 0 ending
Settled, with payment methods; every invalid amount refused with a clear message (empty, 0, negative, 3 decimals,
letters, more than remaining); edit below repaid blocked; delete repayment → Partially paid, Undo → Settled; past due
→ Overdue on the record, Home (red "7 days late") and the History Overdue filter; force-stop + reboot keep all data
and re-register the reminder job; airplane mode works (no INTERNET permission at all); Bangla UI has no English
leftovers; Bangla at 200% font renders cleanly; search; notification denied → banner + "Turn on", allowed → reminder
fires and its "Add repayment" action opens the form; backup → wipe → restore gives identical totals; a tampered
backup is refused; CSV ZIP has UTF-8 BOM. Fixed during QA: Home showed an empty "You will pay $0" row for extra
currencies; website/listing claimed people.csv and a "repaid" chart that do not exist (texts corrected).
Covered by unit tests rather than on-device: Bangla-digit typing (adb cannot type Bangla), Bangla-name search, each
filter chip. Still manual: TalkBack walk-through on a real phone, opening the CSV in real Excel, the pre-launch report.

- [ ] Add a person, record money lent to them.
- [ ] Record money borrowed from the **same** person; one profile shows both directions.
- [ ] Dashboard totals for receive and pay are correct and separated by currency.
- [ ] Three partial repayments → remaining is correct after each; status goes Active → Partially paid → Settled.
- [ ] Overpayment blocked; zero, negative, empty and too-many-decimals amounts rejected with a localized message.
- [ ] Bangla-digit amount input is saved the same as ASCII input.
- [ ] Editing the original amount below the repaid total is blocked.
- [ ] Deleting a repayment returns a settled debt to Partially paid; undo restores it.
- [ ] Past due date + remaining > 0 → Overdue on the dashboard, in the list and in filters.
- [ ] Kill the app, reboot the device → all data is present.
- [ ] Airplane mode → every feature works (the app has no INTERNET permission).
- [ ] Switch en ↔ bn → identical stored data; no mixed-language screens; notifications in the selected language.
- [ ] Bangla conjuncts, ৳ and Bengali digits render correctly on every screen, at 100% and 200% font.
- [ ] Search finds by Bangla name, English name and description; every filter works.
- [ ] Reminder fires (permission granted); denying permission shows the banner; the app does not crash.
- [ ] Backup → clear data → restore = identical records; a corrupt or old file is rejected safely.
- [ ] CSV opens in Excel and Google Sheets with Bangla text readable.
- [ ] Light, dark and system themes correct; tablet and landscape layouts correct; TalkBack reads amounts and statuses meaningfully.
- [ ] Release (R8) build passes all of the above; pre-launch report has no crashes.
