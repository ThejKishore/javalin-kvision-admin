package com.tk.kvision.example.database

import io.kvision.chart.*
import io.kvision.core.Color
import io.kvision.core.KVScope
import io.kvision.core.onClick
import io.kvision.html.*
import io.kvision.panel.SimplePanel
import kotlinx.browser.window
import kotlinx.coroutines.launch

/**
 * Server/database dashboard — mirrors pgAdmin's Dashboard tab.
 * Shows live stats cards + a connections/TPS line chart + database list.
 */
class DbDashboardView : SimplePanel() {

    private var currentServerId: String = ""
    private var pollHandle: Int = -1

    private lateinit var contextLabel: Span
    private lateinit var statsContainer: Div
    private lateinit var dbListContainer: Div
    private lateinit var chartContainer: Div

    // Stat card value refs
    private lateinit var connectionsValue: Span
    private lateinit var maxConnValue: Span
    private lateinit var activeQueriesValue: Span
    private lateinit var cacheHitValue: Span
    private lateinit var tpsValue: Span
    private lateinit var versionValue: Span

    // Chart data history (last 20 points)
    private val tpsHistory = ArrayDeque<Double>(20)
    private val connHistory = ArrayDeque<Int>(20)
    private var chartComponent: Chart? = null

    object Style {
        const val headerCss       = "flex items-center gap-3 px-4 py-2 bg-white border-b border-gray-200 flex-shrink-0"
        const val contextBadgeCss = "text-xs text-gray-500 bg-gray-100 px-2 py-1 rounded font-mono"
        const val toolbarCss      = "flex items-center gap-2 px-4 py-2 bg-white border-b border-gray-200 flex-shrink-0"
        const val refreshBtnCss   = "flex items-center gap-1.5 px-3 py-1.5 bg-blue-100 text-blue-700 rounded text-xs font-medium hover:bg-blue-200"
        const val scrollCss       = "flex-1 overflow-y-auto"
        const val sectionCss      = "px-4 py-3"
        const val sectionTitleCss = "text-xs font-semibold text-gray-500 uppercase tracking-widest mb-3"
        const val statsGridCss    = "grid grid-cols-3 gap-3"
        const val statCardCss     = "bg-white rounded-lg border border-gray-200 p-4 flex flex-col gap-1"
        const val statValueCss    = "text-2xl font-bold text-gray-800"
        const val statLabelCss    = "text-xs text-gray-500 uppercase tracking-wider"
        const val chartCardCss    = "bg-white rounded-lg border border-gray-200 p-4"
        const val chartTitleCss   = "text-xs font-semibold text-gray-600 mb-3"
        const val dbTableCss      = "w-full text-sm"
        const val dbThCss         = "px-3 py-2 text-left text-xs font-semibold text-gray-500 uppercase border-b border-gray-200"
        const val dbTdCss         = "px-3 py-2 text-xs text-gray-700 border-b border-gray-100"
        const val emptyStateCss   = "px-4 py-10 text-center text-gray-400 text-sm"
    }

    init {
        addCssClass("flex")
        addCssClass("flex-col")
        addCssClass("h-full")
        addCssClass("bg-gray-50")
        buildView()
    }

    private fun buildView() {
        div(className = Style.headerCss) {
            tag(TAG.I, className = "fas fa-tachometer-alt text-indigo-500")
            span("Dashboard", className = "text-sm font-semibold text-gray-700")
            contextLabel = span("No server selected", className = Style.contextBadgeCss)
        }

        div(className = Style.toolbarCss) {
            button("Refresh", icon = "fas fa-sync-alt", className = Style.refreshBtnCss) {
                onClick { KVScope.launch { loadStats() } }
            }
        }

        div(className = Style.scrollCss) {
            // ── Stats cards ──────────────────────────────────────────────────
            div(className = Style.sectionCss) {
                span("Server Statistics", className = Style.sectionTitleCss)
                statsContainer = div(className = Style.statsGridCss) {
                    // placeholders — filled by updateStatsCards()
                    connectionsValue  = statCard(this, "Active Connections", "—", "fas fa-plug text-blue-500")
                    maxConnValue      = statCard(this, "Max Connections",    "—", "fas fa-layer-group text-gray-400")
                    activeQueriesValue= statCard(this, "Active Queries",     "—", "fas fa-bolt text-yellow-500")
                    cacheHitValue     = statCard(this, "Cache Hit Rate",     "—", "fas fa-memory text-green-500")
                    tpsValue          = statCard(this, "Transactions/sec",   "—", "fas fa-tachometer-alt text-purple-500")
                    versionValue      = statCard(this, "DB Version",         "—", "fas fa-info-circle text-indigo-400")
                }
            }

            // ── Live chart ───────────────────────────────────────────────────
            div(className = Style.sectionCss) {
                div(className = Style.chartCardCss) {
                    span("Transactions / sec (live)", className = Style.chartTitleCss)
                    chartContainer = div {
                        buildChart()
                    }
                }
            }

            // ── Database list ────────────────────────────────────────────────
            div(className = Style.sectionCss) {
                span("Databases", className = Style.sectionTitleCss)
                dbListContainer = div()
            }
        }
    }

