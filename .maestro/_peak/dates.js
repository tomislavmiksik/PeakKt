// Day numbers around today for the calendar flows (change 0023): output.today, output.yesterday,
// output.twoDaysAgo (day of month), output.tomorrow (null when tomorrow is next month), and
// output.yesterdayLastMonth ("true" when yesterday is in the previous month, so the flow first
// turns the calendar back). Maestro runs this on the computer, in its time zone; the emulator
// uses the same one.
var now = new Date()
function shifted(days) {
  var d = new Date(now.getFullYear(), now.getMonth(), now.getDate() + days)
  return d
}
var y = shifted(-1)
var t = shifted(1)
output.today = String(now.getDate())
output.yesterday = String(y.getDate())
output.twoDaysAgo = String(shifted(-2).getDate())
output.tomorrow = t.getMonth() === now.getMonth() ? String(t.getDate()) : null
output.yesterdayLastMonth = y.getMonth() !== now.getMonth() ? "true" : "false"
// "Dec 24", as the photo tiles write a day (change 0056).
var months = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec']
output.todayLabel = months[now.getMonth()] + ' ' + now.getDate()
output.yesterdayLabel = months[y.getMonth()] + ' ' + y.getDate()
// With DAYS, that many days ago: its number, how many months back it is, and "Nov 1" (change 0062).
if (typeof DAYS !== 'undefined') {
  var ago = shifted(-Number(DAYS))
  output.daysAgo = String(ago.getDate())
  output.daysAgoMonths = (now.getFullYear() - ago.getFullYear()) * 12 + now.getMonth() - ago.getMonth()
  output.daysAgoLabel = months[ago.getMonth()] + ' ' + ago.getDate()
}
// The current and the previous month, "Dec" and "December 2026", as the calendar writes them (change 0063).
var monthNames = ['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October',
  'November', 'December']
var last = new Date(now.getFullYear(), now.getMonth() - 1, 1)
output.month = months[now.getMonth()]
output.monthTitle = monthNames[now.getMonth()] + ' ' + now.getFullYear()
output.lastMonth = months[last.getMonth()]
output.lastMonthTitle = monthNames[last.getMonth()] + ' ' + last.getFullYear()
