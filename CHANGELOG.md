# Changelog

What changed in each release of Peak, newest first. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and versions follow
[Semantic Versioning](https://semver.org/).

Every change adds a line under *Unreleased*, in the section that fits (Added, Changed,
Fixed, Removed), written for the people who use the app and ending with the ticket ID.
The release workflow moves those lines under the new version; nobody edits version
numbers by hand.

## [Unreleased]

## [1.0.2] - 2026-12-29

### Added

- Measurement history lists the days with only photos too, with a photo mark: tap one to open them (TOM-174)
- A progress photo on a day without a weight shows the nearest weigh-in within 7 days, marked as approximate, and Compare
  uses it for the weight change. Without one, Compare says which photo's day has no weight or waist near it (TOM-174)
- Measurement history opens from Progress when you have only progress photos and no body measurements yet (TOM-178)
- Swipe left or right on the calendar to change the month; the arrows still work (TOM-175)
- Data sources and licenses, at the end of Profile: where the food data comes from, what Peak reads from and writes to
  Health Connect, where your data stays, and every open source library in Peak with its license to read (TOM-139)
- Your height comes from Health Connect when Peak doesn't have it yet, in About you and in Edit profile, and you can change
  it. Peak only reads it: a height you type stays in Peak. Already connected? Allow height in Health Connect, from Profile
  (TOM-140)
- The weekly weight advice on Progress is there for the goals Maintain and Gain too: it says when you're on track, or
  suggests one carb block more or less after two weeks off your goal, and Adjust opens the calculator with it (TOM-161)

### Changed

- Your goal shows mountains like Home's: the trail winds down for Lose weight, runs along a ridge for Maintain and climbs
  to the summit for Gain weight (TOM-126)
- Forms ask before they close when you changed something: go Back, tap outside, pull the handle or tap Cancel, and you
  can keep editing or discard. That goes for New measurement with its photos, Edit profile, your goals, day types, saved
  meals and a food's amount. Without changes they close as before (TOM-173)
- A date range you pick by hand in Progress stays on those dates when the day turns; before, one that ended today
  stretched to the new day. 1M, 3M, 1Y and All still move along with the day, and end today when you go back to them from
  a range (TOM-177)

### Fixed

- Progress and Weight history no longer say "No weigh-ins yet" for a period before your first weigh-in: they say there
  are none in this period, and the Measurements card does the same (TOM-171)
- Progress keeps the period you picked when Android closes Peak in the background (TOM-171)
- The app icon's P looks centred: it sat a little up and to the left (TOM-176)
- Measurement history's dates start on your first photo day when that comes before your first measurement, or when you have
  only photos. Before, the list could show days outside those dates (TOM-179)

## [1.0.1] - 2026-12-26

### Added

- Progress photos can go on an earlier day: pick the date in Add photo, or leave it on the day the photo was taken.
  New measurement also takes photos from the front, the side and the back, so weight, measurements and photos of one
  day are saved together, or only the photos (TOM-166)
- An opened progress photo shows its day: the weight and measurements, and the day's other photos. Weight history and
  Measurement history mark the days with photos and open them (TOM-166)
- Sex has a third choice, Other, when you set up Peak and in Edit profile. Your calories then use the middle
  of the formula's values for men and women, and "Why this number?" explains it (TOM-163)
- Sleep, Heart rate and Energy have their own screens: tap them on Home for a day, a week or a month. See
  last night's stages, your latest heart rate with the day's lowest and highest, and the calories you burned
  at rest and active (TOM-155)
- Steps has its own screen: tap Today's climb on Home for the steps of a day hour by hour, or of a week or a
  month day by day, with the distance, your average and the days you reached your goal (TOM-155)
- Weight history and Measurement history, from Progress's cards: how each week went, your average pace
  and when you'd reach your goal at it, and every body measurement, which you can change or delete
  (TOM-113)
- Compare your first and latest progress photo, side by side or with a slider that wipes from one to
  the other, with how much your weight and waist changed in between (TOM-113)
- Progress has a Photos tab: take progress photos or pick them from your gallery, from the front, the
  side and the back, and see them by month. They stay in Peak on this phone, without their location,
  and aren't part of Google's backup (TOM-113)
- Nutrition's Quick log shows your saved meals for the day's type: tap one to log it, with Undo
  (TOM-117)
- Saved meals: put the foods you often eat together into a meal, with their grams, and log all of
  them with one tap, with Undo. Open it from All meals on Nutrition. Meals can be for training days,
  rest days or both, and logging goes to the day Nutrition shows (TOM-117)
- After about three weeks of logged food and weigh-ins, Profile's Goal and pace works out your
  calories from them, not only from a formula, and gets closer to you over the next two weeks.
  "Why this number?" says which one is in use. Nothing changes until you save (TOM-157)
- Profile can recalculate your blocks from your goal: check your weight and the rest of About you,
  pick a goal and pace, and Peak suggests blocks, as when you set it up (TOM-125)
- Profile shows your goal and pace with its daily calories. Change it there, and Peak offers blocks
  that fit when yours don't, next to the ones you have (TOM-125)
- My regimen can calculate blocks from calories: change the calories and Peak suggests new blocks
  for Training and Rest, or change any block yourself. They apply from today, with Undo (TOM-125)
- The weight advice on Progress has Adjust, which opens the same calculator with the suggested
  block already added or removed (TOM-125)
- Progress says whether you're losing weight at a good pace when your goal is to lose weight: on
  track, losing fast, or little or no loss for 2 weeks, with what to change in your blocks (or in
  grams and kcal). It needs 4 weigh-ins a week, and Peak never changes your blocks itself (TOM-102)
- Import and export can export your measurements and food log as CSV files, one per kind,
  through Android's share menu (save to Files or Drive, or send them), and import those files
  back from a Peak export, on this phone or another (TOM-151)
- Nutrition has a date switcher and a month calendar, as Progress does: look back at an
  earlier day, and log blocks or add food to it. The calendar fills the days you logged
  something (TOM-152)
- Onboarding asks about you (sex, age, height, weight, activity and, if you have it, body
  fat) and your goal (lose, maintain or gain, gentle or standard), shows the daily calories
  that come out of it and why, and starts the block calculator from them. In Calories and
  macros, Nutrition counts down from your goal's calories (TOM-121, TOM-122, TOM-123,
  TOM-124)
