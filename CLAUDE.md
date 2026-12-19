# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

Android app (Kotlin, Jetpack Compose, single activity) showing gold/silver rates plus calculators and jewellery-buying tools for India and UAE/GCC users. Package `com.goldsilver.livecalc`. A small Node backend in `firestore-sync/` feeds it rates once a day.

## Project rules

- Kotlin + Jetpack Compose; follow the existing architecture and package structure.
- Use the shared formatters in `goals/GoalFormatters.kt`: ₹ with Indian digit grouping (₹1,31,600), grams to 2 decimals. Its money functions take the amount's currency code and use `LocaleFormatters` for AED/USD; its dates are always English, so use `LocaleFormatters` outside Gold Goals (see Localization).
- Colours: gold = actions/selected, green = on track/positive, amber = behind/warning, red = delete only.
- Always write a Room migration when changing entities; never lose user data.
- Before saying a task is done, run `./gradlew testDebugUnitTest` and `./gradlew assembleDebug` and fix any failures.
- Financial estimates must show "Not financial advice" (as a translated string in all seven languages).
- Commit after each finished feature with a clear message.

## Commands

Requires JDK 21 and an Android SDK configured in `local.properties`.

```bash
./gradlew :app:assembleDebug            # build debug APK
./gradlew :app:installDebug             # install on connected device/emulator
./gradlew :app:testDebugUnitTest        # all JVM unit tests
./gradlew :app:testDebugUnitTest --tests "com.goldsilver.livecalc.PriceCalculatorTest"          # one class
./gradlew :app:testDebugUnitTest --tests "com.goldsilver.livecalc.PriceCalculatorTest.<method>" # one test
./gradlew :app:lintDebug                # lint; fails on missing/extra translations and hardcoded text
./gradlew :app:connectedDebugAndroidTest   # instrumented tests (needs a device)
./gradlew :app:generateBaselineProfile     # baseline profile (needs a device, API 28+)
```

Rate sync (needs `firestore-sync/serviceAccountKey.json`, gitignored; this writes to the live database):

```bash
cd firestore-sync && npm install && GOLD_API_KEY=... FIREBASE_DATABASE_URL=... node syncRatesRealtime.js
```

## Rate data flow

1. `.github/workflows/daily_rate_sync.yml` runs `syncRatesRealtime.js` once a day at 9:00 IST (kept to one run to save API quota). It takes USD spot from GoldAPI, applies FX, multiplies INR by duty factors (1.163 gold, 1.267 silver), and writes `rates/{CUR}` and `history/{CUR}/{YYYY-MM-DD}` to Firebase Realtime Database, purging history older than 365 days.
2. `MetalRepository.fetchRates` reads those paths over plain REST with OkHttp (not the Firebase SDK) and stores one row per currency per day in Room. If the configured `firebaseDatabaseUrl` is not an http(s) URL, it is treated as a Firestore project ID instead.
3. `PriceRepository.deriveDisplayPrices` turns the cached rows into `DisplayPrices` for the selected currency, with no network call on currency change. Order: direct row for that currency, then conversion from another cached currency, then hardcoded defaults in `CurrencyConverter` (`isFromFallback = true`).
4. `GoldSilverViewModel` exposes this as `displayPrices` / `latestRate` to screens.

Things to know:

- `fetchRates` returns `Result.success` with cached or default data even when the network fails; the error is reported through `repository.apiError`. Don't treat success as "fresh".
- The duty factors exist in both `syncRatesRealtime.js` and `PriceRepository`; change them together. The sync script's field names must match the serialized `RateEntity`.
- All stored rates are per gram. `CurrencyConverter` is a global in-memory cache updated through `registerRate`.
- The backend syncs 5 currencies, but the app displays only INR, AED and USD. Pass currency codes through `CurrencyFormatter.normalizeDisplayCurrency` (unknown codes become INR).
- `RateUpdateWorker` (WorkManager, scheduled by `BootReceiver`) only fetches when notifications are enabled and an active price alert exists. Alerts keep their own `currencyCode` and are evaluated in it. Gold Goals plans and contributions also store theirs.

