package com.deepak.offlinenewsapplication.data.remote

import com.deepak.offlinenewsapplication.generated.NEWS_API_KEY
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.DefaultRequest
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.header
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

fun createHttpClient(engine: HttpClientEngine, json: Json): HttpClient = HttpClient(engine) {
    install(ContentNegotiation) { json(json) }
    install(DefaultRequest) { header("X-Api-Key", NEWS_API_KEY) }
    expectSuccess = true
}
