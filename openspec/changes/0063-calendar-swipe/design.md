# Design: 0063 Swipe between months in the calendar

- The weeks are a `HorizontalPager`, as Progress's tabs are. Its state is the only month there is: the title and the
  arrows read it, so they can't disagree with the swipe, and it survives rotation by itself.
- Pages count from a fixed first month, not back from today, so a page keeps its month when the date changes.
- An arrow moves one page on from where the pager is heading (`targetPage`), so quick taps each count.
- Six rows on every page give every month the same height without a size in dp.
- Only the page in view is composed at rest, so test IDs and TalkBack meet each day once.
