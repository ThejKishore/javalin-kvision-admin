package com.tk.kvision.example.gateway

import com.tk.kvision.example.shared.ToastType
import com.tk.kvision.example.shared.showToast
import io.kvision.core.KVScope
import io.kvision.core.onClickLaunch
import io.kvision.html.*
import io.kvision.panel.SimplePanel
import kotlinx.coroutines.launch

class AuditLogsModal : SimplePanel() {

    // ── CSS constants ──────────────────────────────────────────────────────
    private val dialogWrapperCss  = "bg-white rounded-xl shadow-2xl w-full max-w-4xl mx-4 flex flex-col overflow-hidden h-[70vh]"
    private val dialogHeaderCss   = "flex items-center justify-between px-6 py-4 border-b border-gray-200 bg-gray-50 flex-shrink-0"
    private val headerLeftCss     = "flex items-center gap-3"
    private val titleCss          = "text-lg font-semibold text-gray-800"
    private val statusCss         = "text-xs text-gray-500"
    private val closeBtnCss       = "p-1.5 text-gray-400 hover:text-gray-600 rounded transition-colors"
    private val tableContainerCss = "flex-1 overflow-auto"
    private val theadCss          = "bg-gray-50 sticky top-0 z-10"
    private val thBaseCss         = "px-4 py-3 text-left text-xs font-semibold text-gray-500 uppercase tracking-wider border-b border-gray-200"
    private val dialogFooterCss   = "flex justify-end items-center gap-3 px-6 py-4 border-t border-gray-200 bg-gray-50 flex-shrink-0"
    private val secondaryBtnCss   = "flex items-center gap-2 px-4 py-2 bg-gray-100 text-gray-700 rounded-md text-sm font-medium hover:bg-gray-200 transition-colors"
    private val emptyTdCss        = "px-4 py-10 text-center text-gray-400"
    private val rowCss            = "border-b border-gray-100 hover:bg-gray-50 transition-colors"
    private val cellCss           = "px-4 py-3"
    private val textCellCss       = "px-4 py-3 text-sm text-gray-700"
    private val detailsCellCss    = "px-4 py-3 text-sm text-gray-600"
    private val metaCellCss       = "px-4 py-3 text-sm text-gray-600 whitespace-nowrap"
    private val timeCellCss       = "px-4 py-3 text-sm text-gray-500 whitespace-nowrap"
    private val actionBadgeCss     = "inline-flex items-center px-2 py-0.5 rounded text-xs font-medium"
    private val tableWidthCss      = "min-w-full bg-white"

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
        div(className = dialogWrapperCss) {
            // Header
            div(className = dialogHeaderCss) {
                div(className = headerLeftCss) {
                    span("Audit Logs", className = titleCss)
                    statusSpan = span("", className = statusCss)
                }
                button("", icon = "fas fa-times", className = closeBtnCss) {
                    onClick { close() }
                }
            }

            // Table
            div(className = tableContainerCss) {
                table(className = tableWidthCss) {
                    thead(className = theadCss) {
                        tr {
                            th("Action",       className = "$thBaseCss w-36")
                            th("Route",        className = thBaseCss)
                            th("Details",      className = thBaseCss)
                            th("Performed By", className = "$thBaseCss w-32")
                            th("Time",         className = "$thBaseCss w-44")
                        }
                    }
                    auditTbody = tbody()
                }
            }

            // Footer
            div(className = dialogFooterCss) {
                button("Refresh", icon = "fas fa-sync", className = secondaryBtnCss) {
                    onClickLaunch { loadLogs() }
                }
                button("Close", icon = "fas fa-times", className = secondaryBtnCss) {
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
                td(className = emptyTdCss) {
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
        return Tr(rowCss).apply {
            // Action badge
            td(className = cellCss) {
                val action = log.action ?: "—"
                val (bg, txt) = actionBadgeColors(action)
                span(action, className = "$actionBadgeCss $bg $txt")
            }
            td(className = textCellCss) {
                span(log.routeName ?: "—")
            }
            td(className = detailsCellCss) {
                span(log.details ?: "—")
            }
            td(className = metaCellCss) {
                span(log.performedBy ?: "—")
            }
            td(className = timeCellCss) {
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
