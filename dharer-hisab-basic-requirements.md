# ধারের হিসাব (Dharer Hisab)

## Basic Essential App Requirements

**Product type:** Android personal lending and borrowing tracker\
**App name (English):** Dharer Hisab\
**App name (Bangla):** ধারের হিসাব\
**Primary market:** General users, with particular attention to
Bangla-speaking users\
**Languages:** Bangla and English\
**Core principle:** Make it easy to record, track, and settle money lent
to or borrowed from other people.

------------------------------------------------------------------------

## 1. Product purpose

Dharer Hisab helps users keep an organized personal record of:

-   Money they have lent to other people.
-   Money they have borrowed from other people.
-   Partial and full repayments.
-   Outstanding balances.
-   Expected repayment dates and reminders.

The app is a record-keeping tool. It does not transfer money, collect
debts, or verify that another person legally owes money.

## 2. Essential features

### 2.1 Dashboard

Show a clear overview of:

-   Total outstanding money to receive.
-   Total outstanding money to pay.
-   Number of active lending records.
-   Number of active borrowing records.
-   Upcoming and overdue repayments.
-   Recent transactions.

Keep amounts clearly separated by currency. Do not add amounts in
different currencies into one total.

### 2.2 People / contacts

Users must be able to:

-   Add a person with a name.
-   Optionally add a phone number, email, photo, and notes.
-   Edit or archive a person.
-   Open a person's complete transaction history.
-   See how much is owed to or by that person.

One person must have one profile even if the user has both lent money to
and borrowed money from them.

Do not require access to the phone's contacts. Manual entry should
always be available.

### 2.3 Add a debt record

Users must be able to record either:

-   **I lent money** --- another person needs to repay the user.
-   **I borrowed money** --- the user needs to repay another person.

Required fields:

-   Person.
-   Direction (lent or borrowed).
-   Amount.
-   Currency.
-   Transaction date.

Optional fields:

-   Expected repayment date.
-   Description or purpose.
-   Category.
-   Notes.
-   Receipt or attachment.

Make the add-record flow quick and easy to understand.

### 2.4 Record repayments

Users must be able to record:

-   A partial repayment.
-   A full repayment.
-   Multiple repayments against one debt.

Each repayment should have an amount and date. Payment method, note, and
receipt can be optional.

The app must preserve the original debt and every repayment as separate
records. Never replace the original amount with the remaining balance.

### 2.5 Debt details and status

Each debt record should show:

-   Original amount.
-   Total amount repaid.
-   Remaining balance.
-   Transaction date.
-   Expected repayment date, if provided.
-   Repayment history.
-   Notes and attachments.

Use clear statuses such as:

-   Active.
-   Partially paid.
-   Settled.
-   Overdue (when a due date has passed and a balance remains).

A debt should become settled when its remaining balance reaches zero.

### 2.6 Search and history

Provide a transaction history with:

-   Search by person's name or description.
-   Filters for lent, borrowed, repayments, active, overdue, and
    settled.
-   Date sorting.
-   Person-specific history.

### 2.7 Reminders

Allow users to set optional reminders for:

-   Upcoming due dates.
-   Due dates.
-   Overdue records.
-   Custom follow-up dates.

Reminders are private notifications for the app user. Do not
automatically contact or message the other person.

### 2.8 Settings

Include:

-   App language: Bangla or English.
-   Default currency (BDT by default, with other currencies available).
-   Light, dark, and system theme.
-   Notification preferences.
-   Data export.
-   Backup and restore options.
-   Privacy policy and app information.

------------------------------------------------------------------------

## 3. Bangla and English language support

The app must support both languages throughout the user interface.

Requirements:

-   Provide a clear language selector in Settings.
-   Use Bangla or English for every screen, button, label, menu,
    validation message, notification, and empty state.
-   Do not mix languages unintentionally.
-   Use Android localization resources rather than hardcoding UI text.
-   Support Bangla Unicode correctly.
-   Use fonts and layouts that display Bangla conjuncts and punctuation
    correctly.
-   Allow the user to change language without losing or changing
    financial records.
-   Format dates and numbers appropriately for the selected language and
    locale.
-   Support Bangla and English digits where appropriate, while keeping
    stored amounts numeric and consistent.

Suggested core terminology:

  English               বাংলা
  --------------------- -----------------
  Dashboard             ড্যাশবোর্ড
  People                ব্যক্তি
  I lent money          আমি ধার দিয়েছি
  I borrowed money      আমি ধার নিয়েছি
  Add record            হিসাব যোগ করুন
  Repayment             পরিশোধ
  Amount                টাকার পরিমাণ
  Remaining balance     বাকি টাকা
  Due date              পরিশোধের তারিখ
  Transaction history   লেনদেনের ইতিহাস
  Settled               সম্পূর্ণ পরিশোধিত
  Overdue               সময় পেরিয়ে গেছে
  Settings              সেটিংস

