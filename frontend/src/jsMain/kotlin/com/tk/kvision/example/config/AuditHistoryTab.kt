package com.tk.kvision.example.config

import com.tk.kvision.example.shared.ToastType
import com.tk.kvision.example.shared.showToast
import io.kvision.core.KVScope
import io.kvision.core.onClickLaunch
import io.kvision.core.onInput
import io.kvision.form.select.SelectInput
import io.kvision.form.select.selectInput
import io.kvision.html.*
import io.kvision.panel.SimplePanel
import kotlinx.coroutines.launch

class AuditHistoryTab : SimplePanel() {

    // ── CSS constants ──────────────────────────────────────────────────────
    private val selectCss       = "border border-gray-300 rounded-md px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500 bg-white min-w-[160px]"
    private val labelCss        = "block text-xs font-semibold text-gray-600 mb-1 uppercase tracking-wide"
    private val cardCss         = "bg-white rounded-lg shadow-sm border border-gray-200 p-4"
    private val primaryBtn      = "flex items-center gap-2 px-4 py-2 bg-indigo-600 text-white rounded-md text-sm font-medium hover:bg-indigo-700 transition-colors"
    private val tableContainerCss = "bg-white rounded-lg shadow-sm border border-gray-200 overflow-x-auto"
    private val theadCss        = "bg-gray-50 border-b border-gray-200"
    private val thCss           = "px-4 py-3 text-left text-xs font-semibold text-gray-500 uppercase tracking-wider whitespace-nowrap"
    private val rowCss          = "border-b border-gray-100 hover:bg-gray-50"
    private val cellCss         = "px-4 py-3"
    private val versionCellCss  = "px-4 py-3 text-xs font-mono text-gray-600"
    private val keyBadgeCss     = "font-mono text-xs bg-gray-100 text-gray-800 px-2 py-1 rounded whitespace-nowrap"
    private val badgeCss        = "inline-flex items-center px-2 py-0.5 rounded text-xs font-semibold"
    private val oldValueCss     = "font-mono text-xs bg-gray-50 text-gray-500 px-2 py-0.5 rounded"
    private val newValueCss     = "font-mono text-xs bg-gray-50 text-gray-700 px-2 py-0.5 rounded"
    private val metaCellCss     = "px-4 py-3 text-xs text-gray-500"
    private val timestampCellCss = "px-4 py-3 text-xs text-gray-500 whitespace-nowrap"
    private val emptyTdCss      = "px-4 py-10 text-center text-gray-400 text-sm"
    private val selectorRowCss   = "flex items-end gap-3 flex-wrap"
    private val flexEndCss       = "flex items-end"
    private val tableWidthCss    = "min-w-full"

    private lateinit var domainSel: SelectInput
    private lateinit var appSel: SelectInput
    private lateinit var auditTbody: Tbody
    private var meta: MetaResponse? = null

    init {
        addCssClass("p-4")
        addCssClass("space-y-4")
        buildUI()
        KVScope.launch { loadMeta() }
    }

    private fun buildUI() {
        // ── Domain / App selector ──────────────────────────────────────────
        div(className = cardCss) {
            div(className = selectorRowCss) {
                div {
                    span("Domain", className = labelCss)
                    domainSel = selectInput(
                        options = listOf("" to "— select domain —"),
                        value = "", className = selectCss
                    ) {
                        onInput {
                            // Read directly from the DOM — KVision's stored `value` may still
                            // hold the previous selection at this point in the event cycle.
                            val selectedDomain = getElement()?.asDynamic()?.value?.unsafeCast<String>() ?: ""
                            // Sync KVision state immediately so any re-render triggered below
                            // does NOT reset domainSel back to the placeholder.
                            value = selectedDomain
                            appSel.options = listOf("" to "— Loading… —")
                            appSel.value = ""
                            if (selectedDomain.isNotBlank()) {
                                KVScope.launch { loadAppsForDomain(selectedDomain) }
                            } else {
                                appSel.options = listOf("" to "— select app —")
                            }
                        }
                    }
                }
                div {
                    span("Application", className = labelCss)
                    appSel = selectInput(
                        options = listOf("" to "— select app —"),
                        value = "", className = selectCss
                    )
                }
                div(className = flexEndCss) {
                    button("Load History", icon = "fas fa-history", className = primaryBtn) {
                        onClickLaunch { loadHistory() }
                    }
                }
            }
        }

        // ── Audit table ────────────────────────────────────────────────────
        div(className = tableContainerCss) {
            table(className = tableWidthCss) {
                thead(className = theadCss) {
                    tr {
                        listOf("Version", "Property Key", "Operation", "Old Value", "New Value", "Updated By", "Updated At")
                            .forEach { h -> th(h, className = thCss) }
                    }
                }
                auditTbody = tbody()
            }
        }
    }

