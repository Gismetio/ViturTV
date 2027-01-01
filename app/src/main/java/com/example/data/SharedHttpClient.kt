package com.example.data

import java.util.concurrent.TimeUnit
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient

/**
 * Single lazy-initialized HTTP client shared across repositories, Smart Home, diagnostics, and image loading
 * so DNS, TCP connections, TLS sessions, and dispatcher threads are reused instead of duplicating 4-5 pools
 * during Android TV cold start.
 */
object SharedHttpClient {
  private val sharedConnectionPool: ConnectionPool = ConnectionPool(5, 30, TimeUnit.SECONDS)

  val base: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectionPool(sharedConnectionPool)
      .dispatcher(
        Dispatcher().apply {
          maxRequests = 16
          maxRequestsPerHost = 6
        }
      )
      .connectTimeout(3, TimeUnit.SECONDS)
      .readTimeout(4, TimeUnit.SECONDS)
      .writeTimeout(4, TimeUnit.SECONDS)
      .retryOnConnectionFailure(true)
      .followRedirects(true)
      .followSslRedirects(true)
      .build()
  }
}
