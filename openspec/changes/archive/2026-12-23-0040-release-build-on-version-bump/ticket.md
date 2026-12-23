# Ticket

Source: https://linear.app/tomislav/issue/TOM-127/ci-build-the-apk-when-the-version-is-bumped-github-actions

**CI: build the APK when the version is bumped (GitHub Actions)**

The ticket's first text asked for Fastlane, rolling builds per environment and a build on every
push. Tomislav's later decisions replace that:

- 2026-12-22: GitHub Actions only, no Fastlane.
- 2026-12-23: no build on every push to `main`: "whenever i bump the version then the build should
  trigger".
- 2026-12-23: one fixed signing key approved, stored as repository secrets.

What was left to build, from the ticket's comment of 2026-12-23:

- The Release workflow signs with this key instead of making a new one on each run. Local builds
  without the key keep using the debug key.
- The workflow supplies the `application.properties` values, which aren't in the repo.
- A check of the signed APK that doesn't publish a release. The first real release is Tomislav's
  to start.
