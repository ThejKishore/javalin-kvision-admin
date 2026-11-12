package com.tk.kvision.example.database

import com.tk.kvision.example.shared.ToastType
import com.tk.kvision.example.shared.showToast
import io.kvision.core.KVScope
import io.kvision.core.onClick
import io.kvision.html.*
import io.kvision.panel.SimplePanel
import kotlinx.coroutines.launch

/**
 * pgAdmin-style object browser tree panel.
 * Renders a lazy-loading tree of: Servers → Databases → Schemas → Tables/Views/Functions.
 * Calls [onNodeSelect] whenever the user clicks a leaf or container node.
 */
class DbTreePanel(private val onNodeSelect: (DbTreeNode) -> Unit) : SimplePanel() {

    private val roots: MutableList<DbTreeNode> = mutableListOf()
    private var treeContainer: Div? = null
    private var selectedNodeId: String? = null

    // ── CSS ───────────────────────────────────────────────────────────────────
    object Style {
        const val panelCss       = "flex flex-col h-full bg-gray-800 select-none overflow-hidden"
        const val headerCss      = "px-3 py-2 border-b border-gray-700 flex items-center justify-between flex-shrink-0"
        const val headerTitleCss = "text-xs font-semibold text-gray-400 uppercase tracking-widest"
        const val refreshBtnCss  = "text-gray-500 hover:text-gray-300 p-1 rounded transition-colors"
        const val treeCss        = "flex-1 overflow-y-auto py-1"
        const val nodeRowCss     = "flex items-center gap-1.5 px-2 py-1 cursor-pointer rounded mx-1 hover:bg-gray-700 transition-colors group"
        const val nodeRowActiveCss = "flex items-center gap-1.5 px-2 py-1 cursor-pointer rounded mx-1 bg-blue-700 text-white transition-colors group"
        const val chevronCss     = "w-3 text-gray-500 text-xs flex-shrink-0 transition-transform"
        const val iconCss        = "w-4 text-center text-xs flex-shrink-0"
        const val labelCss       = "text-sm text-gray-300 truncate leading-none"
        const val labelActiveCss = "text-sm text-white truncate leading-none"
        const val spinnerCss     = "fas fa-circle-notch fa-spin text-gray-500 text-xs ml-1"
        const val emptyStateCss  = "px-4 py-6 text-center text-gray-500 text-xs"
        const val loadingCss     = "px-4 py-3 text-gray-500 text-xs flex items-center gap-2"
    }

    init {
        addCssClass("flex-col")
        addCssClass("h-full")
        addCssClass("bg-gray-800")
        addCssClass("select-none")
        addCssClass("overflow-hidden")
        addCssClass("flex")
        buildPanel()
        KVScope.launch { loadServers() }
    }

    private fun buildPanel() {
        div(className = Style.headerCss) {
            span("Object Browser", className = Style.headerTitleCss)
            button("", icon = "fas fa-sync-alt", className = Style.refreshBtnCss) {
                onClick { KVScope.launch { loadServers() } }
            }
        }
        treeContainer = div(className = Style.treeCss) {
            div(className = Style.loadingCss) {
                tag(TAG.I, className = Style.spinnerCss)
                span("Loading servers…")
            }
        }
    }

    // ── Data loading ──────────────────────────────────────────────────────────

    private suspend fun loadServers() {
        val servers = DatabaseApiService.listServers()
        roots.clear()
        servers.forEach { server ->
            val statusIcon = if (server.status == "UP") "🟢" else "⚪"
            val node = DbTreeNode(
                id = "server:${server.id}",
                label = "$statusIcon ${server.name} (${server.host}:${server.port})",
                type = DbNodeType.SERVER,
                icon = "fas fa-server text-blue-400",
                meta = mapOf(
                    "serverId" to server.id,
                    "host" to server.host,
                    "port" to server.port.toString(),
                    "user" to server.user,
                    "version" to server.status
                )
            )
            roots.add(node)
        }
        if (roots.isEmpty()) {
            roots.add(DbTreeNode(
                id = "server:demo",
                label = "⚪ localhost:5432",
                type = DbNodeType.SERVER,
                icon = "fas fa-server text-gray-400",
                meta = mapOf("serverId" to "demo", "host" to "localhost", "port" to "5432", "user" to "postgres")
            ))
        }
        rerenderTree()
    }

