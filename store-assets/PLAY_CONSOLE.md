# Play Console: what to enter, step by step

App: **Dharer Hisab** · package `com.devzakaria.dharerhisab` · version 1.0.0 (code 1)
Website: https://dharer-hisab.devzakaria.com · Privacy policy: https://dharer-hisab.devzakaria.com/privacy/
Support email: zbinsaifullah@gmail.com

Everything here describes the app as built. If the app changes (for example it gains internet access or an
account), the Data safety and privacy answers must change too.

---

## 0. Developer account (personal)

1. https://play.google.com/console/signup, signed in with the Google account that will own the app.
2. Account type: **Yourself** (personal). Pay the one-time US$25 registration fee.
3. Developer name shown on Play: your choice (for example "Zakaria" or "devzakaria").
4. Identity verification: legal name and address must match your ID document. Verify the phone number and the
   contact email. This can take a few days.
5. Personal accounts created after Nov 2023 must run a **closed test with at least 12 testers for 14 days in a row**
   before production is unlocked (step 7).

## 1. Upload key (once, on your Mac)

Run this yourself (`! ` prefix in Claude Code), choose a strong password and store it in your password manager.
If you lose this key, Google can reset it, but it takes time.

```bash
mkdir -p ~/keys && keytool -genkeypair -v -keystore ~/keys/dharer-hisab-upload.jks \
  -alias upload -keyalg RSA -keysize 4096 -validity 10000 \
  -dname "CN=Dharer Hisab, O=devzakaria, C=BD"
```

Then copy `keystore.properties.example` to `keystore.properties`, fill in the path and passwords, and build:

```bash
./gradlew :app:bundleRelease   # -> app/build/outputs/bundle/release/app-release.aab
```

Back up `~/keys/dharer-hisab-upload.jks` somewhere safe (not in the repo). Use **Play App Signing** (default):
Google keeps the app signing key, you keep only the upload key.

## 2. Create the app

- App name: **Dharer Hisab: Lending Ledger** · Default language: **English (United States) – en-US**
- App or game: **App** · Free or paid: **Free** (cannot change to paid later)
- Accept the declarations (Developer Program Policies, US export laws).

## 3. Store listing (Grow → Store presence → Main store listing)

Text: `store-assets/listing/en-US.txt`. Add a translation **Bengali – bn-BD** with `listing/bn-BD.txt`.

| Asset | File | Spec |
|---|---|---|
| App icon | `store-assets/icon-512.png` | 512×512 PNG |
| Feature graphic | `store-assets/feature-graphic.png` | 1024×500 |
| Phone screenshots (en-US) | `store-assets/screenshots/en-US/01–08.png` | 1080×1920 |
| Phone screenshots (bn-BD) | `store-assets/screenshots/bn-BD/bn-01–bn-08.png` | 1080×1920 |

- App category: **Finance**. Tags: pick the closest to "money manager / personal finance".
- Contact details: email `zbinsaifullah@gmail.com`, website `https://dharer-hisab.devzakaria.com`. Phone: optional, leave empty.
- No video needed.

## 4. App content (Policy → App content)

**Privacy policy:** `https://dharer-hisab.devzakaria.com/privacy/`

**Ads:** No, my app does not contain ads.

**App access:** All functionality is available without special access (no login).

**Content rating** (IARC questionnaire): email above; category **"All other app types"** (utility/productivity,
not a game, not social). Answer **No** to every question: no violence, fear, sexuality, crude humour, drugs,
alcohol, tobacco, gambling or simulated gambling, no user-to-user interaction or chat, no sharing of location,
no purchases of digital goods, no unrestricted web access. Expected result: Everyone / PEGI 3 / 3+.

**Target audience and content:** age groups **18 and over** only. "Could the app unintentionally appeal to
children?" **No**. Store listing is not designed for children.

**News app:** No. **Government app:** No. **Health apps:** None of these / not a health app.

**Financial features declaration:** the app records personal lending between people; it does **not** lend
money, offer credit, process payments, hold money, or connect to banks. Choose the option that matches a
record-keeping / budgeting tool if the form lists one; otherwise "My app doesn't provide any financial
features". Do **not** select "Personal loans" (that category is for apps that offer or facilitate loans and
brings extra licence requirements). If the form asks for a description, use:
> Dharer Hisab is an offline notebook for recording money a user has lent to or borrowed from friends and
> family. It does not offer, arrange or service loans, process payments, or connect to any bank or payment
> service. All records stay on the user's device.

**Data safety:**
- Does your app collect or share any of the required user data types? **No.**
  Reason: the app has no INTERNET permission, so nothing leaves the device through the app. Data that never
  leaves the device does not count as "collected".
- Result shown on Play: "No data collected · No data shared".
- Android system backup (Auto Backup to the user's own Google account) is handled by Android under Google's
  policy and is not developer collection; the privacy policy already mentions it.
- Backup/CSV files are written only where the user chooses, by the user's action.

**Permissions declarations:** none needed. The app uses POST_NOTIFICATIONS (normal runtime permission) and
WorkManager's RECEIVE_BOOT_COMPLETED / WAKE_LOCK; no SMS, call log, location, accessibility, exact alarm or
all-files access. Foreground service permission is removed, so no foreground service declaration.

## 5. Internal testing (Test and release → Testing → Internal testing)

1. Create release → upload `app-release.aab` → release name `1.0.0 (1)` → notes from `listing/*.txt`.
2. Testers: an email list with your own Gmail (up to 100). Open the opt-in link on your phone and install.
3. Wait for the **pre-launch report** (about an hour). Fix crashes, accessibility and security warnings;
   bump `versionCode` for every new upload.

## 6. Closed testing (Test and release → Testing → Closed testing)

1. Create a track (the default "Alpha" is fine), countries: Bangladesh (add more if testers live elsewhere).
2. Testers: a Google Group (easiest to add people) or an email list. **At least 12 testers** must stay opted in
   for **14 days in a row**. Recruit 15 to 20 to be safe; people who leave early do not count.
3. Share the opt-in link. The website's "Join the test" button emails you their Gmail; add them, then send the link.
4. Ask testers to actually use it: add a few records, a repayment, turn on a reminder, try backup. Collect
   feedback by email (website contact form has a topic for it).
5. Ship fixes as new builds on the same track during the 14 days; this shows Google active testing.

## 7. Apply for production (Dashboard → Apply for production)

Answer honestly and specifically. Draft answers to adapt after the test:

- **How did you recruit testers?** Friends, family and colleagues in Bangladesh who lend or borrow money among
  themselves, plus sign-ups from the app's website.
- **How easy was it to recruit?** (choose honestly)
- **Describe the engagement you received:** e.g. "Testers recorded loans and repayments, used reminders and
  backup. N testers sent feedback by email."
- **Summarise the feedback and what you changed:** list the real fixes (versions 2, 3, …).
- **Who is the intended audience?** Adults in Bangladesh (and Bangla speakers abroad) who lend to or borrow
  from friends and family and want a private record of it.
- **How does the app provide value?** Replaces paper notebooks for informal lending: balances, partial
  repayments, due-date reminders, Bangla support, fully offline and private.
- **Expected installs in the first year:** a realistic estimate.
- **Is the app ready for production?** Yes, after fixing tester feedback; describe how you verified it.

## 8. After production access

Create a production release with the same (or newer) AAB, roll out to 100% (or staged), and set
`playUrl` in `website/src/lib/site.ts` so the website shows the Play Store button.
