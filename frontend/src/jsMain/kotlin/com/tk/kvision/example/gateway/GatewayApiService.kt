package com.tk.kvision.example.gateway

import kotlinx.browser.window
import kotlinx.coroutines.await
import kotlinx.serialization.json.Json
import org.w3c.fetch.RequestInit

object GatewayApiService {

    val json = Json {
        ignoreUnknownKeys = true   // ignore unknown fields like "dedupe-response-headers"
        isLenient = true
        explicitNulls = false      // omit null fields when serialising (cleaner POSTs)
        coerceInputValues = true   // coerce unexpected nulls for non-nullable fields gracefully
        encodeDefaults = true      // always emit fields that equal their default value (e.g. updatedBy="admin")
    }

    private fun makeInit(method: String, body: String? = null): RequestInit {
        val init: dynamic = js("{}")
        init.method = method
        if (body != null) {
            init.headers = js("({'Content-Type': 'application/json'})")
            init.body = body
        }
        return init.unsafeCast<RequestInit>()
    }

    // ── Routes ────────────────────────────────────────────────────────────

    suspend fun listRoutes(): List<GatewayRoute> {
        return try {
            val resp = window.fetch("http://localhost:8080/gateway/admin/routes").await()
            if (!resp.ok) return emptyList()
            val text = resp.text().await()
            json.decodeFromString<List<GatewayRoute>>(text)
        } catch (e: Exception) {
            console.error("listRoutes failed: ${e.message}")
            emptyList()
        }
    }

    suspend fun createRoute(route: GatewayRoute): GatewayRoute {
        val body = json.encodeToString(route)
        val resp = window.fetch("http://localhost:8080/gateway/admin/routes", makeInit("POST", body)).await()
        val text = resp.text().await()
        return json.decodeFromString<GatewayRoute>(text)
    }

    suspend fun updateRoute(id: String, route: GatewayRoute): GatewayRoute {
        val body = json.encodeToString(route)
        val resp = window.fetch("http://localhost:8080/gateway/admin/routes/$id", makeInit("PUT", body)).await()
        val text = resp.text().await()
        return json.decodeFromString<GatewayRoute>(text)
    }

    suspend fun enableRoute(id: String) {
        window.fetch("http://localhost:8080/gateway/admin/routes/$id/enable", makeInit("PATCH")).await()
    }

    suspend fun disableRoute(id: String) {
        window.fetch("http://localhost:8080/gateway/admin/routes/$id/disable", makeInit("PATCH")).await()
    }

    suspend fun deleteRoute(id: String) {
        window.fetch("http://localhost:8080/gateway/admin/routes/$id", makeInit("DELETE")).await()
    }

    // ── Health & reload ───────────────────────────────────────────────────

    suspend fun getHealth(): GatewayHealth? {
        return try {
            val resp = window.fetch("http://localhost:8080/gateway/health").await()
            val text = resp.text().await()
            json.decodeFromString<GatewayHealth>(text)
        } catch (e: Exception) {
            null
        }
    }

    suspend fun reloadGateway(): ReloadResponse {
        val resp = window.fetch("http://localhost:8080/gateway/admin/reload", makeInit("POST")).await()
        val text = resp.text().await()
        return json.decodeFromString<ReloadResponse>(text)
    }

    // ── Audit logs ────────────────────────────────────────────────────────

    suspend fun getChangeLogs(limit: Int = 100): List<GatewayChangeLog> {
        return try {
            val resp = window.fetch("http://localhost:8080/gateway/admin/change-logs?limit=$limit").await()
            val text = resp.text().await()
            val wrapper = json.decodeFromString<ChangeLogsResponse>(text)
            wrapper.logs
        } catch (e: Exception) {
            console.error("getChangeLogs failed: ${e.message}")
            emptyList()
        }
    }
}

