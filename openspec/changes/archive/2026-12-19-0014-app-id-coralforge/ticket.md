# Ticket

Source: https://linear.app/tomislav/issue/TOM-142/app-id-devcoralforgepeak-to-match-the-play-console-app

**App ID: dev.coralforge.peak, to match the Play Console app**

The Play Console app is being created with the package name `dev.coralforge.peak`. Peak is built as `dev.tomislavmiksik.peak`, and Play only accepts an upload whose ID matches exactly. A Play package name can't change later, so the app follows Play.

- The prod build's app ID becomes `dev.coralforge.peak`; dev and staging follow as `dev.coralforge.peak.dev` and `dev.coralforge.peak.staging`.
- Flows, AGENTS.md and the commands that name the app ID use the new one.
- On a phone, the new ID installs as a separate app beside the old one, with fresh data and a new Health Connect permission. No users have it yet.

Not in this ticket: Kotlin package names (`namespace`) stay `dev.tomislavmiksik.peak`; upload key, app bundle and Play App Signing (TOM-38, TOM-127); the health apps declaration and Data safety form (TOM-35).
