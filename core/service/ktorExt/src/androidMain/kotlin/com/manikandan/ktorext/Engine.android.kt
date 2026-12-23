package com.manikandan.ktorext

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.HttpClientEngineConfig
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.okhttp.OkHttp
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.Dns
import java.net.Inet6Address
import java.util.concurrent.TimeUnit

private val sharedOkHttpPool: ConnectionPool by lazy {
    ConnectionPool(10, 5, TimeUnit.MINUTES)
}

private val sharedOkHttpDispatcher: Dispatcher by lazy {
    Dispatcher().apply {
        maxRequests = 64
        maxRequestsPerHost = 12
    }
}

private val ipv4FirstDns =
    Dns { hostname ->
        val resolved = Dns.SYSTEM.lookup(hostname)
        resolved.sortedBy { it is Inet6Address }
    }

private object SharedOkHttpEngineFactory : HttpClientEngineFactory<HttpClientEngineConfig> {
    override fun create(block: HttpClientEngineConfig.() -> Unit): HttpClientEngine =
        OkHttp.create {
            config {
                connectionPool(sharedOkHttpPool)
                dispatcher(sharedOkHttpDispatcher)
                dns(ipv4FirstDns)
                connectTimeout(10, TimeUnit.SECONDS)
                readTimeout(20, TimeUnit.SECONDS)
                writeTimeout(20, TimeUnit.SECONDS)
                retryOnConnectionFailure(true)
            }
            block()
        }
}

actual fun getEngine(): HttpClientEngineFactory<HttpClientEngineConfig> = SharedOkHttpEngineFactory