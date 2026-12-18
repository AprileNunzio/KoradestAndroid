package com.nunziotech.koradest.core.notices

import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import okhttp3.ConnectionSpec
import okhttp3.OkHttpClient
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import okhttp3.TlsVersion

@Singleton
class NoticeFetcher internal constructor(
    private val client: OkHttpClient,
    private val feedUrl: String,
) {
    @Inject
    constructor() : this(defaultClient(), NoticeConfig.FeedUrl)

    fun fetch(bypassCache: Boolean = false): String? {
        if (!feedUrl.startsWith("https://")) return null
        val builder = Request.Builder().header("Accept", "application/json").get()
        if (bypassCache) {
            val url = feedUrl.toHttpUrl().newBuilder()
                .addQueryParameter("t", System.currentTimeMillis().toString())
                .build()
            builder.url(url).header("Cache-Control", "no-cache, no-store").header("Pragma", "no-cache")
        } else {
            builder.url(feedUrl)
        }
        val request = builder.build()
        return try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val source = response.body.source()
                if (source.request(NoticeConfig.MaxFeedBytes + 1)) return null
                source.readUtf8()
            }
        } catch (_: IOException) {
            null
        }
    }

    internal companion object {
        fun defaultClient(): OkHttpClient {
            val tls = ConnectionSpec.Builder(ConnectionSpec.RESTRICTED_TLS)
                .tlsVersions(TlsVersion.TLS_1_3, TlsVersion.TLS_1_2)
                .build()
            return OkHttpClient.Builder()
                .connectionSpecs(listOf(tls))
                .followRedirects(false)
                .followSslRedirects(false)
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .callTimeout(40, TimeUnit.SECONDS)
                .build()
        }
    }
}
