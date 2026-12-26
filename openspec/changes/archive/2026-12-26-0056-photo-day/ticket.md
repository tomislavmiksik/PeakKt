# Ticket

Source: Linear [TOM-166](https://linear.app/tomislav/issue/TOM-166), "Progress photos: add for a past date"
(text as handed over by the lead).

Tomislav, 2026-12-24: "I'd like to add being able to retroactively add progress photos by date and bind them to
measurement entries". On linking them by day: "They should yea so that way we can have multiple photos per day of
different angles".

Today: a gallery photo gets the day it was taken when Android gives one, otherwise today; a camera photo gets today.
The date can only be changed afterwards by opening the photo. Photos and measurements aren't linked, though Compare
looks up the weight and waist nearest to each photo's day. Since TOM-170 the Add photo sheet has the side and an
opened photo can be moved to another side; since TOM-165 the New measurement sheet has its day.

Decided by Tomislav:

- The date can be picked while adding a photo.
- Photos and measurements link by day: everything from the same date belongs together, with nothing to link by hand.
- A day can hold several photos from different angles (Front, Side, Back).

How the rest follows (the lead's proposal, shown to Tomislav):

- The date is filled in with the day the photo was taken, or today. Changing a photo's date moves it to the other
  day. The gallery's date is only known after picking. Never let a picked date be overwritten silently.
- The New measurement sheet gets "Add photos", with a place for each angle, so one visit logs weight, measurements
  and photos for that day. Saving with only photos and no numbers should work too. Cancelling must leave no stray
  files; the picked photos must survive Android closing Peak while the camera or gallery is open.
- A photo opened large shows that day's weight and measurements, and the day's other angles.
- The history screens show that a day has photos and open them.

Rules from Tomislav: two photos of the same angle on one day stay possible (nothing is replaced silently). Future days
can't be picked. On-device AI alignment is not now (TOM-156). No new permission and no new library.

This change is part 1: the date while adding a photo, and photos in New measurement. Part 2 is change 0057: the day's
measurements and other angles on an opened photo, and photos on the history screens.
