package dev.tomislavmiksik.peak.core.data.food.catalog

import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Fetches food list files over HTTPS from the build's address (TOM-116, F1). */
class OkHttpFoodListRemote(
    private val baseUrl: String,
    private val userAgent: String,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .build(),
) : FoodListRemote {

    override suspend fun fetch(path: String): ByteArray? {
        val request = Request.Builder()
            .url("${baseUrl.trimEnd('/')}/$path")
            .header("User-Agent", userAgent)
            .build()
        val call = client.newCall(request)
        return suspendCancellableCoroutine { continuation ->
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(
                object : Callback {
                    override fun onFailure(call: Call, e: IOException) = continuation.resumeWithException(e)

                    override fun onResponse(call: Call, response: Response) {
                        response.use {
                            when {
                                it.code == HTTP_NOT_FOUND -> continuation.resume(null)
                                !it.isSuccessful -> continuation.resumeWithException(IOException("HTTP ${it.code}"))
                                else -> try {
                                    continuation.resume(it.body?.bytes())
                                } catch (e: IOException) {
                                    continuation.resumeWithException(e)
                                }
                            }
                        }
                    }
                },
            )
        }
    }

    private companion object {
        const val TIMEOUT_SECONDS = 15L
        const val HTTP_NOT_FOUND = 404
    }
}
