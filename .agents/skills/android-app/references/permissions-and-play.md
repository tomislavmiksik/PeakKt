# Permissions and Google Play

A new permission is always the developer's decision (D15). Put it to them with what the
user will see, what Google Play requires, and whether an API without the permission would
do.

## Kinds of permission

| Kind | Examples | What the user sees |
|---|---|---|
| Install-time ("normal") | `INTERNET`, `ACCESS_NETWORK_STATE`, `VIBRATE` | Nothing |
| Runtime ("dangerous") | `CAMERA`, `ACCESS_FINE_LOCATION`, `READ_CONTACTS`, `POST_NOTIFICATIONS` (Android 13+) | A system prompt when the app asks; they can deny, or allow only this time |
| Special | `SCHEDULE_EXACT_ALARM`, `MANAGE_EXTERNAL_STORAGE`, Health Connect | A settings screen, and often a Play declaration |

## Prefer no permission

- Picking photos: the Photo Picker (`ActivityResultContracts.PickVisualMedia`), no storage
  permission.
- Taking one photo: `ActivityResultContracts.TakePicture` with the camera app, no
  `CAMERA` permission.
- Sharing: `Intent.ACTION_SEND`. Calling: `ACTION_DIAL`. Approximate location instead of
  precise when it is enough.

## Asking at runtime

```kotlin
val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> … }
// When the user taps the feature, not at app start:
launcher.launch(Manifest.permission.CAMERA)
```

- Ask at the moment the feature needs it, after the screen explains why.
- If `shouldShowRequestPermissionRationale` is true, the user denied once: explain, then ask.
- After two denials Android stops showing the prompt; offer a button to the app's settings.
- "Denied" is a normal state with its own UI and its own scenario.
- Flows: `launchApp: { permissions: { camera: allow } }` sets ordinary runtime permissions;
  permissions a system service holds (Health Connect) need `adb shell pm grant` before the
  run (the `maestro` skill).

## Google Play's paperwork

Raise these when the change is specified (`proposal.md`), not at release:

- **Data safety form** (Play Console > App content): what data the app collects or shares,
  including through libraries (analytics, crash reporting, ads). A new permission or SDK
  usually changes it.
- **Sensitive permissions** need a declaration and sometimes a video: location in the
  background, SMS and call log, `QUERY_ALL_PACKAGES`, `MANAGE_EXTERNAL_STORAGE`, exact
  alarms, Health Connect, foreground service types.
- **Target API level:** new apps and updates must target the level Google Play currently
  requires (API 36 since 31 August 2026); check developer.android.com before a release.
- **Libraries' manifest entries** count too: check the merged manifest after adding one
  (the skill's "Adding a library").
