package com.manikandan.ktorext

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.HttpClientEngineConfig
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.okhttp.OkHttp
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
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

private object SharedOkHttpEngineFactory : HttpClientEngineFactory<HttpClientEngineConfig> {
    override fun create(block: HttpClientEngineConfig.() -> Unit): HttpClientEngine =
        OkHttp.create {
            config {
                connectionPool(sharedOkHttpPool)
                dispatcher(sharedOkHttpDispatcher)
            }
            block()
        }
}

actual fun getEngine(): HttpClientEngineFactory<HttpClientEngineConfig> = SharedOkHttpEngineFactory