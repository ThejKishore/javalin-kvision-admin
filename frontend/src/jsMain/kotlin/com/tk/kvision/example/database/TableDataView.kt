package com.tk.kvision.example.database

import io.kvision.core.KVScope
import io.kvision.core.onClick
import io.kvision.core.onInput
import io.kvision.form.text.textInput
import io.kvision.html.*
import io.kvision.panel.SimplePanel
import kotlinx.coroutines.launch

/**
 * Paginated table data viewer — mirrors pgAdmin's "Data Output" tab.
 * Loads rows from the backend with configurable page size and offset.
 * Read-only in v1.
 */
class TableDataView : SimplePanel() {

    private var serverId: String = ""
    private var dbName: String = ""
    private var schema: String = ""
    private var tableName: String = ""

    private var currentOffset = 0
    private val pageSize = 100
    private var totalRows = 0L
    private var allColumns: List<String> = emptyList()
    private var allRows: List<List<String>> = emptyList()
    private var filterQuery = ""

    private lateinit var contextLabel: Span
    private lateinit var totalLabel: Span
    private lateinit var pageLabel: Span
    private lateinit var tableContainer: Div
    private lateinit var prevBtn: Button
    private lateinit var nextBtn: Button

    object Style {
        const val headerCss       = "flex items-center gap-3 px-4 py-2 bg-white border-b border-gray-200 flex-shrink-0"
        const val contextBadgeCss = "text-xs text-gray-500 bg-gray-100 px-2 py-1 rounded font-mono"
        const val toolbarCss      = "flex items-center gap-3 px-4 py-2 bg-white border-b border-gray-200 flex-shrink-0"
        const val filterInputCss  = "border border-gray-300 rounded px-2 py-1 text-xs w-64 focus:outline-none focus:ring-1 focus:ring-blue-500"
        const val pagerCss        = "ml-auto flex items-center gap-2"
        const val pagerLabelCss   = "text-xs text-gray-500"
        const val navBtnCss       = "px-2 py-1 rounded bg-gray-100 text-gray-700 text-xs hover:bg-gray-200 disabled:opacity-40 disabled:cursor-not-allowed"
        const val reloadBtnCss    = "flex items-center gap-1.5 px-3 py-1.5 bg-blue-100 text-blue-700 rounded text-xs font-medium hover:bg-blue-200"
        const val tableWrapCss    = "flex-1 overflow-auto"
        const val tableCss        = "min-w-full text-sm bg-white"
        const val theadCss        = "bg-gray-50 sticky top-0 z-10"
        const val thCss           = "px-3 py-2 text-left text-xs font-semibold text-gray-500 border-b border-gray-200 uppercase tracking-wider whitespace-nowrap"
        const val rowEvenCss      = "border-b border-gray-100 hover:bg-blue-50 transition-colors"
        const val rowOddCss       = "border-b border-gray-100 bg-gray-50/50 hover:bg-blue-50 transition-colors"
        const val tdCss           = "px-3 py-2 text-xs text-gray-700 font-mono whitespace-nowrap max-w-xs overflow-hidden"
        const val nullCss         = "text-gray-400 italic"
        const val rowNumThCss     = "px-3 py-2 text-left text-xs font-semibold text-gray-400 border-b border-gray-200 w-10"
        const val rowNumTdCss     = "px-3 py-2 text-xs text-gray-400 font-mono w-10"
        const val emptyStateCss   = "px-4 py-10 text-center text-gray-400 text-sm"
        const val loadingCss      = "px-4 py-6 text-center text-gray-400 text-sm flex items-center justify-center gap-2"
        const val statusBarCss    = "px-4 py-1.5 bg-gray-100 border-t border-gray-200 text-xs text-gray-500 flex-shrink-0"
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
            tag(TAG.I, className = "fas fa-th-list text-blue-400")
            span("Table Data", className = "text-sm font-semibold text-gray-700")
            contextLabel = span("No table selected", className = Style.contextBadgeCss)
        }