    private fun statCard(parent: Div, label: String, initialValue: String, iconCss: String): Span {
        val valueSpan = Span(initialValue, className = Style.statValueCss)
        parent.div(className = Style.statCardCss) {
            div(className = "flex items-center gap-2 mb-1") {
                tag(TAG.I, className = "$iconCss text-sm")
                span(label, className = Style.statLabelCss)
            }
            add(valueSpan)
        }
        return valueSpan
    }

    private fun buildChart() {
        val emptyData = (1..20).map { 0.0 }.unsafeCast<List<dynamic>>()

        chartComponent = chart(
            configuration = Configuration(
                type = ChartType.LINE,
                dataSets = listOf(
                    DataSets(
                        label = "TPS",
                        data = emptyData,
                        borderColor = listOf(Color.rgba(99, 102, 241, 255)),
                        backgroundColor = listOf(Color.rgba(99, 102, 241, 26)),
                        fill = true,
                        tension = 0.4,
                        pointRadius = listOf(2)
                    )
                ),
                labels = (1..20).map { "" },
                options = ChartOptions(
                    animation = AnimationOptions(duration = 300),
                    plugins = PluginsOptions(
                        legend = LegendOptions(display = false)
                    ),
                    scales = mapOf(
                        "y" to ChartScales(
                            beginAtZero = true,
                            ticks = TickOptions(color = Color.rgba(107, 114, 128, 255))
                        ),
                        "x" to ChartScales(
                            ticks = TickOptions(display = false)
                        )
                    )
                )
            ),
            className = "h-32"
        )
    }

    // ── Context ────────────────────────────────────────────────────────────────

    fun setServer(node: DbTreeNode) {
        stopPolling()
        currentServerId = node.meta["serverId"] ?: ""
        val host = node.meta["host"] ?: currentServerId
        contextLabel.content = host
        KVScope.launch {
            loadStats()
            loadDatabaseList()
        }
        startPolling()
    }

    // ── Data loading ───────────────────────────────────────────────────────────

    private suspend fun loadStats() {
        if (currentServerId.isEmpty()) return
        val stats = DatabaseApiService.getServerStats(currentServerId)
        updateStatsCards(stats)
        updateChart(stats.transactionsPerSec)
    }

    private suspend fun loadDatabaseList() {
        if (currentServerId.isEmpty()) return
        val dbs = DatabaseApiService.getDatabases(currentServerId)
        dbListContainer.removeAll()
        if (dbs.isEmpty()) {
            dbListContainer.div(className = Style.emptyStateCss) {
                span("No databases found.")
            }
            return
        }
        dbListContainer.table(className = Style.dbTableCss) {
            thead {
                tr {
                    listOf("Name", "Owner", "Encoding", "Size", "Tablespace").forEach { h ->
                        th(h, className = Style.dbThCss)
                    }
                }
            }
            tbody {
                dbs.forEach { db ->
                    tr {
                        td(db.name, className = Style.dbTdCss)
                        td(db.owner.ifEmpty { "—" }, className = Style.dbTdCss)
                        td(db.encoding, className = Style.dbTdCss)
                        td(db.size.ifEmpty { "—" }, className = Style.dbTdCss)
                        td(db.tablespace.ifEmpty { "—" }, className = Style.dbTdCss)
                    }
                }
            }
        }
    }

    private fun updateStatsCards(stats: DbStats) {
        connectionsValue.content   = stats.activeConnections.toString()
        maxConnValue.content       = stats.maxConnections.toString()
        activeQueriesValue.content = stats.activeQueries.toString()
        val cacheHitPct = (stats.cacheHitRate * 100).asDynamic().toFixed(1)
        val tpsFixed    = stats.transactionsPerSec.asDynamic().toFixed(1)
        cacheHitValue.content      = "$cacheHitPct%"
        tpsValue.content           = "$tpsFixed"
        versionValue.content       = stats.dbVersion.take(12).ifEmpty { "—" }
    }

    private fun updateChart(tps: Double) {
        if (tpsHistory.size >= 20) tpsHistory.removeFirst()
        tpsHistory.addLast(tps)
        val chart = chartComponent ?: return
        try {
            val newData = (List(20 - tpsHistory.size) { 0.0 } + tpsHistory.toList()).unsafeCast<List<dynamic>>()
            val updated = chart.configuration.copy(
                dataSets = listOf(chart.configuration.dataSets[0].copy(data = newData))
            )
            chart.configuration = updated
            chart.update()
        } catch (_: Exception) { /* chart may not be mounted yet */ }
    }

    // ── Polling ────────────────────────────────────────────────────────────────

    private fun startPolling() {
        pollHandle = window.setInterval({
            KVScope.launch { loadStats() }
        }, 10_000)
    }

    fun stopPolling() {
        if (pollHandle != -1) {
            window.clearInterval(pollHandle)
            pollHandle = -1
        }
    }
}
