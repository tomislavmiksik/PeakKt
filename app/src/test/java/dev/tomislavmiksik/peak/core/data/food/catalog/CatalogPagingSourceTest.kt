package dev.tomislavmiksik.peak.core.data.food.catalog

import androidx.paging.PagingConfig
import androidx.paging.PagingSource.LoadParams
import androidx.paging.PagingSource.LoadResult
import androidx.paging.PagingState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogPagingSourceTest {

    private val rows = (0 until 95).map { hit(it.toLong()) }
    private val asked = mutableListOf<Pair<Int, Int>>()
    private val source = CatalogPagingSource { offset, limit ->
        asked += offset to limit
        rows.drop(offset).take(limit)
    }

    @Test
    fun `pages follow each other from the top until a short page ends the list`() = runTest {
        val first = source.load(LoadParams.Refresh(key = null, loadSize = 40, placeholdersEnabled = false))
            as LoadResult.Page
        assertEquals(rows.take(40), first.data)
        assertNull(first.prevKey)
        assertEquals(40, first.nextKey)

        val second = source.load(LoadParams.Append(key = 40, loadSize = 40, placeholdersEnabled = false))
            as LoadResult.Page
        assertEquals(80, second.nextKey)

        val last = source.load(LoadParams.Append(key = 80, loadSize = 40, placeholdersEnabled = false))
            as LoadResult.Page
        assertEquals(rows.drop(80), last.data)
        assertNull(last.nextKey)
        assertEquals(listOf(0 to 40, 40 to 40, 80 to 40), asked)
    }

    @Test
    fun `a refresh starts again from the top`() {
        assertNull(source.getRefreshKey(PagingState(emptyList(), 30, PagingConfig(40), 0)))
    }

    @Test
    fun `cancelling a load cancels its page read`() = runTest {
        val stopped = CompletableDeferred<Unit>()
        val slow = CatalogPagingSource { _, _ ->
            try {
                awaitCancellation()
            } finally {
                stopped.complete(Unit)
            }
        }
        val load = launch { slow.load(LoadParams.Refresh(key = null, loadSize = 40, placeholdersEnabled = false)) }
        runCurrent()
        load.cancel()
        runCurrent()
        assertTrue(stopped.isCompleted)
    }

    private fun hit(id: Long) = CatalogHit(
        kind = CatalogHit.USDA, id = id, code = null, name = "Food $id", nameHr = null, brand = null,
        kcal = 100.0, protein = 1.0, carbs = 2.0, fat = 3.0,
    )
}
