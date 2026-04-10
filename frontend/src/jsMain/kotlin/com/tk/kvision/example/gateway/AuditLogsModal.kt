package com.tk.kvision.example.gateway

import com.tk.kvision.example.shared.ToastType
import com.tk.kvision.example.shared.showToast
import io.kvision.core.KVScope
import io.kvision.core.onClickLaunch
import io.kvision.html.*
import io.kvision.panel.SimplePanel
import kotlinx.coroutines.launch

class AuditLogsModal : SimplePanel() {

    private lateinit var auditTbody: Tbody
    private lateinit var statusSpan: Span

    init {
        addCssClass("fixed")
        addCssClass("inset-0")
        addCssClass("z-50")
        addCssClass("flex")
        addCssClass("items-center")
        addCssClass("justify-center")
        addCssClass("bg-black/50")
        visible = false

        buildDialog()
    }

    fun openAndLoad() {
        visible = true
        getElement()?.asDynamic()?.style?.removeProperty("display")
        KVScope.launch { loadLogs() }
    }

    fun close() {
        visible = false
        getElement()?.asDynamic()?.style?.setProperty("display", "none")
    }

    private fun buildDialog() {
        div(className = "bg-white rounded-xl shadow-2xl w-full max-w-4xl mx-4 flex flex-col overflow-hidden h-[70vh]") {
            // Header
            div(className = "flex items-center justify-between px-6 py-4 border-b border-gray-200 bg-gray-50 flex-shrink-0") {
                div(className = "flex items-center gap-3") {
                    span("Audit Logs", className = "text-lg font-semibold text-gray-800")
                    statusSpan = span("", className = "text-xs text-gray-500")
                }
                button("", icon = "fas fa-times", className = "p-1.5 text-gray-400 hover:text-gray-600 rounded transition-colors") {
                    onClick { close() }
                }
            }

            // Table
            div(className = "flex-1 overflow-auto") {
                table(className = "min-w-full bg-white") {
                    thead(className = "bg-gray-50 sticky top-0 z-10") {
                        tr {
                            th(
                                "Action",
                                className = "px-4 py-3 text-left text-xs font-semibold text-gray-500 uppercase tracking-wider border-b border-gray-200 w-36"
                            )
                            th(
                                "Route",
                                className = "px-4 py-3 text-left text-xs font-semibold text-gray-500 uppercase tracking-wider border-b border-gray-200"
                            )
                            th(
                                "Details",
                                className = "px-4 py-3 text-left text-xs font-semibold text-gray-500 uppercase tracking-wider border-b border-gray-200"
                            )
                            th(
                                "Performed By",
                                className = "px-4 py-3 text-left text-xs font-semibold text-gray-500 uppercase tracking-wider border-b border-gray-200 w-32"
                            )
                            th(
                                "Time",
                                className = "px-4 py-3 text-left text-xs font-semibold text-gray-500 uppercase tracking-wider border-b border-gray-200 w-44"
                            )
                        }
                    }
                    auditTbody = tbody()
                }
            }

            // Footer
            div(className = "flex justify-end items-center gap-3 px-6 py-4 border-t border-gray-200 bg-gray-50 flex-shrink-0") {
                button("Refresh", icon = "fas fa-sync", className = "flex items-center gap-2 px-4 py-2 bg-gray-100 text-gray-700 rounded-md text-sm font-medium hover:bg-gray-200 transition-colors") {
                    onClickLaunch { loadLogs() }
                }
                button("Close", icon = "fas fa-times", className = "flex items-center gap-2 px-4 py-2 bg-gray-100 text-gray-700 rounded-md text-sm font-medium hover:bg-gray-200 transition-colors") {
                    onClick { close() }
                }
            }
        }
    }

    private suspend fun loadLogs() {
        statusSpan.content = "Loading…"
        val logs = GatewayApiService.getChangeLogs(100)
        buildLogsTable(logs)
        statusSpan.content = "${logs.size} entries"
        if (logs.isNotEmpty()) showToast("Audit logs refreshed.", ToastType.SUCCESS)
    }

    private fun buildLogsTable(logs: List<GatewayChangeLog>) {
        auditTbody.removeAll()
        if (logs.isEmpty()) {
            val row = Tr().apply {
                td(className = "px-4 py-10 text-center text-gray-400") {
                    setAttribute("colspan", "5")
                    span("No audit log entries found.")
                }
            }
            auditTbody.add(row)
            return
        }
        logs.forEach { log ->
            auditTbody.add(buildLogRow(log))
        }
    }

    private fun buildLogRow(log: GatewayChangeLog): Tr {
        return Tr("border-b border-gray-100 hover:bg-gray-50 transition-colors").apply {
            // Action badge
            td(className = "px-4 py-3") {
                val action = log.action ?: "—"
                val (bg, txt) = actionBadgeColors(action)
                span(action, className = "inline-flex items-center px-2 py-0.5 rounded text-xs font-medium $bg $txt")
            }
            td(className = "px-4 py-3 text-sm text-gray-700") {
                span(log.routeName ?: "—")
            }
            td(className = "px-4 py-3 text-sm text-gray-600") {
                span(log.details ?: "—")
            }
            td(className = "px-4 py-3 text-sm text-gray-600 whitespace-nowrap") {
                span(log.performedBy ?: "—")
            }
            td(className = "px-4 py-3 text-sm text-gray-500 whitespace-nowrap") {
                span(formatEpoch(log.createdAt))
            }
        }
    }

    private fun actionBadgeColors(action: String): Pair<String, String> = when (action) {
        "CREATE_ROUTE"  -> "bg-green-100" to "text-green-700"
        "UPDATE_ROUTE"  -> "bg-blue-100"  to "text-blue-700"
        "DELETE_ROUTE"  -> "bg-red-100"   to "text-red-700"
        "ENABLE_ROUTE"  -> "bg-green-100" to "text-green-700"
        "DISABLE_ROUTE" -> "bg-yellow-100" to "text-yellow-700"
        "RELOAD_GATEWAY"-> "bg-gray-100"  to "text-gray-700"
        else            -> "bg-gray-100"  to "text-gray-600"
    }

    private fun formatEpoch(epochSeconds: Double?): String {
        if (epochSeconds == null || epochSeconds == 0.0) return "—"
        return try {
            val d: dynamic = js("new Date(epochSeconds * 1000)")
            d.toLocaleString().unsafeCast<String>()
        } catch (_: Exception) {
            epochSeconds.toString()
        }
    }
}

