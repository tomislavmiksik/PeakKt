// Reads one record back through the API and checks one of its fields, so a flow proves
// that a change was saved on the server and not only shown on the screen.
// Usage in a flow:
//   - runScript:
//       file: ../_shared/check-record.js
//       env:
//         COLLECTION: items
//         ID: ${output.recordId}
//         FIELD: quantity
//         EXPECTED: "4"
// FIELD is a top-level field. Values are compared as text, so 4 on the server matches "4".
var API = typeof API_URL !== 'undefined' && API_URL ? API_URL : 'http://localhost:4000';
var response = http.get(API + '/' + COLLECTION + '/' + ID);
if (!response.ok) {
  throw new Error('Reading ' + COLLECTION + '/' + ID + ' failed: HTTP ' + response.status + ' ' + response.body);
}
var actual = json(response.body)[FIELD];
if (String(actual) !== String(EXPECTED)) {
  throw new Error(COLLECTION + '/' + ID + ' has ' + FIELD + ' ' + JSON.stringify(actual) +
    ' on the server; the flow expected ' + JSON.stringify(String(EXPECTED)));
}
