# Ticket

Source: Linear [TOM-113](https://linear.app/tomislav/issue/TOM-113) "UI: Progress screen (weight, pace
banner, measurements, photos)", second of three changes (after 0044, the Photos tab).

> * **Photo comparison:** first vs latest. States: default, empty.

Tomislav, 2026-12-22, comment on the ticket:

> **photo comparison modes.** Photo compare gets a toggle between two modes:
>
> * **Side by side**, as on the canvas (`PhotoCompare`).
> * **Slider**: both photos on top of each other, with a handle you drag left and right to wipe from the
>   first photo to the latest.
>
> "For a start a simple toggle to open slide comparison should be enough." The slider isn't on the
> canvas, so it is built from the existing compare screen and the design system's tokens.
>
> Making the two photos match by auto-cropping and zooming, possibly with on-device AI, is a later idea.

Design: canvas "Peak v1", board `PhotoCompare`.
