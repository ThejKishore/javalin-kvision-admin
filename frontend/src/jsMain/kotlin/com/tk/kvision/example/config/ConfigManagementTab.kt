package com.tk.kvision.example.config

import com.tk.kvision.example.shared.ToastType
import com.tk.kvision.example.shared.showToast
import io.kvision.core.KVScope
import io.kvision.core.onClick
import io.kvision.core.onClickLaunch
import io.kvision.core.onInput
import io.kvision.form.select.SelectInput
import io.kvision.form.select.selectInput
import io.kvision.form.text.TextInput
import io.kvision.form.text.textInput
import io.kvision.html.*
import io.kvision.panel.SimplePanel
import kotlinx.browser.window
import kotlinx.coroutines.launch

class ConfigManagementTab : SimplePanel() {

    private val inputCss        = "w-full border border-gray-300 rounded-md px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500 bg-white"
    private val selectCss       = "border border-gray-300 rounded-md px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500 bg-white min-w-[160px]"
    private val labelCss        = "block text-xs font-semibold text-gray-600 mb-1 uppercase tracking-wide"
    private val cardCss         = "bg-white rounded-lg shadow-sm border border-gray-200 p-4"
    private val primaryBtn      = "flex items-center gap-2 px-4 py-2 bg-indigo-600 text-white rounded-md text-sm font-medium hover:bg-indigo-700 transition-colors"
    private val secondaryBtn    = "flex items-center gap-2 px-4 py-2 bg-gray-100 text-gray-700 rounded-md text-sm font-medium hover:bg-gray-200 transition-colors"
    private val successBtn      = "flex items-center gap-2 px-4 py-2 bg-green-600 text-white rounded-md text-sm font-medium hover:bg-green-700 transition-colors"
    private val syncBannerCss    = "bg-indigo-50 border border-indigo-200 rounded-lg px-4 py-3"
    private val tableContainerCss = "bg-white rounded-lg shadow-sm border border-gray-200 overflow-x-auto"
    private val theadCss         = "bg-gray-50 border-b border-gray-200"
    private val thCss            = "px-4 py-3 text-left text-xs font-semibold text-gray-500 uppercase tracking-wider whitespace-nowrap"
    private val actionRowCss     = "flex justify-end gap-3"
    private val addCardTitleCss  = "block text-sm font-semibold text-gray-700 mb-3"
    private val rowCss           = "border-b border-gray-100 hover:bg-gray-50"
    private val cellCss          = "px-4 py-3"
    private val keyBadgeCss      = "font-mono text-xs bg-gray-100 text-gray-800 px-2 py-1 rounded whitespace-nowrap"
    private val metaCellCss      = "px-4 py-3 text-xs text-gray-500 whitespace-nowrap"
    private val deleteBtn        = "p-1.5 rounded text-gray-400 hover:text-red-600 hover:bg-red-50 transition-colors"
    private val emptyTdCss       = "px-4 py-10 text-center text-gray-400 text-sm"
    private val selectorRowCss   = "flex items-end gap-3 flex-wrap"
    private val flexEndCss       = "flex items-end"
    private val flexFieldCss     = "flex-1 min-w-[200px]"
    private val syncChipRowCss   = "flex flex-wrap gap-6"
    private val syncChipItemCss  = "flex items-center gap-1.5"
    private val syncLabelCss     = "text-xs text-indigo-600 font-medium"
    private val syncValueCss     = "text-xs font-bold text-indigo-900"
    private val inputCellCss     = "px-4 py-3 min-w-[200px]"
    private val tableWidthCss    = "min-w-full"

    private lateinit var domainSel: SelectInput
    private lateinit var appSel: SelectInput
    private lateinit var syncBanner: Div
    private lateinit var propsTbody: Tbody
    private lateinit var actionRow: Div
    private lateinit var addCard: Div
    private lateinit var newKey: TextInput
    private lateinit var newValue: TextInput