- Nutrition today: count protein, carb and fat blocks against today's target with −, +½ and
  +1, see the day's kcal and protein estimate and what you logged, and undo a tap
  (TOM-100, TOM-115)
- Home's Nutrition today card shows today's blocks and day type (TOM-100)
- My regimen: set your block sizes, edit Training and Rest, add your own day types such as
  Refeed, plan the week, and set the time of your last meal (TOM-105, TOM-118)
- Nutrition today: the day chip lets you pick any of your day types for today, opens My
  regimen, and shows your last meal time next to it (TOM-118)
- Weight in kg or lb, height in cm or feet and inches, and distance in km or mi, each set
  on its own; Home's weight and climb cards follow them. You pick them in Profile once it
  arrives (TOM-136)
- Profile and settings, from the avatar on Home: edit your name, height, birth year and sex;
  set your daily steps, weekly cardio and goal weight; choose kg or lb, cm or feet and
  inches, and km or mi; connect Health Connect; see the app version and send feedback.
  Saving shows "Profile saved" with Undo, and values out of range are explained under the
  field (TOM-114, TOM-133)
- Choose to see nutrition as calories and grams instead of blocks, in Profile's Tracking:
  Nutrition today, Home's card and My regimen then show grams and kcal, and the quick-log
  buttons add grams (TOM-137)
- Peak in Croatian: choose System default, English or Hrvatski in Profile › Language. On
  Android 13 and up the same choice is in Settings › Apps › Peak › Language (TOM-138)
- Progress: log today's weight, body fat and waist, chest, arm and thigh measurements, and
  see your 7-day average weight with its 8-week trend, goal line and change since you
  started, and your latest measurements. Tap Home's weight card to open it (TOM-104, TOM-113)
- Weight and body fat stay in step with Health Connect: Peak saves yours there, reads all
  your past weigh-ins from other apps, and checks again every hour in the background. Peak
  now also asks Health Connect for access to past data and to data in the background
  (TOM-104)
- Add food: search about 8,000 built-in USDA foods in English or Croatian, without internet,
  pick the grams with a stepper or block shortcuts, see the kcal and macros, and add the food
  to today; Logged today lists each food with Remove and Undo (TOM-116, TOM-99)
- Add food: scan or type a product's barcode, find products sold in Croatia and its
  neighbours from Open Food Facts even without internet, search Open Food Facts online for
  anything missing, filter by source, and teach Peak an unknown barcode by picking its food
  (TOM-103)
- Import your weight, body fat and measurements from Hevy's CSV export: Profile › Import and
  export › From Hevy shows what's in the file, lets you keep Peak's days or overwrite them with
  Hevy's, pick left, right or the average for arms and thighs, and also save to Health Connect.
  Profile's settings are now in Your data and Preferences, with soft tinted icons (TOM-150)

### Changed

- Peak has a new app icon, a P with two mountain peaks. With themed icons on, it takes your phone's colours
  (TOM-172)
- One date bar everywhere: tap it on Progress, the histories, Steps, Sleep, Heart rate, Energy or Nutrition to pick
  the period (1M, 3M, 1Y, a week, a month and so on) and its last day in one place, and move by a whole period with
  the arrows. On Progress the weight and the measurements both follow it, and New measurement has its own day, today
  unless you pick another (TOM-165)
