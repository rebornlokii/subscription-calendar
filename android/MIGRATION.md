# iOS → Android Migration Report

**Source of truth:** the SwiftUI package in this repository (OpenRenewals
2.0.1 build 13, extracted into `Sources/SubscriptionCalendar/`).
**Deliverable:** `android/` — a native Kotlin / Jetpack Compose application.
**Status:** source-code complete; statically reviewed. Compilation and
runtime verification were **not possible in this environment** (builds,
Gradle and emulators are prohibited) and are **pending external
verification**.

## 1. Migration inventory

| iOS screen / feature (file) | Purpose | Android implementation |
| --- | --- | --- |
| `SubscriptionCalendar` (SubscriptionCalendar.swift) | Public entry; sample data, reference day (Dec 29, 2026), opening month (Jan 2027); rounded type + ink tint | `SubscriptionCalendar.kt` (root API) + `Sample` in `CalendarViewModel.kt`; rounded type/ink tint provided app-wide by `CalendarTheme` |
| `RenewalCalendar` (RenewalCalendar.swift) | Root routing: calendar page, sheet routes (day / editor / summary), clock refresh, drafts, month focus | `ui/RenewalCalendar.kt` + `CalendarViewModel` (routes, `now`, `focus`, `refresh`, `select`, `draft`) |
| `CalendarScreen` (CalendarScreen.swift) | Nav bar, rolling total, caption, pinned/scrolling layouts, shared-day overlay host | `ui/calendar/CalendarScreen.kt` |
| `SubscriptionCalendarView` (…) | Paper page: month title, arrows, weekday header, day grid, stickers, page turn + queueing, stacked sheets, binding | `ui/calendar/SubscriptionCalendarView.kt` |
| `SubscriptionPageCurl` (…) | Canvas page-peel animation with cylinder strips, back-of-page gradient, rings | `ui/calendar/SubscriptionPageCurl.kt` (GraphicsLayer snapshot + DrawScope strips) |
| `RenewalList` (RenewalList.swift) | "Upcoming" list, sort menu, empty state, frosted fade edges, pinned/inline modes | `ui/calendar/RenewalList.kt` (glass fades via the MaterialGlass engine) |
| `SharedDayCard` (SharedDayCard.swift) | Bubble with stem anchored at multi-renewal day cells, add-another date button | `ui/components/SharedDayCard.kt` |
| `SubscriptionDaySheet` (…) | Full sheet listing a day's renewals; pushes the editor | `ui/day/SubscriptionDaySheet.kt` |
| `SubscriptionEditor` (RenewalEditor.swift) | Add/edit form: icon picker, name, price, first-renewal picker, repeats, remove + alerts, validation, keyboard toolbar | `ui/editor/RenewalEditor.kt` |
| `MonthDetail` + `CategoryBreakdown` (MonthDetail.swift) | Month summary: totals, earlier/remaining, category bars, full schedule, privacy destination | `ui/summary/MonthDetail.kt` |
| `LocalPrivacy` (SubscriptionCalendar.swift) | Demo privacy notes | bottom of `ui/summary/MonthDetail.kt` |
| `RenewalStore` (RenewalStore.swift) | Session-only in-memory store, add/edit/remove with failures | `data/RenewalStore.kt` |
| `Renewal` / `RenewalMonth` (Renewal.swift) | Local-day billing model, recurrence, grid, grouping, outstanding totals | `core/Renewal.kt`, `core/RenewalMonth.kt`, `core/BillingDay.kt`, `core/CalendarConfig.kt` |
| `SubscriptionCategory` / `SubscriptionMerchant` / `SubscriptionReview` | Offline icon resolution, keyword fallback, merchant cleanup | `core/SubscriptionCategory.kt` |
| `Palette` / `Typography` / `Sheet` (…swift) | Design tokens, scaled fonts, tactile press, paper surfaces | `ui/theme/Palette.kt`, `ui/theme/Typography.kt`, `ui/components/CalendarSurface.kt` |
| `SubscriptionIcon` / `CalendarBinding` | Stickers, spiral binding | `ui/components/SubscriptionIcon.kt`, `ui/components/CalendarBinding.kt` |
| Demo app (Demo/App/CalendarDemo.swift) | Runnable host with sample data | `MainActivity.kt` (`SubscriptionCalendar(sampleData = true)`) |
| Tests (RenewalMonthTests.swift, CalendarDemoTests.swift) | Recurrence model tests; calendar/editor/turn UI flows | `app/src/test/.../RenewalMonthTests.kt`, `app/src/androidTest/.../CalendarDemoTests.kt` |

