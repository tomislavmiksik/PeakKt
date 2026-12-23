# Ticket

Source: https://linear.app/tomislav/issue/TOM-158/flow-profilecoming-soon-fails-the-backup-row-stops-under-the-bottom

**Flow profile/coming-soon fails: the backup row stops under the bottom bar**

`.maestro/profile/coming-soon.yaml` fails on `main`, found during TOM-151's regression run on 2026-12-23. After the scroll to `profile-backup`, the row's "Coming soon" text sits under the bottom bar, so the check for it fails.

TOM-151 (PR tomislavmiksik/PeakKt#43) was merged with this flow failing, because `main` from before that change fails the same way.

Probably only the flow's scroll needs changing, so the row stops clear of the bottom bar. Check on the device that a person can still scroll the row fully into view. Don't remove or weaken any check.

## Comment, Tomislav, 2026-12-23

The flow passed in TOM-102's run later the same night (48 of 48 over progress, import-export and profile), so the failure is intermittent. The fix should make the scroll stop in the same place every time.
