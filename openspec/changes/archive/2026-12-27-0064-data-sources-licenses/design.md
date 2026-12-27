# Design: 0064 Data sources and licenses

- The plugin `com.mikepenz.aboutlibraries.plugin.android` writes `R.raw.aboutlibraries` for each variant from that variant's
  own dependencies, so the release's list is the release's. It runs with `offlineMode`.
- `app/licenses/licenses/` holds one file per license, named by the hash the plugin gives it: the official text, one
  paragraph per line, so the app wraps it. `app/licenses/libraries/` gives a readable name to libraries published as
  "common" and the like.
- `strictMode = FAIL` with `requireLicense`: a library whose license isn't in the files fails the build. MIT and BSD texts
  carry a copyright holder, so they are allowed only for the libraries they name.
- The platform (BOM) entries and Guava's empty `listenablefuture` are left out: they hold no code.
- One ViewModel serves the three screens. The license screen gets the library's ID and finds it in the list.
- Profile's row moves to `ui/base/components/SettingsRow.kt`. The rows only Profile has stay with Profile.
- `Context.openWebPage` returns false without a browser. Health Connect's store page uses it too, where it would have crashed.
