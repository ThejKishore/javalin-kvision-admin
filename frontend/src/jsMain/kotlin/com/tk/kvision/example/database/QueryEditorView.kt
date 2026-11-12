package com.tk.kvision.example.database

import com.tk.kvision.example.shared.ToastType
import com.tk.kvision.example.shared.showToast
import io.kvision.core.KVScope
import io.kvision.core.onClickLaunch
import io.kvision.core.onInput
import io.kvision.form.text.TextArea
import io.kvision.form.text.textArea
import io.kvision.html.*
import io.kvision.panel.SimplePanel
import kotlinx.coroutines.launch

/**
 * SQL query editor with a result grid.
 * Mirrors pgAdmin's Query Tool panel: SQL textarea → Run → Tabulator result grid + status bar.
 */
class QueryEditorView : SimplePanel() {

    private var currentServerId: String = ""
    private var currentDbName: String = ""

    private lateinit var contextLabel: Span
    private lateinit var sqlEditor: TextArea
    private lateinit var statusBar: Div
    private lateinit var resultContainer: Div

    object Style {
        const val headerCss       = "flex items-center gap-3 px-4 py-2 bg-white border-b border-gray-200 flex-shrink-0"
        const val contextBadgeCss = "text-xs text-gray-500 bg-gray-100 px-2 py-1 rounded font-mono"
        const val toolbarCss      = "flex items-center gap-2 px-4 py-2 bg-white border-b border-gray-200 flex-shrink-0"
        const val runBtnCss       = "flex items-center gap-2 px-3 py-1.5 bg-green-600 text-white rounded text-sm font-medium hover:bg-green-700 transition-colors"
        const val explainBtnCss   = "flex items-center gap-2 px-3 py-1.5 bg-blue-100 text-blue-700 rounded text-sm font-medium hover:bg-blue-200 transition-colors"
        const val clearBtnCss     = "flex items-center gap-2 px-3 py-1.5 bg-gray-100 text-gray-700 rounded text-sm font-medium hover:bg-gray-200 transition-colors"
        const val formatBtnCss    = "flex items-center gap-2 px-3 py-1.5 bg-gray-100 text-gray-700 rounded text-sm font-medium hover:bg-gray-200 transition-colors"
        const val editorAreaCss   = "flex-shrink-0"
        const val textAreaCss     = "w-full font-mono text-sm border-0 border-b border-gray-200 outline-none resize-none bg-gray-50 p-3 focus:bg-white focus:outline-none"
        const val statusBarCss    = "px-4 py-1.5 bg-gray-100 border-b border-gray-200 text-xs text-gray-500 flex items-center gap-4 flex-shrink-0"
        const val resultCss       = "flex-1 overflow-auto"
        const val resultTableCss  = "min-w-full text-sm bg-white"
        const val resultTheadCss  = "bg-gray-50 sticky top-0 z-10"
        const val resultThCss     = "px-3 py-2 text-left text-xs font-semibold text-gray-500 border-b border-gray-200 uppercase tracking-wider whitespace-nowrap"
        const val resultTrCss     = "border-b border-gray-100 hover:bg-blue-50 transition-colors"
        const val resultTdCss     = "px-3 py-2 text-xs text-gray-700 font-mono whitespace-nowrap max-w-xs overflow-hidden overflow-ellipsis"
        const val nullBadgeCss    = "text-gray-400 italic"
        const val errorBoxCss     = "mx-4 my-3 p-3 bg-red-50 border border-red-200 rounded text-sm text-red-700 font-mono whitespace-pre-wrap"
        const val emptyResultCss  = "px-4 py-8 text-center text-gray-400 text-sm"
        const val rowNumThCss     = "px-3 py-2 text-left text-xs font-semibold text-gray-400 border-b border-gray-200 w-10"
        const val rowNumTdCss     = "px-3 py-2 text-xs text-gray-400 font-mono w-10"
    }

