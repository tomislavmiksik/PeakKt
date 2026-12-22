package dev.tomislavmiksik.peak.core.data.food.off

import dev.tomislavmiksik.peak.testing.MutableClock
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.time.Duration
import java.time.Instant

/** Open Food Facts' terms and answers (change 0019), against a fake server. */
class OpenFoodFactsClientTest {

    private val clock = MutableClock(Instant.parse("2026-12-20T10:00:00Z"))
    private val requests = mutableListOf<Request>()

    /** The server's answer: a status and a body, or null for no network. */
    private var answer: (Request) -> Pair<Int, String>? = { 200 to SKYR }

    private val client = OpenFoodFactsClient(
        callFactory = OkHttpClient.Builder()
            .addInterceptor(
                Interceptor { chain ->
                    val request = chain.request()
                    requests += request
                    val (code, body) = answer(request) ?: throw IOException("Unable to resolve host")
                    Response.Builder()
                        .request(request)
                        .protocol(Protocol.HTTP_1_1)
                        .code(code)
                        .message("")
                        .body(body.toResponseBody("application/json".toMediaType()))
                        .build()
                },
            )
            .build(),
        userAgent = OpenFoodFactsClient.userAgent("1.2.0", "info@example.com"),
        clock = clock,
    )

    @Test
    fun `a product read names Peak and asks only for the fields it uses`() = runTest {
        val result = client.product("3850108031454")

        val product = (result as OffResult.Found).value
        assertEquals("Skyr natur", product.name)
        assertEquals("z bregov", product.brand)
        assertEquals(62.0, product.kcal, 1e-9)
        assertEquals(11.0, product.protein, 1e-9)
        assertEquals(0.2, product.fat, 1e-9)
        val request = requests.single()
        assertEquals("Peak/1.2.0 (Android; info@example.com)", request.header("User-Agent"))
        assertEquals("/api/v2/product/3850108031454", request.url.encodedPath)
        assertEquals(
            "code,product_name,product_name_hr,brands,quantity,nutriments,image_front_small_url,image_small_url",
            request.url.queryParameter("fields"),
        )
        assertEquals("GET", request.method)
    }

    @Test
    fun `a product's photo comes with its values, front photo first`() = runTest {
        answer = { 200 to skyrWith(""""image_small_url":"$OTHER_PHOTO","image_front_small_url":"$FRONT_PHOTO",""") }
        assertEquals(FRONT_PHOTO, (client.product("3850108031454") as OffResult.Found).value.imageUrl)

        answer = { 200 to skyrWith(""""image_small_url":"$OTHER_PHOTO",""") }
        assertEquals(OTHER_PHOTO, (client.product("3850108031454") as OffResult.Found).value.imageUrl)

        answer = { 200 to SKYR }
        assertEquals(null, (client.product("3850108031454") as OffResult.Found).value.imageUrl)
    }

    @Test
    fun `a photo read asks only for the photo, and offline or none is null`() = runTest {
        answer = { 200 to """{"status":1,"product":{"image_front_small_url":"$FRONT_PHOTO"}}""" }
        assertEquals(FRONT_PHOTO, client.photoUrl("3850108031454"))
        val request = requests.single()
        assertEquals("/api/v2/product/3850108031454", request.url.encodedPath)
        assertEquals("image_front_small_url,image_small_url", request.url.queryParameter("fields"))
        assertEquals("Peak/1.2.0 (Android; info@example.com)", request.header("User-Agent"))

        answer = { 200 to """{"status":1,"product":{}}""" }
        assertEquals(null, client.photoUrl("3850108031454"))
        // Only https addresses are shown.
        answer = { 200 to """{"status":1,"product":{"image_front_small_url":"http://example.com/a.jpg"}}""" }
        assertEquals(null, client.photoUrl("3850108031454"))
        answer = { 404 to """{"status":0}""" }
        assertEquals(null, client.photoUrl("3850108031454"))
        answer = { null }
        assertEquals(null, client.photoUrl("3850108031454"))
        answer = { 200 to "<html>" }
        assertEquals(null, client.photoUrl("3850108031454"))
    }

    @Test
    fun `no contact leaves it out of the User-Agent`() {
        assertEquals("Peak/1.2.0 (Android)", OpenFoodFactsClient.userAgent("1.2.0", " "))
    }

    @Test
    fun `an unknown barcode is not found, but no network or a server error is unreachable`() = runTest {
        answer = { 404 to """{"status":0,"status_verbose":"product not found"}""" }
        assertEquals(OffResult.NotFound, client.product("3850999000010"))
        answer = { 200 to """{"status":0}""" }
        assertEquals(OffResult.NotFound, client.product("3850999000010"))
        // A product without kcal or macros can't be logged: the same as not found.
        answer = { 200 to """{"status":1,"product":{"product_name":"Water","nutriments":{}}}""" }
        assertEquals(OffResult.NotFound, client.product("3850999000010"))

        answer = { null }
        assertEquals(OffResult.Unreachable, client.product("3850999000010"))
        answer = { 503 to "busy" }
        assertEquals(OffResult.Unreachable, client.product("3850999000010"))
        answer = { 200 to "<html>" }
        assertEquals(OffResult.Unreachable, client.product("3850999000010"))
    }

    @Test
    fun `searches stay under 10 a minute without asking the server`() = runTest {
        answer = { 200 to """{"products":[${SKYR_PRODUCT.replace("{", "{\"code\":\"3850108031454\",")}]}""" }
        repeat(10) { assertTrue(client.search("skyr") is OffResult.Found) }

        assertEquals(OffResult.Unreachable, client.search("skyr"))
        assertEquals(10, requests.size)
        assertEquals("skyr", requests.last().url.queryParameter("search_terms"))

        clock.now = clock.now.plus(Duration.ofSeconds(61))
        val found = client.search("skyr") as OffResult.Found
        assertEquals("3850108031454", found.value.single().code)
    }

    @Test
    fun `product reads stay under 100 a minute`() = runTest {
        repeat(100) { client.product("3850108031454") }

        assertEquals(OffResult.Unreachable, client.product("3850108031454"))
        assertEquals(100, requests.size)
    }

    /** The Skyr's answer with [fields] (JSON, ending in a comma) added to its product. */
    private fun skyrWith(fields: String) = SKYR.replace("\"quantity\"", "$fields\"quantity\"")

    private companion object {
        const val SKYR_PRODUCT = """{"product_name":"Skyr natur","brands":"z bregov, Ljubljanske mlekarne",""" +
            """"quantity":"200 g","nutriments":{"energy-kcal_100g":62,"proteins_100g":11,""" +
            """"carbohydrates_100g":4,"fat_100g":0.2}}"""
        const val SKYR = """{"status":1,"product":$SKYR_PRODUCT}"""
        const val FRONT_PHOTO = "https://images.openfoodfacts.org/images/products/385/010/803/1454/front_hr.3.200.jpg"
        const val OTHER_PHOTO = "https://images.openfoodfacts.org/images/products/385/010/803/1454/1.200.jpg"
    }
}
