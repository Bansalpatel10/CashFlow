# CashFlow – personal finance tracker for Android

Native Android app (Kotlin, Jetpack Compose, Material 3, Room). All data stays on the device; there is no account, server or internet permission.

## Build and install

1. Install **Android Studio** (Ladybug 2024.2 or newer) and let it install the Android SDK 35.
2. **File ▸ Open** and choose this `CashFlow` folder. Accept the prompt to sync Gradle (it will use Gradle 8.9+; if asked, let Studio download it, or run `gradle wrapper --gradle-version 8.9` once in this folder).
3. On your phone enable **Developer options ▸ USB debugging**, plug it in, pick it in the device list and press **Run ▶**.
4. For a shareable APK: **Build ▸ Build Bundle(s) / APK(s) ▸ Build APK(s)**. (Release builds need a signing key: **Build ▸ Generate Signed Bundle / APK**.)

Requires Android 8.0 (API 26) or newer.

## Features

| Area | What it does |
|---|---|
| Home | Total balance, month income/expense, quick add (expense / income / transfer), account cards, top budgets, upcoming bills, recent activity |
| Transactions | Add, edit, delete; search; filter by type, account and month or all time; grouped by day with daily net |
| Accounts | Cash, bank, card, wallet, savings with opening balance (or amount owed); live balances and net worth; transfers between accounts |
| Categories | 22 defaults, fully editable: name, icon, colour; separate expense and income lists |
| Budgets | Monthly limit per category, progress bars, overall remaining and per-day allowance, notification at 80% and when exceeded |
| Reports | Month picker, income / expense / net, average daily spend, savings rate, category donut chart, 6-month income vs expense bars, biggest expenses |
| Savings goals | Target, saved amount, optional deadline with suggested monthly saving, add or withdraw |
| Bills & recurring | Daily / weekly / monthly / yearly items. *Auto-add* posts the transaction on the due date (catches up missed periods); *reminder* notifies you and waits for "Mark paid" |
| Security | PIN lock (4–6 digits), optional fingerprint / face unlock, re-locks when the app goes to the background |
| Data | Export CSV, full JSON backup and restore, delete all data |
| Settings | 15 currencies (Indian digit grouping for ₹, default), light / dark / system theme, notification toggles, 9 PM daily reminder |

## Project layout

```
app/src/main/java/com/cashflow/app/
  data/   Room entities, DAO, database, repository, preferences, formatting
  work/   WorkManager workers (recurring items, reminders) and notifications
  ui/     theme, shared components, charts, ViewModel, calculations
  ui/screens/   one file per screen
```

## Notes

- The PIN is stored only as a salted SHA-256 hash and cannot be recovered. Back up before enabling the lock; if you forget it, clearing app data (which erases everything) is the only way back in.
- Backups are plain, unencrypted JSON. Keep them somewhere private.
- Monthly recurring items keep their day-of-month only until a short month clamps them (a 31st becomes the 28th after February and stays there).
