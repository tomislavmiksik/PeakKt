# 0064 Data sources and licenses

Ticket: [ticket.md](ticket.md) (TOM-139)
Status: agreed (Tomislav, 2026-12-22 and 2026-12-27; the rest decided by the agent under his standing instruction (2026-12-22))

## Why

Peak uses other people's data, drawings and libraries, and some of their licenses ask for a credit in the app. Profile's
row for it says "Coming soon".

## What Changes

- Profile's "Data sources and licenses" opens a screen with the food data, what Peak reads from and writes to Health
  Connect, the open source libraries, the illustrations, the version and where data stays.
- "Open source licenses" lists every library in the app with its version and license. Tapping one shows the license's
  text, also without internet.
- The food, license and illustration rows open the official pages in the browser. Without a browser, Peak says so.

## Out of Scope

- Privacy policy and Terms of use (TOM-135) stay "Coming soon".
- Height from Health Connect (TOM-140) and backup to Google Drive (TOM-134): the texts name neither.
- New illustrations (TOM-126).

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `profile`: Data sources and licenses, Open source licenses (new), Rows for features that come later (one row fewer).

## Impact

- Build: the AboutLibraries Gradle plugin instead of Google's `oss-licenses-plugin`, which was applied but never shown.
- No new permission, native code, service or stored data. No new library inside the app, and one fewer.

## Decisions

### Which tool builds the list?

- Decided: AboutLibraries, shown in Peak's own screen (Tomislav, 2026-12-22).

Decided by the agent under Tomislav's standing instruction (2026-12-22):

### What reads the list in the app?

- Options: 1) `aboutlibraries-core`; 2) the JSON serializer Peak already has.
- Decided: 2. The core library would also raise kotlinx.serialization from 1.7.3 to 1.11.0 for the whole app, to read two
  small classes.

### What happens to Google's plugin and library?

- Options: 1) remove them; 2) keep them next to AboutLibraries.
- Decided: 1. They do the same job, nothing in Peak opened them, and they add two screens to the manifest.

### Where do the license texts come from?

- Options: 1) files in the repository; 2) downloaded at each build.
- Decided: 1. The build needs no network for it and gives the same list everywhere. A library with a license that has no
  text here fails the build, so none is missed.

### Which illustrations does the screen credit?

- The design says unDraw. Onboarding's hiker is Storyset's "Hiking" (bro), and the others are in the same style. Storyset's
  free license asks for a credit.
- Decided: the row says Storyset and opens storyset.com. Open for Tomislav: confirm where the five drawings came from.

### How is the Open Database License linked?

- Decided: a row of its own under Open Food Facts. The license asks for its address next to the credit, and one row can
  open only one page.

## Assumptions

- The list also shows Google's libraries that aren't open source (ML Kit, Play services), under the terms they come with.
- Add food needs no new line: it already credits USDA and Open Food Facts (ODbL) under its list, and each food names its source.