    private var props: List<AppConfigResponse> = emptyList()
    private val edits = mutableMapOf<String, String>()
    private val valInputs = mutableMapOf<String, TextInput>()
    private var meta: MetaResponse? = null
    private var sync: ConfigSyncResponse? = null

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
                            val selectedDomain = getElement()?.asDynamic()?.value?.unsafeCast<String>() ?: ""
                            value = selectedDomain
                            appSel.options = listOf("" to "— Loading… —")
                            appSel.value = ""
                            clearView()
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
                    button("Load Properties", icon = "fas fa-download", className = primaryBtn) {
                        onClickLaunch { loadProperties() }
                    }
                }
            }
        }

        // ── Sync info banner ───────────────────────────────────────────────
        syncBanner = div(className = syncBannerCss) {}
        syncBanner.visible = false

        // ── Properties table ───────────────────────────────────────────────
        div(className = tableContainerCss) {
            table(className = tableWidthCss) {
                thead(className = theadCss) {
                    tr {
                        listOf("Property Key", "Value", "Updated By", "Updated At", "").forEach { h ->
                            th(h, className = thCss)
                        }
                    }
                }
                propsTbody = tbody()
            }
        }

        // ── Action buttons ─────────────────────────────────────────────────
        actionRow = div(className = actionRowCss) {
            button("Reset", icon = "fas fa-undo", className = secondaryBtn) { onClick { resetEdits() } }
            button("Publish Changes", icon = "fas fa-cloud-upload-alt", className = successBtn) { onClickLaunch { publishChanges() } }
        }
        actionRow.visible = false

        // ── Add property card ──────────────────────────────────────────────
        addCard = div(className = cardCss) {
            span("Add New Property", className = addCardTitleCss)
            div(className = selectorRowCss) {
                div(className = flexFieldCss) {
                    span("Property Key", className = labelCss)
                    newKey = textInput(className = inputCss) { placeholder = "e.g. spring.datasource.url" }
                }
                div(className = flexFieldCss) {
                    span("Property Value", className = labelCss)
                    newValue = textInput(className = inputCss) { placeholder = "Value" }
                }
                div(className = flexEndCss) {
                    button("Add Property", icon = "fas fa-plus", className = primaryBtn) { onClickLaunch { addProperty() } }
                }
            }
        }
        addCard.visible = false
    }

    // ── Metadata ───────────────────────────────────────────────────────────

    private suspend fun loadMeta() {
        try {
            val m = ConfigApiService.getMetadata().also { meta = it }
            domainSel.options = listOf("" to "— select domain —") + m.domains.map { it to it }
        } catch (e: Exception) {
            console.error("ConfigManagementTab.loadMeta: ${e.message}")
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
            console.error("ConfigManagementTab.loadAppsForDomain: ${e.message}")
        }
    }

    // ── Load / render ──────────────────────────────────────────────────────

    private suspend fun loadProperties() {
        val domain = domainSel.value?.takeIf { it.isNotBlank() } ?: return showToast("Please select a domain", ToastType.WARNING).let {}
        val app = appSel.value?.takeIf { it.isNotBlank() } ?: return showToast("Please select an application", ToastType.WARNING).let {}
        try {
            val result = ConfigApiService.getProperties(app, domain)
            props = result.properties
            edits.clear(); valInputs.clear()
            props.forEach { edits[it.propertyKey] = it.propertyValue }
            rebuildTable()
            actionRow.visible = true; addCard.visible = true
            val s = result.sync ?: try { ConfigApiService.getConfigSyncInfo(app, domain) } catch (_: Exception) { null }
            if (s != null) { sync = s; renderSyncBanner(s) } else syncBanner.visible = false
        } catch (e: Exception) {
            showToast("Failed to load properties: ${e.message}", ToastType.ERROR)
        }
    }

    private fun renderSyncBanner(s: ConfigSyncResponse) {
        syncBanner.removeAll()
        syncBanner.div(className = syncChipRowCss) {
            syncChip("Version", s.versionNumber.toString())
            syncChip("Updated By", s.updatedBy.ifBlank { "—" })
            syncChip("Updated At", s.updatedTm?.let { formatTs(it) } ?: "—")
        }
        syncBanner.visible = true
    }

    private fun Div.syncChip(label: String, value: String) {
        div(className = syncChipItemCss) {
            span("$label:", className = syncLabelCss)
            span(value, className = syncValueCss)
        }
    }

    private fun rebuildTable() {
        propsTbody.removeAll(); valInputs.clear()
        if (props.isEmpty()) propsTbody.add(emptyRow(5, "No properties found."))
        else props.forEach { propsTbody.add(buildRow(it)) }
    }

    private fun buildRow(prop: AppConfigResponse): Tr {
        val key = prop.propertyKey
        return Tr(rowCss).apply {
            td(className = cellCss) {
                span(key, className = keyBadgeCss)
            }
            td(className = inputCellCss) {
                valInputs[key] = textInput(className = inputCss) {
                    value = edits[key] ?: prop.propertyValue
                    onInput { edits[key] = this.value ?: "" }
                }
            }
            td(className = metaCellCss) { span(prop.updatedBy.ifBlank { "—" }) }
            td(className = metaCellCss) { span(prop.updatedTm?.let { formatTs(it) } ?: "—") }
            td(className = cellCss) {
                button("", icon = "fas fa-trash", className = deleteBtn) {
                    onClickLaunch { deleteProperty(key) }
                }
            }
        }
    }

    // ── Actions ────────────────────────────────────────────────────────────

    private suspend fun publishChanges() {
        val domain = domainSel.value?.takeIf { it.isNotBlank() } ?: return
        val app = appSel.value?.takeIf { it.isNotBlank() } ?: return
        try {
            val s = sync ?: ConfigApiService.getConfigSyncInfo(app, domain).also { sync = it }
            ConfigApiService.updateProperties(app, domain,
                PropertyUpdateRequest(properties = edits.toMap(), expectedVersionNumber = s.versionNumber, expectedUpdatedTm = s.updatedTm))
            showToast("Properties published successfully!", ToastType.SUCCESS)
            loadProperties()
        } catch (e: Exception) {
            showToast("Failed to publish: ${e.message}", ToastType.ERROR)
        }
    }

    private fun resetEdits() {
        props.forEach { p ->
            edits[p.propertyKey] = p.propertyValue
            valInputs[p.propertyKey]?.let { vi ->
                vi.value = p.propertyValue
                vi.getElement()?.asDynamic()?.value = p.propertyValue
            }
        }
        showToast("Edits reset", ToastType.INFO)
    }

    private suspend fun deleteProperty(key: String) {
        val domain = domainSel.value?.takeIf { it.isNotBlank() } ?: return
        val app = appSel.value?.takeIf { it.isNotBlank() } ?: return
        if (!window.confirm("Delete property '$key'? This cannot be undone.")) return
        try {
            ConfigApiService.deleteProperty(app, domain, key)
            showToast("Property '$key' deleted", ToastType.SUCCESS)
            loadProperties()
        } catch (e: Exception) {
            showToast("Delete failed: ${e.message}", ToastType.ERROR)
        }
    }

    private suspend fun addProperty() {
        val domain = domainSel.value?.takeIf { it.isNotBlank() } ?: return showToast("Select a domain first", ToastType.WARNING).let {}
        val app = appSel.value?.takeIf { it.isNotBlank() } ?: return showToast("Select an application first", ToastType.WARNING).let {}
        val k = newKey.value?.trim() ?: ""; val v = newValue.value?.trim() ?: ""
        if (k.isEmpty() || v.isEmpty()) { showToast("Key and value are required", ToastType.WARNING); return }
        try {
            ConfigApiService.addProperty(app, domain, PropertyCreateRequest(k, v))
            showToast("Property '$k' added!", ToastType.SUCCESS)
            newKey.value = ""; newValue.value = ""
            newKey.getElement()?.asDynamic()?.value = ""
            newValue.getElement()?.asDynamic()?.value = ""
            loadProperties()
        } catch (e: Exception) {
            showToast("Add failed: ${e.message}", ToastType.ERROR)
        }
    }

    private fun clearView() {
        props = emptyList(); edits.clear(); valInputs.clear()
        propsTbody.removeAll()
        syncBanner.visible = false; actionRow.visible = false; addCard.visible = false
        sync = null
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    private fun emptyRow(colSpan: Int, message: String): Tr = Tr().apply {
        td(className = emptyTdCss) {
            setAttribute("colspan", colSpan.toString()); span(message)
        }
    }

    private fun formatTs(ts: String): String = try { ts.replace("T", " ").split(".")[0] } catch (_: Exception) { ts }
}
