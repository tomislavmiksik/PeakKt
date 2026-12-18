# Tasks: 0012 Croatian language and the in-app language choice

<!-- Groups follow the commit order (implement-change skill). Group 1 waits for decision 1,
     group 4 for TOM-114 on main. The translation pass (group 2) runs now and again after the
     rebase (design.md, "The translation pass"). -->

## 1. Data and logic

- [x] 1.1 Decision 1 (AppCompat): `appcompat` 1.6.1 → 1.7.x in `gradle/libs.versions.toml`; `MainActivity` extends `AppCompatActivity`; `AppLocalesMetadataHolderService` (disabled, not exported, `autoStoreLocales=true`) in the manifest with a comment; check the merged manifest
- [x] 1.2 `androidResources.generateLocaleConfig = true` and `res/resources.properties` (`unqualifiedResLocale=en`); `app_name` marked `translatable="false"`; the build's generated `locales_config.xml` lists en and hr
- [x] 1.3 `AppLanguage` (System, English, Croatian ↔ `LocaleListCompat`, the language System default resolves to); unit tests
- [x] 1.4 Locale from the configuration: header date as a skeleton (`HomeScreen`, `NutritionScreen`), weekday names (`WeekChartCard`, `RecentActivityCard`), `BlockFormat`, `LocalDateExtensions`, nutrition components; unit tests for "utorak, 1. prosinca" and "0,5"
- [x] 1.5 My regimen's reserved day type names include the Croatian names of Training and Rest; unit test
- [x] 1.6 Lint: `MissingTranslation` and `ExtraTranslation` as errors, `lint-baseline.xml` for today's other findings (decision 3); `./gradlew lintDevDebug` fails with a string removed from `values-hr` and passes with it back

## 2. Croatian text (translation pass)

- [x] 2.1 Glossary from decision 2 into design.md
- [x] 2.2 `values-hr/strings.xml`: all 286 strings and the plural (`one`, `few`, `other`), format arguments kept; lint passes
- [x] 2.3 Look through every screen's previews in Croatian at font scale 1.3 for text that no longer fits; fix layouts that clip

## 3. Screens

- [x] 3.1 `LanguageDialog` composable (radio rows, resolved line under System default, Cancel / OK) with previews (each selection, System default resolving to English and Hrvatski, Croatian locale, light/dark, font scale) and the test IDs in design.md, `testTagsAsResourceId` inside the dialog

## 4. After TOM-114, TOM-136 and TOM-137 are on main

- [x] 4.1 Rebase on main; run the translation pass again for the strings they added or changed (design.md); record the pass's commit under Notes
- [x] 4.2 Profile's Language row: shows the current choice (`profile-language-value`), opens the dialog, OK applies it; replace "Coming soon". If TOM-114 archived a spec for the row, add its MODIFIED copy to this change
- [x] 4.3 Check whether `clearState` resets the language on Android 13+; if not, add `.maestro/_peak/reset-language.yaml` and call it first in the language flows

## 5. Flows

- [x] 5.1 `.maestro/language/choose-croatian.yaml`, `cancel.yaml`, `system-default.yaml`, `croatian-dates.yaml`; each ends on System default, passes, and fails without the change
- [x] 5.2 The full suite still passes on the English emulators (no existing flow changed)

## 6. Changelog, checks and verification

- [x] 6.1 AGENTS.md: add `lintDevDebug` to the "Unit tests, lint" command (decision 3), and a Decisions line for the language choice and the flows' English emulators (decisions 1 and 4)
- [x] 6.2 Add a line to CHANGELOG.md under Unreleased: "Peak in Croatian: choose System default, English or Hrvatski in Profile › Language (TOM-138)"
- [x] 6.3 `./gradlew testDevDebugUnitTest detekt lintDevDebug` pass (JDK 21)
- [ ] 6.4 Verify on Android with the verify-change skill, including the manual scenarios (Croatian phone, App languages setting, Android 12, plurals); Tomislav's wording review of `values-hr` (decision 2); link the report under Notes

## Workflow follow-up

- Once every task is ticked and the report is linked, archive the change before opening the pull request (implement-change skill).
- The pull request lists the commits by part as a reading guide (implement-change skill).

## Notes

