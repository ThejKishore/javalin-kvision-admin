package com.tk.kvision.example.gateway

import com.tk.kvision.example.shared.ToastType
import com.tk.kvision.example.shared.showToast
import io.kvision.core.onClickLaunch
import io.kvision.core.onClick
import io.kvision.core.onChange
import io.kvision.core.onInput
import io.kvision.form.check.CheckBoxInput
import io.kvision.form.check.checkBoxInput
import io.kvision.form.number.NumericInput
import io.kvision.form.number.numericInput
import io.kvision.form.select.SelectInput
import io.kvision.form.select.selectInput
import io.kvision.form.text.TextInput
import io.kvision.form.text.textInput
import io.kvision.html.*
import io.kvision.panel.SimplePanel

// ── Helper types ──────────────────────────────────────────────────────────

private data class TargetRow(
    val urlInput: TextInput,
    val weightInput: NumericInput,
    val wrapper: Div
)

private data class HdrEntry(
    val keyInput: TextInput,
    val valueInput: TextInput,
    val wrapper: Div
)

class RouteFormModal(private val onSave: () -> Unit) : SimplePanel() {

    // ── Dialog controls ───────────────────────────────────────────────────
    private lateinit var dialogTitle: Span
    private lateinit var saveBtn: Button

    // ── Basic tab ──────────────────────────────────────────────────────────
    private lateinit var nameInput: TextInput
    private lateinit var pathPatternInput: TextInput
    private lateinit var routingTypeSelect: SelectInput
    private lateinit var loadBalancerSelect: SelectInput
    private lateinit var stripPrefixInput: TextInput
    private lateinit var timeoutInput: NumericInput
    private lateinit var headerMatchNameInput: TextInput
    private lateinit var headerMatchValueInput: TextInput
    private lateinit var enabledCheck: CheckBoxInput
    private lateinit var headerMatchSection: Div

    // ── Targets tab ────────────────────────────────────────────────────────
    private lateinit var targetsContainer: Div
    private val targetRows = mutableListOf<TargetRow>()

    // ── Policies tab ──────────────────────────────────────────────────────
    private lateinit var rlEnabledCheck: CheckBoxInput
    private lateinit var rlRps: NumericInput
    private lateinit var rlBurst: NumericInput
    private lateinit var rlTimeout: NumericInput
    private lateinit var rlFieldsDiv: Div

    private lateinit var cbEnabledCheck: CheckBoxInput
    private lateinit var cbFailure: NumericInput
    private lateinit var cbWait: NumericInput
    private lateinit var cbWindow: NumericInput
    private lateinit var cbFieldsDiv: Div

    private lateinit var cacheEnabledCheck: CheckBoxInput
    private lateinit var cacheTtl: NumericInput
    private lateinit var cacheKeySelect: SelectInput
    private lateinit var cacheFieldsDiv: Div

    private lateinit var auditEnabledCheck: CheckBoxInput
    private lateinit var auditStoreSelect: SelectInput
    private lateinit var auditFieldsDiv: Div

    // ── Headers tab ────────────────────────────────────────────────────────
    private lateinit var reqHdrContainer: Div
    private lateinit var respHdrContainer: Div
    private val reqHdrEntries = mutableListOf<HdrEntry>()
    private val respHdrEntries = mutableListOf<HdrEntry>()

    private val excludeReqList = mutableListOf<String>()
    private val excludeRespList = mutableListOf<String>()
    private val authFwdList = mutableListOf<String>()

    private lateinit var excludeReqChips: Div
    private lateinit var excludeRespChips: Div
    private lateinit var authFwdChips: Div
    private lateinit var newExclReqInput: TextInput
    private lateinit var newExclRespInput: TextInput
    private lateinit var newAuthFwdInput: TextInput

    // ── State ──────────────────────────────────────────────────────────────
    private var isCreate = true
    private var editingRoute: GatewayRoute = GatewayRoute()

    // ── Tabs ───────────────────────────────────────────────────────────────
    private var activeTab = 0
    private val tabPanels = mutableListOf<SimplePanel>()
    private val tabButtons = mutableListOf<Div>()

    // ── CSS constants ──────────────────────────────────────────────────────
    private val inputCss =
        "w-full border border-gray-300 rounded-md px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500 bg-white"
    private val labelCss = "block text-sm font-medium text-gray-700 mb-1"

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

