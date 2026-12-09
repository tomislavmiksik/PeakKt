# Mobile primer for web and backend developers

What is different about mobile, in the order you will run into it. Skills and docs link
here the first time a term comes up.

## An app is a signed native binary

A web app is files on a server; a mobile app is a package installed on the device:

- **Android:** an `.apk` (installable file) or an `.aab` (the bundle you upload to Google
  Play, which builds device-specific APKs from it).
- **iOS:** an `.app` folder, packed into an `.ipa` for devices and the App Store.

React Native and Flutter apps are still native binaries. React Native ships your
JavaScript bundle inside a native shell, Flutter compiles Dart to native code. Changing
JavaScript can sometimes skip a store release (see over-the-air updates below); changing
native code or configuration always needs a new build.

## Simulators, emulators and real devices

| | Android emulator | iOS simulator | Real phone |
|---|---|---|---|
| What it is | A virtual phone running a real Android system image | A Mac process running iOS frameworks built for the Mac | The real thing |
| Runs on | Mac, Linux with KVM, Windows | **macOS only**, with Xcode | – |
| Created with | an AVD (Android Virtual Device) via `avdmanager` or Android Studio | `xcrun simctl` or Xcode | – |
| Driven by | `adb` | `xcrun simctl` | `adb` / Xcode |
| Missing | Some sensors | Camera, Bluetooth, real performance, some push behaviour | Nothing, but not reproducible in CI |
| Signing needed | No (debug key) | No | Android: debug key is fine. iOS: yes, always |

A build for the iOS simulator does not run on an iPhone, and the reverse is also true.
Android emulator images come in ARM (for Apple Silicon Macs) and x86_64 (for most Linux
CI machines); build the app for the architecture you run.

Automated tests run on emulators and simulators because CI can create them fresh every
time. Camera, Bluetooth, push notifications, performance and real network conditions
still need a real phone; their scenarios say `manual` on the VERIFY line.

## Debug, development and release builds

- **Debug / development build:** loads JavaScript from a dev server on your machine
  (Metro, for React Native) and reloads when you save. Needs the dev server running.
- **Release build:** JavaScript bundled inside, optimised, no dev server. This is what
  users get and what the kit's Maestro flows test.
- **Expo Go** is a ready-made app from the stores that can load your JavaScript. It only
  contains the native modules in the Expo SDK. If you add a library with its own native
  code, you need a **development build**: your own app binary with Expo's dev tools
  built in. The React Native pack keeps apps Expo Go-compatible for as long as possible,
  because that is the fastest way to try things on a phone.

## App identity

Every app has a permanent ID in reverse-DNS form: the **bundle identifier** on iOS and
the **application ID** (package name) on Android, for example `com.example.inventory`.
Once an app is published, you can't change the ID without publishing a different app.
Agents must not change it without asking.

Separately, each release has a user-facing **version** (`1.4.0`) and a **build number**
(`versionCode` on Android, `CFBundleVersion` on iOS) that must increase with every upload
to the stores.

## Signing

- **Android:** builds are signed with a keystore. Local and test builds use a shared
  debug key. Store builds are signed with an upload key, and Google Play re-signs them
  with the app signing key it holds (Play App Signing). Keep the upload key and its
  passwords out of git; losing it means a key-reset request to Google.
- **iOS:** you need an Apple Developer Program membership. A device build needs a
  certificate (who signed it) and a provisioning profile (which app, which devices, which
  capabilities). Store and TestFlight builds use a distribution certificate. Simulator
  builds need no signing at all.
- Expo's EAS can manage signing credentials. Whatever you use, signing material never
  goes into the repository, and agents ask before touching it.

## Getting builds to testers and the stores

- **Android:** upload an `.aab` to the Play Console. Release first to the internal
  testing track (available to testers within minutes), then closed, open and production
  tracks. New apps and some changes go through review.
- **iOS:** archive and upload to App Store Connect. **TestFlight** distributes to internal
  testers right away; external testers need a short beta review. App Store releases go
  through App Review, which usually takes a day or two.
- Both stores need privacy declarations (App Privacy on iOS, Data safety on Android),
  screenshots and descriptions. Both require apps to target recent OS SDKs, so plan an
  update at least once a year even when nothing else changes.

## Over-the-air updates

Tools such as EAS Update can push new JavaScript and assets to installed React Native
apps without a store release. Native changes (new native modules, permissions, app
configuration) still need a store build. Store rules allow OTA updates for fixes and
improvements, not for changing what the app fundamentally is.

## Reaching your local backend from a device

`localhost` on a phone, emulator or simulator means the device itself, not your machine:

