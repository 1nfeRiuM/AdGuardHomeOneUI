package com.infer.adguardhome.core.network

import android.annotation.SuppressLint
import com.infer.adguardhome.data.api.AdGuardApiService
import com.infer.adguardhome.data.local.ServerConfig
import kotlinx.serialization.json.Json
import okhttp3.ConnectionPool
import okhttp3.Credentials
import okhttp3.Dispatcher
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import okio.Buffer
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

@Singleton
class AdGuardClientFactory @Inject constructor(
    private val json: Json,
) {
    private val cache = ConcurrentHashMap<String, AdGuardApiService>()

    private val sharedBaseClient: OkHttpClient by lazy {
        val dispatcher = Dispatcher().apply {
            maxRequests = 64
            maxRequestsPerHost = 16
        }
        OkHttpClient.Builder()
            .dispatcher(dispatcher)
            .connectionPool(ConnectionPool(16, 5, TimeUnit.MINUTES))
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    fun create(server: ServerConfig): AdGuardApiService {
        val cacheKey = "${server.buildBaseUrl()}|${server.username}|${server.password.hashCode()}|${server.trustSelfSigned}"
        return cache.getOrPut(cacheKey) {
            buildService(server)
        }
    }

    fun buildService(server: ServerConfig): AdGuardApiService {
        val authHeader = if (server.username.isNotBlank() || server.password.isNotBlank()) {
            Credentials.basic(server.username, server.password)
        } else null

        val exactJsonMediaType = "application/json".toMediaType()
        val builder = sharedBaseClient.newBuilder()
            .addInterceptor { chain ->
                val original = chain.request()
                val reqBuilder = original.newBuilder()
                    .header("Accept", "application/json")
                if (authHeader != null) {
                    reqBuilder.header("Authorization", authHeader)
                }
                // AdGuard Home strictly checks Content-Type == "application/json" (rejects "; charset=utf-8" with HTTP 415)
                val body = original.body
                val bodyType = body?.contentType()
                if (body != null && bodyType?.type == "application" && bodyType.subtype == "json") {
                    val buffer = Buffer()
                    body.writeTo(buffer)
                    val cleanBody = buffer.readByteArray().toRequestBody(exactJsonMediaType)
                    reqBuilder.method(original.method, cleanBody)
                }
                chain.proceed(reqBuilder.build())
            }

        if (server.trustSelfSigned) {
            configureTrustAllSsl(builder)
        }

        val contentType = "application/json".toMediaType()
        return Retrofit.Builder()
            .baseUrl(server.buildBaseUrl())
            .client(builder.build())
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
            .create(AdGuardApiService::class.java)
    }

    @SuppressLint("TrustAllX509TrustManager", "CustomX509TrustManager")
    private fun configureTrustAllSsl(builder: OkHttpClient.Builder) {
        val trustManager = object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        }
        val sslContext = SSLContext.getInstance("TLS")
        sslContext.init(null, arrayOf<TrustManager>(trustManager), SecureRandom())
        builder.sslSocketFactory(sslContext.socketFactory, trustManager)
        builder.hostnameVerifier { _, _ -> true }
    }
}
