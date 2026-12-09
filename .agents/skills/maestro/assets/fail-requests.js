// Makes the mock API fail the next matching requests, so a flow can check an error state.
// Usage in a flow:
//   - runScript:
//       file: ../_shared/fail-requests.js
//       env:
//         METHOD: PATCH          # optional; any method when empty
//         ROUTE: /items/1        # optional; any path when empty
//         STATUS: "500"          # optional, default 500
//         COUNT: "1"             # optional, default 1
// Requests made after COUNT failures behave normally again; reset-api.js clears it too.
var API = typeof API_URL !== 'undefined' && API_URL ? API_URL : 'http://localhost:4000';
var failure = {
  status: Number(typeof STATUS !== 'undefined' && STATUS ? STATUS : 500),
  count: Number(typeof COUNT !== 'undefined' && COUNT ? COUNT : 1),
};
if (typeof METHOD !== 'undefined' && METHOD) {
  failure.method = METHOD;
}
if (typeof ROUTE !== 'undefined' && ROUTE) {
  failure.path = ROUTE;
}
var response = http.post(API + '/__fail', {
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify(failure),
});
if (!response.ok) {
  throw new Error('Setting up the failure in the mock API failed: HTTP ' + response.status + ' ' + response.body);
}
