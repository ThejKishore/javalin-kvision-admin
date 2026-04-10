package com.tk.kvision.example.gateway

import com.tk.kvision.example.shared.ToastType
import com.tk.kvision.example.shared.showToast
import io.kvision.core.KVScope
import io.kvision.core.onClickLaunch
import io.kvision.core.onInput
import io.kvision.form.text.TextInput
import io.kvision.form.text.textInput
import io.kvision.html.*
import io.kvision.panel.SimplePanel
import kotlinx.browser.window
import kotlinx.coroutines.launch

class GatewayAdminView : SimplePanel() {

    private val auditLogsModal = AuditLogsModal()
    private val routeFormModal = RouteFormModal { KVScope.launch { refreshData() } }

    // ── Stat labels ───────────────────────────────────────────────────────
    private lateinit var totalValue: Span
    private lateinit var activeValue: Span
    private lateinit var disabledValue: Span
    private lateinit var healthValue: Span
    private lateinit var routeCountLabel: Span

    // ── Search ────────────────────────────────────────────────────────────
    private lateinit var searchInput: TextInput

    // ── Table body ────────────────────────────────────────────────────────
    private lateinit var routesTbody: Tbody

    // ── In-memory route store ─────────────────────────────────────────────
    private var allRoutes: List<GatewayRoute> = emptyList()

    object GatewayAdminStyle {
        // ── CSS constants ──────────────────────────────────────────────────────
        const val statsBarCss = "grid grid-cols-4 gap-4 p-4 bg-white border-b border-gray-200 flex-shrink-0"
        const val statCardCss = "bg-gray-50 rounded-lg p-4 border border-gray-200 flex flex-col gap-1"
        const val statValueCss = "text-3xl font-bold text-gray-800"
        const val statLabelCss = "text-xs font-medium text-gray-500 uppercase tracking-wider"
        const val toolbarCss = "flex items-center gap-3 px-4 py-3 bg-white border-b border-gray-200 flex-shrink-0"
        const val primaryBtnCss =
            "flex items-center gap-2 px-4 py-2 bg-blue-600 text-white rounded-md text-sm font-medium hover:bg-blue-700 transition-colors"
        const val secondaryBtnCss =
            "flex items-center gap-2 px-4 py-2 bg-gray-100 text-gray-700 rounded-md text-sm font-medium hover:bg-gray-200 transition-colors"
        const val routeCountCss = "ml-auto text-sm text-gray-500"
        const val searchBarCss = "px-4 py-3 bg-white border-b border-gray-200 flex-shrink-0"
        const val searchInputCss =
            "w-80 border border-gray-300 rounded-md px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
        const val tableContainerCss = "flex-1 overflow-auto"
        const val theadCss = "bg-gray-50 sticky top-0 z-10"
        const val thBaseCss =
            "px-4 py-3 text-left text-xs font-semibold text-gray-500 uppercase tracking-wider border-b border-gray-200"
        const val rowCss = "border-b border-gray-100 hover:bg-blue-50 transition-colors"
        const val cellNameCss = "px-4 py-3 text-sm font-medium text-gray-800 whitespace-nowrap"
        const val cellCss = "px-4 py-3"
        const val pathBadgeCss = "font-mono text-xs bg-gray-100 text-gray-700 px-2 py-1 rounded whitespace-nowrap"
        const val metaCellCss = "px-4 py-3 text-sm text-gray-600"
        const val metaNowrapCss = "px-4 py-3 text-sm text-gray-600 whitespace-nowrap"
        const val grayNowrapCss = "px-4 py-3 text-sm text-gray-500 whitespace-nowrap"
        const val actionsCellCss = "px-4 py-3 whitespace-nowrap"
        const val editBtnCss = "p-1.5 rounded text-gray-400 hover:text-blue-600 hover:bg-blue-100 transition-colors"
        const val toggleBtnCss =
            "p-1.5 rounded text-gray-400 hover:text-yellow-600 hover:bg-yellow-100 transition-colors"
        const val deleteBtnCss = "p-1.5 rounded text-gray-400 hover:text-red-600 hover:bg-red-100 transition-colors"
        const val emptyTdCss = "px-4 py-10 text-center text-gray-400"
        const val actionBtnGroupCss = "flex items-center gap-1"
        const val typeBadgeBaseCss = "inline-flex items-center px-2 py-0.5 rounded text-xs font-medium"
        const val statusBadgeBaseCss = "inline-flex items-center px-2 py-0.5 rounded text-xs font-semibold"
        const val tableWidthCss = "min-w-full bg-white"
    }

