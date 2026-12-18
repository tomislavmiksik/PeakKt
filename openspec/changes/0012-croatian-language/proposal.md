# 0012 Croatian language and the in-app language choice

Ticket: [ticket.md](ticket.md) (TOM-138)
Status: agreed

## Why

Peak is English only. People who read Croatian should be able to use it in Croatian, and
pick Peak's language without changing their phone's.

## What Changes

- Every screen, dialog, notice and plural has Croatian text (`values-hr`). Today that is
  286 strings and 1 plural (`home_tile_workouts`); TOM-136, TOM-114 and TOM-137 add more in
  parallel, and they are translated in a last pass before the pull request.
- Profile's **Language** row (TOM-114, today "English" and "Coming soon") opens the
  **Language** dialog from the canvas: System default (with the language it resolves to
  underneath, for example "English"), English, Hrvatski, and Cancel / OK.
- OK switches Peak's language at once, without changing the phone's language. The person
  stays on Profile, now in the new language, and the row shows the choice.
- The choice is kept across restarts. On Android 13 and up it is the same setting as the
  phone's **Settings › Apps › Peak › Language**, so a change in either place shows in the other.
- Dates, weekday names, times and numbers follow Peak's language: "utorak, 1. prosinca" and
  "1,5" in Croatian, "Tuesday, December 1" and "1.5" in English.
- A check fails when a string in English has no Croatian translation (lint
  `MissingTranslation` as an error), so later changes can't ship half-translated screens.

## Out of Scope

- Languages other than English and Croatian.
- Translating what the person typed (custom day type names such as "Refeed") or names other
  apps write to Health Connect.
- Units (TOM-136): they stay separate from the language.
- Store listing text in Croatian (Play Console), until the app has a listing.

## Capabilities

### New Capabilities

- `language`: Peak's display language, the Language dialog, the Croatian text and the
  locale-aware dates and numbers.

### Modified Capabilities

