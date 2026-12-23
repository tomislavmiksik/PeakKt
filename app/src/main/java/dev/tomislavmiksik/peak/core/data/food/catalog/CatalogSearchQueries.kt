package dev.tomislavmiksik.peak.core.data.food.catalog

import android.database.Cursor
import android.os.CancellationSignal
import android.os.OperationCanceledException
import androidx.paging.PagingSource
import androidx.room.InvalidationTracker
import androidx.sqlite.db.SimpleSQLiteQuery
import dev.tomislavmiksik.peak.core.di.IoDispatcher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import javax.inject.Inject

/**
 * The catalogue's search and browse as paging sources whose queries stop when they are no longer
 * wanted (change 0024). Search runs on every keystroke: Room's own paging source can't stop a
 * query it started, so on a slow phone every letter's query ran to the end and the list followed
 * the typing seconds late. Here a cancelled load cancels its query through a
 * [CancellationSignal], and the newest text's query runs on its own.
 */
class CatalogSearchQueries @Inject constructor(
    private val database: FoodCatalogDatabase,
    @IoDispatcher private val io: CoroutineDispatcher,
) {

    /** Search for [match] (an FTS query), or browse everything when it is null. */
    fun pagingSource(match: String?, croatian: Boolean, usda: Int, off: Int): PagingSource<Int, CatalogHit> {
        val sql = when {
            match == null && croatian -> CatalogSql.BROWSE_HR
            match == null -> CatalogSql.BROWSE_EN
            croatian -> CatalogSql.SEARCH_HR
            else -> CatalogSql.SEARCH_EN
        }
        val args: List<Any> = listOfNotNull(match, usda, off)
        val source = CatalogPagingSource { offset, limit -> query("$sql LIMIT ? OFFSET ?", args + limit + offset) }
        val observer = object : InvalidationTracker.Observer(CatalogSql.TABLES) {
            override fun onInvalidated(tables: Set<String>) = source.invalidate()
        }
        database.invalidationTracker.addObserver(observer)
        source.registerInvalidatedCallback { database.invalidationTracker.removeObserver(observer) }
        return source
    }

    /** A built-in food with exactly [name] in English (TOM-151). */
    suspend fun foodByName(name: String): CatalogFood? = database.catalogFoodDao().findByName(name)

    /** An Open Food Facts product by barcode (change 0019). */
    suspend fun product(code: String): CatalogProduct? = database.catalogFoodDao().product(code)

    private suspend fun query(sql: String, args: List<Any>): List<CatalogHit> = coroutineScope {
        val signal = CancellationSignal()
        val rows = async(io) {
            try {
                database.openHelper.readableDatabase
                    .query(SimpleSQLiteQuery(sql, args.toTypedArray()), signal)
                    .use { it.hits() }
            } catch (e: OperationCanceledException) {
                throw CancellationException("Search replaced by a newer one", e)
            }
        }
        try {
            rows.await()
        } catch (e: CancellationException) {
            signal.cancel()
            throw e
        }
    }

    private fun Cursor.hits(): List<CatalogHit> {
        val kind = getColumnIndexOrThrow("kind")
        val id = getColumnIndexOrThrow("id")
        val code = getColumnIndexOrThrow("code")
        val name = getColumnIndexOrThrow("name")
        val nameHr = getColumnIndexOrThrow("nameHr")
        val brand = getColumnIndexOrThrow("brand")
        val kcal = getColumnIndexOrThrow("kcal")
        val protein = getColumnIndexOrThrow("protein")
        val carbs = getColumnIndexOrThrow("carbs")
        val fat = getColumnIndexOrThrow("fat")
        return buildList(count) {
            while (moveToNext()) {
                add(
                    CatalogHit(
                        kind = getInt(kind),
                        id = getLong(id),
                        code = if (isNull(code)) null else getString(code),
                        name = getString(name),
                        nameHr = if (isNull(nameHr)) null else getString(nameHr),
                        brand = if (isNull(brand)) null else getString(brand),
                        kcal = getDouble(kcal),
                        protein = getDouble(protein),
                        carbs = getDouble(carbs),
                        fat = getDouble(fat),
                    ),
                )
            }
        }
    }
}
