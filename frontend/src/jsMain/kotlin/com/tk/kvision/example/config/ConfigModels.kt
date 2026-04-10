package com.tk.kvision.example.config

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// ── Metadata ──────────────────────────────────────────────────────────────────

@Serializable
data class MetaResponse(
    val domains: List<String> = emptyList(),
    val applicationsByDomain: Map<String, List<String>> = emptyMap()
)

// ── Properties ────────────────────────────────────────────────────────────────

@Serializable
data class AppConfigResponse(
    val propertyKey: String = "",
    val propertyValue: String = "",
    val updatedBy: String = "",
    val updatedTm: String? = null
)

@Serializable
data class ConfigSyncResponse(
    val versionNumber: Long = 0,
    val updatedBy: String = "",
    val updatedTm: String? = null
)

@Serializable
data class PropertiesWithSyncResponse(
    val properties: List<AppConfigResponse> = emptyList(),
    @SerialName("syncInfo") val sync: ConfigSyncResponse? = null
)

// ── Request bodies ────────────────────────────────────────────────────────────

@Serializable
data class PropertyCreateRequest(
    val propertyKey: String,
    val propertyValue: String,
    val createdBy: String = "admin"
)

@Serializable
data class PropertyUpdateRequest(
    val properties: Map<String, String>,
    val expectedVersionNumber: Long,
    val expectedUpdatedTm: String? = null,
    val updatedBy: String = "admin"
)

// ── Audit ─────────────────────────────────────────────────────────────────────

@Serializable
data class AuditHistoryResponse(
    val versionNumber: Long = 0,
    val propertyKey: String = "",
    val operation: String = "",
    val oldPropertyValue: String? = null,
    val newPropertyValue: String? = null,
    val updatedBy: String = "",
    val updatedTm: String? = null
)

