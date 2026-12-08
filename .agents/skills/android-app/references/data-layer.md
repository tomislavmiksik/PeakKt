# The data layer

## Repositories

One repository per kind of data, behind an interface, so tests can use a fake. It:

- exposes data as `Flow`s that screens observe, and changes as suspending functions;
- keeps a cache (in memory, or a database) so every screen shows the same values;
- throws on failure; the ViewModel turns the failure into an error state.

The sample's `NetworkItemRepository` keeps items in a `MutableStateFlow<Map<Long, Item>>`.
`items` is `null` until the list loads once, so "not loaded" and "empty" stay different.

## Networking (Retrofit and kotlinx.serialization)

```kotlin
interface ItemsApi {
    @GET("items?_sort=name") suspend fun list(): List<Item>
    @PATCH("items/{id}") suspend fun update(@Path("id") id: Long, @Body input: ItemInput): Item
}
```

- Models are `@Serializable data class`es; give optional fields defaults.
- `Json { ignoreUnknownKeys = true }`, so a new field from the server doesn't break old apps.
- OkHttp timeouts are set in `di/NetworkModule.kt`; logging only in debug builds
  (`BuildConfig.DEBUG`), and never at `BODY` level for requests that carry tokens.
- Retrofit and OkHttp ship their own R8 rules; the e2e build's flows catch a missing one.
- Authentication (tokens, refresh, where they are stored) is the developer's decision. Store
  tokens with DataStore and Tink encryption or the Android Keystore, never in plain
  `SharedPreferences`, and add the header with an OkHttp `Interceptor`.

## Errors

Catch the failures that come from outside, and nothing else:

```kotlin
try { … } catch (e: CancellationException) { throw e }
catch (e: IOException) { … }        // no network, timeout
catch (e: HttpException) { … }      // 4xx, 5xx
catch (e: SerializationException) { … } // unexpected response
```

The sample wraps this in `catchingIo { }`. A failure becomes an error state with a retry,
never an empty list or a zero.

## Coroutines

- Launch in `viewModelScope`; it is cancelled with the ViewModel.
- Never `GlobalScope`. Work that must outlive the screen goes to WorkManager.
- Inject dispatchers (`@IoDispatcher`); `withContext(ioDispatcher)` around blocking work.
  Retrofit's and Room's suspend functions are already safe to call from the main thread.
- Parallel reads: `coroutineScope { val a = async { … }; val b = async { … }; a.await() to b.await() }`.
  If one fails, the other is cancelled and the failure reaches your `catch`.
- One load per screen at a time: keep the `Job`, cancel it before starting a new one, or
  check that a result still belongs to the latest request.

## Room (records on the device)

Storing data on the device is the developer's decision (offline use, conflicts, the Data
safety form). Once decided:

1. Add `androidx.room:room-runtime`, `room-ktx`, `room-compiler` (with `ksp(…)`) and the
   `androidx.room` Gradle plugin to the catalog, at the latest stable version.
2. `room { schemaDirectory("$projectDir/schemas") }` in `app/build.gradle.kts`, and commit
   the exported schemas: migrations are tested against them.
3. An `@Entity`, a `@Dao` with `Flow`-returning queries and `suspend` writes, and a
   `@Database`, provided as a `@Singleton` in a Hilt module.
4. The repository reads from the DAO's `Flow` and writes the API's results into Room
   (offline first), or only caches. Say which in `design.md`.
5. Every schema change needs a migration (or `fallbackToDestructiveMigration`, which deletes
   the users' data: the developer decides).

## DataStore (settings and small values)

`androidx.datastore:datastore-preferences` for key-value settings. One instance per file,
created once (`preferencesDataStore(name = "settings")` at the top level, or a Hilt
`@Singleton`). Read with `dataStore.data.map { it[KEY] }`, write with `dataStore.edit { }`.
Never `SharedPreferences` for new code.

## WorkManager (work that must finish)

For uploads or sync that must complete even if the user leaves the app. It changes battery
use and may need a notification; put it to the developer first.

1. `androidx.work:work-runtime-ktx`, `androidx.hilt:hilt-work`, and `androidx.hilt:hilt-compiler` with `ksp(…)`.
2. A `@HiltWorker class SyncWorker @AssistedInject constructor(@Assisted context: Context, @Assisted params: WorkerParameters, …) : CoroutineWorker(context, params)`.
3. The application implements `Configuration.Provider` with Hilt's `HiltWorkerFactory`, and
   the manifest removes WorkManager's default initializer
   (`tools:node="remove"` on `androidx.work.WorkManagerInitializer`).
4. Enqueue with constraints (`NetworkType.CONNECTED`) and a unique name, so it isn't queued
   twice.
