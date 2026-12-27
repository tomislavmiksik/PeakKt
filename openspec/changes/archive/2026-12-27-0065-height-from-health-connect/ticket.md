# Ticket

Source: Linear [TOM-140](https://linear.app/tomislav/issue/TOM-140), "Height from Health Connect (read only)".

The Edit profile sheet (canvas page "Profile") marks height "From Health Connect" and says: "Height is also saved to Health
Connect, so your other health apps get the change. Name, birth year and sex stay in Peak."

Peak doesn't ask for height today. This needs two new Health Connect permissions, `READ_HEIGHT` and `WRITE_HEIGHT`: people
see them on Health Connect's permission screen, and Google Play's Health apps declaration has to list them.

Until this is built, Profile keeps height in Peak only (TOM-114).

- [ ] Decide: add both permissions, or read only.
- [ ] Prefill height from Health Connect's latest record when Peak has none.
- [ ] Saving height in Peak writes a Health Connect record.
- [ ] Update the manifest, the permission rationale screen and the Play declaration.

Decided by Tomislav, 2026-12-22: read only. Peak asks for `READ_HEIGHT`, never declares `WRITE_HEIGHT` and never writes
height, so the third box falls away. A height typed in Peak stays in Peak.
