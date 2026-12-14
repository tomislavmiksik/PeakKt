---
name: android-build-and-run
description: Builds, installs and runs this kit's native Android apps (Kotlin, Compose, Gradle with the Android Gradle Plugin 9) with Gradle, adb and the SDK's own tools. Covers checking the machine (JDK, ANDROID_HOME, sdkmanager, avdmanager, emulator, adb, Maestro), creating and booting emulators, the e2e build the Maestro flows run against (R8 on, plain http only to the mock API), installing and launching, signing and store builds (AAB, Play App Signing), and a troubleshooting table for the build failures that cost the most time after an upgrade. Use when building or running the app, preparing any kind of build, or when the build or an emulator breaks.
license: Proprietary, internal use only
metadata:
  kit: mobile-agent-kit
  kit-version: "0.7.0"
  pack: android-native
---

# Build and run a native Android app

Background on emulators, signing and stores: `.agents/kit/docs/mobile-primer.md`. Finding
and booting devices for flows: the `maestro` skill and its `references/devices.md`.

The commands below are for apps made from the kit's template. Other apps may name build
types and tasks differently: `./gradlew tasks --all` lists them, and
`./gradlew :app:dependencies` shows what a configuration pulls in. Follow the project.

## Three kinds of build

| Kind | Gradle task | Calls | Use it for |
|---|---|---|---|
| Debug | `assembleDebug`, `installDebug` | the mock API (`http://10.0.2.2:4000/`) | Daily work; Compose UI tests; debugging. ID ends in `.debug` |
| e2e | `assembleE2e`, `installE2e` | the mock API | The Maestro flows: a release build (R8 shrinking on, not debuggable) signed with the debug key |
| Release | `bundleRelease` | `-PapiUrl=https://…` or `API_URL` | The Play Store: an Android App Bundle (`.aab`) signed with the upload key |

The flows run against the e2e build because it behaves like the app users get: R8 has
removed and renamed code, and a missing keep rule shows up as a crash in a flow instead of
in production.

## Check the machine

Run these before the first build on a machine, and when a build fails for no clear
reason. Tell the developer what is missing and how to install it; install nothing without
asking (SDK packages and emulator images are large downloads).

| Needed for | Check | Expect |
|---|---|---|
| Gradle | `java -version`; on macOS `/usr/libexec/java_home -V` lists every JDK | JDK 17 or newer. Use 21 (LTS): `export JAVA_HOME=$(/usr/libexec/java_home -v 21)`. Gradle 9.9 and AGP 9.5 also ran on JDK 24, but some tools don't (see Troubleshooting) |
| The SDK | `echo $ANDROID_HOME`; `ls $ANDROID_HOME/platforms` | Usually `~/Library/Android/sdk` on macOS, `~/Android/Sdk` on Linux; the platform the app compiles against (`compileSdk` in `app/build.gradle.kts`, for example `android-37.2`). Gradle also reads `sdk.dir` from `local.properties`, which is never committed |
| SDK tools | `$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager --version` | The command-line tools. `sdkmanager` and `avdmanager` live there; put that folder on `PATH` |
| Emulator and adb | `adb version`; `emulator -list-avds` | Platform tools and the emulator, and at least one emulator (AVD). Add `$ANDROID_HOME/platform-tools` and `$ANDROID_HOME/emulator` to `PATH` |
| The mock API and OpenSpec | `node --version` | Node.js 22.20 or newer |
| The flows | `maestro --version` | 2.x |

`./gradlew` downloads Gradle itself (the "wrapper") and every library on the first build;
that needs network access and takes a few minutes once.

## Emulators

An emulator (AVD, Android Virtual Device) runs a system image for one CPU type: Apple
Silicon Macs need `arm64-v8a` images, Intel Macs and most Linux machines `x86_64`. Pick an
image with Google APIs at the app's `targetSdk` or newer.

```sh
emulator -list-avds                                        # emulators that exist
emulator -avd <name> -no-snapshot-save > /dev/null 2>&1 &  # start one in the background
adb -s emulator-5554 wait-for-device
adb -s emulator-5554 shell getprop sys.boot_completed      # prints 1 when booted
```

None that fits? Ask the developer, then:

```sh
sdkmanager "system-images;android-36;google_apis;arm64-v8a"
avdmanager create avd -n pixel_api36 -d pixel_7 -k "system-images;android-36;google_apis;arm64-v8a"
```