## App structure

- **No DI framework.** `GoldSilverApplication` creates the singletons (`userPrefsRepository`, `repository`, `rateSpeaker`); view models get them by casting the application.
- **`MainActivity`** holds the whole NavHost. Tab routes (`dashboard`, `charts`, `tools`, `settings`) are declared in `AppNavigationDispatch.TAB_ROUTES`; every other route is a detail screen without the bottom bar. Both kinds of navigation are debounced.
- **`GoldSilverViewModel`** is shared across most screens and owns rates, prefs, alerts, both metal calculators, Shagun Vault and update checks. Loan, EMI, Hallmark, Gold Goals and Jeweller Schemes have their own view models (`goals/GoalStore.kt` for goals, `schemes/` for schemes, which is both a tool and a tab in Gold Goals).
- **Calculation logic lives in pure Kotlin objects**, which is what the unit tests cover: `calculator/PriceCalculator` (the shared pricing engine, with `util/MetalCalculator` on top), `domain/emi`, `domain/loan` (wrapped by `util/LoanEstimatorEngine`), `sizer/SizeMath`, and the `util/*Engine.kt` files, one per tool. Core pricing uses `BigDecimal` rounded HALF_UP to 2 decimals; Room entities store `Double`.
- Gold and Silver calculator screens are thin wrappers over `MetalCalculatorScreenContent`, parameterised by `MetalType`. The on-screen breakdown and shared text/receipt image use the same `CalculationResult`.
- **Preferences** are in DataStore (`UserPreferencesRepository`, migrated from SharedPreferences). Wait for `prefsLoaded` before acting on `userPrefs` at startup.
- **Room** is at version 9 with `exportSchema = false` and no destructive fallback, so any entity change needs a version bump and a hand-written migration in `AppDatabase`. Save edits to a parent row with `@Upsert`: `REPLACE` deletes the row first and cascades to its children.
- **Money inputs** use `ui/components/AmountInput.kt`: `AmountTextField`, or `rememberAmountInput` + `rememberAmountTransformation` for an `OutlinedTextField`, with `AmountInWords` underneath. State holds plain Latin digits; grouping is display only, so never store formatted text.
- **Theme colours** in `ui/theme/Color.kt` are getters driven by the globals `selectedThemeGlobal` and `isSystemDarkThemeGlobal`. `DarkBackground`, `DarkSurface` etc. are the current theme's colours, including light themes, despite the names.
- **App updates:** `MetalRepository.fetchRemoteConfig` compares Firebase Remote Config's version with `BuildConfig`, and the dialog sends users to the Play Store. The APK-download path (`OtaUpdateManager`, `startOtaDownload`, `installOta`) is not called from any UI.

## Localization

Seven languages: `en` (default), `hi`, `gu`, `mr`, `bn`, `pa`, `ar` (RTL).

- Every user-visible string goes in `values/strings.xml` **and** all six `values-*/strings.xml`. Arabic plurals need all six CLDR forms.
- The language is an in-app preference, not just the system locale. `MainActivity` provides a localized `LocalContext`; code outside Compose (workers, notifications, sharing) must use `LocalizedContextProvider.createLocalizedContext(context, languageTag)`.
- Outside Gold Goals, format numbers, money and dates with `LocaleFormatters` (`LocalLocaleFormatters.current` in Compose, `LocaleFormatters.forTagAndCurrency` elsewhere). It handles Indian digit grouping, forces Latin digits in every language and isolates amounts in RTL text.
- `TRANSLATION_REVIEW.md` records terminology choices and the translations still awaiting native-speaker review.

## Releases

Set `versionCode` and `versionName` in `app/build.gradle`, then push a `vX.Y.Z` tag: `release_apk.yml` builds a signed APK and publishes a GitHub Release. The tag only names the APK file; it does not set the app version. Release builds are minified with R8, so check `app/proguard-rules.pro` when adding serialized or reflective classes.
