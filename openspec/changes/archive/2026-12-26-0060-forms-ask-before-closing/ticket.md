# Ticket

Source: Linear [TOM-173](https://linear.app/tomislav/issue/TOM-173), "Forms ask before closing when something was
changed" (Tomislav, 2026-12-26: "peak should ask before closing a form")

- Today: since TOM-166 a quick swipe down inside a form's sheet no longer closes it. Back, a tap outside, the handle
  and Cancel still close it straight away and what was entered is lost.
- Wanted: when something in the form was changed, closing asks first: keep editing or discard. Nothing changed: closes
  straight away as now. After Save there is no question.
- Where: the six sheets that use `Modifier.keepSheetOpenOnScroll()`: New measurement (also Log weight; picked photos
  count as a change), Edit profile, Edit goal, day type (macros), meal editor, food amount. Check whether others with
  typed input exist and list them.
- Proposals to follow: it applies to Back, a tap outside, dragging the handle and Cancel alike; "changed" means
  different from what the sheet opened with, so typing and undoing doesn't ask; one shared piece for all sheets next to
  `keepSheetOpenOnScroll()`; share or extend `DeleteDialog` instead of adding a copy; muted colours, discarding is not
  an error.