    init {
        addCssClass("flex")
        addCssClass("flex-col")
        addCssClass("h-full")
        addCssClass("bg-gray-50")
        buildView()
    }

    private fun buildView() {
        // ── Header ─────────────────────────────────────────────────────────────
        div(className = Style.headerCss) {
            tag(TAG.I, className = "fas fa-terminal text-green-500")
            span("Query Editor", className = "text-sm font-semibold text-gray-700")
            contextLabel = span("No connection selected", className = Style.contextBadgeCss)
        }

        // ── Toolbar ────────────────────────────────────────────────────────────
        div(className = Style.toolbarCss) {
            button("Run", icon = "fas fa-play", className = Style.runBtnCss) {
                onClickLaunch { executeQuery() }
            }
            button("Explain", icon = "fas fa-search", className = Style.explainBtnCss) {
                onClickLaunch { explainQuery() }
            }
            button("Format", icon = "fas fa-align-left", className = Style.formatBtnCss) {
                onClick { formatSql() }
            }
            button("Clear", icon = "fas fa-eraser", className = Style.clearBtnCss) {
                onClick { clearEditor() }
            }
        }

        // ── SQL editor ─────────────────────────────────────────────────────────
        div(className = Style.editorAreaCss) {
            sqlEditor = textArea(value = "") {
                input.addCssClass("font-mono")
                input.addCssClass("text-sm")
                input.addCssClass("w-full")
                input.addCssClass("border-0")
                input.addCssClass("border-b")
                input.addCssClass("border-gray-200")
                input.addCssClass("outline-none")
                input.addCssClass("resize-none")
                input.addCssClass("bg-gray-50")
                input.addCssClass("p-3")
                input.setAttribute("rows", "8")
                input.setAttribute("spellcheck", "false")
                input.setAttribute("autocomplete", "off")
                input.placeholder = "-- Enter SQL query here\nSELECT * FROM your_table LIMIT 100;"
                onInput { /* live; no action needed */ }
            }
        }

        // ── Status bar ─────────────────────────────────────────────────────────
        statusBar = div(className = Style.statusBarCss) {
            span("Ready — select a database from the tree and run a query.")
        }

        // ── Result area ────────────────────────────────────────────────────────
        resultContainer = div(className = Style.resultCss) {
            div(className = Style.emptyResultCss) {
                tag(TAG.I, className = "fas fa-table text-gray-300 text-2xl mb-2 block")
                span("Query results will appear here.")
            }
        }
    }

    // ── Context ────────────────────────────────────────────────────────────────

    fun setContext(node: DbTreeNode) {
        currentServerId = node.meta["serverId"] ?: ""
        currentDbName = node.meta["dbName"] ?: ""
        val label = when {
            currentDbName.isNotEmpty() -> "$currentDbName @ ${node.meta["host"] ?: currentServerId}"
            currentServerId.isNotEmpty() -> node.meta["host"] ?: currentServerId
            else -> "No connection"
        }
        contextLabel.content = label
        // Pre-fill with a helpful template when a table is selected
        if (node.type == DbNodeType.TABLE) {
            val schema = node.meta["schema"] ?: "public"
            val table = node.meta["table"] ?: ""
            if (table.isNotEmpty() && (sqlEditor.value.isNullOrBlank())) {
                sqlEditor.value = "SELECT *\nFROM $schema.$table\nLIMIT 100;"
            }
        }
    }

    // ── Query execution ────────────────────────────────────────────────────────

    private suspend fun executeQuery() {
        val sql = sqlEditor.value?.trim() ?: ""
        if (sql.isEmpty()) { showToast("Please enter a SQL query.", ToastType.WARNING); return }
        if (currentServerId.isEmpty()) { showToast("Select a server/database in the tree first.", ToastType.WARNING); return }

        statusBar.removeAll()
        statusBar.div {
            tag(TAG.I, className = "fas fa-circle-notch fa-spin text-blue-500")
            span("  Executing…", className = "ml-2")
        }

        val result = DatabaseApiService.executeQuery(currentServerId, currentDbName.ifEmpty { "postgres" }, sql)
        renderResult(result)
    }