        div(className = Style.toolbarCss) {
            button("Reload", icon = "fas fa-sync-alt", className = Style.reloadBtnCss) {
                onClick { KVScope.launch { loadData() } }
            }
            textInput(value = "", className = Style.filterInputCss) {
                placeholder = "Filter rows (client-side)…"
                onInput {
                    filterQuery = value?.lowercase() ?: ""
                    rerenderTable()
                }
            }
            div(className = Style.pagerCss) {
                pageLabel = span("", className = Style.pagerLabelCss)
                prevBtn = button("", icon = "fas fa-chevron-left", className = Style.navBtnCss) {
                    onClick {
                        if (currentOffset > 0) {
                            currentOffset = maxOf(0, currentOffset - pageSize)
                            KVScope.launch { loadData() }
                        }
                    }
                }
                nextBtn = button("", icon = "fas fa-chevron-right", className = Style.navBtnCss) {
                    onClick {
                        if (currentOffset + pageSize < totalRows) {
                            currentOffset += pageSize
                            KVScope.launch { loadData() }
                        }
                    }
                }
                totalLabel = span("", className = Style.pagerLabelCss)
            }
        }

        tableContainer = div(className = Style.tableWrapCss) {
            div(className = Style.emptyStateCss) {
                tag(TAG.I, className = "fas fa-th-list text-gray-300 text-2xl mb-2 block")
                span("Select a table in the object browser to view its data.")
            }
        }

        div(className = Style.statusBarCss) {
            span("Read-only view — v1")
        }
    }

    // ── Context / data load ────────────────────────────────────────────────────

    fun setTable(node: DbTreeNode) {
        serverId = node.meta["serverId"] ?: ""
        dbName = node.meta["dbName"] ?: ""
        schema = node.meta["schema"] ?: "public"
        tableName = node.meta["table"] ?: ""
        currentOffset = 0
        contextLabel.content = if (tableName.isNotEmpty()) "$schema.$tableName" else "No table selected"
        if (tableName.isNotEmpty()) {
            KVScope.launch { loadData() }
        }
    }

    private suspend fun loadData() {
        tableContainer.removeAll()
        tableContainer.div(className = Style.loadingCss) {
            tag(TAG.I, className = "fas fa-circle-notch fa-spin text-blue-400")
            span("Loading…")
        }

        val response = DatabaseApiService.getTableData(serverId, dbName, schema, tableName, pageSize, currentOffset)
        allColumns = response.columns
        allRows = response.rows
        totalRows = response.totalRows
        updatePager()
        rerenderTable()
    }

    private fun updatePager() {
        val start = currentOffset + 1
        val end = minOf(currentOffset + pageSize, totalRows.toInt())
        pageLabel.content = "Rows $start–$end"
        totalLabel.content = "of $totalRows"
        prevBtn.disabled = currentOffset == 0
        nextBtn.disabled = currentOffset + pageSize >= totalRows
    }

    private fun rerenderTable() {
        tableContainer.removeAll()

        val filteredRows = if (filterQuery.isBlank()) allRows
        else allRows.filter { row -> row.any { cell -> cell.lowercase().contains(filterQuery) } }

        if (allColumns.isEmpty()) {
            tableContainer.div(className = Style.emptyStateCss) {
                tag(TAG.I, className = "fas fa-th-list text-gray-300 text-2xl mb-2 block")
                span("No data returned.")
            }
            return
        }

        tableContainer.table(className = Style.tableCss) {
            thead(className = Style.theadCss) {
                tr {
                    th("#", className = Style.rowNumThCss)
                    allColumns.forEach { col -> th(col, className = Style.thCss) }
                }
            }
            tbody {
                if (filteredRows.isEmpty()) {
                    tr {
                        td(className = Style.emptyStateCss) {
                            setAttribute("colspan", (allColumns.size + 1).toString())
                            span("No rows match the filter.")
                        }
                    }
                } else {
                    filteredRows.forEachIndexed { rowIdx, row ->
                        val rowCss = if (rowIdx % 2 == 0) Style.rowEvenCss else Style.rowOddCss
                        tr(className = rowCss) {
                            td("${currentOffset + rowIdx + 1}", className = Style.rowNumTdCss)
                            row.forEach { cell ->
                                td(className = Style.tdCss) {
                                    if (cell.isEmpty() || cell == "null") {
                                        span("NULL", className = Style.nullCss)
                                    } else {
                                        span(cell)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
