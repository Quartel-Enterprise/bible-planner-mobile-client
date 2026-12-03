package com.quare.bibleplanner.core.provider.supabase.testing

import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpResponseData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf

private val jsonHeaders = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())

fun MockRequestHandleScope.respondJson(
    content: String,
    status: HttpStatusCode = HttpStatusCode.OK,
): HttpResponseData = respond(
    content = content,
    status = status,
    headers = jsonHeaders,
)

// Why: what a signed-out user gets from an endpoint a fake doesn't serve, so the app has nothing to sync or show.
fun MockRequestHandleScope.respondSignedOut(message: String): HttpResponseData = respondJson(
    content = """{"message":"$message"}""",
    status = HttpStatusCode.Unauthorized,
)

fun MockRequestHandleScope.respondNotFound(): HttpResponseData = respondJson(
    content = """{"message":"Not found"}""",
    status = HttpStatusCode.NotFound,
)
