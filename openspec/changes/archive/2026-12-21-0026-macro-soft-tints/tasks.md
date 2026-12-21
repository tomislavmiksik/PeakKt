# Tasks: 0026 Dark soft tints for the macro colours

## 1. Tokens

- [x] 1.1 `macroCarbSoftDark` and `macroFatSoftDark` in `Color.kt`; `soft`/`onSoft` on the
      three dark macro families in `Theme.kt`
- [x] 1.2 `DataColorsTest` checks the macro tints in dark theme

## 2. Close

- [x] 2.1 CHANGELOG.md line under Unreleased, ending with TOM-145
- [x] 2.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug` pass
- [x] 2.3 Verify: no flow covers colour; the unit test is the check (no screen uses the values
      yet)

## Notes

- 2026-12-21: unit tests, detekt and lint pass; `DataColorsTest` covers the new tints.
