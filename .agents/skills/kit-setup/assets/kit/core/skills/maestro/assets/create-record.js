// Creates one record through the API so a flow can start from known data.
// Usage in a flow:
//   - runScript:
//       file: ../_shared/create-record.js
//       env:
//         COLLECTION: items
//         BODY: '{"name": "Cable ties", "quantity": 3}'
// The new record's id is available afterwards as ${output.recordId}.
var API = typeof API_URL !== 'undefined' && API_URL ? API_URL : 'http://localhost:4000';
var response = http.post(API + '/' + COLLECTION, {
  headers: { 'Content-Type': 'application/json' },
  body: BODY,
});
if (!response.ok) {
  throw new Error('Creating a record in ' + COLLECTION + ' failed: HTTP ' + response.status + ' ' + response.body);
}
output.recordId = json(response.body).id;
