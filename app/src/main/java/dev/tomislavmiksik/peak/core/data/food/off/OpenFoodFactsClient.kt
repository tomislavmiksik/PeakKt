package dev.tomislavmiksik.peak.core.data.food.off

import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** A product from Open Food Facts, values per 100 g. */
data class OffProduct(
    val code: String,
    val name: String,
    val nameHr: String?,
    val brand: String?,
    val quantity: String?,
    val kcal: Double,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    /** The front photo's small version (change 0024), when the product has one. */
    val imageUrl: String? = null,
)

/** What an online lookup gave. [Unreachable] covers no network, server errors and our own limit. */
sealed interface OffResult<out T> {
    data class Found<T>(val value: T) : OffResult<T>
    data object NotFound : OffResult<Nothing>
    data object Unreachable : OffResult<Nothing>
}

/**
 * Open Food Facts' read API (change 0019), called directly with Peak's User-Agent, keeping under
 * its limits: 100 product reads and 10 searches a minute. Read-only, no account.
 */
class OpenFoodFactsClient(
    private val callFactory: Call.Factory,
    private val userAgent: String,
    private val clock: Clock,
    private val baseUrl: String = BASE_URL,
) {
    private val productWindow = RateWindow(PRODUCT_LIMIT)
    private val searchWindow = RateWindow(SEARCH_LIMIT)

    suspend fun product(code: String): OffResult<OffProduct> {
        if (!productWindow.tryAcquire(clock.instant())) return OffResult.Unreachable
        val url = "$baseUrl/api/v2/product/$code".toHttpUrl().newBuilder()
            .addQueryParameter("fields", FIELDS)
            .build()
        return when (val body = get(url.toString())) {
            null -> OffResult.Unreachable
            NOT_FOUND_BODY -> OffResult.NotFound
            else -> try {
                val response = json.decodeFromString<ProductResponse>(body)
                response.product?.takeIf { response.status == 1 }?.toProduct(code)
                    ?.let { OffResult.Found(it) } ?: OffResult.NotFound
            } catch (_: SerializationException) {
                OffResult.Unreachable
            } catch (_: IllegalArgumentException) {
                OffResult.Unreachable
            }
        }
    }

    /**
     * The address of [code]'s small front photo (change 0024), for a product whose search row
     * didn't carry it; null when it has none or Open Food Facts can't be reached. Counts as a
     * product read.
     */
    suspend fun photoUrl(code: String): String? {
        if (!productWindow.tryAcquire(clock.instant())) return null
        val url = "$baseUrl/api/v2/product/$code".toHttpUrl().newBuilder()
            .addQueryParameter("fields", PHOTO_FIELDS)
            .build()
        val body = get(url.toString())?.takeIf { it != NOT_FOUND_BODY }
        return try {
            body?.let { json.decodeFromString<ProductResponse>(it).product?.photo() }
        } catch (_: SerializationException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    suspend fun search(terms: String): OffResult<List<OffProduct>> {
        if (!searchWindow.tryAcquire(clock.instant())) return OffResult.Unreachable
        val url = "$baseUrl/cgi/search.pl".toHttpUrl().newBuilder()
            .addQueryParameter("search_terms", terms)
            .addQueryParameter("search_simple", "1")
            .addQueryParameter("json", "1")
            .addQueryParameter("page_size", SEARCH_PAGE.toString())
            .addQueryParameter("fields", FIELDS)
            .build()
        val body = get(url.toString())
        return try {
            body?.let { text ->
                val products = json.decodeFromString<SearchResponse>(text).products
                    .mapNotNull { product -> product.code?.let { product.toProduct(it) } }
                OffResult.Found(products)
            } ?: OffResult.Unreachable
        } catch (_: SerializationException) {
            OffResult.Unreachable
        } catch (_: IllegalArgumentException) {
            OffResult.Unreachable
        }
    }

    /** The body; [NOT_FOUND_BODY] for a 404; null when unreachable or a server error. */
    private suspend fun get(url: String): String? {
        val request = Request.Builder().url(url).header("User-Agent", userAgent).build()
        val call = callFactory.newCall(request)
        return try {
            suspendCancellableCoroutine { continuation ->
                continuation.invokeOnCancellation { call.cancel() }
                call.enqueue(
                    object : Callback {
                        override fun onFailure(call: Call, e: IOException) = continuation.resumeWithException(e)

                        override fun onResponse(call: Call, response: Response) {
                            response.use {
                                try {
                                    continuation.resume(
                                        when {
                                            it.code == HTTP_NOT_FOUND -> NOT_FOUND_BODY
                                            it.isSuccessful -> it.body?.string()
                                            else -> null
                                        },
                                    )
                                } catch (e: IOException) {
                                    continuation.resumeWithException(e)
                                }
                            }
                        }
                    },
                )
            }
        } catch (_: IOException) {
            null
        }
    }

    /** Remembers the times of recent requests and allows [limit] in any minute. */
    private class RateWindow(private val limit: Int) {
        private val times = ArrayDeque<Instant>()

        @Synchronized
        fun tryAcquire(now: Instant): Boolean {
            while (times.isNotEmpty() && Duration.between(times.first(), now) >= MINUTE) times.removeFirst()
            if (times.size >= limit) return false
            times.addLast(now)
            return true
        }
    }

    @Serializable
    private data class ProductResponse(val status: Int = 0, val product: OffProductJson? = null)

    @Serializable
    private data class SearchResponse(val products: List<OffProductJson> = emptyList())

    @Serializable
    private data class OffProductJson(
        val code: String? = null,
        @SerialName("product_name") val name: String? = null,
        @SerialName("product_name_hr") val nameHr: String? = null,
        val brands: String? = null,
        val quantity: String? = null,
        val nutriments: Map<String, kotlinx.serialization.json.JsonElement> = emptyMap(),
        @SerialName("image_front_small_url") val frontSmall: String? = null,
        @SerialName("image_small_url") val small: String? = null,
    ) {
        /** The front photo, else any small photo; only https addresses. */
        fun photo(): String? = listOf(frontSmall, small)
            .firstOrNull { it?.trim()?.startsWith("https://") == true }?.trim()

        fun toProduct(code: String): OffProduct? {
            val values = listOf("energy-kcal_100g", "proteins_100g", "carbohydrates_100g", "fat_100g")
                .map { key -> nutriments[key]?.let(::number) }
            val name = name?.trim()?.takeIf { it.isNotEmpty() } ?: nameHr?.trim()?.takeIf { it.isNotEmpty() }
            if (name == null || values.any { it == null }) return null
            return OffProduct(
                code = code,
                name = name,
                nameHr = nameHr?.trim()?.takeIf { it.isNotEmpty() },
                brand = brands?.split(',')?.firstOrNull()?.trim()?.takeIf { it.isNotEmpty() },
                quantity = quantity?.trim()?.takeIf { it.isNotEmpty() },
                kcal = values[0]!!,
                protein = values[1]!!,
                carbs = values[2]!!,
                fat = values[3]!!,
                imageUrl = photo(),
            )
        }

        private fun number(element: kotlinx.serialization.json.JsonElement): Double? =
            (element as? kotlinx.serialization.json.JsonPrimitive)?.content?.toDoubleOrNull()
                ?.takeIf { it >= 0 }
    }

    companion object {
        const val BASE_URL = "https://world.openfoodfacts.org"
        const val PRODUCT_LIMIT = 100
        const val SEARCH_LIMIT = 10
        private const val SEARCH_PAGE = 20
        private const val HTTP_NOT_FOUND = 404
        private const val NOT_FOUND_BODY = "\u0000not-found"
        private const val PHOTO_FIELDS = "image_front_small_url,image_small_url"
        private const val FIELDS = "code,product_name,product_name_hr,brands,quantity,nutriments,$PHOTO_FIELDS"
        private val MINUTE: Duration = Duration.ofMinutes(1)
        private val json = Json { ignoreUnknownKeys = true }

        fun userAgent(versionName: String, contact: String): String =
            if (contact.isBlank()) "Peak/$versionName (Android)" else "Peak/$versionName (Android; $contact)"
    }
}