    // ── Public API ────────────────────────────────────────────────────────

    fun openCreate() {
        isCreate = true
        editingRoute = GatewayRoute()
        dialogTitle.content = "New Route"
        saveBtn.text = "Create Route"
        visible = true
        getElement()?.asDynamic()?.style?.removeProperty("display")
        populateForm(editingRoute)
    }

    fun openEdit(route: GatewayRoute) {
        isCreate = false
        editingRoute = route
        dialogTitle.content = "Edit — ${route.name}"
        saveBtn.text = "Save Changes"
        visible = true
        getElement()?.asDynamic()?.style?.removeProperty("display")
        populateForm(route)
    }

    fun close() {
        visible = false
        getElement()?.asDynamic()?.style?.setProperty("display", "none")
    }

    // ── Dialog structure ───────────────────────────────────────────────────

    private fun buildDialog() {
        div(className = "bg-white rounded-xl shadow-2xl w-full max-w-4xl mx-4 max-h-[90vh] flex flex-col overflow-hidden") {
            buildDialogHeader(this)
            buildTabNav(this)
            buildTabContent(this)
            buildDialogFooter(this)
        }
    }

    private fun buildDialogHeader(container: Div) {
        container.div(className = "flex items-center justify-between px-6 py-4 border-b border-gray-200 bg-gray-50 flex-shrink-0") {
            dialogTitle = span("Route", className = "text-lg font-semibold text-gray-800")
            button("", icon = "fas fa-times", className = "p-1.5 text-gray-400 hover:text-gray-600 rounded transition-colors") {
                onClick { close() }
            }
        }
    }

    private fun buildTabNav(container: Div) {
        container.div(className = "flex border-b border-gray-200 bg-white px-4 flex-shrink-0") {
            listOf("Basic", "Targets", "Policies", "Headers").forEachIndexed { index, title ->
                val btn = div(title, className = tabBtnCss(index == 0))
                btn.onClick { setActiveTab(index) }
                tabButtons.add(btn)
            }
        }
    }

    private fun tabBtnCss(active: Boolean): String =
        if (active)
            "cursor-pointer select-none px-4 py-3 text-sm font-medium text-blue-600 border-b-2 border-blue-600 -mb-px bg-white whitespace-nowrap"
        else
            "cursor-pointer select-none px-4 py-3 text-sm font-medium text-gray-500 hover:text-gray-700 whitespace-nowrap"

    private fun setActiveTab(index: Int) {
        activeTab = index
        tabButtons.forEachIndexed { i, btn ->
            btn.getElement()?.className = tabBtnCss(i == index)
        }
        tabPanels.forEachIndexed { i, panel -> panel.visible = (i == index) }
    }

    private fun buildTabContent(container: Div) {
        container.div(className = "flex-1 overflow-y-auto") {
            val basicTab = buildBasicTab()
            val targetsTab = buildTargetsTab()
            val policiesTab = buildPoliciesTab()
            val headersTab = buildHeadersTab()

            tabPanels.addAll(listOf(basicTab, targetsTab, policiesTab, headersTab))
            targetsTab.visible = false
            policiesTab.visible = false
            headersTab.visible = false

            add(basicTab)
            add(targetsTab)
            add(policiesTab)
            add(headersTab)
        }
    }

    private fun buildDialogFooter(container: Div) {
        container.div(className = "flex justify-end gap-3 px-6 py-4 border-t border-gray-200 bg-gray-50 flex-shrink-0") {
            button("Cancel", icon = "fas fa-times", className = "flex items-center gap-2 px-4 py-2 bg-gray-100 text-gray-700 rounded-md text-sm font-medium hover:bg-gray-200 transition-colors") {
                onClick { close() }
            }
            saveBtn = button("Save", icon = "fas fa-check", className = "flex items-center gap-2 px-4 py-2 bg-blue-600 text-white rounded-md text-sm font-medium hover:bg-blue-700 transition-colors") {
                onClickLaunch { save() }
            }
        }
    }

    // ── Tab 1: Basic ───────────────────────────────────────────────────────