**Not present in the iOS source (and therefore not ported):** networking,
authentication, backend services, persistence beyond the session store,
notifications, camera, location, file access. The Swift store is deliberately
session-only ("The host app supplies persistence separately"); the Android
port keeps the same contract instead of inventing a database.

## 2. Architecture

- **Kotlin 2.3 + Jetpack Compose**, single `:app` module mirroring the Swift
  package layout, plus the vendored `:glass` engine.
- **State:** `CalendarViewModel` (plain `ViewModel`, no DI framework — the
  iOS app has none either) owns the session store, clock, focused month,
  sheet route and sort order as Compose state; `RenewalMonth` is computed
  from them like the Swift `model` property. ViewModels are created by the
  `viewModel(key = …) { CalendarViewModel(sample) }` initializer at the root.
- **Navigation:** the app is one screen with modal sheet routes
  (`Route.Day / Route.Editor / Route.Summary`) presented with Material3
  `ModalBottomSheet`, and small internal push stacks inside the day and
  summary sheets (mirroring the sheets' `NavigationStack`s with iOS-style
  slide transitions). Navigation-Compose is not used — there is no multi-screen
  hierarchy to host, and iOS uses state-driven `.sheet(item:)` routing; this
  is the same design, not an omission.
- **Design system:** every color/spacing/radius/tracking token lives in
  `ui/theme/` (`CalendarColors` light+dark, `Type` scaled text styles).
  SwiftUI points map 1:1 to dp/sp.

## 3. Liquid Glass (MaterialGlass engine)

Per the migration brief, the **repo on this machine** was adopted:
`/data/home/MaterialGlass` — reviewed before adoption:

- License: **MIT** (2026 Rikin Marfatia) — preserved at `android/glass/LICENSE`
  and attributed here.
- Implementation: `GlassEffect` captures its content as a backdrop; each
  `Modifier.glass` element renders through one AGSL `RuntimeShader`
  (SDF-merged rounded rects → beveled height field → normal-based refraction
  with chromatic aberration, per-shape tint, fresnel + directional rim
  lighting, optional backdrop blur). It is a genuine Liquid Glass renderer,
  not a translucent surface.
- Dependencies: only Compose `ui`/`ui-graphics`/`foundation` via the BOM.
- Compatibility: **minSdk 34** (AGSL `RuntimeShader`); the whole port
  therefore targets Android 14+, mirroring the iOS app's iOS 18.6 baseline.
  The toolchain (AGP 9.3 / Gradle 9.5 / Kotlin 2.3 / Compose BOM 2026.12.00 /
  compileSdk 37.1) matches the library so the vendored module stays consistent.

