package com.pocketnews.app.data.net

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Cache
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.File
import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class HttpFailure(val code: Int, message: String) : IOException(message)

class FetchedBody(val bytes: ByteArray, val charset: String?, val finalUrl: String)

class Http(context: Context) {

    val client: OkHttpClient = OkHttpClient.Builder()
        .cache(Cache(File(context.cacheDir, "http"), 30L * 1024 * 1024))
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .addInterceptor { chain ->
            val req = chain.request()
            val builder = req.newBuilder()
            if (req.header("User-Agent") == null) builder.header("User-Agent", USER_AGENT)
            if (req.header("Accept-Language") == null) {
                builder.header("Accept-Language", "${Locale.getDefault().toLanguageTag()},el;q=0.8,en;q=0.8,fr;q=0.7")
            }
            chain.proceed(builder.build())
        }
        .build()

    /** Downloads up to [maxBytes] of [url]. Throws [HttpFailure] on non-2xx responses. */
    suspend fun fetch(url: String, accept: String = ACCEPT_HTML, maxBytes: Int = 4 * 1024 * 1024): FetchedBody {
        val request = Request.Builder().url(url).header("Accept", accept).build()
        val response = client.newCall(request).await()
        return withContext(Dispatchers.IO) {
            response.use { resp ->
                if (!resp.isSuccessful) throw HttpFailure(resp.code, "HTTP ${resp.code}")
                val body = resp.body
                val bytes = body.byteStream().use { input -> readUpTo(input, maxBytes) }
                FetchedBody(bytes, body.contentType()?.charset()?.name(), resp.request.url.toString())
            }
        }
    }

    private fun readUpTo(input: java.io.InputStream, max: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        while (out.size() < max) {
            val n = input.read(buf, 0, minOf(buf.size, max - out.size()))
            if (n < 0) break
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    companion object {
        const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0 Mobile Safari/537.36"
        const val ACCEPT_FEED =
            "application/rss+xml, application/atom+xml, application/rdf+xml, application/xml;q=0.9, text/xml;q=0.8, */*;q=0.5"
        const val ACCEPT_HTML = "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8"
    }
}

suspend fun Call.await(): Response = suspendCancellableCoroutine { cont ->
    enqueue(object : Callback {
        override fun onResponse(call: Call, response: Response) = cont.resume(response)
        override fun onFailure(call: Call, e: IOException) {
            if (!cont.isCancelled) cont.resumeWithException(e)
        }
    })
    cont.invokeOnCancellation { runCatching { cancel() } }
}
