package com.tk.kvision.example.config

import com.tk.kvision.example.gateway.GatewayApiService
import kotlinx.browser.window
import kotlinx.coroutines.await
import org.w3c.fetch.RequestInit

object ConfigApiService {

    private val json get() = GatewayApiService.json

    private fun jsonInit(method: String, body: String? = null): RequestInit {
        val init: dynamic = js("{}")
        init.method = method
        if (body != null) {
            init.headers = js("({'Content-Type': 'application/json'})")
            init.body = body
        }
        return init.unsafeCast<RequestInit>()
    }

    // ── Metadata ───────────────────────────────────────────────────────────────

    suspend fun getMetadata(): MetaResponse {
        val resp = window.fetch("/api/config/meta").await()
        val text = resp.text().await()
        if (!resp.ok) throw Exception("HTTP ${resp.status}: $text")
        return json.decodeFromString<MetaResponse>(text)
    }

    // ── Properties ─────────────────────────────────────────────────────────────

    suspend fun getProperties(app: String, domain: String): PropertiesWithSyncResponse {
        val resp = window.fetch("/api/config/properties/$domain/$app").await()
        val text = resp.text().await()
        if (!resp.ok) throw Exception("HTTP ${resp.status}: $text")
        return json.decodeFromString<PropertiesWithSyncResponse>(text)
    }

    suspend fun getConfigSyncInfo(app: String, domain: String): ConfigSyncResponse {
        val resp = window.fetch("/api/config/sync/$domain/$app").await()
        val text = resp.text().await()
        if (!resp.ok) throw Exception("HTTP ${resp.status}: $text")
        return json.decodeFromString<ConfigSyncResponse>(text)
    }

    suspend fun addProperty(app: String, domain: String, request: PropertyCreateRequest): AppConfigResponse {
        val resp = window.fetch(
            "/api/config/properties/$domain/$app",
            jsonInit("POST", json.encodeToString(request))
        ).await()
        val text = resp.text().await()
        if (!resp.ok) throw Exception("HTTP ${resp.status}: $text")
        return json.decodeFromString<AppConfigResponse>(text)
    }

    suspend fun updateProperties(app: String, domain: String, request: PropertyUpdateRequest): PropertiesWithSyncResponse {
        val resp = window.fetch(
            "/api/config/properties/$domain/$app",
            jsonInit("PUT", json.encodeToString(request))
        ).await()
        val text = resp.text().await()
        if (!resp.ok) throw Exception("HTTP ${resp.status}: $text")
        return json.decodeFromString<PropertiesWithSyncResponse>(text)
    }

    suspend fun deleteProperty(app: String, domain: String, key: String): PropertiesWithSyncResponse {
        val resp = window.fetch(
            "/api/config/properties/$domain/$app/$key",
            jsonInit("DELETE")
        ).await()
        val text = resp.text().await()
        if (!resp.ok) throw Exception("HTTP ${resp.status}: $text")
        return json.decodeFromString<PropertiesWithSyncResponse>(text)
    }

    // ── Onboarding ─────────────────────────────────────────────────────────────

    /** [file] is the native browser File object captured from a file-input change event. */
    suspend fun onboardService(domain: String, app: String, file: dynamic): String {
        val formData: dynamic = js("new FormData()")
        formData.append("domain", domain)
        formData.append("application", app)
        formData.append("file", file)
        val init: dynamic = js("{}")
        init.method = "POST"
        init.body = formData
        val resp = window.fetch("/api/config/onboard", init.unsafeCast<RequestInit>()).await()
        val text = resp.text().await()
        if (!resp.ok) throw Exception(text.ifBlank { "Onboarding failed: HTTP ${resp.status}" })
        return text
    }

    // ── Audit ──────────────────────────────────────────────────────────────────

    suspend fun getAuditHistory(app: String, domain: String, limit: Int = 100): List<AuditHistoryResponse> {
        val resp = window.fetch("/api/config/audit/$domain/$app?limit=$limit").await()
        val text = resp.text().await()
        if (!resp.ok) throw Exception("HTTP ${resp.status}: $text")
        return json.decodeFromString<List<AuditHistoryResponse>>(text)
    }
}

