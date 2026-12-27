# Ticket

Source: Linear [TOM-139](https://linear.app/tomislav/issue/TOM-139), "Data sources and licenses screen, with the open source
licenses list".

About in Profile links to "Data sources and licenses" (canvas page "Profile", Licenses). It lists the food data (USDA
FoodData Central, CC0; Open Food Facts, ODbL), what Health Connect data Peak reads and writes, the illustrations' license,
the version and build, and a line on where data stays.

Until this is built, Profile's row shows the data sources as text and "Coming soon" (TOM-114).

- [ ] The screen as designed.
- [ ] "Open source licenses": the list of libraries and their licenses. Needs a decision: Google's `oss-licenses-plugin` or
  AboutLibraries (both generate the list at build time; neither adds a permission).
- [ ] Open Food Facts' ODbL asks for attribution where its data shows; check Add food too (TOM-116, TOM-103).

Comment, Tomislav, 2026-12-22: "**Decided:** go with the recommendation, AboutLibraries. It builds the list from the app's
dependencies, and Peak shows it in its own screen."
