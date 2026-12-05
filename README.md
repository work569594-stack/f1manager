# Ghar Khata (Android)

**Every rupee, tracked together.**

Ghar Khata is a native Android household income, expense, and member ledger built with **Kotlin** and **Jetpack Compose (Material 3)**, backed by **Firebase Authentication (Google Sign-In via Credential Manager)** and **Cloud Firestore**.

## Core Features

- **Home Overview**: Animated current balance hero card, Today In / Today Out summary chips, quick actions (`Add Income`, `Add Expense`, `Transaction History`, `Dashboard`, `Transfer`), and recent activity feed.
- **Transactions Ledger**: Search by Transaction ID or notes, filter by Member, Type, Category, Mode, Month, and Year, view full details, edit non-transfer transactions, or delete entries (deleting a transfer removes both linked legs).
- **Dashboard & Analytics**: Member and period filters (`Daily`, `Weekly`, `Monthly`, `Yearly`, `Custom Range`), 6 summary stat cards, Income vs Expense comparison chart, 6-month Spending Trend line chart, and Category-wise Expense & Income pie charts. Internal transfers are excluded in the "All Members" view and included in individual member views.
- **Family Members**: Manage active household members with initials avatars or square-cropped photos via the Android Photo Picker, edit names (propagating updates to existing transactions), and inspect per-member balance/activity stats.
- **Family Sync & Settings**: Share a 6-character uppercase Family Code for real-time household syncing, switch currency (`₹`, `$`, `€`, `£`) and Dark Mode, back up and restore JSON ledgers, and export formatted Excel (`.xlsx`) workbooks or PDF (`PdfDocument`) reports.

## Architecture & Tech Stack

- **UI**: Jetpack Compose + Material Design 3 (`Quicksand` & `Inter` bundled typography, custom adaptive launcher icon)
- **State**: `ViewModel` + `StateFlow` (`collectAsStateWithLifecycle`)
- **Backend**: Google Sign-In (`androidx.credentials` + `googleid`) and Cloud Firestore with zero-trust `firestore.rules`
- **Build**: Gradle Kotlin DSL (`compileSdk = 36`, `minSdk = 24`, `targetSdk = 36`)

## Verification

- Compile Kotlin: `gradle :app:compileDebugKotlin`
- Build Debug APK: `gradle :app:assembleDebug`
- Run Firestore Security Rules Tests (with Firestore emulator on `127.0.0.1:8085`): `FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js`