| Device | How to reach a server on your Mac |
|---|---|
| iOS simulator | `localhost` works: the simulator shares the Mac's network |
| Android emulator | `10.0.2.2` is the Mac's `localhost`. (`adb reverse tcp:4000 tcp:4000` can make the emulator's own `localhost:4000` reach the Mac too, but the rule disappears whenever adb reconnects, so the kit doesn't rely on it) |
| Android phone on USB | `adb reverse tcp:4000 tcp:4000`, then `localhost:4000` on the phone reaches the Mac |
| Real phone, same Wi-Fi | The Mac's LAN IP (for example `192.168.1.20`). The server must listen on `0.0.0.0`, not `127.0.0.1`, and the Mac's firewall must allow it |

Plain `http://` is blocked by default on both platforms: Android blocks cleartext traffic
from Android 9 on, and iOS App Transport Security only allows plain HTTP to local network
addresses. Allow HTTP only in development and test builds. Production talks HTTPS.

The kit's test builds use `http://localhost:4000` on the iOS simulator and
`http://10.0.2.2:4000` on the Android emulator, built in when the test build is made
(the pack's build skill shows how). Flows run on the Mac, so their scripts always use
`localhost`. The React Native template works out the right address for Expo Go on a
simulator, an emulator or a phone by itself (see the pack's rules).

## Permissions

Camera, location, notifications, photos and contacts need two things: a declaration in
the app's configuration (on iOS with a usage description the user sees; a missing one
makes the app crash or get rejected) and a runtime prompt the user can refuse. Design
for "denied". Maestro can grant permissions at launch so prompts don't block flows.

## Things that bite on small screens

- **Safe areas:** notches, rounded corners and the home indicator cover parts of the
  screen. Wrap screens in safe-area-aware containers.
- **The keyboard** covers inputs near the bottom. Use keyboard-avoiding views and let
  users dismiss it.
- **Lifecycle:** the OS suspends and kills apps in the background. Don't assume a screen
  stays in memory; reload data when the app comes back.
- **Lists:** render long lists with virtualised list components (`FlatList` in React
  Native), not by mapping an array into a scroll view.
- **Accessibility:** font scaling, screen readers (VoiceOver, TalkBack), contrast, and
  touch targets of at least 44×44 points.
- **Dark mode** is a system setting users expect apps to follow.
- **Back navigation:** Android has a system back gesture or button; iOS uses a
  swipe from the left edge. Both must work on every screen.
- **Deep links** open a screen from a URL: custom schemes (`myapp://items/42`) or
  universal links on iOS and app links on Android (`https://example.com/items/42`).

## Native Android apps

The native Android pack builds apps the way Google recommends today. The pieces, with
their web counterparts:

| Piece | Like | Notes |
|---|---|---|
| Kotlin | TypeScript | The language; null safety, data classes, coroutines for async code |
| Jetpack Compose | React | UI as `@Composable` functions of state; Material 3 components |
| ViewModel and `StateFlow` | a component's state and data fetching | Survives screen rotation; the screen collects its state |
| Hilt | a DI container | Builds ViewModels, repositories and API clients |
| Navigation 3 | a router | The back stack is a list of keys the app owns |
| Retrofit, OkHttp | a typed `fetch` client | One Kotlin interface per API |
| Gradle and the Android Gradle Plugin | npm scripts plus a bundler | `./gradlew <task>` builds, tests and installs; versions are in `gradle/libs.versions.toml` |

Things that surprise web developers:

- **Build types and variants.** One codebase builds several apps: `debug` (debuggable, its
  own application ID with `.debug`), `release` (R8 shrinks and renames the code), and in
  the kit's template `e2e` (a release build that calls the mock API, for the flows).
- **R8** removes code it thinks is unused and renames the rest. Code reached only by
  reflection or JSON parsing can break in a release build and work in debug, which is why
  flows run on a release-type build.
- **The manifest** (`AndroidManifest.xml`) declares the app's permissions and components.
  Libraries add their own entries, merged into the app's at build time; check the merged
  manifest after adding a library.
- **`compileSdk`, `targetSdk`, `minSdk`.** The API level the code compiles against, the one
  whose behaviour the app opts into (Google Play sets a minimum each year), and the oldest
  Android version it installs on.
- **Edge to edge.** From Android 15, apps draw behind the status and navigation bars; each
  screen applies the window insets.
- **Process death.** Android kills apps in the background and restores them on the screen
  the user left, without the data in memory. Screens reload from their IDs.
- **A JDK** (Java runtime, 17 or newer) runs Gradle, even though the app is Kotlin.

## Platform tools you will meet

| Tool | What for |
|---|---|
| Xcode, `xcrun simctl`, `xcodebuild` | iOS builds and simulators (macOS only) |
| Android SDK: `sdkmanager`, `avdmanager`, `emulator`, `adb` | Android builds, emulators and devices |
| Gradle (`./gradlew`) | Android's build system; needs a JDK (17 or newer; the kit uses 21) |
| `apkanalyzer` | Look inside a built APK: permissions, manifest, resources |
| `android` (SDK command-line tools) | Google's agent-oriented CLI: emulators, screen and layout inspection, docs. Optional in the kit (D31) |
| CocoaPods | iOS dependency manager used by React Native |
| Maestro | End-to-end flows on both platforms |
