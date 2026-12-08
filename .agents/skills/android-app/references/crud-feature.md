# Adding a CRUD feature: the sample app's items

The kit's sample app (`packs/android-native/sample-app/` in the kit) is the template plus an
items feature: a list, a detail screen, and one form for creating and editing. This page
walks through it in the order you would write a new feature. Paths are under
`app/src/main/kotlin/<package>/`.

## 1. The model and the API (`data/items/`)

`Item.kt`: the record as the API returns it, and what the app sends.

```kotlin
@Serializable
data class Item(val id: Long, val name: String, val quantity: Int, val location: String = "", val notes: String = "")

@Serializable
data class ItemInput(val name: String, val quantity: Int, val location: String, val notes: String)
```

`ItemsApi.kt`: one Retrofit function per endpoint (`GET items?_sort=name`, `GET items/{id}`,
`POST items`, `PATCH items/{id}`, `DELETE items/{id}`). json-server provides all of these
for every top-level key in `mock-api/seed.json`.

## 2. The repository (`data/items/ItemRepository.kt`)

```kotlin
interface ItemRepository {
    val items: Flow<List<Item>?>        // null until the list has loaded once
    fun item(id: Long): Flow<Item?>
    suspend fun refresh()
    suspend fun load(id: Long)
    suspend fun create(input: ItemInput): Item
    suspend fun update(id: Long, input: ItemInput): Item
    suspend fun delete(id: Long)
}
```

`NetworkItemRepository` is a `@Singleton` with a cache, `MutableStateFlow<Map<Long, Item>>`.
Every change updates the cache and reloads the list, so the list, the detail screen and
the form all show what the server saved. `LoadErrors.kt` has `catchingIo { }`, which turns
network, HTTP and parsing failures into a `Result` and rethrows cancellation.

## 3. Wiring (`di/NetworkModule.kt`)

`@Provides fun itemsApi(retrofit: Retrofit): ItemsApi` and, in `RepositoryModule`,
`@Binds fun itemRepository(impl: NetworkItemRepository): ItemRepository`.

## 4. ViewModels (`ui/items/`)

| ViewModel | UI state | Actions |
|---|---|---|
| `ItemsViewModel` | `Loading`, `Error(detail)`, `Loaded(items, refreshing, refreshError)` | `refresh()` |
| `ItemViewModel(id)` | `Loading`, `Error`, `Loaded(item, deleting, deleteError)`, `Deleted` | `load()`, `delete()` |
| `ItemFormViewModel(id?)` | one data class: the four fields, `loading`, `submitted`, `saving`, `saveError`, `saved`; `nameMissing` and `quantityInvalid` derived | field changes, `save()`, `retryLoad()` |

- The list and detail states are `combine(repository…, status)` turned into a `StateFlow`
  with `stateIn`, so they follow the cache.
- `ItemViewModel` and `ItemFormViewModel` take the ID through Hilt's assisted injection.
- The form validates on Save and shows field errors only after the first Save
  (`submitted`), like the Expo sample: name required, quantity a whole number, 0 or more.
- After a successful save or delete, the state says so (`saved = true`, `Deleted`), and the
  route goes back in a `LaunchedEffect`.

## 5. Screens (`ui/items/`)

| Screen | Test tags |
|---|---|
| `ItemsScreen` | `items-screen`, `items-list`, `items-row-<id>`, `items-row-<id>-name`, `items-row-<id>-quantity`, `items-add`, `items-empty`, `items-loading`, `items-error` (+ `-retry`), `items-refresh-error` |
| `ItemScreen` | `item-screen`, `item-name`, `item-quantity`, `item-location`, `item-notes`, `item-edit`, `item-delete`, `item-delete-confirm`, `item-delete-cancel`, `item-delete-error`, `back` |
| `ItemFormScreen` | `item-new-screen` or `item-edit-screen`, `item-form-name`, `item-form-quantity`, `item-form-location`, `item-form-notes`, `item-form-save`, `item-form-error` |

Each screen has a route (ViewModel, effects) and a stateless screen with previews for
every state. Save is in the top bar; Delete asks for confirmation in an `AlertDialog`,
which sets `testTagsAsResourceId` again because it is its own window.

## 6. Navigation (`ui/navigation/AppNavigation.kt`)

Keys `Items`, `ItemDetail(id)`, `NewItem` and `EditItem(id)`, and an `entry<…>` for each in
the `entryProvider`. The list's `onOpen` adds `ItemDetail(id)`; the form's `onDone` removes
the last key.

## 7. Seed data, flows and tests

- `mock-api/seed.json`: the items every flow starts from (`reset-api.js` restores them).
- `.maestro/items/item-create.yaml` and `item-delete.yaml`, plus the smoke flow that checks
  the seed's names and quantities in the list.
- `app/src/test/`: `FakeItemRepository`, ViewModel tests and screenshot tests;
  `app/src/androidTest/`: a Compose UI test of the list.
