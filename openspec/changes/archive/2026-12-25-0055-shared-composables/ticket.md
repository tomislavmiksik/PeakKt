# Ticket

Source: Linear [TOM-167](https://linear.app/tomislav/issue/TOM-167), "Merge duplicate composables into shared ones"

Tomislav, 2026-12-24: "look wherever you can for the similar types of composables that can be reused we don't want to
bloat the code too much".

No screen should look or behave differently afterwards, apart from small spacing differences between the copies being
evened out. Test tags stay as they are, so the flows keep working.

**Same thing written more than once, merge into `ui/base/components`**

| Shared component | Copies today |
|---|---|
| Info note (grey box, info icon, text) | `ImportNote`, `MeasureNote`, `DetailNote`, `OnboardingNotice`, `MovedTrainingNotice`; without the box: `Note` in My regimen, `AppliesFromTodayNote`. Differences: padding md or lg, gap sm or md |
| Header with back arrow and title | `Header` in Compare, the row in Saved meals' `Header`, `HistoryHeader`. Options: subtitle, a button on the right |
| Stat tile | `ChangeTile` in Compare is line for line `StatTile`; `TileItem` on the weight card differs only in text size and its tag |
| Pill filter chip and its scrolling row | `MealChip`, `SourceChips`; rows: `AngleChips`, `ChipRow` |
| Delete dialog (title, text, Delete, Cancel) | `DeleteMealDialog`, `DeletePhotoDialog`, `DeleteDayTypeDialog` |
| Option row with a radio button and a second line | `LanguageOption`, `TrackingOption` |
| Card title | `CardTitle` in Profile and `SectionTitle` in My regimen are identical |

**Move, not merge:** `HomeCard` and `SkeletonBlock` live under Home but other screens use them.

**Delete:** `ui/stats/StatsScreen`, nothing opens it.

**Leave alone, they only look alike:** the plus and minus steppers, `PaceChip`, `SelectableRow`, `FoodNotice`,
`MissingNotice`, `BlockChip`, `DayRowItem` and `EntryRow`.

**Not here:** the date bar, which is TOM-165.

**Done when:** the copies are gone, every shared component has its previews, the pull request says how many lines went,
and the whole suite of flows passes.

Added by the lead, two small fixes found on the way, each in its own commit:

1. Home's sleep tile always shows 24-hour times (23:00) while the Sleep screen follows the phone's 12/24-hour setting:
   make Home follow it too.
2. At font size 2.0 in Croatian the date button on the opened photo breaks inside the year next to "Izbriši
   fotografiju": let that row wrap properly.