- None here. The Language row belongs to Profile (TOM-114's capability); after the rebase on
  main, if TOM-114 has archived a spec for that row ("Coming soon"), this change adds a
  MODIFIED copy of that requirement.

## Impact

- Screens: Profile's Language row and the new Language dialog; every screen's text when
  Croatian is chosen; Home's and Nutrition's header date, Home's week chart and Recent
  activity weekdays, block counts and decimals.
- API: none.
- Data on the device: the language choice. On Android 13 and up the system keeps it (and its
  backup). Below 13, depending on the first decision, AppCompat keeps it in a small file in
  Peak's private storage. Peak's own Room and DataStore are unchanged.
- Permissions, libraries and services: no permission. Depends on the first decision: an
  upgrade of `androidx.appcompat` (already a dependency, 1.6.1) and one disabled service entry
  in the manifest.
- Build: a generated `locales_config.xml` (the list Android shows in App languages), lint
  configured to fail on missing translations, and the check command in `AGENTS.md`.

## Decisions

### How Peak switches its language: AppCompat or Android's own API?

The app's minimum is Android 11 (minSdk 30). Android's own per-app language API
(`LocaleManager`) exists only from Android 13 (API 33).

- Options:
  - **A. AppCompat** (`AppCompatDelegate.setApplicationLocales`). `androidx.appcompat` is
    already in `app/build.gradle.kts` (1.6.1, declared but not used in code, and already in
    the APK because release builds don't shrink). Upgrade it to the current 1.7.x.
    `MainActivity` becomes an `AppCompatActivity` (Compose works the same; the app theme
    already derives from an AppCompat theme). The manifest gets AppCompat's
    `AppLocalesMetadataHolderService` (disabled, not exported, with `autoStoreLocales=true`):
    on Android 11 and 12 it stores the choice in Peak's private files and applies it at
    start. On Android 13+ AppCompat calls the system's API, so the choice shows in the
    phone's App languages. Works the same on every Android version Peak supports.
  - **B. Android's API only** (`LocaleManager`, Android 13+). No library work, and appcompat
    could later be removed. On Android 11 and 12 the dialog can't switch Peak's language: the
    row would show "Follows your phone's language" there, and Peak follows the phone.
  - **C. Both, by hand:** `LocaleManager` on 13+, and Peak's own DataStore value plus a
    wrapped context on 11 and 12. Re-creates what AppCompat does, with more code and more
    edge cases (dialogs, the application context, notifications later).
- Recommended: **A**, because the library is already in the app, it covers every supported
  Android version with one call, and it is the way Android's documentation recommends.
- Means: a library version bump (1.6.1 → 1.7.x, no new native code, no permission); one
  manifest entry that doesn't run as a service; `MainActivity`'s base class changes. On
  Android 11 and 12 the choice survives "Clear data" only until the data is cleared (it lives
  in the app's files). Nothing for the Play privacy form.
- Decided: A, AppCompat, upgraded to the latest stable 1.7.x through `libs.versions.toml`; `MainActivity` becomes `AppCompatActivity`; `AppLocalesMetadataHolderService` with `autoStoreLocales` (Tomislav, 2026-12-18)

### Who checks the Croatian wording, and which terms stay in English?

The agent translates; a native speaker has to read it before it ships.

- Options:
  - **A.** Tomislav reviews `values-hr/strings.xml` in the pull request, against a short
    glossary agreed first (in `design.md`).
  - **B.** Someone else who is a native speaker reviews it; the PR waits for them.
  - **C.** Ship the agent's translation and fix wording as it's noticed.
- Recommended: **A**, with the glossary agreed at this check-in, so the bulk of the review is
  wording, not terminology.
- Proposed glossary (to confirm or change): keep in English **Peak**, **Health Connect**,
  **Google Drive**, **kcal** and unit symbols (kg, lb, cm, km, mi). Translate: block → blok
  (blokovi), protein → proteini, carbs → ugljikohidrati (short "UH" where space is tight?),
  fat → masti, Training day → Trening, Rest day → Odmor, My regimen → Moj režim, Nutrition →
  Prehrana, Progress → Napredak, Activity → Aktivnost, Profile → Profil (the canvas's Croatian
  page names). Address the person informally ("ti") or formally ("Vi")? Recommended:
  informal "ti", as fitness apps in Croatian usually do.
- Means: no cost; the PR's longest file is the translation.
- Decided: A, Tomislav reviews `values-hr` in the PR against the glossary in design.md; informal "ti"; Peak, Health Connect, Google Drive, kcal and unit symbols stay in English; the proposed terms stand (Tomislav, 2026-12-18)

### Where the missing-translation check runs

The project's checks today are `./gradlew testDevDebugUnitTest detekt` on the developer's
machine; no workflow builds the app on pull requests.

- Options:
  - **A.** Lint (`lintDevDebug`) with `MissingTranslation` and `ExtraTranslation` as errors
    and a baseline file for lint findings that exist today, added to the check command in
    `AGENTS.md` (and so to verify-change). About a minute more per check.
  - **B.** A JVM unit test that compares the string names in `values/` and `values-hr/`;
    it runs inside the existing `testDevDebugUnitTest`, no change to the command, but it
    doesn't catch everything lint does (plural quantities, format arguments).
  - **C.** A or B, plus a new GitHub Actions workflow that runs it on every pull request
    (Actions minutes; an Android build in CI, about 5–8 minutes).
- Recommended: **A**, as the ticket asks, run locally; CI can come with a general build
  workflow later.
- Means: `AGENTS.md`'s Commands table changes (task in tasks.md).
- Decided: A, `lintDevDebug` with `MissingTranslation` and `ExtraTranslation` as errors, a baseline for today's other findings, the command added to AGENTS.md (Tomislav, 2026-12-18)

### How the flows cope with the language

All flows find text in English (about 100 text checks). A Croatian phone or a leftover
Hrvatski choice would fail them.

- Options:
  - **A.** The emulators stay in English. Existing flows don't change. The new language
    flows pick Hrvatski through Profile and end by choosing System default again; they start
    with `clearState`, and the first run checks whether clearing data also clears the
    language on Android 13+ (if not, a shared helper resets it first).
  - **B.** Every flow sets English first (a shared helper through Profile): safe on any
    phone, but adds steps to all 36 flows.
- Recommended: **A**: the emulators are under our control, and B slows every run.
- Means: the "phone set to Croatian" case is checked by hand (see the spec).
- Decided: A, the emulators stay in English; language flows reset to System default at the end; check whether `clearState` resets the per-app language and add a helper if not (Tomislav, 2026-12-18)

## Assumptions

- The dialog follows the canvas: radio list, Cancel and OK; nothing changes until OK.
  Language names are each in their own language ("English", "Hrvatski") whatever Peak's
  language is.
- The line under System default shows the language Peak will use with that choice: Hrvatski
  when the phone is in Croatian, English for any other phone language (English is the
  fallback).
- `locales_config.xml` is generated by the build (`androidResources.generateLocaleConfig`)
  from the `values-*` folders, with `res/resources.properties` naming English as the default,
  so it can't fall out of step. The ticket names the file; this produces the same file.
- `app_name` ("Peak", "Peak Dev") is marked untranslatable.
- Built-in day types are named from strings already; My regimen's check that a new day type
  doesn't reuse "Training" or "Rest" also checks the Croatian names.
- The weekday letters, the header date and decimals take the locale from Peak's
  configuration, not the JVM default, so they follow the choice on every Android version.
  Clock times keep following the phone's 12/24-hour setting.
- Wiring the dialog into Profile waits until TOM-114 is on main; until then the dialog is
  built with previews only. This change merges last (after TOM-136, TOM-114, TOM-137) and its
  translation pass is run again after that rebase.
- One change and one PR for the whole ticket (Tomislav prefers fewer, bigger changes); most of
  its size is the translation file.

## Open Questions

- None beyond the decisions above.
