# Design: 0044 Progress photos

## Storage

- `progress_photo` (Room, version 13) already has what is needed: date, filename and pose. No schema
  change. Side is stored as `LEFT_SIDE`; both side poses show under Side. `weightKg` and `bodyFatPercent`
  stay empty: compare (0045) works them out from the measurements, so later imports count.
- Files are `files/progress-photos/<random UUID>.jpg`. `PhotoFiles` decodes the source with
  `ImageDecoder` (applies the orientation, scales while decoding), and compresses the pixels to a new
  JPEG: nothing else of the original is copied, so no EXIF. It writes to `.tmp`, then renames.
- `ProgressPhotoRepository` does one change at a time. Adding writes the file, then the row, and deletes
  the file if the row fails or the work is cancelled. Deleting removes the row, then the file. On the
  first read in a process, files without a row (Peak was ended in between) are deleted.
- The camera writes to `cache/photo-capture/`, shared with the camera app through the existing
  FileProvider (one more path in `export_paths.xml`). The folder is emptied after saving, after a cancel,
  and at the start when no camera is open. The cache is never backed up.
- Logs name only the exception's class: a file error's message can hold the path.

## Backup

`backup_rules.xml` (Android 11) and the `cloud-backup` part of `data_extraction_rules.xml` (12 and later)
leave out `progress-photos/`. `device-transfer` keeps it. Android 11 has one rule for both, so there it
is left out of both.

## Screen

- `ProgressScreen` has the tabs and one scaffold; the chosen tab is saved state. `ProgressPhotosViewModel`
  holds the photos. The camera's file and the angle are in its `SavedStateHandle`, and the launchers are
  registered by the screen, so a result that arrives after Android ended Peak is still saved.
- Tiles are loaded by Coil, already in the project, at the tile's size.
- No illustration on the empty state: the app's empty states have none until the style is decided.

## Permissions

`TakePicture` needs no CAMERA permission as long as the manifest doesn't declare it, and `PickVisualMedia`
needs none. The manifest has had `READ_MEDIA_IMAGES` and `READ_MEDIA_VISUAL_USER_SELECTED` since before
this change; nothing uses them, and this change doesn't either.

## Test data

Flows pick made-up pictures (plain shapes) that `.maestro/progress-photos/push-photos.sh` draws and copies
to the emulator's Pictures.
