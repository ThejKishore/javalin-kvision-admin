package com.tk.kvision.example.gateway

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GatewayTarget(
    val url: String = "",
    val weight: Int = 1,
    @SerialName("header-match-name") val headerMatchName: String? = null,
    @SerialName("header-match-value") val headerMatchValue: String? = null
)

@Serializable
data class RateLimitPolicy(
    val enabled: Boolean = false,
    @SerialName("requests-per-second") val requestsPerSecond: Int = 100,
    val burst: Int = 20,
    @SerialName("timeout-duration-ms") val timeoutDurationMs: Int = 0
)

@Serializable
data class CircuitBreakerPolicy(
    val enabled: Boolean = false,
    @SerialName("failure-rate-threshold") val failureRateThreshold: Int = 50,
    @SerialName("wait-duration-seconds") val waitDurationSeconds: Int = 60,
    @SerialName("sliding-window-size") val slidingWindowSize: Int = 10
)

@Serializable
data class CachePolicy(
    val enabled: Boolean = false,
    @SerialName("ttl-seconds") val ttlSeconds: Int = 300,
    @SerialName("cache-key-strategy") val cacheKeyStrategy: String = "METHOD_PATH_QUERY"
)

@Serializable
data class HeaderRules(
    @SerialName("add-request") val addRequest: Map<String, String> = emptyMap(),
    @SerialName("add-response") val addResponse: Map<String, String> = emptyMap(),
    @SerialName("exclude-request") val excludeRequest: List<String> = emptyList(),
    @SerialName("exclude-response") val excludeResponse: List<String> = emptyList()
)

@Serializable
data class GatewayRoute(
    val id: String = "",
    val name: String = "",
    @SerialName("path-pattern") val pathPattern: String = "",
    @SerialName("routing-type") val routingType: String = "PATH",
    @SerialName("load-balancer-type") val loadBalancerType: String = "ROUND_ROBIN",
    @SerialName("strip-prefix") val stripPrefix: String? = null,
    @SerialName("timeout-ms") val timeoutMs: Int = 5000,
    @SerialName("header-match-name") val headerMatchName: String? = null,
    @SerialName("header-match-value") val headerMatchValue: String? = null,
    val enabled: Boolean = true,
    val targets: List<GatewayTarget> = emptyList(),
    @SerialName("rate-limit-policy") val rateLimitPolicy: RateLimitPolicy? = null,
    @SerialName("circuit-breaker-policy") val circuitBreakerPolicy: CircuitBreakerPolicy? = null,
    @SerialName("cache-policy") val cachePolicy: CachePolicy? = null,
    @SerialName("audit-enabled") val auditEnabled: Boolean = false,
    @SerialName("audit-store") val auditStore: String = "database",
    @SerialName("header-rules") val headerRules: HeaderRules = HeaderRules(),
    @SerialName("auth-forward-headers") val authForwardHeaders: List<String> = emptyList()
)

@Serializable
data class GatewayHealth(
    val status: String = "UNKNOWN"
)

@Serializable
data class GatewayChangeLog(
    val action: String? = null,
    @SerialName("route-name") val routeName: String? = null,
    val details: String? = null,
    @SerialName("performed-by") val performedBy: String? = null,
    @SerialName("created-at") val createdAt: Double? = null
)

@Serializable
data class ChangeLogsResponse(
    val logs: List<GatewayChangeLog> = emptyList()
)

@Serializable
data class ReloadResponse(
    val routes: Int = 0
)