    init {
        addCssClass("flex")
        addCssClass("flex-col")
        addCssClass("h-full")
        addCssClass("bg-gray-50")

        add(auditLogsModal)
        add(routeFormModal)

        buildStatsBar()
        buildToolbar()
        buildSearchBar()
        buildRoutesTable()

        KVScope.launch { refreshData() }
    }

    // ── Stats bar ──────────────────────────────────────────────────────────

    private fun buildStatsBar() {
        div(className = GatewayAdminStyle.statsBarCss) {
            totalValue    = statCard("Total Routes")
            activeValue   = statCard("Active")
            disabledValue = statCard("Disabled")
            healthValue   = statCard("Health")
        }
    }

    private fun Div.statCard(label: String): Span {
        val valueSpan = Span("—", className = GatewayAdminStyle.statValueCss)
        div(className = GatewayAdminStyle.statCardCss) {
            add(valueSpan)
            span(label, className = GatewayAdminStyle.statLabelCss)
        }
        return valueSpan
    }

    private fun updateStats(routes: List<GatewayRoute>, health: GatewayHealth?) {
        val activeCount = routes.count { it.enabled }
        val disabledCount = routes.count { !it.enabled }
        val status = health?.status ?: "UNKNOWN"
        totalValue.content = routes.size.toString()
        activeValue.content = activeCount.toString()
        disabledValue.content = disabledCount.toString()
        healthValue.content = status
        healthValue.getElement()?.asDynamic()?.style?.color =
            if (status == "UP") "#16a34a" else "#dc2626"
    }

    // ── Toolbar ────────────────────────────────────────────────────────────

    private fun buildToolbar() {
        div(className = GatewayAdminStyle.toolbarCss) {
            button("New Route", icon = "fas fa-plus", className = GatewayAdminStyle.primaryBtnCss) {
                onClick { routeFormModal.openCreate() }
            }
            button("Reload Gateway", icon = "fas fa-sync", className = GatewayAdminStyle.secondaryBtnCss) {
                onClickLaunch { reloadGateway() }
            }
            button("Audit Logs", icon = "fas fa-list", className = GatewayAdminStyle.secondaryBtnCss) {
                onClick { auditLogsModal.openAndLoad() }
            }
            routeCountLabel = span("", className = GatewayAdminStyle.routeCountCss)
        }
    }

    // ── Search bar ─────────────────────────────────────────────────────────

    private fun buildSearchBar() {
        div(className = GatewayAdminStyle.searchBarCss) {
            searchInput = textInput(
                value = "",
                className = GatewayAdminStyle.searchInputCss
            ) {
                placeholder = "Search routes by name, path, or type…"
                onInput { applyFilter(value ?: "") }
            }
        }
    }

    private fun applyFilter(query: String) {
        val filtered = if (query.isBlank()) allRoutes
        else {
            val q = query.lowercase()
            allRoutes.filter { r ->
                r.name.lowercase().contains(q) ||
                        r.pathPattern.lowercase().contains(q) ||
                        r.routingType.lowercase().contains(q)
            }
        }
        rebuildTable(filtered)
        routeCountLabel.content = "${filtered.size} / ${allRoutes.size} route(s)"
    }

    // ── Routes table ───────────────────────────────────────────────────────

    private fun buildRoutesTable() {
        div(className = GatewayAdminStyle.tableContainerCss) {
            table(className = GatewayAdminStyle.tableWidthCss) {
                thead(className = GatewayAdminStyle.theadCss) {
                    tr {
                        listOf(
                            "Name"         to "w-40",
                            "Path Pattern" to "w-48",
                            "Type"         to "w-28",
                            "Targets"      to "",
                            "LB"           to "w-16",
                            "Status"       to "w-24",
                            "Timeout"      to "w-24",
                            "Actions"      to "w-32"
                        ).forEach { (header, width) ->
                            th(header, className = "$GatewayAdminStyle.thBaseCss $width".trimEnd())
                        }
                    }
                }
                routesTbody = tbody()
            }
        }
    }

    private fun rebuildTable(routes: List<GatewayRoute>) {
        routesTbody.removeAll()
        if (routes.isEmpty()) {
            val row = Tr().apply {
                td(className = GatewayAdminStyle.emptyTdCss) {
                    setAttribute("colspan", "8")
                    span("No routes found. Click \"New Route\" to add one.")
                }
            }
            routesTbody.add(row)
        } else {
            routes.forEach { route ->
                routesTbody.add(buildRouteRow(route))
            }
        }
    }

