# Subscription Calendar

A paper-styled subscription renewal calendar for Android, built with Kotlin
and Jetpack Compose. Turn the page to move between months, tap a date to see
its renewals, or tap the monthly total for a category breakdown. Add, edit and
remove subscriptions from the editor.

The UI is drawn entirely in Compose/Canvas — the spiral binding, page-turn
animation, stickers and category marks are all rendered in code, with no image
assets.

## Features

- **Physical page turn** between months, with a peel/curl animation and queued
  turns.
- **Renewal schedule** built from a local-day billing model: weekly, monthly
  and yearly cadences, month-end handling and recurrence across years.
- **Day sheet** listing every renewal due on a date, with a quick add action.
- **Month summary** with rolling totals, earlier/remaining amounts and
  category bars.
- **Add / edit / remove editor** with icon picker, price, first-renewal date,
  repeat cadence and validation.
- **Light and dark theme**, dynamic type scaling and accessibility labels.
- **Session-only storage**: changes live in memory and reset on relaunch. The
  app requests no network, account or storage permission.

## Requirements

- **Android 14 (API 34) or later.** The frosted-list and editor edge effects
  use AGSL `RuntimeShader` + `RenderEffect` through the vendored glass engine.
- A JDK 17+ to run Gradle (CI uses JDK 21).
- The Android SDK with the platform for **compileSdk 37.1** and a recent
  build-tools release.
- The Gradle wrapper pins **Gradle 9.5**, **AGP 9.3** and **Kotlin 2.3.21**;
  a matching Android Studio or the command-line SDK works.

## Build and run

From the repository root:

```sh
# Build a debug APK
./gradlew :app:assembleDebug

# Install and launch on a connected device/emulator
./gradlew :app:installDebug
```

### Release build

```sh
./gradlew :app:assembleRelease
```

Release builds enable minification and resource shrinking and are signed with
the debug key so the output installs for testing. Supply your own signing
config before distributing.

CI produces per-ABI split APKs. To build the same splits locally:

```sh
./gradlew :app:assembleRelease -Psc.enableAbiSplits=true
# app/build/outputs/apk/release/app-arm64-v8a-release.apk
# app/build/outputs/apk/release/app-armeabi-v7a-release.apk
```

Version metadata can be overridden at build time:

```sh
./gradlew :app:assembleRelease \
  -PAPP_VERSION_NAME=2.0.1-ci.1 \
  -PAPP_VERSION_CODE=13
```

## Tests

```sh
# JVM unit tests for the recurrence/totals model
./gradlew :app:testDebugUnitTest

# Instrumented Compose UI tests (calendar, editor and page-turn flows)
./gradlew :app:connectedDebugAndroidTest
```

The instrumented suite assumes a device/emulator with US English and system
animations enabled.

## Modules

| Module | Contents |
| --- | --- |
| `:app` | The application. `MainActivity` hosts the calendar; `SubscriptionCalendar` is the root composable. Package `org.example.subscriptioncalendar`. |
| `:glass` | Vendored **MaterialGlass** Liquid Glass engine (`com.materialglass.glass`, MIT — see [glass/LICENSE](glass/LICENSE)), used for the frosted list fades and soft editor scroll edges. |

## Project layout

```
app/src/main/java/org/example/subscriptioncalendar/
├── MainActivity.kt            # Activity host
├── SubscriptionCalendar.kt    # Public composable entry point + theme wiring
├── CalendarViewModel.kt       # State, clock, month focus, sheet routes, drafts
├── core/                      # Billing/recurrence model and formatting
│   ├── BillingDay.kt
│   ├── CalendarConfig.kt
│   ├── Renewal.kt
│   ├── RenewalMonth.kt
│   ├── RenewalOrder.kt
│   └── SubscriptionCategory.kt
├── data/
│   └── RenewalStore.kt        # In-memory session store
└── ui/
    ├── RenewalCalendar.kt     # Root routing and sheet presentation
    ├── calendar/              # Page, grid, page curl, list, totals
    ├── components/            # Binding, surfaces, icons, rows, day card
    ├── day/                   # Day detail sheet
    ├── editor/                # Add/edit form
    ├── summary/               # Month detail and category breakdown
    └── theme/                 # Colors, type and shapes
```

Unit tests live in `app/src/test/` and instrumented UI tests in
`app/src/androidTest/`.

## Using the calendar

`SubscriptionCalendar(sampleData = true)` opens with nine fictional monthly
subscriptions, a fixed reference date and a reproducible opening month — handy
for demos and tests. `SubscriptionCalendar()` starts empty at today.

Amounts are in USD. The current month counts renewals from today onward; other
months show the full scheduled amount. A checkmark marks a date that has
passed. The calendar tracks scheduled renewals only — it cannot confirm a
payment or cancel a subscription.

## Continuous integration

[`.github/workflows/android-ci.yml`](.github/workflows/android-ci.yml) runs on
pushes, pull requests, merge groups and manual dispatch. It builds the release
split APKs, verifies and signs them, uploads them as artifacts for 14 days, and
runs the JVM unit tests.

## License

[MIT](LICENSE). The vendored glass engine is MIT-licensed separately in
[`glass/LICENSE`](glass/LICENSE).
