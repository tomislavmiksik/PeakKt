# Ticket

Source: Linear [TOM-170](https://linear.app/tomislav/issue/TOM-170), "Progress photos: pick the side when adding"
(text as handed over by the lead).

Bug from Tomislav, 2026-12-24, after trying it on the phone: "ok bug with adding photos, we need to specify which
side is taken when selecting first photo".

Cause: the Photos tab shows the Front/Side/Back chips only once there is a photo. With none, "Take first photo"
and "Choose from gallery" use the angle the tab starts with, Front, so the first photo is always saved as Front
without saying so. Later photos silently take the side of the chip selected on the tab. The opened photo's sheet
can change the date, not the side, so a wrong side means deleting the photo and adding it again.

Wanted:

- Adding a photo always shows which side it is for: the Add photo sheet gets the Front/Side/Back chips, with the
  tab's current side picked, above "Take photo" and "Choose from gallery". The empty state goes through the same
  choice; the side must be visible before the camera or gallery opens.
- After adding, the tab shows the side the photo was saved as.
- An opened photo shows its side and can be moved to another one. After moving it, the person must be able to see
  where it went.

Done when: a first photo can be saved as Side or Back from the camera and from the gallery; the choice survives
Android closing Peak while the camera or the gallery is open; the side of a saved photo can be changed; Compare
and the photo's spoken name follow the new side; flows for each; Croatian for new texts.

Not here: TOM-166 (date while adding, links to measurements), which will extend the same sheet.
