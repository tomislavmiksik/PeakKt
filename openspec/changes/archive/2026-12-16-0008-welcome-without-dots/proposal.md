# 0008 Welcome without the dots

Ticket: [ticket.md](ticket.md)
Status: agreed

## Why

Welcome shows three carousel dots and a Skip button, so it looks like the first of three
intro slides. Next then goes straight to "Step 1 of 2" (Health Connect), which counts its
steps with a different, two-part progress bar. The dots promise slides that aren't there, and
Skip does the same as Next.

## What Changes

- Welcome no longer shows the three dots or the Skip button.
- Welcome's one button reads "Get started" and opens step 1, as Next did.
- Steps 1 and 2 keep "Step n of 2" and their progress bar.

## Out of Scope

- The four-step onboarding rework (TOM-124).
- Welcome's illustration, title and body text.

## Capabilities

### Modified Capabilities

- `onboarding`: "Welcome and step 1" (one button, no dots, no Skip).

## Impact

- Screens: Welcome.
- API: none.

## Decisions

### How should Welcome and the steps show progress?

- Options: drop the dots and Skip from Welcome; one dots indicator on all three screens in
  place of the progress bar; a real three-slide intro carousel.
- Recommended: drop the dots and Skip, the smallest change that removes the false promise.
- Means: Welcome is one intro screen; the steps' progress bar stays.
- Decided: drop the dots and Skip (Tomislav, 2026-12-16)

## Assumptions

- The button keeps its test ID `onboarding-next`, which every onboarding flow taps.
