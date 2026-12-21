# Ticket

[TOM-145](https://linear.app/tomislav/issue/TOM-145/tokens-dark-soft-tints-for-the-macro-colours-protein-carbs-fat)
"Tokens: dark soft tints for the macro colours (protein, carbs, fat)", a sub-issue of TOM-143.

> In dark mode, the macro colour families (`macroProtein`, `macroCarb`, `macroFat`) have no
> `soft` value, so `soft` falls back to the solid `container` (deep green, blue and brown).
>
> - Add `macroCarbSoftDark` (about #222F35) and `macroFatSoftDark` (about #312D17). Each is
>   about 17 % of the line colour over the dark card, like `primarySoftDark`.
> - Protein reuses `primarySoftDark`, with `onSoft` = `primaryDark`.
> - Set `soft`/`onSoft` on the three dark macro families in `Theme.kt`.
> - Extend `DataColorsTest` so the new pairs meet the contrast check.
>
> Light theme doesn't change: there, `soft` = `container`.

It blocks TOM-147 (Nutrition and My regimen soft macro buttons and chips) and TOM-151 (export).
