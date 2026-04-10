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
        div(className = "px-5 py-4 border-b border-gray-700 flex-shrink-0") {
            div(className = "flex items-center gap-2 mb-0.5") {
                tag(TAG.I, className = "fas fa-bolt text-yellow-400")
                span("Platform", className = "text-white text-base font-bold tracking-tight")
            }
            span("Admin Console", className = "text-gray-400 text-xs mt-0.5 block")
        }

        // ── Nav items ────────────────────────────────────────────────────
        div(className = "flex-1 overflow-y-auto py-3 px-2") {
            sectionLabel("Main")
            navItem("gateway", "fas fa-route", "Gateway Admin UI")
            navItem("config", "fas fa-cogs", "Config Server UI")
        }

        // ── Footer ────────────────────────────────────────────────────────
        div(className = "px-4 py-3 border-t border-gray-700 flex-shrink-0") {
            span("Gateway UI v1.0.0", className = "text-gray-500 text-xs")
        }
    }

    private fun Div.sectionLabel(text: String) {
        this.span(
            text.uppercase(),
            className = "block px-3 py-1 text-gray-500 uppercase mb-1 text-xs font-semibold tracking-widest"
        )
    }

    private fun Div.navItem(id: String, icon: String, label: String) {
        val item = div(className = itemCss(id == activeId)) {
            tag(TAG.I, className = "$icon w-4 text-center text-sm")
            span(label, className = "text-sm font-medium leading-none")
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

    private fun itemCss(active: Boolean) =
        if (active)
            "flex items-center gap-3 px-3 py-2.5 rounded-lg bg-blue-600 text-white cursor-pointer mb-0.5"
        else
            "flex items-center gap-3 px-3 py-2.5 rounded-lg text-gray-300 hover:bg-gray-700 hover:text-white cursor-pointer transition-colors mb-0.5"
}

