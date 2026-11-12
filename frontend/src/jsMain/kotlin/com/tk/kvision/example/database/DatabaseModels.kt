package com.tk.kvision.example.database

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// ── Tree node types ───────────────────────────────────────────────────────────

enum class DbNodeType {
    SERVER, DATABASE, SCHEMA_GROUP, SCHEMA, TABLE_GROUP, TABLE,
    VIEW_GROUP, VIEW, FUNCTION_GROUP, FUNCTION, COLUMN_GROUP, COLUMN
}

data class DbTreeNode(
    val id: String,
    var label: String,
    val type: DbNodeType,
    val icon: String,
    val meta: Map<String, String> = emptyMap(),
    val children: MutableList<DbTreeNode> = mutableListOf(),
    var expanded: Boolean = false,
    var loaded: Boolean = false
)

// ── API models ────────────────────────────────────────────────────────────────

@Serializable
data class DbServer(
    val id: String = "",
    val name: String = "",
    val host: String = "localhost",
    val port: Int = 5432,
    val user: String = "",
    @SerialName("dbName") val dbName: String = "postgres",
    val status: String = "UNKNOWN"
)

@Serializable
data class DbDatabase(
    val name: String = "",
    val owner: String = "",
    val encoding: String = "UTF8",
    val size: String = "0 kB",
    val collation: String = "",
    val tablespace: String = "pg_default"
)

@Serializable
data class DbSchema(
    val name: String = "",
    val owner: String = ""
)

@Serializable
data class DbTable(
    val name: String = "",
    val schema: String = "",
    val owner: String = "",
    @SerialName("rowCount") val rowCount: Long = 0,
    val size: String = "0 kB",
    val tablespace: String = "pg_default"
)

@Serializable
data class DbView(
    val name: String = "",
    val schema: String = "",
    val owner: String = "",
    val definition: String = ""
)

@Serializable
data class DbFunction(
    val name: String = "",
    val schema: String = "",
    val returnType: String = "",
    val language: String = "sql",
    val arguments: String = ""
)

@Serializable
data class DbColumn(
    val name: String = "",
    val type: String = "",
    val nullable: Boolean = true,
    val default: String? = null,
    val position: Int = 0,
    @SerialName("isPrimary") val isPrimary: Boolean = false
)

@Serializable
data class DbQueryResult(
    val columns: List<String> = emptyList(),
    val rows: List<List<String>> = emptyList(),
    @SerialName("durationMs") val durationMs: Long = 0,
    @SerialName("rowCount") val rowCount: Int = 0,
    val error: String? = null
)

@Serializable
data class TableDataResponse(
    val columns: List<String> = emptyList(),
    val rows: List<List<String>> = emptyList(),
    @SerialName("totalRows") val totalRows: Long = 0,
    val offset: Int = 0,
    val limit: Int = 100
)

@Serializable
data class DbStats(
    @SerialName("activeConnections") val activeConnections: Int = 0,
    @SerialName("maxConnections") val maxConnections: Int = 100,
    @SerialName("activeQueries") val activeQueries: Int = 0,
    @SerialName("cacheHitRate") val cacheHitRate: Double = 0.0,
    @SerialName("transactionsPerSec") val transactionsPerSec: Double = 0.0,
    @SerialName("dbVersion") val dbVersion: String = "",
    @SerialName("uptimeSeconds") val uptimeSeconds: Long = 0
)

@Serializable
data class DbServerListResponse(
    val servers: List<DbServer> = emptyList()
)

@Serializable
data class DbDatabaseListResponse(
    val databases: List<DbDatabase> = emptyList()
)

@Serializable
data class DbSchemaListResponse(
    val schemas: List<DbSchema> = emptyList()
)

@Serializable
data class DbTableListResponse(
    val tables: List<DbTable> = emptyList()
)

@Serializable
data class DbViewListResponse(
    val views: List<DbView> = emptyList()
)

@Serializable
data class DbFunctionListResponse(
    val functions: List<DbFunction> = emptyList()
)

@Serializable
data class DbColumnListResponse(
    val columns: List<DbColumn> = emptyList()
)

@Serializable
data class DbQueryRequest(
    @SerialName("serverId") val serverId: String,
    @SerialName("dbName") val dbName: String,
    val sql: String
)