    private fun buildBasicTab(): SimplePanel {
        val panel = SimplePanel("p-6 space-y-4")

        panel.div(className = "grid grid-cols-2 gap-4") {
            formField("Name *") {
                nameInput = textInput(className = inputCss) {
                    placeholder = "users-service"
                }
            }
            formField("Path Pattern *") {
                pathPatternInput = textInput(className = inputCss) {
                    placeholder = "/api/users"
                }
            }
            formField("Routing Type") {
                routingTypeSelect = selectInput(
                    options = listOf(
                        "PATH" to "PATH",
                        "REGEX" to "REGEX",
                        "HEADER" to "HEADER",
                        "TRAFFIC_SPLIT" to "TRAFFIC SPLIT"
                    ),
                    value = "PATH",
                    className = inputCss
                ) {
                    onChange {
                        headerMatchSection.visible = (this.value == "HEADER")
                    }
                }
            }
            formField("Load Balancer") {
                loadBalancerSelect = selectInput(
                    options = listOf(
                        "ROUND_ROBIN" to "Round Robin",
                        "WEIGHTED" to "Weighted",
                        "RANDOM" to "Random"
                    ),
                    value = "ROUND_ROBIN",
                    className = inputCss
                )
            }
            formField("Strip Prefix") {
                stripPrefixInput = textInput(className = inputCss) {
                    placeholder = "/api/v1"
                }
            }
            formField("Timeout (ms)") {
                timeoutInput = numericInput(value = 5000, min = 100, max = 300000, decimals = 0, className = inputCss)
            }
        }

        headerMatchSection = panel.div(className = "grid grid-cols-2 gap-4 p-4 bg-blue-50 rounded-lg border border-blue-200") {
            formField("Header Match Name") {
                headerMatchNameInput = textInput(className = inputCss) {
                    placeholder = "X-Tenant-Id"
                }
            }
            formField("Header Match Value") {
                headerMatchValueInput = textInput(className = inputCss) {
                    placeholder = "tenantA"
                }
            }
            visible = false
        }

        panel.div(className = "flex items-center gap-2 mt-2") {
            enabledCheck = checkBoxInput(value = true, className = "w-4 h-4 rounded border-gray-300 text-blue-600")
            span("Route Enabled", className = "text-sm font-medium text-gray-700")
        }

        return panel
    }

    private fun Div.formField(label: String, content: Div.() -> Unit) {
        div(className = "flex flex-col") {
            span(label, className = labelCss)
            content()
        }
    }

    // ── Tab 2: Targets ─────────────────────────────────────────────────────

    private fun buildTargetsTab(): SimplePanel {
        val panel = SimplePanel("p-6")
        panel.div(className = "flex items-center justify-between mb-4") {
            span("Target Servers", className = "text-sm font-semibold text-gray-700")
            button("Add Target", icon = "fas fa-plus", className = "flex items-center gap-2 px-3 py-1.5 bg-gray-100 text-gray-700 rounded-md text-sm hover:bg-gray-200 transition-colors") {
                onClick { addTargetRow("", 1) }
            }
        }
        targetsContainer = panel.div(className = "space-y-2")
        return panel
    }

    private fun addTargetRow(url: String, weight: Int) {
        val urlField = TextInput(value = url, className = "flex-1 border border-gray-300 rounded-md px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500")
        urlField.placeholder = "http://backend:8080"

        val weightField = NumericInput(value = weight.toDouble(), min = 1, max = 100, decimals = 0, className = "w-20 border border-gray-300 rounded-md px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500")

        val row = TargetRow(urlField, weightField, Div())

        val wrapperDiv = row.wrapper
        wrapperDiv.addCssClass("flex")
        wrapperDiv.addCssClass("items-end")
        wrapperDiv.addCssClass("gap-2")
        wrapperDiv.addCssClass("p-3")
        wrapperDiv.addCssClass("bg-gray-50")
        wrapperDiv.addCssClass("rounded-lg")
        wrapperDiv.addCssClass("border")
        wrapperDiv.addCssClass("border-gray-200")

        wrapperDiv.div(className = "flex-1 flex flex-col") {
            span("URL", className = "text-xs font-medium text-gray-600 mb-1")
            add(urlField)
        }
        wrapperDiv.div(className = "flex flex-col") {
            span("Weight", className = "text-xs font-medium text-gray-600 mb-1")
            add(weightField)
        }
        wrapperDiv.button("", icon = "fas fa-times", className = "mb-0.5 p-1.5 text-red-400 hover:text-red-600 hover:bg-red-50 rounded transition-colors self-end") {
            onClick {
                targetRows.remove(row)
                targetsContainer.remove(wrapperDiv)
            }
        }

        targetRows.add(row)
        targetsContainer.add(wrapperDiv)
    }