    // ── Metadata ───────────────────────────────────────────────────────────

    private suspend fun loadMeta() {
        try {
            val m = ConfigApiService.getMetadata().also { meta = it }
            domainSel.options = listOf("" to "— select domain —") + m.domains.map { it to it }
        } catch (e: Exception) {
            console.error("AuditHistoryTab.loadMeta: ${e.message}")
        }
    }

    /**
     * Fetches fresh metadata from the server so the app list is never stale.
     * The network suspension lets the "Loading…" placeholder render before options arrive.
     */
    private suspend fun loadAppsForDomain(domain: String) {
        try {
            val m = ConfigApiService.getMetadata().also { meta = it }
            // Only update the app select — never touch domainSel here or it resets the user's selection
            val apps = m.applicationsByDomain[domain] ?: emptyList()
            appSel.options = listOf("" to "— select app —") + apps.map { it to it }
            appSel.value = ""
        } catch (e: Exception) {
            appSel.options = listOf("" to "— select app —")
            console.error("AuditHistoryTab.loadAppsForDomain: ${e.message}")
        }
    }

    // ── Load / render ──────────────────────────────────────────────────────

    private suspend fun loadHistory() {
        val domain = domainSel.value?.takeIf { it.isNotBlank() } ?: return showToast("Please select a domain", ToastType.WARNING).let {}
        val app = appSel.value?.takeIf { it.isNotBlank() } ?: return showToast("Please select an application", ToastType.WARNING).let {}
        try {
            val records = ConfigApiService.getAuditHistory(app, domain)
            rebuildTable(records)
            if (records.isEmpty()) showToast("No audit history found for $app / $domain", ToastType.INFO)
        } catch (e: Exception) {
            showToast("Failed to load audit history: ${e.message}", ToastType.ERROR)
        }
    }

    private fun rebuildTable(records: List<AuditHistoryResponse>) {
        auditTbody.removeAll()
        if (records.isEmpty()) auditTbody.add(emptyRow(7, "No audit records found."))
        else records.forEach { auditTbody.add(buildRow(it)) }
    }

    private fun buildRow(rec: AuditHistoryResponse): Tr =
        Tr(rowCss).apply {
            td(className = versionCellCss) { span(rec.versionNumber.toString()) }
            td(className = cellCss) {
                span(rec.propertyKey, className = keyBadgeCss)
            }
            td(className = cellCss) {
                val (bg, txt) = when (rec.operation.uppercase()) {
                    "ADDED"    -> "bg-green-100" to "text-green-700"
                    "MODIFIED" -> "bg-blue-100"  to "text-blue-700"
                    "DELETED"  -> "bg-red-100"   to "text-red-700"
                    else       -> "bg-gray-100"  to "text-gray-700"
                }
                span(rec.operation, className = "$badgeCss $bg $txt")
            }
            td(className = cellCss) {
                span(rec.oldPropertyValue ?: "—", className = oldValueCss)
            }
            td(className = cellCss) {
                span(rec.newPropertyValue ?: "—", className = newValueCss)
            }
            td(className = metaCellCss) { span(rec.updatedBy.ifBlank { "—" }) }
            td(className = timestampCellCss) {
                span(rec.updatedTm?.let { formatTs(it) } ?: "—")
            }
        }

    // ── Helpers ────────────────────────────────────────────────────────────

    private fun emptyRow(colSpan: Int, message: String): Tr = Tr().apply {
        td(className = emptyTdCss) {
            setAttribute("colspan", colSpan.toString()); span(message)
        }
    }

    private fun formatTs(ts: String): String = try { ts.replace("T", " ").split(".")[0] } catch (_: Exception) { ts }
}