    private suspend fun explainQuery() {
        val sql = sqlEditor.value?.trim() ?: ""
        if (sql.isEmpty()) { showToast("Please enter a SQL query.", ToastType.WARNING); return }
        if (currentServerId.isEmpty()) { showToast("Select a server/database in the tree first.", ToastType.WARNING); return }

        val explainSql = "EXPLAIN ANALYZE $sql"
        val result = DatabaseApiService.executeQuery(currentServerId, currentDbName.ifEmpty { "postgres" }, explainSql)
        renderResult(result, isExplain = true)
    }

    private fun formatSql() {
        val raw = sqlEditor.value ?: return
        // Basic formatter: uppercase keywords, normalise whitespace
        val keywords = listOf("SELECT","FROM","WHERE","JOIN","LEFT JOIN","RIGHT JOIN","INNER JOIN",
            "ON","GROUP BY","ORDER BY","HAVING","LIMIT","OFFSET","INSERT INTO","VALUES",
            "UPDATE","SET","DELETE FROM","CREATE TABLE","DROP TABLE","ALTER TABLE",
            "EXPLAIN","ANALYZE","WITH","UNION","UNION ALL","AND","OR","NOT","IN","AS")
        var formatted = raw.trim()
        keywords.forEach { kw ->
            val pattern = Regex("(?i)\\b${kw.replace(" ", "\\s+")}\\b")
            formatted = pattern.replace(formatted, kw)
        }
        sqlEditor.value = formatted
        showToast("SQL formatted (keyword casing applied).", ToastType.INFO)
    }

    private fun clearEditor() {
        sqlEditor.value = ""
        resultContainer.removeAll()
        resultContainer.div(className = Style.emptyResultCss) {
            tag(TAG.I, className = "fas fa-table text-gray-300 text-2xl mb-2 block")
            span("Query results will appear here.")
        }
        statusBar.removeAll()
        statusBar.span("Cleared.")
    }

    // ── Result rendering ───────────────────────────────────────────────────────

    private fun renderResult(result: DbQueryResult, isExplain: Boolean = false) {
        resultContainer.removeAll()
        statusBar.removeAll()

        if (result.error != null) {
            statusBar.span("❌ Error — ${result.durationMs} ms", className = "text-red-600")
            resultContainer.div(className = Style.errorBoxCss) {
                span(result.error)
            }
            return
        }

        val rows = result.rows
        val cols = result.columns
        val durationLabel = "${result.durationMs} ms"
        val rowLabel = "${rows.size} row(s)"

        statusBar.span("✅ $rowLabel returned in $durationLabel")
        if (!isExplain) {
            statusBar.span(" | Columns: ${cols.size}", className = "text-gray-400")
        }

        if (cols.isEmpty() && rows.isEmpty()) {
            statusBar.removeAll()
            statusBar.span("✅ Query executed successfully — no rows returned. ($durationLabel)")
            resultContainer.div(className = Style.emptyResultCss) {
                tag(TAG.I, className = "fas fa-check-circle text-green-400 text-2xl mb-2 block")
                span("Query completed. No result set.")
            }
            return
        }

        resultContainer.table(className = Style.resultTableCss) {
            thead(className = Style.resultTheadCss) {
                tr {
                    th("#", className = Style.rowNumThCss)
                    cols.forEach { col -> th(col, className = Style.resultThCss) }
                }
            }
            tbody {
                rows.forEachIndexed { rowIdx, row ->
                    tr(className = Style.resultTrCss) {
                        td("${rowIdx + 1}", className = Style.rowNumTdCss)
                        row.forEachIndexed { colIdx, cell ->
                            val value = if (cols.getOrNull(colIdx) != null) cell else cell
                            td(className = Style.resultTdCss) {
                                if (value == "null" || value.isEmpty()) {
                                    span("NULL", className = Style.nullBadgeCss)
                                } else {
                                    span(value)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