    // ── Tab 3: Policies ────────────────────────────────────────────────────

    private fun buildPoliciesTab(): SimplePanel {
        val panel = SimplePanel("p-6 space-y-4")

        val row1 = panel.div(className = "grid grid-cols-2 gap-4")
        val row2 = panel.div(className = "grid grid-cols-2 gap-4")

        // Rate Limit
        row1.div(className = "bg-gray-50 rounded-lg p-4 border border-gray-200") {
            div(className = "flex items-center gap-2 mb-3") {
                rlEnabledCheck = checkBoxInput(value = false, className = "w-4 h-4 rounded border-gray-300 text-blue-600") {
                    onChange { rlFieldsDiv.visible = this.value }
                }
                span("Rate Limit", className = "text-sm font-semibold text-gray-700")
            }
            rlFieldsDiv = div(className = "grid grid-cols-3 gap-2") {
                policyNumField("Req/s", 1, 100000, 100) { rlRps = it }
                policyNumField("Burst", 0, 100000, 20) { rlBurst = it }
                policyNumField("Timeout ms", 0, 300000, 0) { rlTimeout = it }
                visible = false
            }
        }

        // Circuit Breaker
        row1.div(className = "bg-gray-50 rounded-lg p-4 border border-gray-200") {
            div(className = "flex items-center gap-2 mb-3") {
                cbEnabledCheck = checkBoxInput(value = false, className = "w-4 h-4 rounded border-gray-300 text-blue-600") {
                    onChange { cbFieldsDiv.visible = this.value }
                }
                span("Circuit Breaker", className = "text-sm font-semibold text-gray-700")
            }
            cbFieldsDiv = div(className = "grid grid-cols-3 gap-2") {
                policyNumField("Failure %", 1, 100, 50) { cbFailure = it }
                policyNumField("Wait (s)", 1, 3600, 60) { cbWait = it }
                policyNumField("Window", 1, 100, 10) { cbWindow = it }
                visible = false
            }
        }

        // Cache
        row2.div(className = "bg-gray-50 rounded-lg p-4 border border-gray-200") {
            div(className = "flex items-center gap-2 mb-3") {
                cacheEnabledCheck = checkBoxInput(value = false, className = "w-4 h-4 rounded border-gray-300 text-blue-600") {
                    onChange { cacheFieldsDiv.visible = this.value }
                }
                span("Cache", className = "text-sm font-semibold text-gray-700")
            }
            cacheFieldsDiv = div(className = "grid grid-cols-2 gap-2") {
                policyNumField("TTL (s)", 1, 86400, 300) { cacheTtl = it }
                div(className = "flex flex-col") {
                    span("Key Strategy", className = "text-xs font-medium text-gray-600 mb-1")
                    cacheKeySelect = selectInput(
                        options = listOf("METHOD_PATH" to "Method+Path", "METHOD_PATH_QUERY" to "Method+Path+Query"),
                        value = "METHOD_PATH_QUERY",
                        className = "border border-gray-300 rounded px-2 py-1.5 text-xs w-full bg-white"
                    )
                }
                visible = false
            }
        }

        // Audit
        row2.div(className = "bg-gray-50 rounded-lg p-4 border border-gray-200") {
            div(className = "flex items-center gap-2 mb-3") {
                auditEnabledCheck = checkBoxInput(value = false, className = "w-4 h-4 rounded border-gray-300 text-blue-600") {
                    onChange { auditFieldsDiv.visible = this.value }
                }
                span("Audit", className = "text-sm font-semibold text-gray-700")
            }
            auditFieldsDiv = div(className = "flex flex-col") {
                span("Audit Store", className = "text-xs font-medium text-gray-600 mb-1")
                auditStoreSelect = selectInput(
                    options = listOf("database" to "Database", "file" to "File"),
                    value = "database",
                    className = "border border-gray-300 rounded px-2 py-1.5 text-sm w-full bg-white"
                )
                visible = false
            }
        }

        return panel
    }