Where the **iOS source actually calls for glass/materials** (per the "only
where the design calls for it" rule):

1. `RenewalList.listFade` — `.ultraThinMaterial` + 75 % canvas overlay +
   gradient mask. Ported as a glass strip (`GlassConfig(bevelWidth 4.dp,
   extrusion 1.dp, strength 10, aberration 4, blurRadius 3.dp)`,
   `tint = canvas 0.75 alpha`) plus the canvas gradient overlay, inside a
   `GlassEffect` wrapping the pinned list.
2. `RenewalEditor.softCalendarEdges` — iOS 26
   `scrollEdgeEffectStyle(.soft)` behind `#available(iOS 26)` (the editor
   hides its toolbar background so content scrolls under the bar). Ported as
   soft glass edge strips at the scroll container's top/bottom with the same
   frosted config (tint 0.6 alpha), again scoped to the editor's scroll area.

Everything else stays opaque paper/ink, exactly like the source.

## 4. Dependencies introduced

| Dependency | Why |
| --- | --- |
| `androidx.compose.*` (BOM 2026.12.00) + material3 1.5.0 | UI toolkit (app is 100 % Compose; no XML layouts) |
| `androidx.compose.material:material-icons-extended` | SF Symbol counterparts (chevrons, music note, cloud, tram, …) |
| `androidx.activity:activity-compose` 1.8.0 | `ComponentActivity` + `enableEdgeToEdge` |
| `androidx.lifecycle` 2.6.1 (runtime, runtime-compose, viewmodel-compose) | `ViewModel` host + lifecycle-aware refresh (`LocalLifecycleOwner`) |
| `androidx.core:core-ktx` 1.10.1 | platform glue |
| `:glass` (vendored, MIT) | Liquid Glass engine (above) |
| JUnit 4.13.2, `ui-test-junit4`, `ui-test-manifest` | the ported test suites |

Not introduced (present on iOS, no-op there): no networking stack, no
persistence (Room/DataStore), no image loader (all art is drawn in code), no
serialization, no DI framework.

## 5. Asset migration

The iOS package has **no bundled image assets** — the binding, sheets, page
turn, stickers and category icons are all drawn in code, and symbols come
from SF Symbols at runtime. The Android port keeps that property: everything
is Canvas/Compose-drawn, icons map to Material icon vectors (see the symbol
table in `ui/components/CategoryIcons.kt`). No artwork could be migrated
because none exists; nothing was invented to replace it. The only new asset
is the launcher icon (`res/drawable/ic_launcher_foreground.xml` +
`ic_launcher_monochrome.xml`, adaptive), which reproduces the paper page +
binding rings + sticker + date chip motif of the in-app UI. There are no
custom fonts to port; the Swift code uses the system rounded design, which
Android does not ship — see limitations.

## 6. Known limitations and approximations

1. **Rounded typeface:** iOS uses `.fontDesign(.rounded)` (SF Rounded).
   Android ships no rounded system font, and downloading/bundling a font was
   not possible here. The port uses the default sans-serif family with the
   same sizes, weights and tracking. Swapping in a rounded typeface later is
   a one-line change in `Typography.Type`.
2. **Page-curl snapshot:** iOS snapshots the page with `ImageRenderer` at
   `displayScale`; the port records the page into a `GraphicsLayer`
   (the same mechanism MaterialGlass uses) and replays strips through
   `drawLayer`. Identical geometry; pixel parity subject to runtime
   verification.
3. **Page-turn layer shadow:** SwiftUI applies a shadow filter around the
   whole peeled layer. Compose cannot tint a layer replay, so the port draws
   a soft gradient band at the fold edge (`0.23·sin(πp)` alpha). Closest
   visual equivalent; documented in `SubscriptionPageCurl.kt`.
4. **Sheet detents:** iOS presents the editor at `.height(510/450)` +
   `.large`. Material3 offers partial/full detents; the editor opens
   partially expanded and can be dragged full — the closest native
   behavior. Day/summary sheets are full-height (skipPartiallyExpanded),
   matching `.large`.
5. **Increased contrast:** the Swift palette carries
   `accessibilityContrast == .high` variants (an iOS-only setting). The port
   ships the standard pairs.
6. **Dynamic Type mapping:** iOS `.xLarge` ≈ fontScale 1.35 (page cap),
   `.large` ≈ 1.12 (stacked editor fields), accessibility sizes ≈ ≥1.5
   (stacked rows). Documented in `Typography.kt`.
7. **`LabeledContent`/`Menu`/`DatePicker`:** replaced with custom rows, a
   styled `DropdownMenu`, and Material3 `DatePickerDialog` (iOS's compact
   picker also opens the system calendar, so a system-styled picker is the
   platform equivalent). The year range is capped at 1900–2100 (iOS wheels
   further); the model still accepts years up to 9999.
8. **`localizedStandardCompare`** (list sort by name) is approximated with a
   locale `Collator`.
9. **Fonts/letter spacing:** Swift `.tracking()` values are points; ported
   as `sp` 1:1 (equal at default font scale).
10. **Blur in list fades:** the frosted strip is real backdrop glass via the
    AGSL engine; the *gradient mask* of the iOS fade is reproduced with the
    canvas overlay gradient because glass shapes cannot be gradient-masked.
11. **Icon names:** all Material icon identifiers used are standard
    material-icons-extended names; if one is missing at first compile the
    substitute is a one-line change in `CategoryIcons.kt`.

## 7. Verification status

- **Implemented and statically reviewed:** all screens, models, store,
  navigation, page turn, glass integration, assets, tests.
- **Requires external compilation:** the whole project (Gradle/AGP/Kotlin/
  Compose versions are pinned to a consistent, currently-published set that
  matches the vendored glass module).
- **Requires runtime verification:** page-turn curl visuals, glass fades,
  sheet detents, rolling-total animation, haptics, dark mode, accessibility,
  the connected UI tests.

## 8. Static review log

No Gradle build, compilation, test execution or emulator run was performed
(prohibited in this environment). The whole tree was reviewed statically
against the Swift sources and the vendored glass module; the review fixes
below were applied by hand.

### Correctness / compilation fixes

- **Money model uses 64-bit cents.** Swift `Int` is 64-bit and `valid`
  accepts `1...9_999_999_999` cents (up to `$99,999,999.99`). The first port
  used Kotlin `Int` and a `Long` range literal. `Renewal.cents`,
  `parseCents`/`money`/`amountText`, `RenewalMonth.cents`/`total`/`fullAmount`/
  `Group.cents`, `Sample.Entry`, `CalendarTotal` and the tests were migrated to
  `Long` so large prices neither overflow nor fail to compile.
- **Suspend `Animatable.snapTo` in `SubscriptionCalendarView`.** The peel
  progress reset was originally called from non-suspend turn helpers
  (`beginTurn`, `finishTurn`, `onDispose`). Replaced with
  `remember(turn) { Animatable(0f) }`, which resets synchronously on every
  new turn; only the effect-scoped `animateTo`/`snapTo` remain.
- **Missing / wrong imports fixed:** `RoundedCornerShape` in
  `RenewalEditor.kt`; `Row` in `CalendarScreen.kt`; `CapsuleShape` moved to a
  local `ui/theme/Shapes.kt` (foundation has no stable `CapsuleShape`) and
  imports corrected in the binding, page, list and row; `animateContentSize`
  from `androidx.compose.animation`; `LocalLifecycleOwner` from
  `androidx.lifecycle.compose` with the `lifecycle-runtime-compose`
  dependency added; `Icons.Filled.Eco` added for the wellness category.
- **`AutoShrinkText` scope bug.** `maxWidth` was referenced outside the
  `BoxWithConstraints` scope; the available width is now captured inside it.
- **Recorder content capture.** `ContentDrawScope.drawContent()` is now
  invoked on the captured content receiver inside `GraphicsLayer.record`
  (same pattern as the official graphics-layer recording example).
- **Editor price focus.** `PriceSection` accepted no `FocusRequester`, so
  `priceFocus.requestFocus()` could never target the price field; the
  requester is now passed and attached with `.focusRequester(...)`.
- **Month summary layout math.** `CategoryBar` divided a `Float` by an `Int`
  total and used `max` on `Dp`; it now takes `Long` and uses
  `coerceAtLeast(6.dp)`. `CategoryBar` fraction divides by `total.toFloat()`.
- **Semantics / test identifiers.** `clearAndSetSemantics` clears earlier
  semantics on the same node, so `testTag` was moved on top of it for
  `summary.full` / `summary.remaining`; `SharedDayCard` header now sets
  `contentDescription = "$dateText, $totalText"` so money matchers work; the
  summary "Done" icon carries `contentDescription = "Done"`.
- **UI test matchers.** Rows in the day card expose their label through
  `contentDescription` (merged element), so the schedule filter uses
  `descriptionContains("Studio tools")` instead of `hasText`; the summary
  close step finds the Done icon by content description.
- **Compiler opt-ins.** Module-level opt-ins were added in
  `app/build.gradle.kts` for `ExperimentalMaterial3Api` (`ModalBottomSheet`,
  `DatePicker`, `DropdownMenu` styling) and `ExperimentalFoundationApi`
  (`animateItem`).

### Static checks performed

- Brace/parenthesis balance of every Kotlin file.
- Unresolved cross-file / cross-package symbol sweep for all project
  declarations (constants, composables, extension properties).
- Icon import sweep: every `Icons.Filled.*` / `Icons.AutoMirrored.Filled.*`
  usage has its matching import.
- Glass API verified against `/data/home/MaterialGlass` (`GlassEffect`,
  top-level `Modifier.glass(config = …, tint = …)`, `GlassConfig` field
  types, `LocalGraphicsContext`/`createGraphicsLayer`/`releaseGraphicsLayer`
  usage as in the glass module).
- Gradle/version catalog and vendored module build files cross-checked
  against MaterialGlass (AGP 9.3, Gradle 9.5, Kotlin 2.3, Compose BOM
  2026.12.00, compileSdk 37.1).
- Launcher vector / adaptive icon XML and resource references checked
  structurally.

### Remaining external verification items

- Actual Kotlin/Compose/AGP compilation (including any SDK-version API
  signature drift, e.g. Material 3 1.5 dialog/menu parameters or
  material-icons-extended names such as `FrontHand` / `PlayRectangle`).
- Unit and instrumented test execution on a real build machine/device (UI
  tests assume `en_US` and system animations enabled).
- Visual and behavioural pass on a device: page-curl frames, glass strips,
  rolling total, sheet detents, dark theme, IME and haptic feedback.
