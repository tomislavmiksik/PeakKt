// Today's date the way Home's header writes it in English: "Tuesday, December 8".
// Runs on the computer, so the computer and the emulator need the same date and time zone.
var days = ['Sunday', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday'];
var months = ['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August',
  'September', 'October', 'November', 'December'];
var d = new Date();
output.today = days[d.getDay()] + ', ' + months[d.getMonth()] + ' ' + d.getDate();
