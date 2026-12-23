# 0036 Flow profile/coming-soon scrolls its rows clear of the bottom bar

Ticket: [ticket.md](ticket.md) (TOM-158)
Status: agreed (the ticket; decided by the agent under Tomislav's standing instruction, 2026-12-22)

## Why

`scrollUntilVisible` stops as soon as any part of a row shows. When the first swipe moves the
list only a little, the backup row peeks out above the bottom bar with its "Coming soon" text
still behind it, and the check for the text fails.

## What Changes

- The flow centres the backup row, and the licenses row further down, before it checks them. With
  `centerElement`, Maestro keeps swiping until the row is well above the bottom bar.
- No check is removed or changed, and the app doesn't change: it scrolls both rows clear.

## Capabilities

None: the scenario "Later rows say Coming soon and do nothing" (`profile`) stays as it is.

## Impact

- `.maestro/profile/coming-soon.yaml` only.
