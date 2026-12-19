# Design: 0012 Croatian language and the in-app language choice

Behaviour: [proposal.md](proposal.md) and [specs/language/spec.md](specs/language/spec.md).
Decision 1 is AppCompat (Tomislav, 2026-12-18).

## Screens and States

**Language dialog** (canvas page "Profile", `LanguageDialog`): an `AlertDialog` with a radio
group and Cancel / OK. It has no loading or error state: the current choice is read
synchronously (`AppCompatDelegate.getApplicationLocales()`; empty means System default).

| Element | Test ID |
|---|---|
| Dialog title | `language-title` |
| System default / English / Hrvatski rows | `language-option-system`, `language-option-en`, `language-option-hr` |
| Line under System default | `language-system-resolved` |
| Cancel / OK | `language-cancel`, `language-ok` |
| Profile's row value (TOM-114's row) | `profile-language-value` |

`testTagsAsResourceId = true` is set inside the dialog (it is a separate window). Previews:
each selection, System default resolving to English and to Hrvatski, light/dark, font scale,
and the dialog rendered in Croatian (`@Preview(locale = "hr")`).

## Navigation

The dialog is shown over Profile; Back and Cancel close it. OK calls
`setApplicationLocales`, which recreates the activity: the back stack (Navigation 3, saved
state) brings the person back to Profile, now in the new language. The dialog's open flag is
not saved, so it doesn't reopen after recreation.

## Data and API

No API. The choice is stored by Android on 13+ (system per-app locale, backed up by the
system) and by AppCompat on 11–12 (`autoStoreLocales`, a file in Peak's private storage,
covered by the existing backup rules). Peak's Room and DataStore are unchanged; no settings
repository is needed: a small `AppLanguage` wrapper (System, English, Croatian ↔
`LocaleListCompat`) with unit tests.

## Technical Choices

- **AppCompat** over `LocaleManager` alone: minSdk is 30, `LocaleManager` starts at 33
  (decision 1).
- **Generated locale config** (`androidResources { generateLocaleConfig = true }` plus
  `res/resources.properties` with `unqualifiedResLocale=en`): Android's App languages list
  then always matches the `values-*` folders.
- **Locale from the configuration, not `Locale.getDefault()`**: the header date
  (`HEADER_DATE_PATTERN = "EEEE, MMMM d"` in `HomeScreen.kt` and `NutritionScreen.kt`) is
  English word order; it becomes a skeleton through `DateFormat.getBestDateTimePattern`
  (as `ClockTime.kt` already does), giving "utorak, 1. prosinca". Weekday names
  (`WeekChartCard`, `RecentActivityCard`), `BlockFormat`, `LocalDateExtensions` and the
  nutrition components take the locale from `LocalConfiguration` / the context.
  Test-tag code that uses `Locale.ENGLISH` on purpose (`MyRegimenScreen`) stays.
- **Missing-translation check**: lint `MissingTranslation` and `ExtraTranslation` as errors,
  with a `lint-baseline.xml` for today's other findings (decision 3).

### The translation pass (repeatable)

Run it now, and again after rebasing on main once TOM-136, TOM-114 and TOM-137 are merged:

1. List the names in `values/strings.xml` that `values-hr/strings.xml` lacks (or the
   `MissingTranslation` findings of `lintDevDebug`):
   `comm -23 <(grep -oE 'name="[^"]+"' app/src/main/res/values/strings.xml | sort) <(grep -oE 'name="[^"]+"' app/src/main/res/values-hr/strings.xml | sort)`
2. Translate those, following the glossary below, keeping each format argument
   (`%1$s`, `%d`) and giving every plural `one`, `few` and `other`.
3. Also list strings whose English changed since the last pass
   (`git diff <last-pass-commit> -- app/src/main/res/values/strings.xml`) and re-translate them.
4. Record the commit of the pass under Notes in tasks.md.

### Glossary

Agreed by Tomislav on 2026-12-18 (decision 2). The reference for every later pass.

- Address the person informally ("ti"): "Odaberi", "Unesi", "Tvoj".
- Stay in English: **Peak**, **Health Connect**, **Google Drive**, **kcal**, unit symbols
  (kg, lb, cm, km, mi, g, min, h).
- block → blok (blokovi; "½ bloka"), protein → proteini (short "P"), carbs → ugljikohidrati
  (short "UH" where space is tight; My regimen's Block size field label is "UH", Tomislav
  2026-12-18, because "Ugljikohidrati" broke mid-word at font scale 1.3; TalkBack still reads
  the full word: the label carries `contentDescription` from `nutrition_macro_carb`), fat → masti, macros → makronutrijenti
- Tracking → Praćenje; Calories and macros → Kalorije i makronutrijenti; Macros today →
  Makronutrijenti danas. After "g" the macro is genitive: "25 g proteina / ugljikohidrata / masti"
- Training day → Trening (dan treninga in sentences), Rest day → Odmor (dan odmora)
- day type → vrsta dana, schedule → raspored, eating window / last meal → zadnji obrok
- My regimen → Moj režim, Nutrition → Prehrana, Progress → Napredak, Activity → Aktivnost,
  Profile → Profil, Home → Početna
- steps → koraci, sleep → san, heart rate → puls, workout → trening, weight → težina,
  body fat → postotak masti, goal → cilj
- Undo → Poništi, Cancel → Odustani, Save → Spremi, Delete → Izbriši, Done → Gotovo,
  Retry → Pokušaj ponovno, Continue → Nastavi, Back → Natrag, Skip → Preskoči

## Risks

- Croatian text is often longer: tiles, chips and buttons need a look at font scale 1.3 in
  Croatian (previews and the verification run).
- `clearState` may not reset the system's per-app language on Android 13+; a flow left in
  Croatian would fail every later flow. The language flows end on System default, and the
  first run checks this (decision 4).
- Activity recreation on OK: anything on screen not in saved state (an open sheet, typed
  text) is lost; on Profile nothing is.
- `MainActivity` switching to `AppCompatActivity` changes its theme requirements; the theme
  already derives from `Theme.MaterialComponents` (an AppCompat theme), so no change is
  expected; checked by the full flow run.
