# Ticket

[TOM-147](https://linear.app/tomislav/issue/TOM-147/nutrition-and-my-regimen-soft-macro-buttons-and-chips)
"Nutrition and My regimen: soft macro buttons and chips", a sub-issue of TOM-143, from Linear,
word for word.

> Needs the dark macro soft tokens from the tokens sub-issue first.
>
> * **Nutrition:** the +½ buttons use `soft`/`onSoft` instead of `container`. The +1 button keeps
>   the solid `color`.
> * **My regimen:** the block chips change from 8 dp solid `container` to `soft` pills.
> * **My regimen:** the training day circle changes from `secondaryContainer` to
>   `data.activity.soft`, so training reads the same as on Home.
> * **Last meal chip:** becomes a pill. It stays neutral.
> * The moved-training notice stays as it is.

The tokens sub-issue is TOM-145 (change 0026), merged in PR #34.
