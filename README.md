# CircleKeep

CircleKeep is a local-first Android app for remembering the people you care about. It helps you keep simple check-in rhythms for friends, family, colleagues, and wider circles without turning personal relationships into a sales pipeline.

The project is Android-first today, and its domain and presentation rules are structured in Android-free Kotlin so they can move into a future Kotlin Multiplatform shared core that supports Apple clients later with the same privacy model.

The app organizes people into reminder cycles and per-contact-type rhythms, surfaces who is due for a check-in right away, records recent interactions and personal memory notes, and can optionally match device call-log entries to people you already track.

## Screenshots

CircleKeep features a calm, editorial Jetpack Compose UI with **four selectable color themes** (**Adaçayı & Kâğıt** default, **Mürekkep & Keten**, **Zeytin & Taş**, and **Bordo & Fildişi**) and full Light, Dark, and System mode support. *(The UI language is Turkish.)*

| Screen | Light | Dark |
|--------|-------|------|
| Today (dashboard) | <img src="docs/screenshots/dashboard-light.png" width="220" alt="Dashboard, light theme"> | <img src="docs/screenshots/dashboard-dark.png" width="220" alt="Dashboard, dark theme"> |
| People | <img src="docs/screenshots/people-light.png" width="220" alt="People list, light theme"> | <img src="docs/screenshots/people-dark.png" width="220" alt="People list, dark theme"> |
| Person detail | <img src="docs/screenshots/person-light.png" width="220" alt="Person detail, light theme"> | <img src="docs/screenshots/person-dark.png" width="220" alt="Person detail, dark theme"> |
| Groups | <img src="docs/screenshots/groups-light.png" width="220" alt="Groups, light theme"> | <img src="docs/screenshots/groups-dark.png" width="220" alt="Groups, dark theme"> |
| Summary | <img src="docs/screenshots/reports-light.png" width="220" alt="Summary, light theme"> | <img src="docs/screenshots/reports-dark.png" width="220" alt="Summary, dark theme"> |
| Profile | <img src="docs/screenshots/profile-light.png" width="220" alt="Profile, light theme"> | <img src="docs/screenshots/profile-dark.png" width="220" alt="Profile, dark theme"> |

> Sample data shown above is for illustration only; CircleKeep stores everything locally on the device.

## Problem

Modern contact lists are huge, passive, and easy to forget. Calendar reminders are too rigid for personal relationships, while CRM tools are built for revenue workflows rather than care, memory, and lightweight follow-up.

CircleKeep focuses on a smaller question: who should I check in with today, and when did I last reach out?

## Highlights

- **Content-first Today view**: opens straight into your overdue and due-today check-ins with a compact metric strip, one-tap interaction logging, snoozing, and tap-to-open person details.
- **Multi-type rhythms & memory**: track separate cadences per contact type (call, message, meeting, or custom types), store next-conversation hints, memory notes, tags, and important dates.
- **Clean filtering & quick search**: single-row status filters plus a dedicated filter/sort sheet for groups, tags, and Turkish-aware sorting/search.
- **Four curated themes**: switch between *Adaçayı & Kâğıt*, *Mürekkep & Keten*, *Zeytin & Taş*, and *Bordo & Fildişi* in Light, Dark, or System mode.
- **Safe local JSON backups**: user-initiated export and validated restore with a preview confirmation dialog before replacing local data.

## Privacy Model

CircleKeep is designed as a local-first app:

- Contact data is stored in the app's local Room database.
- The app does not require an account.
- The app does not use a backend service.
- The app does not request internet access.
- JSON backup and restore are user-initiated local file actions with explicit restore confirmation.
- Local profile, theme palette, and appearance preferences stay on the device and are not included in JSON backups.
- Android Auto Backup is disabled (`android:allowBackup="false"`) so the app database is not silently backed up by the OS.
- Contacts and call logs are read only after contextual Android runtime permission prompts.

The project intentionally avoids analytics, ads, cloud sync, remote configuration, and third-party tracking SDKs.

## Permissions Explained

CircleKeep asks only for permissions that map directly to user-visible features.
Runtime permission prompts are contextual: contacts are requested from import actions,
call-log access is requested from the Today sync action, and Android 13+ notification
permission is requested from the Today reminder banner.

`READ_CONTACTS`
: Used to import selected people from the device address book. Contacts are never uploaded.

`READ_CALL_LOG`
: Used to match answered incoming or outgoing phone calls against people already stored in CircleKeep, then update the last-contact date. Unanswered 0-second calls are ignored and call logs are never uploaded.

`POST_NOTIFICATIONS`
: Used on Android 13+ to show daily check-in reminders.