    private fun Div.policyNumField(label: String, min: Int, max: Int, default: Int, setter: (NumericInput) -> Unit) {
        div(className = "flex flex-col") {
            span(label, className = "text-xs font-medium text-gray-600 mb-1")
            val input = numericInput(
                value = default.toDouble(), min = min, max = max, decimals = 0,
                className = "border border-gray-300 rounded px-2 py-1.5 text-xs w-full"
            )
            setter(input)
        }
    }

    // ── Tab 4: Headers ─────────────────────────────────────────────────────

    private fun buildHeadersTab(): SimplePanel {
        val panel = SimplePanel("p-6 space-y-4")

        panel.div(className = "grid grid-cols-2 gap-4") {
            div(className = "bg-gray-50 rounded-lg p-4 border border-gray-200") {
                div(className = "flex items-center justify-between mb-3") {
                    span("Add Request Headers", className = "text-sm font-semibold text-gray-700")
                    button("", icon = "fas fa-plus", className = "p-1 rounded text-gray-500 hover:text-blue-600 hover:bg-blue-50 transition-colors") {
                        onClick { addHeaderEntry(reqHdrContainer, reqHdrEntries, "", "") }
                    }
                }
                reqHdrContainer = div(className = "space-y-2")
            }
            div(className = "bg-gray-50 rounded-lg p-4 border border-gray-200") {
                div(className = "flex items-center justify-between mb-3") {
                    span("Add Response Headers", className = "text-sm font-semibold text-gray-700")
                    button("", icon = "fas fa-plus", className = "p-1 rounded text-gray-500 hover:text-blue-600 hover:bg-blue-50 transition-colors") {
                        onClick { addHeaderEntry(respHdrContainer, respHdrEntries, "", "") }
                    }
                }
                respHdrContainer = div(className = "space-y-2")
            }
        }

        panel.div(className = "grid grid-cols-2 gap-4") {
            chipSection("Exclude Request Headers", "Cookie") { input, chips, list ->
                newExclReqInput = input; excludeReqChips = chips; excludeReqList.clear()
                excludeReqList.addAll(list)
            }
            chipSection("Exclude Response Headers", "Server") { input, chips, list ->
                newExclRespInput = input; excludeRespChips = chips; excludeRespList.clear()
                excludeRespList.addAll(list)
            }
        }
        panel.div(className = "grid grid-cols-1 gap-4") {
            chipSection("Auth Forward Headers", "Authorization") { input, chips, list ->
                newAuthFwdInput = input; authFwdChips = chips; authFwdList.clear()
                authFwdList.addAll(list)
            }
        }

        return panel
    }

    private fun Div.chipSection(
        title: String,
        placeholderText: String,
        callback: (TextInput, Div, List<String>) -> Unit
    ) {
        val backingList = mutableListOf<String>()
        div(className = "bg-gray-50 rounded-lg p-4 border border-gray-200") {
            span(title, className = "text-sm font-semibold text-gray-700 block mb-2")
            var chipsDivRef: Div? = null
            val inputRef = textInput(className = "w-full border border-gray-300 rounded px-3 py-1.5 text-sm mb-2 focus:outline-none focus:ring-2 focus:ring-blue-500")
            inputRef.placeholder = placeholderText

            val addChipFn = {
                val v = inputRef.value?.trim() ?: ""
                if (v.isNotBlank()) {
                    backingList.add(v)
                    inputRef.value = null
                    chipsDivRef?.let { renderChips(it, backingList) }
                }
            }
            inputRef.onInput { if ((this.value ?: "").endsWith("\n")) addChipFn() }
            div(className = "flex gap-2 items-end") {
                button("Add", className = "px-3 py-1.5 bg-gray-200 text-gray-700 rounded text-sm hover:bg-gray-300 transition-colors") {
                    onClick { addChipFn() }
                }
            }
            chipsDivRef = div(className = "flex flex-wrap gap-1 mt-2")
            callback(inputRef, chipsDivRef!!, backingList)
        }
    }

