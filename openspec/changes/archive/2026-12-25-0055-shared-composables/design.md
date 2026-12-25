# Design: 0055 Shared composables

| Component | File | Options |
|---|---|---|
| `InfoNote` | `InfoNote.kt` | without its box; something under the text |
| `BackHeader` | `BackHeader.kt` | a line under the title; an action at the end |
| `StatTile` | `StatTile.kt` | large, for two a row |
| `PillChip`, `ChipRow` | `PillChip.kt` | the row's padding; it takes a sideways drag only when it can scroll (TOM-164) |
| `DeleteDialog` | `DeleteDialog.kt` | |
| `RadioOption` | `RadioOption.kt` | a second line |
| `CardTitle`, `SectionTitle` | `CardTitle.kt` | |
| `PeakCard` (was `HomeCard`), `SkeletonBlock` | `PeakCard.kt` | moved |

- Test IDs stay as they were: each component builds them from a `tag` the screen passes.
- Sleep's start and end stay stored as "23:00"; Home reads them as times and writes them with `clockTime`.