    private suspend fun expandNode(node: DbTreeNode) {
        if (node.loaded) return
        node.loaded = true
        when (node.type) {
            DbNodeType.SERVER   -> loadDatabases(node)
            DbNodeType.DATABASE -> loadSchemas(node)
            DbNodeType.SCHEMA   -> loadSchemaChildren(node)
            DbNodeType.TABLE_GROUP    -> loadTables(node)
            DbNodeType.VIEW_GROUP     -> loadViews(node)
            DbNodeType.FUNCTION_GROUP -> loadFunctions(node)
            else -> { /* leaf nodes have no children */ }
        }
        rerenderTree()
    }

    private suspend fun loadDatabases(serverNode: DbTreeNode) {
        val serverId = serverNode.meta["serverId"] ?: return
        val dbs = DatabaseApiService.getDatabases(serverId)
        serverNode.children.clear()
        dbs.forEach { db ->
            serverNode.children.add(DbTreeNode(
                id = "${serverNode.id}/db:${db.name}",
                label = db.name,
                type = DbNodeType.DATABASE,
                icon = "fas fa-database text-yellow-400",
                meta = serverNode.meta + mapOf("dbName" to db.name, "owner" to db.owner, "encoding" to db.encoding, "size" to db.size)
            ))
        }
        if (serverNode.children.isEmpty()) {
            serverNode.children.add(DbTreeNode(
                id = "${serverNode.id}/db:postgres",
                label = "postgres",
                type = DbNodeType.DATABASE,
                icon = "fas fa-database text-yellow-400",
                meta = serverNode.meta + mapOf("dbName" to "postgres")
            ))
        }
    }

    private suspend fun loadSchemas(dbNode: DbTreeNode) {
        val serverId = dbNode.meta["serverId"] ?: return
        val dbName = dbNode.meta["dbName"] ?: return
        val schemas = DatabaseApiService.getSchemas(serverId, dbName)
        dbNode.children.clear()
        val schemaList = schemas.ifEmpty { listOf(DbSchema("public"), DbSchema("information_schema")) }
        schemaList.forEach { schema ->
            dbNode.children.add(DbTreeNode(
                id = "${dbNode.id}/schema:${schema.name}",
                label = schema.name,
                type = DbNodeType.SCHEMA,
                icon = "fas fa-layer-group text-green-400",
                meta = dbNode.meta + mapOf("schema" to schema.name, "owner" to schema.owner)
            ))
        }
    }

    private fun loadSchemaChildren(schemaNode: DbTreeNode) {
        schemaNode.children.clear()
        schemaNode.children.add(DbTreeNode(
            id = "${schemaNode.id}/tables",
            label = "Tables",
            type = DbNodeType.TABLE_GROUP,
            icon = "fas fa-table text-blue-300",
            meta = schemaNode.meta
        ))
        schemaNode.children.add(DbTreeNode(
            id = "${schemaNode.id}/views",
            label = "Views",
            type = DbNodeType.VIEW_GROUP,
            icon = "fas fa-eye text-purple-300",
            meta = schemaNode.meta
        ))
        schemaNode.children.add(DbTreeNode(
            id = "${schemaNode.id}/functions",
            label = "Functions",
            type = DbNodeType.FUNCTION_GROUP,
            icon = "fas fa-code text-orange-300",
            meta = schemaNode.meta
        ))
    }

    private suspend fun loadTables(groupNode: DbTreeNode) {
        val serverId = groupNode.meta["serverId"] ?: return
        val dbName = groupNode.meta["dbName"] ?: return
        val schema = groupNode.meta["schema"] ?: return
        val tables = try { DatabaseApiService.getTables(serverId, dbName, schema) } catch (e: Exception) { emptyList() }
        groupNode.children.clear()
        tables.forEach { table ->
            groupNode.children.add(DbTreeNode(
                id = "${groupNode.id}/table:${table.name}",
                label = table.name,
                type = DbNodeType.TABLE,
                icon = "fas fa-th-list text-blue-300",
                meta = groupNode.meta + mapOf("table" to table.name, "rowCount" to table.rowCount.toString(), "tableSize" to table.size, "owner" to table.owner)
            ))
        }
        if (groupNode.children.isEmpty()) {
            groupNode.label = "Tables (empty)"
        } else {
            groupNode.label = "Tables (${tables.size})"
        }
    }

