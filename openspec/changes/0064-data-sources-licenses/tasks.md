# Tasks: 0064 Data sources and licenses

- [x] 1.1 AboutLibraries plugin, license texts and checks; Google's plugin and library out
- [x] 1.2 Reading the list, and the ViewModel; unit tests
- [x] 2.1 Profile's row in the shared components, with its previews
- [x] 2.2 Data sources and licenses, the list and the license; English and Croatian; previews
- [x] 3.1 Flows the VERIFY lines name; coming-soon without this row, in its own commit
- [x] 4.1 CHANGELOG.md line under Unreleased, ending with TOM-139
- [x] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21; the same list from a clean
  offline build; manifest and APK size compared
- [x] 4.3 Flows on emulator-5558; light, dark, large font and no browser by hand; report under
  `.agents/runs/0064-data-sources-licenses/`

## Notes

- 2026-12-27: `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` passed.
- 2026-12-27: flows on emulator-5558, prodRelease, commit 174077c: 91 of 91 passed: profile 25, onboarding 24, food 22,
  shared-ui 15, language 4, smoke 1. Before that run, `data-sources` failed once on its own version check, fixed in the flow.
  Not run: the other folders, and the flows tagged `no-health-connect`.
- The list: 173 libraries, the same file from a build with `--offline`. A license that isn't allowed fails the build (tried).
- Merged manifest: nothing new; Google's two license screens are gone. Same native files. APK 71,113,729 to 71,159,322 bytes.
- By hand: light, dark, font size 2.0, USDA's row opening Chrome, and "No browser found" with Chrome disabled. Not tried:
  TalkBack, and the other links in a browser. opensource.org refuses automated checks, so its MIT page wasn't confirmed.
- Google's terms for ML Kit (barcode scanner) ask apps to tell people that it sends Google usage metrics: for TOM-135.
- Report: `.agents/runs/0064-data-sources-licenses/report.md` (not committed).

### Strings for review

| Key | English | Croatian |
|---|---|---|
| `sources_food` | Food data | Podaci o hrani |
| `sources_usda` | USDA FoodData Central | USDA FoodData Central |
| `sources_usda_sub` | Foundation and SR Legacy · public domain (CC0) | Foundation i SR Legacy · javno dobro (CC0) |
| `sources_off_sub` | Packaged foods and barcodes · ODbL. Product photos · CC BY-SA. Contributions by the Open Food Facts community. | Pakirana hrana i barkodovi · ODbL. Fotografije proizvoda · CC BY-SA. Doprinosi zajednice Open Food Facts. |
| `sources_odbl` | Open Database License (ODbL) | Open Database License (ODbL) |
| `sources_odbl_sub` | For the Open Food Facts data, and for the list of products in Peak made from it | Za podatke Open Food Facts i za popis proizvoda u Peaku koji je iz njih nastao |
| `sources_health` | Health data | Podaci o zdravlju |
| `sources_health_connect_sub` | Peak reads steps, distance, floors, calories, workouts, sleep, heart rate, weight and body fat. It writes weight and body fat. | Peak čita korake, udaljenost, katove, kalorije, treninge, san, puls, težinu i masno tkivo. Upisuje težinu i masno tkivo. |
| `sources_open_source` | Open source | Otvoreni kod |
| `sources_illustrations` | Illustrations | Ilustracije |
| `sources_illustrations_sub` | Storyset by Freepik | Storyset by Freepik |
| `sources_version` | Peak %1$s (build %2$d) | Peak %1$s (build %2$d) |
| `sources_where_data_stays` | Peak has no account. What you log stays on this phone, apart from the weight and body fat in Health Connect and the files you export. If Google’s backup is on, it keeps a copy without the progress photos. Online search, barcodes and product photos ask Open Food Facts. | Peak nema korisnički račun. Ono što zabilježiš ostaje na ovom mobitelu, osim težine i masnog tkiva u Health Connectu i datoteka koje izvezeš. Ako je uključena Googleova sigurnosna kopija, u njoj je i kopija tih podataka, bez fotografija napretka. Pretraga na internetu, barkodovi i fotografije proizvoda šalju upit na Open Food Facts. |
| `licenses_title` | Open source licenses | Licence otvorenog koda |
| `licenses_row_sub` | %1$s · %2$s | %1$s · %2$s |
| `licenses_open_browser` | Open in the browser | Otvori u pregledniku |
| `licenses_no_browser` | No browser found | Nije pronađen preglednik |
| `licenses_error_title` | Couldn’t load the licenses | Licence se nisu učitale |
| `licenses_error_body` | Peak couldn’t read its list of libraries. Try again. | Peak nije mogao pročitati svoj popis biblioteka. Pokušaj ponovno. |
| `sources_libraries (one)` | %d library, such as Jetpack Compose, Room or Hilt | %d biblioteka, na primjer Jetpack Compose, Room i Hilt |
| `sources_libraries (other)` | %d libraries, such as Jetpack Compose, Room and Hilt | %d biblioteka, na primjer Jetpack Compose, Room i Hilt |
| `sources_libraries (few)` | (none) | %d biblioteke, na primjer Jetpack Compose, Room i Hilt |