- 2026-12-18: Drafted from TOM-138. Strings to translate at this point: 286 strings and 1 plural; TOM-136's branch adds 4 more so far. The canvas's Language dialog was read (System default with "English" underneath, English, Hrvatski, Cancel, OK). Decisions 1–4 open; nothing built.
- 2026-12-18: Tomislav agreed to the scenarios and took every recommendation (decisions 1–4 A). Glossary in design.md. Build everything except the Profile row and the flows that open the dialog from Profile (group 4 and the language flows wait for TOM-114 on main).
- 2026-12-18: Scenario "Croatian dates and decimals" corrected: halves show as "½" in every language (BlockFormat), so "+½ shows 0,5" could never hold. It now checks "1,3 / 4" after a block size change (25 g logged, 20 g per block), the way a decimal really shows. To confirm with Tomislav.
- 2026-12-18: Built everything that doesn't need Profile (groups 1, 2, 3, 6.1–6.3). appcompat is 1.7.1 as decided ("latest stable 1.7.x"); 1.8.0 is also stable now, a later bump if wanted. The merged manifest gains only `AppLocalesMetadataHolderService` (disabled, not exported, `autoStoreLocales`) and `android:localeConfig` on `<application>`; no permission. The theme moved to `NoActionBar`, because an `AppCompatActivity` would otherwise draw an action bar. Number formats (`formatCount`, `formatDecimal`, `BlockFormat`) keep `Locale.getDefault()`: Android sets it from the app's language, as the device run shows ("10.000", "0,0 km", "1,3 / 4").
- 2026-12-18: Checks: unit tests 109/109 (with `AppLanguageTest`, 6, and the Croatian reserved names test), detekt, `lintDevDebug` (fails with a Croatian string removed, passes with it back). English flows on emulator-5562 (own AVD `peak_tom138_api36`, Android 16, because `mak_api36` is held by emulator-5554 without `-read-only`): 35 of 36 pass. `home-card` fails here on main's build too (Home's "Log first meal" sits under the bottom bar on this screen size). Two Health Connect flows needed Health Connect's first-run screen dismissed on the new AVD, and `calculator-warning` failed once when the emulator dropped off; all three passed on rerun. Run: `.agents/runs/20261218-tom138-english-suite/`.
- 2026-12-18: Scenario "Croatian dates and decimals" checked on the device with `cmd locale set-app-locales … --locales hr`: Home and Nutrition show "petak, 18. prosinca", and protein shows "1,3 / 4" after 25 g at a 20 g block (advisory, not a flow yet: the flow needs Profile's row). Screenshots for the wording review: `.agents/runs/20261218-tom138-croatian-advisory/advisory/`. No clipped text in Home, Nutrition, the day sheet or My regimen at font scale 1.0; 2.3 (font scale 1.3) is still open.
- 2026-12-18: 4.3: clearing the app's data (`pm clear`, what `clearState` does) resets the per-app language on Android 16, so no reset helper is needed. The language flows still end on System default.
- 2026-12-18: Rebased on main after TOM-114 (PR #21). Profile's "Rows for features that come later" is copied whole as a MODIFIED delta in `specs/profile/spec.md`, without Language.
- 2026-12-18: 4.1: translation pass after TOM-136 and TOM-114 in 29974ec (100 strings added, `home_climb_km` and `home_weight_value` dropped) and 3e0e646 (`profile_title` is now "Profil i postavke"); `lint-baseline.xml` regenerated for TOM-114's findings (fb2087b). 4.2: Profile's Language row in 210c0f4; `coming-soon.yaml` loses only its Language section (b745256). Checks: unit tests 156/156, detekt, `lintDevDebug`.
- 2026-12-18: 5.1/5.2 on emulator-5562 at f23d416: the 4 language flows pass; full suite 50 of 51 after reruns. `home-card` fails as on main's build on this AVD. The first pass lost 26 flows to the emulator dropping offline; on rerun 4 more failed because the emulator's stylus handwriting tutorial covered text fields, and passed with `stylus_handwriting_enabled 0`. Report: `.agents/runs/20261218-tom138-full-suite/report.md`.
- 2026-12-18: 2.3 still open: Croatian at font scale 1.3 shows no clipped text, but My regimen's Carbs field label breaks mid-word ("Ugljikohidr / ati"). Shorten that label ("UH" or "Ugljik.") or keep it: Tomislav's call in the wording review. Screenshots (1.0 and 1.3): `.agents/runs/20261218-tom138-full-suite/advisory/`.
- 2026-12-18: Remaining: rebase after TOM-137, translate its strings, rerun, then 6.4 (manual scenarios, Tomislav's wording review) and archive.
- 2026-12-18: 2.3 done: Tomislav chose "UH" for the Carbs field label in My regimen › Block size (Croatian only; English keeps "Carbs"). It has its own string, `regimen_block_carb_label`, so the shared `nutrition_macro_carb` stays "Ugljikohidrati" elsewhere. Recorded in the glossary in design.md. Unit tests 156/156, detekt and `lintDevDebug` pass; not rechecked on a device (no emulator for this change).
- 2026-12-18: Rebased on main after TOM-137 (f28ca27). Profile delta copied again from main (Tracking is built). Translation pass for TOM-137's 30 strings in 0c77abe (macro names after "g" are genitive; glossary updated); lint baseline takes TOM-137's two findings from main (8a48302). TalkBack reads "Ugljikohidrati" for the "UH" label (4915b45; uiautomator dump in the report). Unit tests 165/165, detekt, `lintDevDebug`.
- 2026-12-18: Verification after TOM-137 on emulator-5562 at 4915b45: 56 of 58 flows pass. `home-card` and `home-card-macros` fail at "Log first meal" under the bottom bar on this AVD (environment). Croatian at 1.0 and 1.3 for the Tracking dialog and macros mode: nothing clipped. Report: `.agents/runs/20261218-tom138-after-tom137/report.md`.
- 2026-12-18: 6.4 stays open on purpose: the 4 manual scenarios and Tomislav's wording review happen on the pull request. Archived before the PR, per the project's decision of 2026-12-10.