    private suspend fun loadViews(groupNode: DbTreeNode) {
        val serverId = groupNode.meta["serverId"] ?: return
        val dbName = groupNode.meta["dbName"] ?: return
        val schema = groupNode.meta["schema"] ?: return
        val views = try { DatabaseApiService.getViews(serverId, dbName, schema) } catch (e: Exception) { emptyList() }
        groupNode.children.clear()
        views.forEach { view ->
            groupNode.children.add(DbTreeNode(
                id = "${groupNode.id}/view:${view.name}",
                label = view.name,
                type = DbNodeType.VIEW,
                icon = "fas fa-eye text-purple-300",
                meta = groupNode.meta + mapOf("view" to view.name, "owner" to view.owner)
            ))
        }
        if (views.isNotEmpty()) groupNode.label = "Views (${views.size})"
    }

    private suspend fun loadFunctions(groupNode: DbTreeNode) {
        val serverId = groupNode.meta["serverId"] ?: return
        val dbName = groupNode.meta["dbName"] ?: return
        val schema = groupNode.meta["schema"] ?: return
        val functions = try { DatabaseApiService.getFunctions(serverId, dbName, schema) } catch (e: Exception) { emptyList() }
        groupNode.children.clear()
        functions.forEach { fn ->
            groupNode.children.add(DbTreeNode(
                id = "${groupNode.id}/fn:${fn.name}",
                label = "${fn.name}(${fn.arguments})",
                type = DbNodeType.FUNCTION,
                icon = "fas fa-code text-orange-300",
                meta = groupNode.meta + mapOf("function" to fn.name, "returnType" to fn.returnType, "language" to fn.language)
            ))
        }
        if (functions.isNotEmpty()) groupNode.label = "Functions (${functions.size})"
    }

    // ── Rendering ─────────────────────────────────────────────────────────────

    private fun rerenderTree() {
        val container = treeContainer ?: return
        container.removeAll()
        if (roots.isEmpty()) {
            container.div(className = Style.emptyStateCss) {
                span("No servers configured.")
            }
        } else {
            roots.forEach { root -> renderNode(container, root, 0) }
        }
    }

    private fun renderNode(parent: Div, node: DbTreeNode, depth: Int) {
        val isActive = node.id == selectedNodeId
        val indent = depth * 14

        val row = parent.div(className = if (isActive) Style.nodeRowActiveCss else Style.nodeRowCss) {
            getElement()?.asDynamic()?.style?.paddingLeft = "${8 + indent}px"
        }

        val hasChildren = node.type !in setOf(DbNodeType.TABLE, DbNodeType.VIEW, DbNodeType.FUNCTION, DbNodeType.COLUMN)
        row.apply {
            // Chevron
            if (hasChildren) {
                val chevronIcon = if (node.expanded) "fas fa-chevron-down" else "fas fa-chevron-right"
                tag(TAG.I, className = "$chevronIcon ${Style.chevronCss}")
            } else {
                span("", className = "w-3 flex-shrink-0")
            }
            // Icon
            tag(TAG.I, className = "${node.icon} ${Style.iconCss}")
            // Label
            span(node.label, className = if (isActive) Style.labelActiveCss else Style.labelCss)
        }

        row.onClick {
            selectedNodeId = node.id
            if (hasChildren) {
                node.expanded = !node.expanded
                if (node.expanded && !node.loaded) {
                    KVScope.launch {
                        try {
                            expandNode(node)
                        } catch (e: Exception) {
                            showToast("Failed to load: ${e.message}", ToastType.ERROR)
                            node.loaded = false
                        }
                    }
                } else {
                    rerenderTree()
                }
            } else {
                rerenderTree()
            }
            onNodeSelect(node)
        }

        // Render children if expanded
        if (node.expanded) {
            node.children.forEach { child -> renderNode(parent, child, depth + 1) }
        }
    }

    /** Force a full tree refresh (e.g. after external state change). */
    fun reloadTree() {
        KVScope.launch { loadServers() }
    }
}
