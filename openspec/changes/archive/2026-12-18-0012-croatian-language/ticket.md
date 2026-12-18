# Ticket

Source: https://linear.app/tomislav/issue/TOM-138/language-croatian-translation-and-the-in-app-language-choice

**Language: Croatian translation and the in-app language choice**

Profile's Language row (canvas page "Profile", Language dialog) offers System default, English and Hrvatski. Today every string is English only (`res/values/strings.xml`).

Until this is built, Profile shows the row as English and "Coming soon" (TOM-114).

- [ ] Croatian strings (`values-hr/strings.xml`) for every screen, plurals included.
- [ ] The app's language follows the choice without changing the phone's language (Android's per-app languages: `locales_config.xml`, `AppCompatDelegate.setApplicationLocales`). On Android 13 and up it also shows in the system's App languages setting.
- [ ] Dates, times and numbers follow the chosen language.
- [ ] A way to keep the two files in step (a lint check for missing translations).
