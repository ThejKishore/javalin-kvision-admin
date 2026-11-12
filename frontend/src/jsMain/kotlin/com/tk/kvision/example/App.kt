package com.tk.kvision.example

import com.tk.kvision.example.config.ConfigServerView
import com.tk.kvision.example.database.DatabaseAdminView
import com.tk.kvision.example.gateway.GatewayAdminView
import com.tk.kvision.example.shared.SideMenuView
import io.kvision.Application
import io.kvision.BootstrapIconsModule
import io.kvision.ChartModule
import io.kvision.CoreModule
import io.kvision.FontAwesomeModule
import io.kvision.Hot
import io.kvision.TabulatorCssBootstrapModule
import io.kvision.TabulatorModule
import io.kvision.TailwindcssModule
import io.kvision.html.div
import io.kvision.panel.root
import io.kvision.startApplication

class App : Application() {

    // ── CSS constants ──────────────────────────────────────────────────────
    private val shellCss       = "flex h-screen overflow-hidden bg-gray-900"
    private val contentAreaCss = "flex-1 overflow-hidden flex flex-col"

    override fun start() {
        // Create the main content views once
        val gatewayView  = GatewayAdminView()
        val configView   = ConfigServerView().also { it.visible = false }
        val databaseView = DatabaseAdminView().also { it.visible = false }

        root("kvapp") {
            // Outer shell: sidebar + content area, full-screen
            div(className = shellCss) {

                // ── Left sidebar navigation ──────────────────────────────
                add(SideMenuView { selectedId ->
                    gatewayView.visible  = (selectedId == "gateway")
                    configView.visible   = (selectedId == "config")
                    databaseView.visible = (selectedId == "database")
                })

                // ── Main content area ─────────────────────────────────────
                div(className = contentAreaCss) {
                    add(gatewayView)
                    add(configView)
                    add(databaseView)
                }
            }
        }
    }
}

fun main() {
    startApplication(
        ::App,
        js("import.meta.webpackHot").unsafeCast<Hot?>(),
        FontAwesomeModule,
        BootstrapIconsModule,
        ChartModule,
        TabulatorModule,
        TabulatorCssBootstrapModule,
        TailwindcssModule,
        CoreModule
    )
}


