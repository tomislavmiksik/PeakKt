# 0044 Progress photos

Ticket: [ticket.md](ticket.md) (TOM-113, first of three changes)
Status: agreed (scenarios and decisions taken by the agent under Tomislav's standing instruction
(2026-12-22))

## Why

The scale misses changes a photo shows. Peak's database has had a table for progress photos since the
start, but no screen uses it.

## What Changes

- Progress gets two tabs, Measurements (what it shows today) and Photos.
- Photos shows the photos taken from one angle (Front, Side or Back), by month, newest first.
- Add photo takes one with the phone's camera app or picks one from the gallery, then shows "Photo
  added" with Undo.
- Tapping a photo opens it large, with its date (which can be changed) and Delete photo.
- Photos are copied into Peak's private storage, without their location and other camera data. They
  don't go to the gallery or into Google's backup.

## Out of Scope

- Comparing two photos (change 0045).
- Reminders to take a photo, notes, and moving a photo to another angle.
- Lining photos up by cropping, automatically or with on-device AI (its own ticket).

## Capabilities

### New Capabilities

- `progress-photos`: the Photos tab and how Peak keeps the photos.

### Modified Capabilities

None. What the Measurements tab shows stays as it is.

## Impact

- Screens: Progress. Data: the existing `progress_photo` table, with no schema change, and image files
  in Peak's private storage. Permissions: none new. Libraries: none new. Backup rules: photo files left
  out.

## Decisions

Decided by the agent under Tomislav's standing instruction (2026-12-22).

### Do photos go into Android's cloud backup?

- Options: 1) yes, encrypted in the person's Google account; 2) no.
- Decided: 2. Android stops backing up *all* of an app's data once it passes 25 MB, which about 30
  photos would do, taking meals and measurements with them. These are also private photos, so leaving
  the phone should be a choice. Android 12 and later still move them when the person sets up a new phone
  directly from the old one, which has no such limit and doesn't pass through the cloud.
- Means: after restoring from Google's backup the list of photos is back but the pictures aren't; those
  tiles say "Not on this phone". **Open for Tomislav:** confirm, or ask for a photo backup of its own.

### Where are photos kept?

- Options: 1) Pictures/Peak in the gallery, as the `ProgressPhotosEmpty` board says; 2) Peak's private
  storage.
- Decided: 2. Every app with photo access could read Pictures/Peak, and cloud galleries upload it. The
  board's text changes to match. Uninstalling Peak deletes its photos.

### Camera and gallery without permissions

- Decided: the phone's own camera app takes the photo and Android's photo picker chooses one. Neither
  needs a permission.

## Assumptions

- A photo is saved under the angle chosen on the tab; the first one is Front.
- A gallery photo gets the day it was taken when the picture or the phone's gallery says so, otherwise
  today. The date can be changed.
- Photos are made smaller, to at most 2048 pixels on the longer side.
- On the first day, with nothing logged, the tabs show too, so photos don't wait for a weigh-in.
- Opening Progress from Home's weight card or after an import shows Measurements.