The SDK's newer `android` command (in `cmdline-tools/latest/bin`, version 1.x) can do the
same: `android emulator list`, and `android emulator start <name>`, which returns only
when the emulator is ready. It also has `android layout` and `android screen` for looking
at a running app. They are optional; the kit's skills use `emulator`, `adb` and Maestro,
which every machine and CI image has. Don't run `android init` or `android skills`
without asking: they install Google's own agent skills into the home folder.

## Builds for the flows

```sh
export JAVA_HOME=$(/usr/libexec/java_home -v 21)   # macOS; on Linux, point it at JDK 21
npm --prefix mock-api ci                            # once after cloning
npm --prefix mock-api start &                       # the mock API on port 4000
curl -s http://localhost:4000/health                # {"ok": true}
ANDROID_SERIAL=emulator-5554 ./gradlew installE2e   # build and install on that emulator
```

- **Build from a commit**, and check `git status` afterwards: a build must not change
  tracked files. (Gradle writes only to `build/`, `.gradle/` and `.kotlin/`, which are
  ignored, and `local.properties`, which is ignored too.)
- **One build at a time.** Gradle uses every core it gets; an emulator next to a running
  build answers slowly, and flows fail for reasons that have nothing to do with the app.
- **The app ID for the flows** is `applicationId` in `app/build.gradle.kts`
  (`-e APP_ID=com.example.inventory`). Debug builds add `applicationIdSuffix`
  (`.debug`), so their ID is `com.example.inventory.debug`.
- **Reaching the mock API.** From the emulator, `10.0.2.2` is the computer. The address is
  compiled in as `BuildConfig.API_URL`. Debug and e2e builds may use plain `http://` only
  because `src/debug/res/xml/network_security_config.xml` and
  `src/e2e/res/xml/network_security_config.xml` allow it for `10.0.2.2` and `localhost`;
  the release build's config allows none. To check a release build (resource shrinking
  renames the file, so look it up by name first; this should print nothing):

  ```sh
  ./gradlew assembleRelease
  apk=app/build/outputs/apk/release/app-release-unsigned.apk
  aa=$ANDROID_HOME/cmdline-tools/latest/bin/apkanalyzer
  $aa resources xml --file "$($aa resources value --config default --name network_security_config --type xml $apk)" $apk | grep 10.0.2.2
  ```
- **A phone on USB:** `adb -s <phone serial> reverse tcp:4000 tcp:4000` and build with
  `-PlocalApiUrl=http://localhost:4000/`. Ask before running anything on someone's phone.

**Apps not made from the template.** Find the build type closest to release that can reach
a test backend. If there is none, propose adding one like the template's `e2e`
(`initWith(release)`, the debug signing config, `matchingFallbacks += "release"`, its own
`API_URL` and network security config) as a change the developer agrees to. Never allow
plain http in the release build's config.

## Install and open

```sh
adb -s emulator-5554 install -r app/build/outputs/apk/e2e/app-e2e.apk
adb -s emulator-5554 shell am start -W -n com.example.inventory/.MainActivity
adb -s emulator-5554 logcat -d -b crash               # the last crash, if it crashed
```

Use `am start -W -n <package>/<activity>`, not `monkey`: `monkey` sends random events, and
its exit code says nothing about whether the app started.

## Signing and store builds

Ask the developer before any of this. Keys, keystores and their passwords never go into
the repository (the template's `.gitignore` excludes `*.jks`, `*.keystore` and
`keystore.properties`).

- **Play App Signing** (the default for new apps): Google keeps the key that signs what
  users install; you sign uploads with an *upload key*. A lost upload key can be reset
  through the Play Console; a lost app signing key can't, which is why Google holds it.
- **The upload key** lives outside the repository, for example in a password manager or
  the CI's secret store. The build reads its path and passwords from environment
  variables, for example:

  ```kotlin
  signingConfigs {
      create("upload") {
          storeFile = System.getenv("UPLOAD_KEYSTORE")?.let(::file)
          storePassword = System.getenv("UPLOAD_KEYSTORE_PASSWORD")
          keyAlias = System.getenv("UPLOAD_KEY_ALIAS")
          keyPassword = System.getenv("UPLOAD_KEY_PASSWORD")
      }
  }
  ```

  and `release { signingConfig = signingConfigs.getByName("upload") }`. Adding this is a
  change the developer agrees to.
- **Version numbers:** `versionName` is what users see; `versionCode` must go up with every
  upload. In apps from the kit's template, `versionName` comes from `version.properties`
  and `versionCode` from the `BUILD_NUMBER` environment variable (1 when unset). Don't
  change either by hand: the release workflow raises the version, tags it and builds
  with the run number (`ci/github/release-android-native.yml`, D38). The workflow signs
  with the upload key when the `UPLOAD_KEYSTORE_BASE64`, `UPLOAD_KEYSTORE_PASSWORD`,
  `UPLOAD_KEY_ALIAS` and `UPLOAD_KEY_PASSWORD` secrets are set and the build reads them as
  above (it decodes the keystore and sets `UPLOAD_KEYSTORE`).
