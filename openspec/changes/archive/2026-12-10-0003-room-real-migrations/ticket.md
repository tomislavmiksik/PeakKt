# Ticket

Source: https://linear.app/tomislav/issue/TOM-97/room-real-migrations-instead-of-fallbacktodestructivemigration

**Room: real migrations instead of fallbackToDestructiveMigration**

`DatabaseModule` currently uses `fallbackToDestructiveMigration()`. Every schema bump wipes data, which can't happen once I start logging food and weight.

- [ ] Remove `fallbackToDestructiveMigration()`
- [ ] Use `exportSchema = true` (already on) and make sure schemas are committed to `app/schemas/`
- [ ] `AutoMigration` for simple changes, manual `Migration` for the rest
- [ ] Decide whether to rename the database from `"phoenix_database"`. If yes, do it now, before there is real data.
