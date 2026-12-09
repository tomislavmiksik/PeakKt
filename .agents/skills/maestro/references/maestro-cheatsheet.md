# Maestro cheat sheet

The commands the kit's flows use most, checked against Maestro 2.13. Full reference:
docs.maestro.dev. The Maestro MCP tool `cheat_sheet` returns Maestro's own version.

## Launch and state

```yaml
- launchApp:
    clearState: true          # wipe app data first
    permissions: { all: allow }   # pre-grant permissions so prompts don't block the flow
- stopApp
- openLink: myapp://items/42  # deep link
```

## Finding and tapping

```yaml
- tapOn:
    id: items-add             # testID in React Native
- tapOn: Save                 # visible text (regex); fine for buttons whose copy is under test
- tapOn:
    text: Cable ties
    below: { id: items-search }   # relative selectors when text repeats
- longPressOn: { id: items-row-1 }
- scrollUntilVisible:
    element: { text: Zip ties }
    direction: DOWN
```

## Typing

```yaml
- tapOn: { id: item-name-input }
- inputText: Cable ties
- eraseText: 20               # delete characters; unreliable on prefilled Android fields
- hideKeyboard                # can leave the iOS keyboard open; then tap its return key
- tapOn: return               # the iOS keyboard's return key (or done, next, go)
```

## Assertions and waits

```yaml
- assertVisible: { id: item-qty-value, text: "4" }
- assertNotVisible: { text: Low stock }
- extendedWaitUntil:
    visible: { id: items-list }
    timeout: 10000            # milliseconds; use after anything that hits the network
- assertTrue: ${output.recordId != null}
```

`text:` is a regular expression that must match the whole text: `text: "Updated .* ago"`.
Escape `.`, `(`, `)`, `?` and `+` when you mean them literally.

To prove that something changed, keep the value from before and compare:

```yaml
- copyTextFrom: { id: items-count }
- evalScript: ${output.before = maestro.copiedText}
# … change the data through the API, then refresh
- copyTextFrom: { id: items-count }
- assertTrue: ${maestro.copiedText != output.before}
```

## Network

```yaml
appId: ${APP_ID}
onFlowComplete:               # in the header, above ---: runs even when the flow fails
  - setAirplaneMode: disabled
---
- setAirplaneMode: enabled    # Android emulators only; iOS simulators have no airplane mode
```

## Platform differences

Going back: Android has a system back button, iOS doesn't. On iOS the navigation bar's
back button is labelled with the previous screen's title (even when only the arrow
shows), and you can't give it a test ID. The shared helper handles both:

```yaml
- runFlow:
    file: ../_shared/go-back.yaml
    env:
      BACK_TO: Inventory      # title of the screen you return to
```

Other differences:

```yaml
- runFlow:
    when:
      platform: Android       # or iOS
    commands:
      - back
```

- On iOS, an accessible parent (a `Pressable` row with an `accessibilityLabel`) hides its
  children. Select the row by test ID and check its label:
  `assertVisible: { id: items-row-1, text: "Cable ties, quantity 121" }`. That works on
  Android too, where the label is the view's content description.
- `enabled: false` in a selector checks a disabled button on both platforms.

## JavaScript and the backend

```yaml
- runScript: ../_shared/reset-api.js
- runScript:
    file: ../_shared/create-record.js
    env: { COLLECTION: items, BODY: '{"name": "Cable ties"}' }
- assertVisible: ${output.recordId}
- runScript:
    file: ../_shared/check-record.js          # fails unless the server has quantity 4
    env: { COLLECTION: items, ID: "${output.recordId}", FIELD: quantity, EXPECTED: "4" }
- runScript:
    file: ../_shared/fail-requests.js
    env: { METHOD: PATCH, ROUTE: /items/1 }   # the next PATCH /items/1 answers 500
```

Inside scripts: `http.get/post/put/delete(url, { headers, body })` return
`{ ok, status, body }`; `json(text)` parses; `output.x = …` passes values back to the
flow. Variables given with `-e` on the command line (such as `APP_ID`) and with `env:`
are available as globals. Scripts run on the computer, not on the device.

An expected value from a live backend, worked out from the scenario's definition ("low
stock means a quantity of 2 or less"), not copied from the app's code:

```js
// expected-low-stock.js: API_URL and API_TOKEN come from -e on the command line
var response = http.get(API_URL + '/items', {
  headers: { Authorization: 'Bearer ' + API_TOKEN },
});
if (!response.ok) throw new Error('GET /items failed: HTTP ' + response.status);
output.lowStock = String(json(response.body).filter(function (item) {
  return item.quantity <= 2;
}).length);
```

## Evidence

```yaml
- takeScreenshot: quantity-increase-4   # <flow file name>-<what>; the report shows it next to the scenario
```

## Debugging

| Need | Command |
|---|---|
| See the element tree of the current screen | `maestro --udid <ID> hierarchy`, or the MCP tool `inspect_screen` |
| Check a flow's syntax without a device | `maestro check-syntax .maestro/items/x.yaml` |
| Try commands interactively | `maestro studio` |
| Run one flow on one device | `maestro test --udid <ID> -e APP_ID=<app id> .maestro/items/x.yaml` |
| See device models Maestro can create | `maestro list-devices` |
