// The dates behind the seeder's w1 to w7 (last week's Monday to Sunday) and m1 to m28 (last month), as the
// test IDs have them: output.w1, output.m3 and so on ("2026-12-14"). Also output.yesterday.
// Runs on the computer, so the computer and the emulator need the same date and time zone.
var now = new Date();
function iso(d) {
  function two(n) { return (n < 10 ? '0' : '') + n; }
  return d.getFullYear() + '-' + two(d.getMonth() + 1) + '-' + two(d.getDate());
}
var sinceMonday = (now.getDay() + 6) % 7;
for (var i = 1; i <= 7; i++) {
  output['w' + i] = iso(new Date(now.getFullYear(), now.getMonth(), now.getDate() - sinceMonday - 7 + i - 1));
}
for (var j = 1; j <= 28; j++) {
  output['m' + j] = iso(new Date(now.getFullYear(), now.getMonth() - 1, j));
}
output.yesterday = iso(new Date(now.getFullYear(), now.getMonth(), now.getDate() - 1));