    private fun buildRouteRow(route: GatewayRoute): Tr {
        return Tr(GatewayAdminStyle.rowCss).apply {
            td(className = GatewayAdminStyle.cellNameCss) {
                span(route.name.ifEmpty { "—" })
            }
            td(className = GatewayAdminStyle.cellCss) {
                span(
                    route.pathPattern.ifEmpty { "—" },
                    className = GatewayAdminStyle.pathBadgeCss
                )
            }
            td(className = GatewayAdminStyle.cellCss) {
                val (badgeBg, badgeText) = when (route.routingType) {
                    "PATH"          -> "bg-gray-100 text-gray-700"
                    "REGEX"         -> "bg-yellow-100 text-yellow-700"
                    "HEADER"        -> "bg-blue-100 text-blue-700"
                    "TRAFFIC_SPLIT" -> "bg-green-100 text-green-700"
                    else            -> "bg-gray-100 text-gray-700"
                }.let { it.split(" ")[0] to it.split(" ")[1] }
                span(
                    route.routingType.ifEmpty { "—" },
                    className = "$GatewayAdminStyle.typeBadgeBaseCss $badgeBg $badgeText"
                )
            }
            td(className = GatewayAdminStyle.metaCellCss) {
                span(formatTargets(route.targets))
            }
            td(className = GatewayAdminStyle.grayNowrapCss) {
                span(shortLb(route.loadBalancerType))
            }
            td(className = GatewayAdminStyle.cellCss) {
                val (bg, txt, label) = if (route.enabled)
                    Triple("bg-green-100", "text-green-700", "ACTIVE")
                else
                    Triple("bg-red-100", "text-red-700", "DISABLED")
                span(label, className = "$GatewayAdminStyle.statusBadgeBaseCss $bg $txt")
            }
            td(className = GatewayAdminStyle.metaNowrapCss) {
                span("${if (route.timeoutMs > 0) route.timeoutMs else 5000} ms")
            }
            td(className = GatewayAdminStyle.actionsCellCss) {
                div(className = GatewayAdminStyle.actionBtnGroupCss) {
                    button("", icon = "fas fa-pen", className = GatewayAdminStyle.editBtnCss) {
                        onClick { routeFormModal.openEdit(route) }
                    }
                    val (pauseIcon, _) =
                        if (route.enabled) ("fas fa-pause" to "Disable") else ("fas fa-play" to "Enable")
                    button("", icon = pauseIcon, className = GatewayAdminStyle.toggleBtnCss) {
                        onClickLaunch { toggleRoute(route) }
                    }
                    button("", icon = "fas fa-trash", className = GatewayAdminStyle.deleteBtnCss) {
                        onClickLaunch { confirmDelete(route) }
                    }
                }
            }
        }
    }

    // ── Data operations ────────────────────────────────────────────────────

    suspend fun refreshData() {
        allRoutes = GatewayApiService.listRoutes()
        val health = GatewayApiService.getHealth()
        updateStats(allRoutes, health)
        applyFilter(if (::searchInput.isInitialized) searchInput.value ?: "" else "")
        routeCountLabel.content = "${allRoutes.size} / ${allRoutes.size} route(s)"
    }

    private suspend fun reloadGateway() {
        try {
            val resp = GatewayApiService.reloadGateway()
            showToast("Gateway reloaded — ${resp.routes} route(s) active.", ToastType.SUCCESS)
            refreshData()
        } catch (e: Exception) {
            showToast("Reload failed: ${e.message}", ToastType.ERROR)
        }
    }

    private suspend fun toggleRoute(route: GatewayRoute) {
        try {
            if (route.enabled) {
                GatewayApiService.disableRoute(route.id)
                showToast("Route disabled.", ToastType.INFO)
            } else {
                GatewayApiService.enableRoute(route.id)
                showToast("Route enabled.", ToastType.SUCCESS)
            }
            refreshData()
        } catch (e: Exception) {
            showToast("Toggle failed: ${e.message}", ToastType.ERROR)
        }
    }

    private suspend fun confirmDelete(route: GatewayRoute) {
        if (window.confirm("Delete route \"${route.name}\"? This cannot be undone.")) {
            try {
                GatewayApiService.deleteRoute(route.id)
                showToast("Route deleted.", ToastType.SUCCESS)
                refreshData()
            } catch (e: Exception) {
                showToast("Delete failed: ${e.message}", ToastType.ERROR)
            }
        }
    }

    // ── Formatting helpers ─────────────────────────────────────────────────

    private fun formatTargets(targets: List<GatewayTarget>): String {
        if (targets.isEmpty()) return "—"
        val urls = targets.mapNotNull { it.url.takeIf { u -> u.isNotBlank() } }
        if (urls.isEmpty()) return "—"
        val preview = urls.take(2).joinToString(", ")
        return if (urls.size > 2) "$preview (+${urls.size - 2} more)" else preview
    }

    private fun shortLb(lb: String?): String = when (lb) {
        "ROUND_ROBIN" -> "RR"
        "WEIGHTED"    -> "W"
        "RANDOM"      -> "RND"
        else          -> lb ?: "—"
    }
}
