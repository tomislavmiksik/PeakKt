# Ticket

Source: Linear [TOM-172](https://linear.app/tomislav/issue/TOM-172), "App icon: use the new Peak logo, with a
themed icon". Its logo files are attached there (`peak-logo-files.zip`).

Tomislav picked the new Peak logo on 2026-12-26: a solid P split into sky and two mountain peaks, with a thin gap
along the ridge. The drawing is used as it is.

Today the icon is the old mountain, as a bitmap on white. It has no monochrome layer, so Android's themed icons
can't use Peak's own shape.

Wanted: foreground, background (`#116B56`) and monochrome layers as 108 x 108 vectors, for the icon and the round
icon; the new 512 px Play Store picture; the old bitmaps, Android's template drawables and their lint baseline
entries removed.

Done when:

- the launcher, the app switcher and Android's app info show the new icon, uncropped in round and rounded-square
  shapes;
- with themed icons on (Android 13 and later), the icon takes the theme's colours and the ridge gap still shows;
- the splash screen, which uses the launcher icon, looks right in light and dark;
- `CHANGELOG.md` has its line.

Out of scope: the logo inside the app's screens, different icons for dev and staging, the Play Store listing.
