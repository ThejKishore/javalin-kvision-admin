package com.tk.kvision.example.config

import io.kvision.core.onClick
import io.kvision.html.*
import io.kvision.panel.SimplePanel

/**
 * Config Server shell — owns the header + tab bar and delegates to:
 *   [ConfigManagementTab], [ServiceOnboardingTab], [AuditHistoryTab]
 */
class ConfigServerView : SimplePanel() {

    private data class TabDef(val icon: String, val label: String, val panel: SimplePanel)

    private val tabs = listOf(
        TabDef("fas fa-sliders-h",   "Configuration", ConfigManagementTab()),
        TabDef("fas fa-plus-circle", "Onboarding",    ServiceOnboardingTab()),
        TabDef("fas fa-history",     "Audit History", AuditHistoryTab())
    )
    private val tabButtons = mutableListOf<Div>()

    init {
        addCssClass("flex"); addCssClass("flex-col")
        addCssClass("h-full"); addCssClass("bg-gray-50")
        buildHeader()
        buildTabBar()
        buildContent()
    }

    private fun buildHeader() {
        div(className = "flex items-center gap-3 px-6 py-4 bg-white border-b border-gray-200 flex-shrink-0") {
            tag(TAG.I, className = "fas fa-cogs text-indigo-500 text-xl")
            span("Config Server UI", className = "text-lg font-semibold text-gray-800")
        }
    }

    private fun buildTabBar() {
        div(className = "flex border-b border-gray-200 bg-white px-4 flex-shrink-0") {
            tabs.forEachIndexed { i, (ico, label, _) ->
                val btn = div(className = tabCss(i == 0)) {
                    tag(TAG.I, className = "$ico mr-2 text-xs")
                    span(label)
                }
                btn.onClick { switchTab(i) }
                tabButtons.add(btn)
            }
        }
    }

    private fun buildContent() {
        div(className = "flex-1 overflow-auto") {
            tabs.forEachIndexed { i, (_, _, panel) ->
                panel.visible = (i == 0)
                add(panel)
            }
        }
    }

    private fun switchTab(idx: Int) {
        tabButtons.forEachIndexed { i, b -> b.getElement()?.className = tabCss(i == idx) }
        tabs.forEachIndexed { i, (_, _, panel) -> panel.visible = (i == idx) }
    }

    private fun tabCss(active: Boolean) =
        if (active)
            "flex items-center px-4 py-3 text-sm font-medium border-b-2 border-indigo-600 text-indigo-600 cursor-pointer whitespace-nowrap"
        else
            "flex items-center px-4 py-3 text-sm font-medium border-b-2 border-transparent text-gray-500 hover:text-gray-700 cursor-pointer whitespace-nowrap transition-colors"
}
