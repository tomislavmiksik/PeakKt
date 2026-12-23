# 0037 Home opens Home after "See it on Progress"

Ticket: [ticket.md](ticket.md) (TOM-159)
Status: agreed (the ticket; decided by the agent under Tomislav's standing instruction, 2026-12-22)

## Why

After an import, See it on Progress opens Progress. Tapping Home in the bottom bar then shows
the import's Done screen again instead of Home. Reproduced on emulator-5558, 2026-12-23.

## What Changes

- See it on Progress leaves the import first, as See it on Nutrition does since TOM-151, so Home
  opens Home afterwards. This covers Hevy's file and Peak's own measurements file, which share
  the button.

## Out of Scope

- What Progress shows after the import: still the All range with the imported days.

## Capabilities

### Modified Capabilities

- `import-export`: adds "Home after See it on Progress".

## Impact

- Screens: navigation only (`MainScreen.kt`). No new texts, data or permissions.
