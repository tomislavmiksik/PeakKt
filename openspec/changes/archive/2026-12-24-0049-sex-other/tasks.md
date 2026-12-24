# Tasks: 0049 Sex: Other

- [x] 1.1 The engine's value for Other and its own explanation, and About you's answers with Other, with unit tests
- [x] 2.1 One shared sex switch with Other in About you and Edit profile, the sheet's text, previews and Croatian strings
- [x] 3.1 Flows the VERIFY lines name
- [x] 4.1 CHANGELOG.md line under Unreleased (Added), ending with TOM-163
- [x] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21
- [x] 4.3 Flows on emulator-5558; report under `.agents/runs/0049-sex-other/`

## Notes

- 2026-12-24: `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` passed (615 unit tests).
- 2026-12-24: Flows on emulator-5558 (prodRelease, 254a899): 102 of 102, folders nutrition, onboarding, profile,
  regimen, shared-ui, language, smoke and local-data. Report: `.agents/runs/0049-sex-other/report.md` (not committed).
- 2026-12-24: The two pairs of Male and Female strings became one, for the shared switch.

Strings (English, Croatian for review):

| Key | English | Croatian |
|---|---|---|
| `sex_male` (was `onboarding_about_male`, `edit_profile_male`) | Male | Muško |
| `sex_female` (was `onboarding_about_female`, `edit_profile_female`) | Female | Žensko |
| `sex_other` | Other | Drugo |
| `onboarding_why_formula_mifflin_middle` | The Mifflin–St Jeor formula has one value for men and one for women. Peak uses the middle, at most 83 kcal a day from either, to estimate what you burn at rest from your age, height and weight. | Formula Mifflin–St Jeor ima jednu vrijednost za muškarce i jednu za žene. Peak uzima sredinu, koja se od svake razlikuje najviše 83 kcal dnevno, i njome iz dobi, visine i težine procjenjuje koliko trošiš u mirovanju. |
