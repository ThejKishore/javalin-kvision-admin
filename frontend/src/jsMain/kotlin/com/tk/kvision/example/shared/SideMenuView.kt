package com.tk.kvision.example.shared

import io.kvision.core.onClick
import io.kvision.html.*
import io.kvision.panel.SimplePanel

/**
 * Left-side navigation menu.
 * Calls [onSelect] with "gateway" or "config" when the user switches views.
 */
class SideMenuView(private val onSelect: (String) -> Unit) : SimplePanel() {

    private var activeId = "gateway"
    private val navItems = mutableListOf<Pair<String, Div>>()

    // ── CSS constants ──────────────────────────────────────────────────────
    private val headerCss       = "px-5 py-4 border-b border-gray-700 flex-shrink-0"
    private val headerInnerCss  = "flex items-center gap-2 mb-0.5"
    private val platformTitleCss = "text-white text-base font-bold tracking-tight"
    private val subtitleCss     = "text-gray-400 text-xs mt-0.5 block"
    private val navContainerCss = "flex-1 overflow-y-auto py-3 px-2"
    private val footerCss       = "px-4 py-3 border-t border-gray-700 flex-shrink-0"
    private val footerTextCss   = "text-gray-500 text-xs"
    private val sectionLabelCss = "block px-3 py-1 text-gray-500 uppercase mb-1 text-xs font-semibold tracking-widest"
    private val navItemLabelCss = "text-sm font-medium leading-none"
    private val navItemActiveCss   = "flex items-center gap-3 px-3 py-2.5 rounded-lg bg-blue-600 text-white cursor-pointer mb-0.5"
    private val navItemInactiveCss = "flex items-center gap-3 px-3 py-2.5 rounded-lg text-gray-300 hover:bg-gray-700 hover:text-white cursor-pointer transition-colors mb-0.5"
    private val brandIconCss       = "fas fa-bolt text-yellow-400"
    private val navIconCss         = "w-4 text-center text-sm"

    init {
        addCssClass("w-60")
        addCssClass("bg-gray-900")
        addCssClass("flex")
        addCssClass("flex-col")
        addCssClass("flex-shrink-0")
        addCssClass("h-full")
        addCssClass("select-none")
        buildMenu()
    }

    private fun buildMenu() {
        // ── Header ──────────────────────────────────────────────────────
        div(className = headerCss) {
            div(className = headerInnerCss) {
                tag(TAG.I, className = brandIconCss)
                span("Platform", className = platformTitleCss)
            }
            span("Admin Console", className = subtitleCss)
        }

        // ── Nav items ────────────────────────────────────────────────────
        div(className = navContainerCss) {
            sectionLabel("Main")
            navItem("gateway",  "fas fa-route",    "Gateway Admin UI")
            navItem("config",   "fas fa-cogs",      "Config Server UI")
            navItem("database", "fas fa-database",  "Database Admin UI")
        }

        // ── Footer ────────────────────────────────────────────────────────
        div(className = footerCss) {
            span("Gateway UI v1.0.0", className = footerTextCss)
        }
    }

    private fun Div.sectionLabel(text: String) {
        this.span(text.uppercase(), className = sectionLabelCss)
    }

    private fun Div.navItem(id: String, icon: String, label: String) {
        val item = div(className = itemCss(id == activeId)) {
            tag(TAG.I, className = "$icon $navIconCss")
            span(label, className = navItemLabelCss)
        }
        navItems.add(id to item)
        item.onClick {
            selectItem(id)
            onSelect(id)
        }
    }

    private fun selectItem(id: String) {
        activeId = id
        navItems.forEach { (itemId, div) ->
            div.getElement()?.className = itemCss(itemId == id)
        }
    }

    private fun itemCss(active: Boolean) = if (active) navItemActiveCss else navItemInactiveCss
}
