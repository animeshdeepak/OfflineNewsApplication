package com.deepak.offlinenewsapplication.data.remote

import com.deepak.offlinenewsapplication.data.remote.dto.NewsApiResponseDto
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter

interface NewsApiService {
    suspend fun getTopHeadlines(country: String = "us", pageSize: Int = 100): NewsApiResponseDto
    suspend fun searchEverything(
        query: String,
        sortBy: String = "publishedAt",
        pageSize: Int = 100,
    ): NewsApiResponseDto
}

class NewsApiServiceImpl(private val httpClient: HttpClient) : NewsApiService {
    override suspend fun getTopHeadlines(country: String, pageSize: Int) =
        httpClient.get("https://newsapi.org/v2/top-headlines") {
            parameter("country", country)
            parameter("pageSize", pageSize)
        }.body<NewsApiResponseDto>()

    override suspend fun searchEverything(query: String, sortBy: String, pageSize: Int) =
        httpClient.get("https://newsapi.org/v2/everything") {
            parameter("q", query)
            parameter("sortBy", sortBy)
            parameter("pageSize", pageSize)
        }.body<NewsApiResponseDto>()
}