- **Build:** `./gradlew bundleRelease -PapiUrl=https://api.example.com/` makes
  `app/build/outputs/bundle/release/app-release.aab`. Upload it to the Play Console's
  internal testing track first.
- **targetSdk:** Google Play rejects uploads below its target API level requirement (API 36
  for new apps and updates since 31 August 2026). Check the current requirement on
  developer.android.com before a release.

## Troubleshooting

Each of these was reproduced with AGP 9.5.3, Gradle 9.9.3 and Kotlin 2.4.21 on 2026-12-07,
except where it says otherwise.

| Symptom | Cause | Fix |
|---|---|---|
| `The 'org.jetbrains.kotlin.android' plugin is no longer required for Kotlin support since AGP 9.0` | AGP 9 compiles Kotlin itself ("built-in Kotlin") | Remove `org.jetbrains.kotlin.android` (`kotlin-android`) from the app module's `plugins { }` and from the root build file. Keep `org.jetbrains.kotlin.plugin.compose` and `.serialization`; their version sets the Kotlin version |
| `plugin is already on the classpath with an unknown version` for `org.jetbrains.kotlin.android` | Same, when only the module applies it | Same |
| `defaultConfig contains custom resource values, but the feature is disabled` | AGP 9 turns `resValue()` off by default | `android { buildFeatures { resValues = true } }`, or move the value to `buildConfigField` or a resource file |
| `Dependency '…' requires libraries and applications that depend on it to compile against version 37.1 or later of the Android APIs` (from `checkDebugAarMetadata`) | A library needs a newer `compileSdk`, here a minor version | Raise `compileSdk` only: `compileSdk { version = release(37) { minorApiLevel = 2 } }`, and install that platform (`sdkmanager "platforms;android-37.2"`, after asking). Leave `targetSdk` alone; it changes runtime behaviour |
| `[Hilt] Provided Metadata instance has version 2.5.0, while maximum supported version is 2.4.0` | An annotation processor (here Dagger 2.61) can't read the newer Kotlin's metadata | Use the newest Kotlin the processor supports (2.4.21 here) until it releases an update. Don't force a different `kotlin-metadata-jvm` onto it |
| `Invalid value (24) passed to --jvm-target` from detekt (1.23.8) | Some analysis tools take the running JDK's version as the target, and don't know newer ones | Run Gradle on JDK 21 (`JAVA_HOME`), or set the tool's `jvmTarget = "21"` |
| `Unsupported class file major version`, or JDK errors early in the build | Gradle runs on a JDK it doesn't support | JDK 21: `export JAVA_HOME=$(/usr/libexec/java_home -v 21)` |
| `SDK location not found` | Neither `ANDROID_HOME` nor `local.properties` | `export ANDROID_HOME=$HOME/Library/Android/sdk` (macOS), or `sdk.dir=…` in `local.properties` |
| The app says it can't reach the API, `CLEARTEXT communication … not permitted` in logcat | A build whose network security config forbids plain http, or the mock API isn't running | Use the debug or e2e build; `curl http://localhost:4000/health` on the computer |
| A release or e2e build crashes at start with `ClassNotFoundException` or a serialization error | R8 removed or renamed something used by reflection | Add a keep rule to `app/proguard-rules.pro` with a comment saying why; check that the library ships its own rules first |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | An app with the same ID but another signing key is installed | `adb -s <serial> uninstall <applicationId>`, then install again |
| A flow's permission state is wrong although it launches with `clearState: true` | Clearing app data (`pm clear`) doesn't reset permissions a system service holds for the app, such as Health Connect's | Set them before the run: `adb -s <serial> shell pm grant <package> <permission>` or `pm revoke`. Seen in a trial on an app using Health Connect; not reproduced with the template, which uses none |
| `INSTALL_FAILED_INSUFFICIENT_STORAGE` | The emulator's disk is full | `adb -s <serial> uninstall` old builds, or wipe the AVD after asking |
| The emulator is `offline` or never finishes booting | A stale emulator or adb connection | `adb reconnect offline`; otherwise `emulator -avd <name> -no-snapshot-load`. Restart the adb server only if no phone is connected |
| Gradle hangs or runs out of memory | The daemon's heap (`org.gradle.jvmargs` in `gradle.properties`) or a stale daemon | `./gradlew --stop`, then build again |
