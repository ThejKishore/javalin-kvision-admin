package com.tk.kvision.example.database

import io.kvision.core.KVScope
import io.kvision.html.*
import io.kvision.panel.SimplePanel
import kotlinx.coroutines.launch

/**
 * Properties panel — shows metadata for the currently selected tree node.
 * Renders as a two-column key/value table, adapting to the node type.
 */
class PropertiesPanel : SimplePanel() {

    private lateinit var contextLabel: Span
    private lateinit var propsContainer: Div
    private lateinit var columnsContainer: Div

    object Style {
        const val headerCss       = "flex items-center gap-3 px-4 py-2 bg-white border-b border-gray-200 flex-shrink-0"
        const val contextBadgeCss = "text-xs text-gray-500 bg-gray-100 px-2 py-1 rounded font-mono"
        const val scrollCss       = "flex-1 overflow-y-auto"
        const val sectionCss      = "px-4 py-3"
        const val sectionTitleCss = "text-xs font-semibold text-gray-500 uppercase tracking-widest mb-3"
        const val tableCss        = "w-full text-sm mb-4"
        const val thKeyCss        = "px-3 py-2 text-left text-xs font-semibold text-gray-500 w-40 border-b border-gray-100 bg-gray-50"
        const val tdValCss        = "px-3 py-2 text-xs text-gray-800 font-mono border-b border-gray-100"
        const val colThCss        = "px-3 py-2 text-left text-xs font-semibold text-gray-500 uppercase border-b border-gray-200"
        const val colTdCss        = "px-3 py-2 text-xs text-gray-700 border-b border-gray-100"
        const val badgePkCss      = "inline-flex items-center px-1.5 py-0.5 rounded text-xs bg-yellow-100 text-yellow-700 font-semibold mr-1"
        const val badgeNullCss    = "inline-flex items-center px-1.5 py-0.5 rounded text-xs bg-green-100 text-green-700"
        const val badgeNotNullCss = "inline-flex items-center px-1.5 py-0.5 rounded text-xs bg-red-100 text-red-700"
        const val emptyStateCss   = "px-4 py-10 text-center text-gray-400 text-sm"
        const val nodeTypeBadge   = "inline-flex items-center gap-1.5 px-2 py-0.5 rounded text-xs font-semibold bg-indigo-100 text-indigo-700 ml-2"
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
            tag(TAG.I, className = "fas fa-info-circle text-indigo-400")
            span("Properties", className = "text-sm font-semibold text-gray-700")
            contextLabel = span("Nothing selected", className = Style.contextBadgeCss)
        }
        div(className = Style.scrollCss) {
            propsContainer = div(className = Style.sectionCss) {
                div(className = Style.emptyStateCss) {
                    tag(TAG.I, className = "fas fa-mouse-pointer text-gray-300 text-2xl mb-2 block")
                    span("Select an object in the tree to view its properties.")
                }
            }
            columnsContainer = div(className = Style.sectionCss)
        }
    }

    // ── Node display ───────────────────────────────────────────────────────────

    fun showNode(node: DbTreeNode) {
        val typeName = node.type.name.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() }
        contextLabel.content = "${node.label} ($typeName)"

        propsContainer.removeAll()
        columnsContainer.removeAll()

        propsContainer.apply {
            span("General", className = Style.sectionTitleCss)
            buildPropsTable(generalProps(node))

            if (node.meta.isNotEmpty()) {
                span("Connection", className = Style.sectionTitleCss)
                buildPropsTable(connectionProps(node))
            }
        }

        // For TABLE nodes, also load and show columns
        if (node.type == DbNodeType.TABLE) {
            KVScope.launch { loadColumns(node) }
        }
    }

    private fun generalProps(node: DbTreeNode): List<Pair<String, String>> {
        return when (node.type) {
            DbNodeType.SERVER -> listOf(
                "Name" to node.label,
                "Host" to (node.meta["host"] ?: "—"),
                "Port" to (node.meta["port"] ?: "—"),
                "Username" to (node.meta["user"] ?: "—"),
                "Status" to (node.meta["version"] ?: "UNKNOWN")
            )
            DbNodeType.DATABASE -> listOf(
                "Database" to (node.meta["dbName"] ?: "—"),
                "Owner" to (node.meta["owner"] ?: "—"),
                "Encoding" to (node.meta["encoding"] ?: "—"),
                "Size" to (node.meta["size"] ?: "—"),
                "Tablespace" to (node.meta["tablespace"] ?: "pg_default")
            )
            DbNodeType.SCHEMA -> listOf(
                "Schema" to (node.meta["schema"] ?: "—"),
                "Owner" to (node.meta["owner"] ?: "—"),
                "Database" to (node.meta["dbName"] ?: "—")
            )
            DbNodeType.TABLE -> listOf(
                "Table" to (node.meta["table"] ?: "—"),
                "Schema" to (node.meta["schema"] ?: "—"),
                "Owner" to (node.meta["owner"] ?: "—"),
                "Row Estimate" to (node.meta["rowCount"] ?: "—"),
                "Size" to (node.meta["tableSize"] ?: "—"),
                "Tablespace" to (node.meta["tablespace"] ?: "pg_default")
            )
            DbNodeType.VIEW -> listOf(
                "View" to (node.meta["view"] ?: "—"),
                "Schema" to (node.meta["schema"] ?: "—"),
                "Owner" to (node.meta["owner"] ?: "—")
            )
            DbNodeType.FUNCTION -> listOf(
                "Function" to (node.meta["function"] ?: "—"),
                "Schema" to (node.meta["schema"] ?: "—"),
                "Return Type" to (node.meta["returnType"] ?: "—"),
                "Language" to (node.meta["language"] ?: "—")
            )
            else -> listOf("Label" to node.label, "Type" to node.type.name)
        }
    }

    private fun connectionProps(node: DbTreeNode): List<Pair<String, String>> {
        val serverId = node.meta["serverId"]
        val dbName = node.meta["dbName"]
        val host = node.meta["host"]
        val port = node.meta["port"]
        return buildList {
            if (serverId != null) add("Server ID" to serverId)
            if (host != null && port != null) add("Address" to "$host:$port")
            if (dbName != null) add("Database" to dbName)
        }
    }

    private fun Div.buildPropsTable(props: List<Pair<String, String>>) {
        if (props.isEmpty()) return
        table(className = Style.tableCss) {
            tbody {
                props.forEach { (key, value) ->
                    tr {
                        th(key, className = Style.thKeyCss)
                        td(value.ifEmpty { "—" }, className = Style.tdValCss)
                    }
                }
            }
        }
    }

    private suspend fun loadColumns(node: DbTreeNode) {
        val serverId = node.meta["serverId"] ?: return
        val dbName   = node.meta["dbName"] ?: return
        val schema   = node.meta["schema"] ?: return
        val table    = node.meta["table"] ?: return

        val columns = try { DatabaseApiService.getColumns(serverId, dbName, schema, table) } catch (e: Exception) { emptyList() }
        if (columns.isEmpty()) return

        columnsContainer.removeAll()
        columnsContainer.apply {
            span("Columns (${columns.size})", className = Style.sectionTitleCss)
            table(className = Style.tableCss) {
                thead {
                    tr {
                        listOf("#", "Name", "Type", "Nullable", "Default", "").forEach { h ->
                            th(h, className = Style.colThCss)
                        }
                    }
                }
                tbody {
                    columns.sortedBy { it.position }.forEach { col ->
                        tr {
                            td(col.position.toString(), className = Style.colTdCss)
                            td(className = Style.colTdCss) {
                                if (col.isPrimary) span("PK", className = Style.badgePkCss)
                                span(col.name)
                            }
                            td(col.type, className = "${Style.colTdCss} font-mono")
                            td(className = Style.colTdCss) {
                                if (col.nullable) {
                                    span("YES", className = Style.badgeNullCss)
                                } else {
                                    span("NO", className = Style.badgeNotNullCss)
                                }
                            }
                            td(col.default ?: "—", className = "${Style.colTdCss} font-mono text-gray-400")
                            td("", className = Style.colTdCss)
                        }
                    }
                }
            }
        }
    }
}
