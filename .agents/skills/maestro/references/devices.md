# Emulators and simulators

An **Android emulator** is a virtual Android phone (an "AVD", Android Virtual Device)
that runs on the computer. An **iOS simulator** runs iOS apps on a Mac; it needs Xcode
and only exists on macOS. Both are free and behave the same on every run, which is why
the Maestro flows run on them. Background: `.agents/kit/docs/mobile-primer.md`.

Ask the developer before installing anything below (SDK packages, system images,
simulator runtimes). They are large downloads and change the machine.

## Android

The command-line tools come with Android Studio or the Android SDK command-line tools.
On macOS the SDK is usually in `~/Library/Android/sdk`; set `ANDROID_HOME` to it and put
`$ANDROID_HOME/platform-tools` and `$ANDROID_HOME/emulator` on the `PATH`.

```sh
emulator -list-avds                                   # emulators that exist
emulator -avd <name> -no-snapshot-save > /dev/null 2>&1 &   # start one in the background
adb devices                                           # what is connected, with serials
adb -s emulator-5554 wait-for-device
adb -s emulator-5554 shell getprop sys.boot_completed # prints 1 when it has booted
```

Create an emulator (Apple Silicon Macs use `arm64-v8a` images; Intel Macs and most Linux
machines use `x86_64`):

```sh
sdkmanager "platform-tools" "emulator" "system-images;android-36;google_apis;arm64-v8a"
avdmanager create avd -n pixel_api36 -d pixel_7 -k "system-images;android-36;google_apis;arm64-v8a"
```

`maestro start-device --platform android --device-os android-36` does both in one step,
with a device like the ones on Maestro Cloud.

- **Reaching the computer:** from inside the emulator, `10.0.2.2` is the computer's own
  `localhost`. An app on the emulator calls a mock API on the computer at
  `http://10.0.2.2:4000`. Flow scripts run on the computer and use `localhost`.
- **Release builds and plain HTTP:** Android blocks `http://` in release builds unless
  the app allows it; test builds allow it (see the pack's build skill).
- **Connection drops:** if `adb devices` shows the emulator as `offline`, run
  `adb reconnect offline`, then `adb -s <serial> wait-for-device`. Restart the adb server
  only if no phone is connected to it.

## iOS

```sh
xcrun simctl list devices available       # simulators that exist, with UUIDs
xcrun simctl boot <UUID>                   # start one
open -a Simulator                          # show its window
xcrun simctl list devices booted           # what is running
xcrun simctl install <UUID> MyApp.app      # install a simulator build
xcrun simctl launch <UUID> com.example.app # start the app
```

Create a simulator if none is listed: `xcrun simctl list runtimes` shows the installed
iOS versions (more are added in Xcode > Settings > Components), then
`xcrun simctl create "iPhone 16" "iPhone 16" <runtime identifier>`.
`maestro start-device --platform ios` also works.

- **Reaching the computer:** the simulator shares the Mac's network, so `localhost`
  works from the app.
- Simulator builds run only on simulators. Phones need a signed build (see the pack's
  build skill).

## Device settings for checking layouts

Put every setting back when you're done. Always name the device: `adb -s <serial>` and a
simulator UUID. A bare `adb shell` fails when a phone is connected too, and with only a
phone connected it would change the phone.

| Setting | Android emulator | iOS simulator |
|---|---|---|
| Dark mode | `adb -s <serial> shell cmd uimode night yes` (`no` to undo) | `xcrun simctl ui <UUID> appearance dark` (`light` to undo) |
| Larger text | `adb -s <serial> shell settings put system font_scale 1.3` (`1.0` to undo) | `xcrun simctl ui <UUID> content_size extra-extra-large` (`large` to undo) |
| Screenshot | `adb -s <serial> exec-out screencap -p > screen.png` | `xcrun simctl io <UUID> screenshot screen.png` |
| Screen recording | `adb -s <serial> shell screenrecord /sdcard/demo.mp4` | `xcrun simctl io <UUID> recordVideo demo.mp4` |
| Open a deep link | `adb -s <serial> shell am start -a android.intent.action.VIEW -d "myapp://items/1"` | `xcrun simctl openurl <UUID> "myapp://items/1"` |

## What emulators and simulators can't check

Push notifications from a real server, the camera, Bluetooth, biometrics with real
hardware, performance and real network conditions need a real phone. End those
scenarios with `- **VERIFY** manual (<reason>)`, and test them on a phone.