Have Bangla wording reviewed for natural, everyday usage before release.

------------------------------------------------------------------------

## 4. Essential navigation

Use a simple bottom navigation:

1.  **Home / হোম** --- dashboard and summaries.
2.  **People / ব্যক্তি** --- people and their balances.
3.  **Add / যোগ করুন** --- create a lending or borrowing record.
4.  **History / ইতিহাস** --- all records and repayments.
5.  **Settings / সেটিংস** --- language, currency, theme, and data
    options.

The add action should be easy to reach from the main screens.

## 5. Financial calculation and data integrity

Financial accuracy is essential.

-   Store money as integer minor units (for example, poisha for BDT),
    not floating-point numbers.
-   Calculate remaining balance as original amount minus the sum of
    repayments.
-   Do not allow a repayment greater than the remaining balance unless a
    clearly defined adjustment workflow is introduced.
-   Keep lent and borrowed balances separate.
-   Never combine different currencies without an explicit exchange rate
    and conversion date.
-   Validate amounts and required fields.
-   Confirm destructive actions.
-   Preserve repayment history when a record is edited or archived.
-   Use database transactions for operations that update related
    financial records.

Basic calculations:

-   **Remaining balance = Original amount − Total repayments**
-   **Total to receive = Sum of remaining balances for lent records**
-   **Total to pay = Sum of remaining balances for borrowed records**

## 6. Privacy and offline use

The first version should be **offline-first**.

-   Users can use core features without creating an account.
-   Save records locally on the device.
-   Core calculations, search, history, and reminders should work
    offline.
-   Do not upload financial or contact data without clear user consent.
-   Request only permissions that are necessary.
-   Provide a way to export and back up data.
-   Explain that uninstalling the app or losing the device may result in
    data loss if the user has not backed up their records.
-   Protect sensitive data and offer an optional app lock in a later
    release.

## 7. Basic design requirements

Create a clean, modern, accessible Android interface.

-   Use a consistent design system.
-   Make amounts and balances easy to read.
-   Clearly distinguish money to receive from money to pay.
-   Use plain, understandable labels.
-   Provide helpful empty states and validation messages.
-   Support light and dark themes.
-   Ensure layouts work on small and large Android screens.
-   Avoid clutter and unnecessary animations.
-   Do not place ads inside transaction-entry or repayment flows.

## 8. Suggested technology

For a native Android implementation:

-   **Language:** Kotlin.
-   **UI:** Jetpack Compose and Material 3.
-   **Architecture:** MVVM with repositories.
-   **Local database:** Room.
-   **Preferences:** DataStore.
-   **Background reminders:** WorkManager and Android notifications.
-   **Localization:** Android string resources (`values` and
    `values-bn`).
-   **Testing:** Unit tests for financial calculations and UI tests for
    key flows.

Choose stable, compatible library versions when development begins.

## 9. Minimum viable product (MVP)

The first release should include only the essential features:

1.  English and Bangla interface.
2.  Dashboard.
3.  Add and manage people.
4.  Record money lent or borrowed.
5.  Record partial and full repayments.
6.  Automatically calculate outstanding balances.
7.  View a person's debt and repayment history.
8.  Search and filter records.
9.  Optional due dates and local reminders.
10. Local offline database.
11. Basic settings for language, currency, and theme.
12. Basic data export or backup.

Do not delay the first release for advanced features such as cloud
synchronization, AI, social features, or complex analytics.

## 10. Acceptance criteria

The MVP is ready for release when:

-   A user can add a person and record money lent to them.
-   A user can record money borrowed from that same person.
-   Both directions appear correctly in the person's profile and
    dashboard.
-   A user can record multiple partial repayments.
-   Remaining balances are correct after every repayment.
-   Fully repaid records are marked as settled.
-   Invalid amounts and overpayments are handled safely.
-   Records remain available after closing and reopening the app.
-   Core features work without an internet connection.
-   Switching between Bangla and English does not alter stored records.
-   Bangla text displays correctly throughout the app.
-   Users can search and review their transaction history.
-   Reminders work when permission and device settings allow them.
-   Users can export or back up their records.

------------------------------------------------------------------------

## 11. Future features (not required for MVP)

Consider these only after the essential app is stable:

-   PDF and CSV statements.
-   Shareable person-wise statements.
-   Receipt attachments.
-   Optional cloud backup and synchronization.
-   Biometric app lock.
-   Home-screen widgets.
-   More detailed reports and charts.
-   Multiple currencies with explicit conversion support.
-   Optional advertising through Google AdMob.

If advertising is added, keep it unobtrusive. Never make users watch an
ad to record, view, or repay a debt.

------------------------------------------------------------------------

## Product success principle

**Dharer Hisab should be a simple, trustworthy personal record book for
money lent and borrowed.**

Prioritize accurate calculations, privacy, offline reliability, clear
Bangla and English wording, and fast everyday use. Build the MVP first,
test it with real users, and expand based on feedback.