- When last night's sleep wasn't recorded, Home's Sleep tile says that the sleep it shows is yesterday's. With
  large text, the small line on Home's tiles is no longer cut off (TOM-169)
- Measurements and Photos on Progress are tabs under the title: tap one, or swipe left and right between them
  (TOM-164)
- A nap no longer replaces your night: Home shows your main sleep, and the Sleep screen lists naps on their
  own and leaves them out of the averages. A night two apps recorded counts once, and a short time awake
  doesn't split it. Sleep now shows how long you were asleep, not how long you were in bed. Energy's weeks and
  months say which part of a bar is at rest and which is active, and heart rate's bars are softer in dark
  theme (TOM-168)
- Peak's releases on GitHub are all signed with the same key, so a newer one installs over the one
  you have and keeps your data (TOM-127)
- After you change Training or Rest, Progress waits 14 days before it suggests changing them again,
  so you don't follow the same advice twice (TOM-125)
- Home's Active tile and Recent activity leave out short walks your phone or watch detects by
  itself: those count from 20 minutes. Workouts you record or type in always count, and steps and
  distance still include every walk (TOM-130)
- Rounder, calmer shapes: Add food's chips and block shortcuts are pills, its notices and
  every snackbar have softer corners, and the avatar at the top of Home is a soft green
  circle (TOM-149)
- Add food searches as you type, without waiting; tapping outside a text field anywhere in
  Peak hides the keyboard; Add food's list sits right on the keyboard, its source chips have
  more room, and Open Food Facts products show their photo in the food sheet (TOM-153)
- Nutrition's +½ buttons and My regimen's block chips use soft tints of the macro colours, so
  in dark theme they're no longer solid green, blue and brown blocks; training days in My
  regimen's schedule use the same activity tint as Home, and the last meal chip is a pill
  (TOM-147)
- Onboarding's Health Connect step shows its icons in soft round badges in each kind of
  data's colour, so heart rate no longer looks like an error, and in dark theme the
  calculator's "enter your calories" message sits on a soft tint instead of a solid red card
  (TOM-148)
- Home matches Progress's soft colours: the Today tiles, Weight card and recent activities
  have round tinted icon badges, the step percentage sits in a soft pill, the week's bars
  under your goal are a soft tint, and heart rate is rose instead of the error red (TOM-146)
- Dark theme: protein, carbs and fat get faint tints like the other data colours, ready for
  Nutrition and My regimen (TOM-145)
- Progress is redesigned: a weight chart with your daily weigh-ins, the 7-day average and
  your goal over 1M, 3M, 1Y, All or days you pick, tap the chart to read a day, soft tinted
  tiles for change, per week, to goal and body fat, and a chart under each body measurement.
  Step back through days or pick one in a calendar to see Progress as it was then and log
  weight or measurements for that day (TOM-104)
- Daily calories are more realistic: activity now describes your day outside training
  (Mostly sitting, On my feet, Physical work) and training is no longer added, the lowest
  suggestion is 1,200 kcal a day, you can lose or gain 0.25 to 1 kg a week, and you can type
  your own daily number on Your goal (TOM-121)
- Peak's app ID is now dev.coralforge.peak, the one it has on Google Play. A copy installed
  before this is a separate app: install the new one, and set it up and connect Health
  Connect again (TOM-142)
- Nutrition today and Home count the kcal you actually logged, stored with each entry, instead
  of an estimate (TOM-116)

### Fixed

- A quick swipe down in New measurement, Edit profile and other forms no longer closes them and loses what you
  entered (TOM-166)
- Home shows the times of your sleep and recent workouts as your phone's clock does, with AM and PM or in 24 hours,
  like the Sleep screen (TOM-167)
- With large text, Delete photo no longer squeezes the photo's date: it goes on its own line (TOM-167)
- Progress photos: you pick front, side or back when you add a photo, also for the first one, which was always
  saved as Front. Open a photo to move it to another side (TOM-170)
- After an import, tapping Home once you've opened See it on Progress shows Home, not the import's
  summary again (TOM-159)
- Nothing changes in the app: the automatic check of Profile's "Coming soon" rows no longer fails
  now and then (TOM-158)
- Tapping the weight card on Home opens Progress at the top, with your weight showing, even
  after you scrolled Progress down (TOM-154)
- Progress reads your whole weight and body fat history from Health Connect again, if an
  earlier sync could only see the last 30 days (TOM-104)
- The welcome screen no longer shows step dots and a Skip button that suggested more intro
  pages; it has one Get started button (TOM-132)
- The bottom bar's colour now reaches behind the system navigation bar (TOM-129)
- The day chip shows its icon, and Add food shrinks to an icon when you scroll, so it no
  longer covers the last logged entry (TOM-129)
- What you just logged on Nutrition today stays in view above Add food and the Undo message,
  and icons, buttons and charts grow with large text instead of keeping fixed sizes (TOM-141)
