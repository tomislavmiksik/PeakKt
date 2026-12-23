# Ticket

Source: https://linear.app/tomislav/issue/TOM-159/import-from-hevy-check-that-home-opens-home-after-see-it-on-progress

**Import from Hevy: check that Home opens Home after "See it on Progress"**

Not confirmed yet: reproduce it first.

TOM-151 fixed this for "See it on Nutrition". After an import, that button switched tab directly, and tapping Home afterwards brought back the import's Done screen. Peak now goes back to Home before it switches tab.

Hevy's "See it on Progress" still switches directly, so it may do the same. If it does, use the same fix and add a flow that taps Home afterwards.