`RECEIVE_BOOT_COMPLETED`
: Used locally to re-register the daily check-in alarm (`BootReminderReceiver`) after a device reboot, time/timezone change, or app update so local reminders do not silently stop.

If a runtime permission is denied, the related feature is disabled while the rest of the app continues to work.

## Local-First Architecture

CircleKeep is a Kotlin Android app built with:

- Jetpack Compose (Material 3) with a modular design system under `ui/design`.
- Room for local persistence with transactional updates and safe uniqueness handling.
- Kotlin coroutines and Flow for reactive state.
- Android contacts and call-log providers for optional device integrations.
- SharedPreferences for local-only profile and theme preferences.
- JSON export/import with schema version and reference validation for portable local backups.

Core data lives in Room entities:

- `Wave`: a reminder group such as "Yakınlar", "Arkadaşlar", or "Tanıdıklar".
- `ContactType`: a user-visible interaction type such as call, message, meeting, or custom types.
- `Person`: a tracked contact with phone, notes, tags, memory fields, reminder state, and last interaction dates.
- `PersonContactRhythm`: per-person, per-contact-type tracking state, custom frequency, and snooze date.
- `InteractionLog`: a local record of contact moments with type, timestamp, and optional note.

Database migrations are explicit and non-destructive. Existing local data is migrated through the `1 -> 2 -> 3 -> 4 -> 5 -> 6` chain instead of being wiped.

### APK Install Notes

GitHub release APKs are signed release builds produced by `assembleRelease` in GitHub Actions. The Android `applicationId` remains `com.barisdincer.networkmanager` so existing early Network Manager installs can be updated in place while the app name and Kotlin namespace use CircleKeep.

The repository includes a stable test debug keystore only so debug APKs can keep the same sideload update signature between builds. It is not used for public release artifacts. Install APKs only from the project's official GitHub Releases.

### KMP-Ready Direction

CircleKeep keeps platform-specific code at the edges. Relationship rhythm rules (`ContactReminderCalculator`, `LocalCalendarMath`, `ContactTypeLabelResolver`, `TurkishTextSort`), due/upcoming grouping, presentation builders (`data/presentation`), and backup compatibility remain portable Kotlin whenever practical. Android-only pieces such as Room, contacts, call-log access, notification receivers, and Compose screens act as platform adapters around that core.

Future Apple support will preserve the same privacy model: local storage, no required account, no backend dependency, and explicit user-controlled import/export.

## Roadmap

- Add encrypted backup options.
- Add richer import conflict resolution options.
- Add home-screen widgets for quick "called", "met", and "snooze" actions.
- Extract portable models, reminder rules, and backup DTOs into a Kotlin Multiplatform `shared` module (migrating JSON backup to `kotlinx.serialization`).
- Add an Apple client once the shared core module is extracted.

## Contributing

Contributions are welcome, especially around privacy, Android UX, testing, accessibility, and local-first data design.

To run the project:

1. Install Android Studio and JDK 17.
2. Open the repository root in Android Studio.
3. Let Gradle sync complete.
4. Run `./gradlew testDebugUnitTest`.
5. Run the app on an emulator or physical Android device.

Call-log syncing requires a physical Android device with call-log permission granted.

Before opening a pull request:

- Keep data local by default.
- Avoid adding network access unless the privacy model is discussed first.
- Keep new business logic KMP-ready and free of Android framework dependencies when possible.
- Add or update tests for database, import, backup, and reminder logic.
- Explain any new permission in this README.

See [CONTRIBUTING.md](CONTRIBUTING.md) for the maintainer checklist.
Agent-specific architecture rules live in [AGENTS.md](AGENTS.md), the KMP migration direction is tracked in [docs/plans/kmp-shared-architecture.md](docs/plans/kmp-shared-architecture.md), and the UI redesign notes live in [docs/plans/frontend-modernization.md](docs/plans/frontend-modernization.md).

## Security Policy

Please do not open a public issue for sensitive security reports. Use GitHub Security Advisories if available, or contact the maintainer privately.

Security-sensitive areas include:

- Permission handling.
- Contact and call-log access.
- Backup/restore parsing and validation.
- Database migration safety.
- Any future sync or network feature.

## Third-Party Assets

The UI bundles the [Plus Jakarta Sans](https://github.com/tokotype/PlusJakartaSans)
typeface (`app/src/main/res/font/`), licensed under the SIL Open Font License 1.1.
The font files are shipped inside the APK so the app keeps working fully offline and
never needs network access to download fonts.

## License

CircleKeep is released under the MIT License. See [LICENSE](LICENSE).
