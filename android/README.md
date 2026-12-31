# Subscription Calendar — Android

The Android counterpart of the SwiftUI renewal calendar from
**OpenRenewals 2.0.1 (build 13)**: a paper-styled subscription calendar with
spiral binding, a physical page-turn animation, a rolling month total and an
add / edit / remove editor. Built with Kotlin and Jetpack Compose.

## Modules

| Module | Contents |
| --- | --- |
| `:app` | The application: `MainActivity` hosts the calendar with the sample data (the counterpart of `Demo/App/CalendarDemo.swift`). Package `org.example.subscriptioncalendar`. |
| `:glass` | The vendored **MaterialGlass** Liquid Glass engine (`com.materialglass.glass`, MIT — see `glass/LICENSE`), used for the ultra-thin frosted list fades and the editor's soft scroll edges. |

## Requirements

- Android 14 (API 34) or later — the glass engine renders through AGSL
  `RuntimeShader` + `RenderEffect`.
- Android Studio with AGP 9.3, Gradle 9.5, Kotlin 2.3 (the wrapper pins the
  version), JDK 17, compileSdk 37.1.

## Build and run

```sh
cd android
./gradlew :app:installDebug
```

Unit tests (`RenewalMonthTests`, the recurrence model) and UI tests
(`CalendarDemoTests`, the calendar / editor / page-turn flows) run the usual
way:

```sh
./gradlew :app:testDebugUnitTest
./gradlew :app:connectedDebugAndroidTest
```

> The migration was written and statically reviewed in a VM where builds and
> emulators were not permitted. Compilation and runtime verification are
> pending on a full development machine — see `MIGRATION.md`.

## Source map

The Kotlin files under `app/src/main/java/org/example/subscriptioncalendar/`
mirror the Swift sources by name (`SubscriptionCalendarView.kt` ←
`SubscriptionCalendarView.swift`, and so on), so a reviewed change to the iOS
package can be applied to the matching Android file. See `MIGRATION.md` for
the full inventory, the design-token table and the platform adaptations.
