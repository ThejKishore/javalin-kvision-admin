package com.tk.kvision.example.database

import kotlinx.browser.window
import kotlinx.coroutines.await
import kotlinx.serialization.json.Json
import org.w3c.fetch.RequestInit

object DatabaseApiService {

    private const val BASE = "http://localhost:8080"

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
        coerceInputValues = true
        encodeDefaults = true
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

    private suspend fun getText(url: String): String? = try {
        val resp = window.fetch(url).await()
        if (resp.ok) resp.text().await() else null
    } catch (e: Exception) {
        console.error("GET $url failed: ${e.message}")
        null
    }

    // ── Servers ───────────────────────────────────────────────────────────────

    suspend fun listServers(): List<DbServer> {
        val text = getText("$BASE/db/admin/servers") ?: return emptyList()
        return try {
            json.decodeFromString<DbServerListResponse>(text).servers
        } catch (e: Exception) {
            console.error("listServers parse error: ${e.message}")
            emptyList()
        }
    }

    // ── Databases ─────────────────────────────────────────────────────────────

    suspend fun getDatabases(serverId: String): List<DbDatabase> {
        val text = getText("$BASE/db/admin/servers/$serverId/databases") ?: return emptyList()
        return try {
            json.decodeFromString<DbDatabaseListResponse>(text).databases
        } catch (e: Exception) {
            console.error("getDatabases parse error: ${e.message}")
            emptyList()
        }
    }

    // ── Schemas ───────────────────────────────────────────────────────────────

    suspend fun getSchemas(serverId: String, dbName: String): List<DbSchema> {
        val text = getText("$BASE/db/admin/servers/$serverId/databases/$dbName/schemas") ?: return emptyList()
        return try {
            json.decodeFromString<DbSchemaListResponse>(text).schemas
        } catch (e: Exception) {
            console.error("getSchemas parse error: ${e.message}")
            emptyList()
        }
    }

    // ── Tables ────────────────────────────────────────────────────────────────

    suspend fun getTables(serverId: String, dbName: String, schema: String): List<DbTable> {
        val text = getText("$BASE/db/admin/servers/$serverId/databases/$dbName/schemas/$schema/tables") ?: return emptyList()
        return try {
            json.decodeFromString<DbTableListResponse>(text).tables
        } catch (e: Exception) {
            console.error("getTables parse error: ${e.message}")
            emptyList()
        }
    }

    // ── Views ─────────────────────────────────────────────────────────────────

    suspend fun getViews(serverId: String, dbName: String, schema: String): List<DbView> {
        val text = getText("$BASE/db/admin/servers/$serverId/databases/$dbName/schemas/$schema/views") ?: return emptyList()
        return try {
            json.decodeFromString<DbViewListResponse>(text).views
        } catch (e: Exception) {
            console.error("getViews parse error: ${e.message}")
            emptyList()
        }
    }

    // ── Functions ─────────────────────────────────────────────────────────────

    suspend fun getFunctions(serverId: String, dbName: String, schema: String): List<DbFunction> {
        val text = getText("$BASE/db/admin/servers/$serverId/databases/$dbName/schemas/$schema/functions") ?: return emptyList()
        return try {
            json.decodeFromString<DbFunctionListResponse>(text).functions
        } catch (e: Exception) {
            console.error("getFunctions parse error: ${e.message}")
            emptyList()
        }
    }

    // ── Columns ───────────────────────────────────────────────────────────────

    suspend fun getColumns(serverId: String, dbName: String, schema: String, table: String): List<DbColumn> {
        val text = getText("$BASE/db/admin/servers/$serverId/databases/$dbName/schemas/$schema/tables/$table/columns") ?: return emptyList()
        return try {
            json.decodeFromString<DbColumnListResponse>(text).columns
        } catch (e: Exception) {
            console.error("getColumns parse error: ${e.message}")
            emptyList()
        }
    }

    // ── Query execution ───────────────────────────────────────────────────────

    suspend fun executeQuery(serverId: String, dbName: String, sql: String): DbQueryResult {
        return try {
            val request = DbQueryRequest(serverId = serverId, dbName = dbName, sql = sql)
            val body = json.encodeToString(request)
            val resp = window.fetch("$BASE/db/admin/query", makeInit("POST", body)).await()
            val text = resp.text().await()
            json.decodeFromString<DbQueryResult>(text)
        } catch (e: Exception) {
            DbQueryResult(error = e.message ?: "Unknown error")
        }
    }

    // ── Table data ────────────────────────────────────────────────────────────

    suspend fun getTableData(
        serverId: String,
        dbName: String,
        schema: String,
        table: String,
        limit: Int = 100,
        offset: Int = 0
    ): TableDataResponse {
        val url = "$BASE/db/admin/servers/$serverId/databases/$dbName/schemas/$schema/tables/$table/data?limit=$limit&offset=$offset"
        val text = getText(url) ?: return TableDataResponse()
        return try {
            json.decodeFromString<TableDataResponse>(text)
        } catch (e: Exception) {
            console.error("getTableData parse error: ${e.message}")
            TableDataResponse()
        }
    }

    // ── Server stats ──────────────────────────────────────────────────────────

    suspend fun getServerStats(serverId: String): DbStats {
        val text = getText("$BASE/db/admin/servers/$serverId/stats") ?: return DbStats()
        return try {
            json.decodeFromString<DbStats>(text)
        } catch (e: Exception) {
            console.error("getServerStats parse error: ${e.message}")
            DbStats()
        }
    }
}
