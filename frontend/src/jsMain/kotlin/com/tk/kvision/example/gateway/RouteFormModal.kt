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
    val headerMatchNameInput: TextInput,
    val headerMatchValueInput: TextInput,
    val weightWrapper: Div,
    val headerMatchWrapper: Div,
    val wrapper: Div
)

// Allowed LB types per routing type
private val ROUTING_LB_OPTIONS = mapOf(
    "PATH"          to listOf("ROUND_ROBIN" to "Round Robin", "RANDOM" to "Random"),
    "REGEX"         to listOf("ROUND_ROBIN" to "Round Robin", "RANDOM" to "Random"),
    "TRAFFIC_SPLIT" to listOf("WEIGHTED" to "Weighted", "HEADER" to "Header-Based")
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
    private lateinit var enabledCheck: CheckBoxInput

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
    private var dialogBuilt = false

    // ── Tabs ───────────────────────────────────────────────────────────────
    private var activeTab = 0
    private val tabPanels = mutableListOf<SimplePanel>()
    private val tabButtons = mutableListOf<Div>()

    // ── CSS constants ──────────────────────────────────────────────────────
    private val inputCss            = "w-full border border-gray-300 rounded-md px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500 bg-white"
    private val labelCss            = "block text-sm font-medium text-gray-700 mb-1"
    private val dialogWrapperCss    = "bg-white rounded-xl shadow-2xl w-full max-w-4xl mx-4 max-h-[90vh] flex flex-col overflow-hidden"
    private val dialogHeaderCss     = "flex items-center justify-between px-6 py-4 border-b border-gray-200 bg-gray-50 flex-shrink-0"
    private val closeBtnCss         = "p-1.5 text-gray-400 hover:text-gray-600 rounded transition-colors"
    private val tabNavCss           = "flex border-b border-gray-200 bg-white px-4 flex-shrink-0"
    private val tabContentCss       = "flex-1 overflow-y-auto"
    private val dialogFooterCss     = "flex justify-end gap-3 px-6 py-4 border-t border-gray-200 bg-gray-50 flex-shrink-0"
    private val cancelBtnCss        = "flex items-center gap-2 px-4 py-2 bg-gray-100 text-gray-700 rounded-md text-sm font-medium hover:bg-gray-200 transition-colors"
    private val primaryBtnCss       = "flex items-center gap-2 px-4 py-2 bg-blue-600 text-white rounded-md text-sm font-medium hover:bg-blue-700 transition-colors"
    private val tabActiveCss        = "cursor-pointer select-none px-4 py-3 text-sm font-medium text-blue-600 border-b-2 border-blue-600 -mb-px bg-white whitespace-nowrap"
    private val tabInactiveCss      = "cursor-pointer select-none px-4 py-3 text-sm font-medium text-gray-500 hover:text-gray-700 whitespace-nowrap"
    private val checkboxCss         = "w-4 h-4 rounded border-gray-300 text-blue-600"
    private val targetUrlInputCss   = "flex-1 border border-gray-300 rounded-md px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
    private val targetWeightInputCss = "w-20 border border-gray-300 rounded-md px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
    private val targetAddBtnCss     = "flex items-center gap-2 px-3 py-1.5 bg-gray-100 text-gray-700 rounded-md text-sm hover:bg-gray-200 transition-colors"
    private val targetRemoveBtnCss  = "mb-0.5 p-1.5 text-red-400 hover:text-red-600 hover:bg-red-50 rounded transition-colors self-end"
    private val policySectionCss    = "bg-gray-50 rounded-lg p-4 border border-gray-200"
    private val policyNumInputCss   = "border border-gray-300 rounded px-2 py-1.5 text-xs w-full"
    private val cacheSelectCss      = "border border-gray-300 rounded px-2 py-1.5 text-xs w-full bg-white"
    private val auditSelectCss      = "border border-gray-300 rounded px-2 py-1.5 text-sm w-full bg-white"
    private val hdrSectionCss       = "bg-gray-50 rounded-lg p-4 border border-gray-200"
    private val hdrAddBtnCss        = "p-1 rounded text-gray-500 hover:text-blue-600 hover:bg-blue-50 transition-colors"
    private val hdrInputCss         = "flex-1 border border-gray-300 rounded px-2 py-1.5 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
    private val hdrRemoveBtnCss     = "p-1 text-red-400 hover:text-red-600 rounded transition-colors flex-shrink-0"
    private val chipInputCss        = "w-full border border-gray-300 rounded px-3 py-1.5 text-sm mb-2 focus:outline-none focus:ring-2 focus:ring-blue-500"
    private val chipAddBtnCss       = "px-3 py-1.5 bg-gray-200 text-gray-700 rounded text-sm hover:bg-gray-300 transition-colors"
    private val chipCss             = "inline-flex items-center gap-1 px-2 py-0.5 bg-blue-100 text-blue-700 rounded-full text-xs font-medium"
    private val chipDeleteCss       = "cursor-pointer font-bold hover:text-blue-900"
    private val subheadingCss       = "text-sm font-semibold text-gray-700"
    private val flexColCss           = "flex flex-col"
    private val fieldLabelSmallCss   = "text-xs font-medium text-gray-600 mb-1"
    private val policyHeaderCss      = "flex items-center gap-2 mb-3"
    private val twoColGridCss        = "grid grid-cols-2 gap-4"
    private val listContainerCss     = "space-y-2"
    private val tabPanelCss          = "p-6 space-y-4"
    private val dialogTitleCss       = "text-lg font-semibold text-gray-800"
    private val enabledRowCss        = "flex items-center gap-2 mt-2"
    private val inlineCheckLabelCss  = "text-sm font-medium text-gray-700"
    private val targetTabPanelCss    = "p-6"
    private val sectionHeaderCss     = "flex items-center justify-between mb-4"
    private val hdrSectionHeaderCss  = "flex items-center justify-between mb-3"
    private val flexOneColCss        = "flex-1 flex flex-col"
    private val threeColGridCss      = "grid grid-cols-3 gap-2"
    private val twoColSmallGridCss   = "grid grid-cols-2 gap-2"
    private val oneColGridCss        = "grid grid-cols-1 gap-4"
    private val chipSectionTitleCss  = "text-sm font-semibold text-gray-700 block mb-2"
    private val chipInputRowCss      = "flex gap-2 items-end"
    private val chipsWrapCss         = "flex flex-wrap gap-1 mt-2"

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
        tabButtons.clear()
        tabPanels.clear()
        div(className = dialogWrapperCss) {
            buildDialogHeader(this)
            buildTabNav(this)
            buildTabContent(this)
            buildDialogFooter(this)
        }
    }

    private fun buildDialogHeader(container: Div) {
        container.div(className = dialogHeaderCss) {
            dialogTitle = span("Route", className = dialogTitleCss)
            button("", icon = "fas fa-times", className = closeBtnCss) {
                onClick { close() }
            }
        }
    }

    private fun buildTabNav(container: Div) {
        container.div(className = tabNavCss) {
            listOf("Basic", "Targets", "Policies", "Headers").forEachIndexed { index, title ->
                val btn = div(title, className = tabBtnCss(index == 0))
                btn.onClick { setActiveTab(index) }
                tabButtons.add(btn)
            }
        }
    }

    private fun tabBtnCss(active: Boolean): String = if (active) tabActiveCss else tabInactiveCss

    private fun setActiveTab(index: Int) {
        activeTab = index
        tabButtons.forEachIndexed { i, btn ->
            btn.getElement()?.className = tabBtnCss(i == index)
        }
        tabPanels.forEachIndexed { i, panel ->
            val show = (i == index)
            panel.visible = show
            // Force DOM visibility directly — KVision may not flush visible changes
            // on components that were hidden before first render
            if (show) {
                panel.getElement()?.asDynamic()?.style?.removeProperty("display")
            } else {
                panel.getElement()?.asDynamic()?.style?.setProperty("display", "none")
            }
        }
    }

    private fun buildTabContent(container: Div) {
        container.div(className = tabContentCss) {
            val basicTab = buildBasicTab()
            val targetsTab = buildTargetsTab()
            val policiesTab = buildPoliciesTab()
            val headersTab = buildHeadersTab()

            tabPanels.addAll(listOf(basicTab, targetsTab, policiesTab, headersTab))

            // Add ALL panels to DOM first, then hide the inactive ones.
            // Setting visible=false BEFORE add() prevents KVision from rendering
            // the component, so visible=true later has nothing to show.
            add(basicTab)
            add(targetsTab)
            add(policiesTab)
            add(headersTab)

            // Use KVision visible flag for initial hide — DOM hide is applied via
            // setActiveTab() once elements are in the DOM.
            targetsTab.visible = false
            policiesTab.visible = false
            headersTab.visible = false
        }
    }

    private fun buildDialogFooter(container: Div) {
        container.div(className = dialogFooterCss) {
            button("Cancel", icon = "fas fa-times", className = cancelBtnCss) {
                onClick { close() }
            }
            saveBtn = button("Save", icon = "fas fa-check", className = primaryBtnCss) {
                onClickLaunch { save() }
            }
        }
    }

    // ── Tab 1: Basic ───────────────────────────────────────────────────────

    private fun buildBasicTab(): SimplePanel {
        val panel = SimplePanel(tabPanelCss)

        panel.div(className = twoColGridCss) {
            formField("Name *") {
                nameInput = textInput(className = inputCss) { placeholder = "users-service" }
            }
            formField("Path Pattern *") {
                pathPatternInput = textInput(className = inputCss) { placeholder = "/api/users" }
            }
            formField("Routing Type") {
                routingTypeSelect = selectInput(
                    options = listOf(
                        "PATH" to "PATH", "REGEX" to "REGEX",
                        "TRAFFIC_SPLIT" to "TRAFFIC SPLIT"
                    ),
                    value = "PATH", className = inputCss
                ) {
                    onChange {
                        val rt = this.value ?: "PATH"
                        val lbOpts = ROUTING_LB_OPTIONS[rt] ?: ROUTING_LB_OPTIONS["PATH"]!!
                        loadBalancerSelect.options = lbOpts
                        val firstLb = lbOpts.first().first
                        loadBalancerSelect.value = firstLb
                        onLbTypeChanged(firstLb)
                    }
                }
            }
            formField("Load Balancer") {
                loadBalancerSelect = selectInput(
                    options = listOf(
                        "ROUND_ROBIN" to "Round Robin",
                        "RANDOM" to "Random"
                    ),
                    value = "ROUND_ROBIN", className = inputCss
                ) {
                    onChange { onLbTypeChanged(this.value ?: "ROUND_ROBIN") }
                }
            }
            formField("Strip Prefix") {
                stripPrefixInput = textInput(className = inputCss) { placeholder = "/api/v1" }
            }
            formField("Timeout (ms)") {
                timeoutInput = numericInput(value = 5000, min = 100, max = 300000, decimals = 0, className = inputCss)
            }
        }


        panel.div(className = enabledRowCss) {
            enabledCheck = checkBoxInput(value = true, className = checkboxCss)
            span("Route Enabled", className = inlineCheckLabelCss)
        }

        return panel
    }

    private fun Div.formField(label: String, content: Div.() -> Unit) {
        div(className = flexColCss) {
            span(label, className = labelCss)
            content()
        }
    }

    // ── Tab 2: Targets ─────────────────────────────────────────────────────

    private fun buildTargetsTab(): SimplePanel {
        val panel = SimplePanel(targetTabPanelCss)
        panel.div(className = sectionHeaderCss) {
            span("Target Servers", className = subheadingCss)
            button("Add Target", icon = "fas fa-plus", className = targetAddBtnCss) {
                onClick { addTargetRow("", 1, "", "", loadBalancerSelect.value ?: "ROUND_ROBIN") }
            }
        }
        targetsContainer = panel.div(className = listContainerCss)
        return panel
    }

    private fun onLbTypeChanged(lbType: String) {
        targetRows.forEach { row ->
            row.weightWrapper.visible = (lbType == "WEIGHTED")
            row.headerMatchWrapper.visible = (lbType == "HEADER")
        }
    }

    private fun addTargetRow(url: String, weight: Int, hdrMatchName: String, hdrMatchValue: String, lbType: String = "ROUND_ROBIN") {
        val urlField = TextInput(value = url, className = targetUrlInputCss)
        urlField.placeholder = "http://backend:8080"

        val weightField = NumericInput(value = weight.toDouble(), min = 1, max = 100, decimals = 0, className = targetWeightInputCss)

        val hdrNameField = TextInput(value = hdrMatchName, className = hdrInputCss)
        hdrNameField.placeholder = "X-User-Group"

        val hdrValueField = TextInput(value = hdrMatchValue, className = hdrInputCss)
        hdrValueField.placeholder = "expected-value"

        val weightWrapperDiv = Div()
        val hdrMatchWrapperDiv = Div()


        val row = TargetRow(urlField, weightField, hdrNameField, hdrValueField, weightWrapperDiv, hdrMatchWrapperDiv, Div())
        val wrapperDiv = row.wrapper
        wrapperDiv.addCssClass("flex")
        wrapperDiv.addCssClass("items-end")
        wrapperDiv.addCssClass("gap-2")
        wrapperDiv.addCssClass("p-3")
        wrapperDiv.addCssClass("bg-gray-50")
        wrapperDiv.addCssClass("rounded-lg")
        wrapperDiv.addCssClass("border")
        wrapperDiv.addCssClass("border-gray-200")

        wrapperDiv.div(className = flexOneColCss) {
            span("URL", className = fieldLabelSmallCss)
            add(urlField)
        }

        // Weight field (shown for WEIGHTED lb)
        weightWrapperDiv.addCssClass("flex")
        weightWrapperDiv.addCssClass("flex-col")
        weightWrapperDiv.span("Weight", className = fieldLabelSmallCss)
        weightWrapperDiv.add(weightField)
        weightWrapperDiv.visible = (lbType == "WEIGHTED")
        wrapperDiv.add(weightWrapperDiv)

        // Per-target header match (shown for HEADER lb)
        hdrMatchWrapperDiv.addCssClass("flex")
        hdrMatchWrapperDiv.addCssClass("gap-2")
        hdrMatchWrapperDiv.div(className = flexColCss) {
            span("Header Name", className = fieldLabelSmallCss)
            add(hdrNameField)
        }
        hdrMatchWrapperDiv.div(className = flexColCss) {
            span("Expected Value", className = fieldLabelSmallCss)
            add(hdrValueField)
        }
        hdrMatchWrapperDiv.visible = (lbType == "HEADER")
        wrapperDiv.add(hdrMatchWrapperDiv)

        wrapperDiv.button("", icon = "fas fa-times", className = targetRemoveBtnCss) {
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
        val panel = SimplePanel(tabPanelCss)

        val row1 = panel.div(className = twoColGridCss)
        val row2 = panel.div(className = twoColGridCss)

        // Rate Limit
        row1.div(className = policySectionCss) {
            div(className = policyHeaderCss) {
                rlEnabledCheck = checkBoxInput(value = false, className = checkboxCss) {
                    onChange { rlFieldsDiv.visible = this.value }
                }
                span("Rate Limit", className = subheadingCss)
            }
            rlFieldsDiv = div(className = threeColGridCss) {
                policyNumField("Req/s", 1, 100000, 100) { rlRps = it }
                policyNumField("Burst", 0, 100000, 20) { rlBurst = it }
                policyNumField("Timeout ms", 0, 300000, 0) { rlTimeout = it }
                visible = false
            }
        }

        // Circuit Breaker
        row1.div(className = policySectionCss) {
            div(className = policyHeaderCss) {
                cbEnabledCheck = checkBoxInput(value = false, className = checkboxCss) {
                    onChange { cbFieldsDiv.visible = this.value }
                }
                span("Circuit Breaker", className = subheadingCss)
            }
            cbFieldsDiv = div(className = threeColGridCss) {
                policyNumField("Failure %", 1, 100, 50) { cbFailure = it }
                policyNumField("Wait (s)", 1, 3600, 60) { cbWait = it }
                policyNumField("Window", 1, 100, 10) { cbWindow = it }
                visible = false
            }
        }

        // Cache
        row2.div(className = policySectionCss) {
            div(className = policyHeaderCss) {
                cacheEnabledCheck = checkBoxInput(value = false, className = checkboxCss) {
                    onChange { cacheFieldsDiv.visible = this.value }
                }
                span("Cache", className = subheadingCss)
            }
            cacheFieldsDiv = div(className = twoColSmallGridCss) {
                policyNumField("TTL (s)", 1, 86400, 300) { cacheTtl = it }
                div(className = flexColCss) {
                    span("Key Strategy", className = fieldLabelSmallCss)
                    cacheKeySelect = selectInput(
                        options = listOf("METHOD_PATH" to "Method+Path", "METHOD_PATH_QUERY" to "Method+Path+Query"),
                        value = "METHOD_PATH_QUERY",
                        className = cacheSelectCss
                    )
                }
                visible = false
            }
        }

        // Audit
        row2.div(className = policySectionCss) {
            div(className = policyHeaderCss) {
                auditEnabledCheck = checkBoxInput(value = false, className = checkboxCss) {
                    onChange { auditFieldsDiv.visible = this.value }
                }
                span("Audit", className = subheadingCss)
            }
            auditFieldsDiv = div(className = flexColCss) {
                span("Audit Store", className = fieldLabelSmallCss)
                auditStoreSelect = selectInput(
                    options = listOf("database" to "Database", "file" to "File"),
                    value = "database",
                    className = auditSelectCss
                )
                visible = false
            }
        }

        return panel
    }

    private fun Div.policyNumField(label: String, min: Int, max: Int, default: Int, setter: (NumericInput) -> Unit) {
        div(className = flexColCss) {
            span(label, className = fieldLabelSmallCss)
            val input = numericInput(
                value = default.toDouble(), min = min, max = max, decimals = 0,
                className = policyNumInputCss
            )
            setter(input)
        }
    }

    // ── Tab 4: Headers ─────────────────────────────────────────────────────

    private fun buildHeadersTab(): SimplePanel {
        val panel = SimplePanel(tabPanelCss)

        panel.div(className = twoColGridCss) {
            div(className = hdrSectionCss) {
                div(className = hdrSectionHeaderCss) {
                    span("Add Request Headers", className = subheadingCss)
                    button("", icon = "fas fa-plus", className = hdrAddBtnCss) {
                        onClick { addHeaderEntry(reqHdrContainer, reqHdrEntries, "", "") }
                    }
                }
                reqHdrContainer = div(className = listContainerCss)
            }
            div(className = hdrSectionCss) {
                div(className = hdrSectionHeaderCss) {
                    span("Add Response Headers", className = subheadingCss)
                    button("", icon = "fas fa-plus", className = hdrAddBtnCss) {
                        onClick { addHeaderEntry(respHdrContainer, respHdrEntries, "", "") }
                    }
                }
                respHdrContainer = div(className = listContainerCss)
            }
        }

        panel.div(className = twoColGridCss) {
            chipSection("Exclude Request Headers", "Cookie") { input, chips, list ->
                newExclReqInput = input; excludeReqChips = chips; excludeReqList.clear()
                excludeReqList.addAll(list)
            }
            chipSection("Exclude Response Headers", "Server") { input, chips, list ->
                newExclRespInput = input; excludeRespChips = chips; excludeRespList.clear()
                excludeRespList.addAll(list)
            }
        }
        panel.div(className = oneColGridCss) {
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
        div(className = hdrSectionCss) {
            span(title, className = chipSectionTitleCss)
            var chipsDivRef: Div? = null
            val inputRef = textInput(className = chipInputCss)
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
            div(className = chipInputRowCss) {
                button("Add", className = chipAddBtnCss) {
                    onClick { addChipFn() }
                }
            }
            chipsDivRef = div(className = chipsWrapCss)
            callback(inputRef, chipsDivRef!!, backingList)
        }
    }

    private fun addHeaderEntry(container: Div, list: MutableList<HdrEntry>, key: String, value: String) {
        val keyIn = TextInput(value = key, className = hdrInputCss)
        keyIn.placeholder = "X-Header-Name"
        val valIn = TextInput(value = value, className = hdrInputCss)
        valIn.placeholder = "header-value"

        val entry = HdrEntry(keyIn, valIn, Div())
        entry.wrapper.addCssClass("flex")
        entry.wrapper.addCssClass("items-center")
        entry.wrapper.addCssClass("gap-2")

        entry.wrapper.add(keyIn)
        entry.wrapper.add(valIn)
        entry.wrapper.button("", icon = "fas fa-times", className = hdrRemoveBtnCss) {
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
            chipsDiv.span(className = chipCss) {
                span(value)
                span("×", className = chipDeleteCss) {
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
        val rt = r.routingType.ifEmpty { "PATH" }.let { if (it == "HEADER") "TRAFFIC_SPLIT" else it }
        routingTypeSelect.value = rt
        routingTypeSelect.getElement()?.asDynamic()?.value = rt

        // Set allowed LB options for this routing type
        val lbOpts = ROUTING_LB_OPTIONS[rt] ?: ROUTING_LB_OPTIONS["PATH"]!!
        loadBalancerSelect.options = lbOpts
        val lb = r.loadBalancerType.ifEmpty { lbOpts.first().first }
            .let { if (lbOpts.none { opt -> opt.first == it } ) lbOpts.first().first else it }
        loadBalancerSelect.value = lb
        loadBalancerSelect.getElement()?.asDynamic()?.value = lb

        stripPrefixInput.value = r.stripPrefix ?: ""
        timeoutInput.value = (if (r.timeoutMs > 0) r.timeoutMs else 5000).toDouble()
        enabledCheck.value = r.enabled

        pathPatternInput.getElement()?.asDynamic()?.value = r.pathPattern
        stripPrefixInput.getElement()?.asDynamic()?.value = r.stripPrefix ?: ""
        nameInput.getElement()?.asDynamic()?.value = r.name

        targetRows.clear()
        targetsContainer.removeAll()
        val targets = if (r.targets.isEmpty()) listOf(GatewayTarget("", 1)) else r.targets
        targets.forEach { addTargetRow(it.url, it.weight, it.headerMatchName ?: "", it.headerMatchValue ?: "", lb) }
        // Sync visibility of weight/header-match wrappers after rows are built
        onLbTypeChanged(lb)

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
            headerMatchName = null,
            headerMatchValue = null,
            enabled = enabledCheck.value,
            targets = targetRows
                .filter { (it.urlInput.value ?: "").isNotBlank() }
                .map { GatewayTarget(
                    url = it.urlInput.value ?: "",
                    weight = it.weightInput.value?.toInt() ?: 1,
                    headerMatchName = it.headerMatchNameInput.value?.takeIf { v -> v.isNotBlank() },
                    headerMatchValue = it.headerMatchValueInput.value?.takeIf { v -> v.isNotBlank() }
                ) },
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