    private fun addHeaderEntry(container: Div, list: MutableList<HdrEntry>, key: String, value: String) {
        val keyIn = TextInput(value = key, className = "flex-1 border border-gray-300 rounded px-2 py-1.5 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500")
        keyIn.placeholder = "X-Header-Name"
        val valIn = TextInput(value = value, className = "flex-1 border border-gray-300 rounded px-2 py-1.5 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500")
        valIn.placeholder = "header-value"

        val entry = HdrEntry(keyIn, valIn, Div())
        entry.wrapper.addCssClass("flex")
        entry.wrapper.addCssClass("items-center")
        entry.wrapper.addCssClass("gap-2")

        entry.wrapper.add(keyIn)
        entry.wrapper.add(valIn)
        entry.wrapper.button("", icon = "fas fa-times", className = "p-1 text-red-400 hover:text-red-600 rounded transition-colors flex-shrink-0") {
            onClick {
                list.remove(entry)
                container.remove(entry.wrapper)
            }
        }
        list.add(entry)
        container.add(entry.wrapper)
    }

    private fun renderChips(chipsDiv: Div, backingList: MutableList<String>) {
        chipsDiv.removeAll()
        backingList.toList().forEachIndexed { idx, value ->
            chipsDiv.span(className = "inline-flex items-center gap-1 px-2 py-0.5 bg-blue-100 text-blue-700 rounded-full text-xs font-medium") {
                span(value)
                span("×", className = "cursor-pointer font-bold hover:text-blue-900") {
                    onClick {
                        backingList.removeAt(idx)
                        renderChips(chipsDiv, backingList)
                    }
                }
            }
        }
    }

    // ── Populate / Extract ─────────────────────────────────────────────────

    private fun populateForm(r: GatewayRoute) {
        setActiveTab(0)

        nameInput.value = r.name
        pathPatternInput.value = r.pathPattern
        routingTypeSelect.value = r.routingType.ifEmpty { "PATH" }
        loadBalancerSelect.value = r.loadBalancerType.ifEmpty { "ROUND_ROBIN" }
        stripPrefixInput.value = r.stripPrefix ?: ""
        timeoutInput.value = (if (r.timeoutMs > 0) r.timeoutMs else 5000).toDouble()
        headerMatchNameInput.value = r.headerMatchName ?: ""
        headerMatchValueInput.value = r.headerMatchValue ?: ""
        enabledCheck.value = r.enabled
        headerMatchSection.visible = (r.routingType == "HEADER")

        pathPatternInput.getElement()?.asDynamic()?.value = r.pathPattern
        stripPrefixInput.getElement()?.asDynamic()?.value = r.stripPrefix ?: ""
        nameInput.getElement()?.asDynamic()?.value = r.name

        targetRows.clear()
        targetsContainer.removeAll()
        val targets = if (r.targets.isEmpty()) listOf(GatewayTarget("", 1)) else r.targets
        targets.forEach { addTargetRow(it.url, it.weight) }

        val rl = r.rateLimitPolicy
        rlEnabledCheck.value = rl?.enabled ?: false
        rlRps.value = (rl?.requestsPerSecond ?: 100).toDouble()
        rlBurst.value = (rl?.burst ?: 20).toDouble()
        rlTimeout.value = (rl?.timeoutDurationMs ?: 0).toDouble()
        rlFieldsDiv.visible = rl?.enabled ?: false

        val cb = r.circuitBreakerPolicy
        cbEnabledCheck.value = cb?.enabled ?: false
        cbFailure.value = (cb?.failureRateThreshold ?: 50).toDouble()
        cbWait.value = (cb?.waitDurationSeconds ?: 60).toDouble()
        cbWindow.value = (cb?.slidingWindowSize ?: 10).toDouble()
        cbFieldsDiv.visible = cb?.enabled ?: false

        val cache = r.cachePolicy
        cacheEnabledCheck.value = cache?.enabled ?: false
        cacheTtl.value = (cache?.ttlSeconds ?: 300).toDouble()
        cacheKeySelect.value = (cache?.cacheKeyStrategy ?: "METHOD_PATH_QUERY").ifEmpty { "METHOD_PATH_QUERY" }
        cacheFieldsDiv.visible = cache?.enabled ?: false

        auditEnabledCheck.value = r.auditEnabled
        auditStoreSelect.value = r.auditStore.ifEmpty { "database" }
        auditFieldsDiv.visible = r.auditEnabled

        reqHdrContainer.removeAll(); reqHdrEntries.clear()
        respHdrContainer.removeAll(); respHdrEntries.clear()
        r.headerRules.addRequest.forEach { (k, v) -> addHeaderEntry(reqHdrContainer, reqHdrEntries, k, v) }
        r.headerRules.addResponse.forEach { (k, v) -> addHeaderEntry(respHdrContainer, respHdrEntries, k, v) }

        excludeReqList.clear()
        excludeReqList.addAll(r.headerRules.excludeRequest)
        renderChips(excludeReqChips, excludeReqList)

        excludeRespList.clear()
        excludeRespList.addAll(r.headerRules.excludeResponse)
        renderChips(excludeRespChips, excludeRespList)

        authFwdList.clear()
        authFwdList.addAll(r.authForwardHeaders)
        renderChips(authFwdChips, authFwdList)
    }

