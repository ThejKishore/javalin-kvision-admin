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

    // ── CSS constants ──────────────────────────────────────────────────────
    private val headerCss       = "flex items-center gap-3 px-6 py-4 bg-white border-b border-gray-200 flex-shrink-0"
    private val tabBarCss       = "flex border-b border-gray-200 bg-white px-4 flex-shrink-0"
    private val contentCss      = "flex-1 overflow-auto"
    private val tabActiveCss    = "flex items-center px-4 py-3 text-sm font-medium border-b-2 border-indigo-600 text-indigo-600 cursor-pointer whitespace-nowrap"
    private val tabInactiveCss  = "flex items-center px-4 py-3 text-sm font-medium border-b-2 border-transparent text-gray-500 hover:text-gray-700 cursor-pointer whitespace-nowrap transition-colors"
    private val headerTitleCss  = "text-lg font-semibold text-gray-800"
    private val tabIconCss      = "mr-2 text-xs"
    private val headerIconCss   = "fas fa-cogs text-indigo-500 text-xl"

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
        div(className = headerCss) {
            tag(TAG.I, className = headerIconCss)
            span("Config Server UI", className = headerTitleCss)
        }
    }

    private fun buildTabBar() {
        div(className = tabBarCss) {
            tabs.forEachIndexed { i, (ico, label, _) ->
                val btn = div(className = tabCss(i == 0)) {
                    tag(TAG.I, className = "$ico $tabIconCss")
                    span(label)
                }
                btn.onClick { switchTab(i) }
                tabButtons.add(btn)
            }
        }
    }

    private fun buildContent() {
        div(className = contentCss) {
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

    private fun tabCss(active: Boolean) = if (active) tabActiveCss else tabInactiveCss
}
