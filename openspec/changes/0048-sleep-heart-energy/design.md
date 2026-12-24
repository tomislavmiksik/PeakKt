# Design: 0048 Sleep, heart rate and energy detail

- `HealthMetric` gets Sleep, HeartRate and Energy; `HealthDetailRepository` a day and a range read for each.
- Sleep has no useful aggregate, so sessions are read. Health Connect finds them by their start: the read
  begins a day early and keeps the sessions that ended in the period.
- Heart rate uses Health Connect's average, lowest and highest per hour and day; only the latest reading is
  read from records, newest first.
- Energy: a result without data origins is Health Connect's own estimate. In a sliced read every slice names
  the origins of the whole range, so a day without active calories is asked about on its own.
- Every sliced read starts a day early and drops that day: on Android 16 Health Connect leaves out of the first
  slice a day's calories recorded from midnight on.
- `LatestReadings.kt` holds the "latest of the last 24 hours" reads, shared by Home and `dayOnHome`.
- `HealthDetailState.isOpening` stays true until the person picks a period or a day. Until then every load
  asks for Home's day again.
- `DetailStrip` draws a night's stages and a day's at rest and active. `DetailChart` bars can float (heart
  rate) or be split in two (energy).

| Test ID | What |
|---|---|
| `detail-part-<n>` | a line of the strip's legend |
| `detail-note` | the note under the card |
