package dev.tomislavmiksik.peak.core.data.food.catalog

import androidx.paging.PagingSource
import androidx.paging.PagingState

/**
 * Pages of one catalogue query, read with [page] (offset, limit) from the top (change 0024).
 * Unlike Room's paging source, a page read here stops when its load is cancelled, so a search the
 * person has typed past gives way to the newer one at once. It doesn't count the rows first, and
 * a refresh starts again from the top: the catalogue only changes when its food list is refilled.
 */
internal class CatalogPagingSource(
    private val page: suspend (offset: Int, limit: Int) -> List<CatalogHit>,
) : PagingSource<Int, CatalogHit>() {

    override fun getRefreshKey(state: PagingState<Int, CatalogHit>): Int? = null

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, CatalogHit> {
        val offset = params.key ?: 0
        val rows = page(offset, params.loadSize)
        return LoadResult.Page(
            data = rows,
            prevKey = null,
            nextKey = if (rows.size < params.loadSize) null else offset + rows.size,
        )
    }
}
