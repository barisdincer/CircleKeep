# CircleKeep KMP Shared Architecture Plan

## Goal
CircleKeep remains Android-first for now, but feature work prepares the project
for a Kotlin Multiplatform shared core that can later power Android and Apple
clients with the same local-first privacy model.

## Principles
- Local-first stays non-negotiable: no account, backend, analytics, ads, or
  network dependency by default.
- Shared code owns relationship behavior, not platform APIs.
- Platform code adapts device capabilities into small shared contracts.
- Data contracts use stable, portable types: strings, numbers, booleans, lists,
  maps, and epoch-millis timestamps with explicit timezone offsets.
- Cross-platform concepts use explicit keys rather than localized labels.

## Shared Candidates (Already Android-Free)
- `ContactReminderCalculator` — due, overdue, upcoming, and snoozed cadence rules.
- `LocalCalendarMath` — timezone-safe day indexing, local midnight boundaries, and snooze date math.
- `ContactTypeLabelResolver` — stable key-to-label resolution without mutating unknown keys.
- `TurkishTextSort` — portable Turkish collation, case conversion, search, and initials.
- `PhoneNumberNormalizer` — phone normalization and country-code-safe matching.
- `GroupMemberRhythm` — group-member cadence status derived from `ContactReminderCalculator`.
- `UserPreferences`, `ThemeMode`, `ThemePalette` — portable preference contracts.
- `data/presentation/` — `DashboardPresentation`, `PeopleListPresentation`, `InteractionLogPresentation`, `ReportsSummary`.

## Platform Adapters
- Android Room database, DAO transactions, and migrations (`1 -> 6`).
- Android contacts (`PhonebookReader`) and call-log (`CallLogSyncManager`) readers.
- Android notifications (`NotificationUtils`, `DailyNotificationReceiver`, `ReminderActionReceiver`, `BootReminderReceiver`).
- Android SAF file pickers and SharedPreferences (`UserPreferencesStore`).
- Jetpack Compose UI and modular design system (`ui/design`).
- Future Apple persistence, Contacts framework access, local notifications, and SwiftUI/Compose Multiplatform UI.

## Migration Path
1. Keep new domain logic free of Android imports inside `data/` and `data/presentation/`.
2. Replace `org.json` in `NetworkBackupCodec` with `kotlinx.serialization` DTOs so backup tests move to plain JVM/common tests.
3. Introduce pure domain models beside Room entities so shared logic has zero `@Entity` annotations.
4. Move portable rules and presentation builders into a Gradle `:shared` module.
5. Add an Apple client after `:shared` runs common unit tests cleanly.
