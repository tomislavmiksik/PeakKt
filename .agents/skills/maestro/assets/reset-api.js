// Resets the mock API to its seed data, so every flow starts from the same state.
// The mock API runs on this computer, and so do flow scripts, so localhost works for
// both platforms. Pass -e API_URL=... to maestro if it runs somewhere else.
var API = typeof API_URL !== 'undefined' && API_URL ? API_URL : 'http://localhost:4000';
var response = http.post(API + '/__reset', { body: '{}' });
if (!response.ok) {
  throw new Error('Mock API reset failed: HTTP ' + response.status + ' ' + response.body);
}
