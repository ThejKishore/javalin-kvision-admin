package com.tk.kvision.example.database

import io.kvision.core.onClick
import io.kvision.html.*
import io.kvision.panel.SimplePanel

/**
 * Main Database Admin shell — mirrors pgAdmin's overall layout:
 *
 *   ┌─────────────────────────────────────────────────────────────┐
 *   │  Top header bar                                             │
 *   ├──────────────────┬──────────────────────────────────────────┤
 *   │  DbTreePanel     │  Tab bar: Query | Data | Properties |    │
 *   │  (w-64)          │          Dashboard                       │
 *   │                  │  ───────────────────────────────────     │
 *   │  [tree nodes]    │  Active tab content panel               │
 *   └──────────────────┴──────────────────────────────────────────┘
 *
 * Reacts to tree node selection to activate the most relevant tab
 * and passes context (serverId, dbName, schema, table) to each panel.
 */
class DatabaseAdminView : SimplePanel() {

    private val treePanel     = DbTreePanel { node -> handleNodeSelect(node) }
    private val queryEditor   = QueryEditorView()
    private val tableData     = TableDataView()
    private val dashboard     = DbDashboardView()
    private val properties    = PropertiesPanel()

    private data class TabDef(val id: String, val icon: String, val label: String, val panel: SimplePanel)

    private val tabs = listOf(
        TabDef("query",      "fas fa-terminal",    "Query Editor", queryEditor),
        TabDef("data",       "fas fa-th-list",      "Data",         tableData),
        TabDef("properties", "fas fa-info-circle",  "Properties",   properties),
        TabDef("dashboard",  "fas fa-tachometer-alt","Dashboard",   dashboard)
    )
    private val tabButtons = mutableListOf<Div>()
    private var activeTab = "query"

    // ── CSS ───────────────────────────────────────────────────────────────────
    object Style {
        const val headerCss     = "flex items-center gap-3 px-5 py-3 bg-white border-b border-gray-200 flex-shrink-0"
        const val headerTitleCss= "text-base font-semibold text-gray-800"
        const val headerIconCss = "fas fa-database text-indigo-500 text-lg"
        const val breadcrumbCss = "ml-auto text-xs text-gray-400 font-mono"
        const val bodyCss       = "flex flex-1 overflow-hidden"
        const val treePanelCss  = "flex-shrink-0 overflow-hidden border-r border-gray-700"
        const val rightCss      = "flex-1 flex flex-col overflow-hidden"
        const val tabBarCss     = "flex border-b border-gray-200 bg-white flex-shrink-0"
        const val tabActiveCss  = "flex items-center gap-1.5 px-4 py-2.5 text-sm font-medium border-b-2 border-indigo-600 text-indigo-600 cursor-pointer whitespace-nowrap"
        const val tabInactiveCss= "flex items-center gap-1.5 px-4 py-2.5 text-sm font-medium border-b-2 border-transparent text-gray-500 hover:text-gray-700 cursor-pointer whitespace-nowrap transition-colors"
        const val tabIconCss    = "text-xs"
        const val contentCss    = "flex-1 overflow-hidden"
    }

    init {
        addCssClass("flex")
        addCssClass("flex-col")
        addCssClass("h-full")
        addCssClass("bg-gray-50")
        buildShell()
    }

    private fun buildShell() {
        // ── Top header ─────────────────────────────────────────────────────────
        div(className = Style.headerCss) {
            tag(TAG.I, className = Style.headerIconCss)
            span("Database Admin", className = Style.headerTitleCss)
            span("pgAdmin-style object browser + query tool", className = Style.breadcrumbCss)
        }

        // ── Body: tree + right panel ───────────────────────────────────────────
        div(className = Style.bodyCss) {
            // Left tree
            div(className = Style.treePanelCss) {
                setAttribute("style", "width:260px")
                add(treePanel)
            }

            // Right panel
            div(className = Style.rightCss) {
                buildTabBar(this)
                buildContent(this)
            }
        }
    }

    private fun buildTabBar(parent: Div) {
        parent.div(className = Style.tabBarCss) {
            tabs.forEach { tab ->
                val btn = div(className = tabCss(tab.id == activeTab)) {
                    tag(TAG.I, className = "${tab.icon} ${Style.tabIconCss}")
                    span(tab.label)
                }
                btn.onClick { switchTab(tab.id) }
                tabButtons.add(btn)
            }
        }
    }

    private fun buildContent(parent: Div) {
        parent.div(className = Style.contentCss) {
            tabs.forEachIndexed { i, tab ->
                tab.panel.visible = (i == 0)
                add(tab.panel)
            }
        }
    }

    // ── Tab switching ──────────────────────────────────────────────────────────

    private fun switchTab(id: String) {
        activeTab = id
        tabButtons.forEachIndexed { i, btn ->
            btn.getElement()?.className = tabCss(tabs[i].id == id)
        }
        tabs.forEach { tab -> tab.panel.visible = (tab.id == id) }
    }

    private fun tabCss(active: Boolean) = if (active) Style.tabActiveCss else Style.tabInactiveCss

    // ── Tree node selection ────────────────────────────────────────────────────

    private fun handleNodeSelect(node: DbTreeNode) {
        // Always update query context (so the editor knows which DB to target)
        queryEditor.setContext(node)

        when (node.type) {
            DbNodeType.SERVER -> {
                dashboard.setServer(node)
                switchTab("dashboard")
            }
            DbNodeType.DATABASE -> {
                dashboard.setServer(node)
                switchTab("query")
            }
            DbNodeType.TABLE -> {
                tableData.setTable(node)
                properties.showNode(node)
                switchTab("data")
            }
            DbNodeType.VIEW -> {
                properties.showNode(node)
                switchTab("properties")
            }
            DbNodeType.FUNCTION -> {
                properties.showNode(node)
                switchTab("properties")
            }
            DbNodeType.SCHEMA -> {
                properties.showNode(node)
                switchTab("properties")
            }
            else -> {
                properties.showNode(node)
            }
        }
    }
}
