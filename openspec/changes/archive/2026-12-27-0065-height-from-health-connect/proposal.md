# 0065 Height from Health Connect

Ticket: [ticket.md](ticket.md) (TOM-140)
Status: agreed (Tomislav, 2026-12-22: read only; the rest decided by the agent under his standing instruction (2026-12-22))

## Why

People whose watch or scale app already put their height in Health Connect still have to type it in Peak.

## What Changes

- About you, in onboarding and in Recalculate, and Edit profile fill in height from Health Connect's newest record when
  Peak has none. "From Health Connect" shows under it until it is changed.
- Onboarding's Health Connect step names height next to weight and body fat, and Data sources and licenses says that Peak reads it.
- Health Connect's permission screen asks for height too. Someone who connected Peak before stays connected, isn't asked
  again, and can allow height from Profile's Health Connect row.

## Out of Scope

- Writing height to Health Connect. The design's line "Height is also saved to Health Connect…" is left out: Edit profile
  keeps "Everything here stays in Peak."
- About you in feet and inches: it takes centimetres, as before. Edit profile follows the height unit.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `onboarding`: Height in About you (new), Welcome and step 1
- `profile`: Height from Health Connect (new), Health Connect row, Data sources and licenses

## Impact

- Permissions: `android.permission.health.READ_HEIGHT`, new. Google Play's Health apps declaration has to list it before a
  release with it goes to Play.
- Data on the device: nothing new is stored.
- The test-only app in `tools/health-seeder` writes height too, so it declares `WRITE_HEIGHT` itself.

## Decisions

### Read only, or read and write?

- Decided: read only (Tomislav, 2026-12-22).

Decided by the agent under Tomislav's standing instruction (2026-12-22):

### A newer record arrives after a height from Health Connect was saved

- Options: 1) the saved height stays; 2) Peak follows Health Connect until the person types one.
- Decided: 1. Saving makes it Peak's height, like a typed one. An adult's height hardly changes, and following would need
  a stored source and could move calorie targets without a word. To take the newer one: clear height, save, open Edit
  profile again.

### Someone connected Peak before this version

- Options: 1) height is optional and nothing asks for it; 2) a note or a prompt once.
- Decided: 1. Connected still means that Peak can read steps. Profile's Health Connect row opens Health Connect's settings,
  where height can be allowed.

### Goal and pace when only Health Connect knows the height

- Decided: it opens on About you, as it does when an answer is missing, so nobody gets calories from a height they
  haven't seen.

### The newest record is out of range

- Options: 1) nothing is filled in; 2) an older record is.
- Decided: 1, by the same range as typing: 120–230 cm in About you, 100–250 cm in Edit profile.

### Where onboarding's Health Connect step names height

- Options: 1) a row of its own; 2) in the row of weight and body fat, with "Height is only read."
- Decided: 2. A sixth row pushes Connect and Later below the edge of the screen.

## Assumptions

- Opening Edit profile without a height fills it in, and Save stores it with the rest. Cancel doesn't ask to discard it.
- A read that fails or takes over 5 seconds leaves the field empty to type in, without a message.