    private fun extractForm(): GatewayRoute {
        return editingRoute.copy(
            name = nameInput.value ?: "",
            pathPattern = pathPatternInput.value ?: "",
            routingType = routingTypeSelect.value ?: "PATH",
            loadBalancerType = loadBalancerSelect.value ?: "ROUND_ROBIN",
            stripPrefix = stripPrefixInput.value?.takeIf { it.isNotBlank() },
            timeoutMs = timeoutInput.value?.toInt() ?: 5000,
            headerMatchName = headerMatchNameInput.value?.takeIf { it.isNotBlank() },
            headerMatchValue = headerMatchValueInput.value?.takeIf { it.isNotBlank() },
            enabled = enabledCheck.value,
            targets = targetRows
                .filter { (it.urlInput.value ?: "").isNotBlank() }
                .map { GatewayTarget(it.urlInput.value ?: "", it.weightInput.value?.toInt() ?: 1) },
            rateLimitPolicy = if (rlEnabledCheck.value) RateLimitPolicy(
                enabled = true,
                requestsPerSecond = rlRps.value?.toInt() ?: 100,
                burst = rlBurst.value?.toInt() ?: 20,
                timeoutDurationMs = rlTimeout.value?.toInt() ?: 0
            ) else null,
            circuitBreakerPolicy = if (cbEnabledCheck.value) CircuitBreakerPolicy(
                enabled = true,
                failureRateThreshold = cbFailure.value?.toInt() ?: 50,
                waitDurationSeconds = cbWait.value?.toInt() ?: 60,
                slidingWindowSize = cbWindow.value?.toInt() ?: 10
            ) else null,
            cachePolicy = if (cacheEnabledCheck.value) CachePolicy(
                enabled = true,
                ttlSeconds = cacheTtl.value?.toInt() ?: 300,
                cacheKeyStrategy = cacheKeySelect.value ?: "METHOD_PATH_QUERY"
            ) else null,
            auditEnabled = auditEnabledCheck.value,
            auditStore = auditStoreSelect.value ?: "database",
            headerRules = HeaderRules(
                addRequest = reqHdrEntries
                    .filter { it.keyInput.value?.isNotBlank() == true }
                    .associate { (it.keyInput.value ?: "") to (it.valueInput.value ?: "") },
                addResponse = respHdrEntries
                    .filter { it.keyInput.value?.isNotBlank() == true }
                    .associate { (it.keyInput.value ?: "") to (it.valueInput.value ?: "") },
                excludeRequest = excludeReqList.toList(),
                excludeResponse = excludeRespList.toList()
            ),
            authForwardHeaders = authFwdList.toList()
        )
    }

    // ── Save ───────────────────────────────────────────────────────────────

    private suspend fun save() {
        val name = nameInput.value ?: ""
        val path = pathPatternInput.value ?: ""
        if (name.isBlank() || path.isBlank()) {
            showToast("Name and Path Pattern are required.", ToastType.WARNING)
            return
        }
        val hasTarget = targetRows.any { (it.urlInput.value ?: "").isNotBlank() }
        if (!hasTarget) {
            showToast("Add at least one target URL.", ToastType.WARNING)
            return
        }
        try {
            val payload = extractForm()
            if (isCreate) {
                GatewayApiService.createRoute(payload)
                showToast("Route created successfully.", ToastType.SUCCESS)
            } else {
                GatewayApiService.updateRoute(payload.id, payload)
                showToast("Route updated successfully.", ToastType.SUCCESS)
            }
            close()
            onSave()
        } catch (e: Exception) {
            showToast("Save failed: ${e.message}", ToastType.ERROR)
        }
    }
}

