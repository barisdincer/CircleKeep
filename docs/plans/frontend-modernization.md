# Frontend Modernization & Visual Redesign

## Goal
CircleKeep should feel like a calm, editorial, personal relationship-rhythm app
rather than a CRM or a generic AI-generated template. The Android client remains
the first UI, while shared-candidate rules live in Android-free Kotlin so they
can move cleanly into a future Kotlin Multiplatform `shared` module.

## Theme System & Visual Language
- Replaced the single terracotta/orange scheme with **4 selectable palettes** in
  Profile → Görünüm, each with calibrated Light and Dark schemes:
  - **Adaçayı & Kâğıt** (`ThemePalette.SAGE`, default): calm forest sage & warm paper.
  - **Mürekkep & Keten** (`ThemePalette.INK`): editorial fountain-pen navy & alabaster.
  - **Zeytin & Taş** (`ThemePalette.OLIVE`): grounded Mediterranean olive & limestone.
  - **Bordo & Fildişi** (`ThemePalette.PLUM`): warm mulberry & ivory.
- Surface hierarchy relies on crisp `1.dp` hairline borders (`outlineVariant`) and
  surface contrast rather than drop shadows or full-bleed glaring primary hero blocks.
- Avatars use separate light-mode and dark-mode calibrated palettes.
- Adaptive launcher icon uses a concentric CircleKeep rhythm emblem aligned with
  the default sage brand identity.
- System status/navigation bar contrast updates reactively whenever the in-app
  Light/Dark/System mode changes.

## Modular Design System (`ui/design`)
Split the monolithic component file into focused modules:
- `CircleTokens.kt`: spacing, calm radii (`8dp`/`12dp`/`16dp`/`24dp`), light/dark avatar tones, rhythm semantic colors.
- `CircleSurfaces.kt`: `CircleCard`, `CircleSubtleCard`, `CircleCalloutBanner`, `CircleDivider`.
- `CircleButtons.kt`: `CirclePrimaryButton`, `CircleTonalButton`, `CircleOutlinedButton`, `CircleDestructiveButton`, `CircleFab`, `CircleIconAction`.
- `CircleControls.kt`: `CircleChip`, `CircleStatusPill`, `CircleSearchField`, `CircleSegmentedTabs`, `CircleDistributionRow`.
- `CircleFeedback.kt`: `CircleTopBar`, `CircleSectionHeader`, `CircleMetricStrip`, `CircleEmptyState`, `CircleDestructiveDialog`.
- `CircleFormatters.kt`: single source of truth for Turkish date formatting and contact type icons.

## Screen Redesign Summary
- **Navigation (`AppNavigation`, `AppBottomBar`, `QuickSearchDialog`)**:
  - Clean anchored 5-tab bottom bar shown **only** on top-level tabs and hidden on detail/form screens.
  - Preserves tab state (`saveState = true`, `restoreState = true`).
  - Replaced sparkle icons with crisp standard icons (`BarChart`, `Palette`, `Contrast`).
  - Quick search lives in top-bar actions when enabled.
- **Today (`DashboardScreen`)**:
  - Content-first layout: editorial top bar + slim 3-column metric strip (`Geciken · Bugün · Yakında`) so overdue/today contacts appear immediately above the fold.
  - Reminder cards open Person Detail on tap and omit repetitive policy boilerplate.
  - Call-log sync animates only while actively syncing; notification permission card dismisses live on grant.
- **People (`PeopleScreen`, `PeopleFilterSheet`, `BulkImportContactsSheet`)**:
  - Collapsed 4 stacked chip rows into 1 primary view row + a `Filtre` bottom sheet for Sort, Group, Tag, and Untagged views.
  - Bulk phonebook import loads on `Dispatchers.IO`, includes search, and uses explicit opt-in selection.
- **Person Detail (`PersonDetailScreen`, `PersonDetailTabs`)**:
  - Unified draft state prevents toggling tracked rhythms or switching tabs from silently wiping unsaved edits.
  - Destructive delete lives in the top-bar overflow menu instead of directly under Save.
  - Guarded `tel:` / `smsto:` intents shown only when a phone number is present.
- **Groups & Logs (`WavesScreen`, `GroupDetailScreen`, `LogsScreen`, `EventEditorSheet`)**:
  - Shared searchable `EventEditorSheet` removes nested scroll conflicts and scales to large contact lists.
  - Group event editing always receives full group membership regardless of active search/waiting filters.
- **Summary (`ReportsScreen`)**:
  - Compact metric strip + 30-day reach bar + single-bar semantic distribution cards with tappable drill-downs.
- **Profile (`ProfileScreen`, `ProfileAppearanceSection`)**:
  - Live 4-palette theme picker + Light/Dark/System mode selector.
  - JSON backup/restore runs off the main thread (`Dispatchers.IO`) and requires an explicit confirmation preview dialog before replacing local data.

## Shared Boundary & Reliability
- Added portable `LocalCalendarMath` and `ContactTypeLabelResolver` in `data/`.
- Fixed timezone midnight grouping (Turkey UTC+3), calendar-day reminder math, ungrouped per-type rhythms, active contact type suppression, `UNIQUE` log-edit collisions, transactional repository updates, call-log sync accuracy (0s call filtering & real `matchedCalls`), and reboot-safe reminder rescheduling (`BootReminderReceiver`).
