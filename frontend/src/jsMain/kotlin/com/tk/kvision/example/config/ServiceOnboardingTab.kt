package com.tk.kvision.example.config

import com.tk.kvision.example.shared.ToastType
import com.tk.kvision.example.shared.showToast
import io.kvision.core.onClick
import io.kvision.core.onClickLaunch
import io.kvision.form.text.TextInput
import io.kvision.form.text.textInput
import io.kvision.html.*
import io.kvision.panel.SimplePanel
import kotlinx.browser.document
import org.w3c.dom.HTMLInputElement

class ServiceOnboardingTab : SimplePanel() {

    private val inputCss       = "w-full border border-gray-300 rounded-md px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500 bg-white"
    private val labelCss       = "block text-xs font-semibold text-gray-600 mb-1 uppercase tracking-wide"
    private val cardCss        = "bg-white rounded-lg shadow-sm border border-gray-200 p-4"
    private val secondaryBtn   = "flex items-center gap-2 px-4 py-2 bg-gray-100 text-gray-700 rounded-md text-sm font-medium hover:bg-gray-200 transition-colors"
    private val successBtn     = "flex items-center gap-2 px-4 py-2 bg-green-600 text-white rounded-md text-sm font-medium hover:bg-green-700 transition-colors"
    private val dropZoneCss    = "border-2 border-dashed border-gray-300 rounded-lg p-6 text-center hover:border-indigo-400 transition-colors mt-1 mb-4"
    private val infoBannerCss  = "bg-indigo-50 border border-indigo-200 rounded-lg p-4"
    private val bulletRowCss   = "flex items-start gap-2 mb-1.5"
    private val sectionTitleCss    = "text-xl font-bold text-gray-800 mb-1 mt-0"
    private val sectionSubtitleCss = "text-sm text-gray-500"
    private val formGridCss        = "grid grid-cols-1 gap-4 mb-4 sm:grid-cols-2"
    private val fieldHintCss       = "text-xs text-gray-400 mt-1 block"
    private val actionRowCss       = "flex justify-end gap-3"
    private val infoBannerTitleCss = "block text-sm font-semibold text-indigo-700 mb-3"
    private val bulletTextCss      = "text-sm text-indigo-700"
    private val fileDropHintCss    = "block text-sm text-gray-400 mb-3"
    private val fileAcceptHintCss  = "text-xs text-gray-400 mt-3 block"
    private val uploadIconCss      = "fas fa-cloud-upload-alt text-gray-300 text-4xl mb-3 block"
    private val bulletIconCss      = "fas fa-check-circle text-indigo-400 text-xs mt-0.5 flex-shrink-0"

    private lateinit var domainInput: TextInput
    private lateinit var appInput: TextInput
    private lateinit var fileLabel: Span
    private var selectedFile: dynamic = null

    init {
        addCssClass("p-4")
        addCssClass("space-y-4")
        buildUI()
    }

    private fun buildUI() {
        // ── Info header ────────────────────────────────────────────────────
        div(className = cardCss) {
            h2("Service Onboarding", className = sectionTitleCss)
            span("Onboard a new service by providing domain and application details along with a configuration file.",
                className = sectionSubtitleCss)
        }

        // ── Form ───────────────────────────────────────────────────────────
        div(className = cardCss) {
            div(className = formGridCss) {
                div {
                    span("Domain *", className = labelCss)
                    domainInput = textInput(className = inputCss) { placeholder = "e.g. production, staging, development" }
                    span("Domain where the service will be configured", className = fieldHintCss)
                }
                div {
                    span("Application Name *", className = labelCss)
                    appInput = textInput(className = inputCss) { placeholder = "e.g. user-service, api-gateway" }
                    span("Unique application identifier", className = fieldHintCss)
                }
            }

            span("Configuration File *", className = labelCss)
            div(className = dropZoneCss) {
                tag(TAG.I, className = uploadIconCss)
                fileLabel = span("Drop your config file here or click to browse", className = fileDropHintCss)
                button("Browse Files…", icon = "fas fa-folder-open", className = "$secondaryBtn mx-auto") {
                    onClick { triggerFileSelect() }
                }
                span("Accepted: .properties  .yaml  .yml  .json", className = fileAcceptHintCss)
            }

            div(className = actionRowCss) {
                button("Reset", icon = "fas fa-undo", className = secondaryBtn) { onClick { resetForm() } }
                button("Onboard Service", icon = "fas fa-rocket", className = successBtn) { onClickLaunch { onboard() } }
            }
        }

        // ── Info bullets ───────────────────────────────────────────────────
        div(className = infoBannerCss) {
            span("What happens during onboarding?", className = infoBannerTitleCss)
            listOf(
                "Your configuration file is validated",
                "System checks for duplicate domain + application combinations",
                "Configuration is stored securely in the database",
                "Service becomes available in Configuration Management",
                "You can immediately manage properties via the Config Management screen"
            ).forEach { bullet ->
                div(className = bulletRowCss) {
                    tag(TAG.I, className = bulletIconCss)
                    span(bullet, className = bulletTextCss)
                }
            }
        }
    }

    private fun triggerFileSelect() {
        val fi = document.createElement("input") as HTMLInputElement
        fi.type = "file"; fi.accept = ".properties,.yaml,.yml,.json"
        fi.style.display = "none"
        document.body?.appendChild(fi)
        fi.onchange = {
            val file = fi.files?.item(0)
            if (file != null) {
                selectedFile = file
                fileLabel.content = "📎 ${file.name}"
                fileLabel.getElement()?.asDynamic()?.style?.color = "#4338CA"
            }
            document.body?.removeChild(fi)
        }
        fi.click()
    }

    private suspend fun onboard() {
        val domain = domainInput.value?.trim() ?: ""
        val app = appInput.value?.trim() ?: ""
        if (domain.isEmpty()) { showToast("Domain is required", ToastType.WARNING); return }
        if (app.isEmpty()) { showToast("Application name is required", ToastType.WARNING); return }
        if (selectedFile == null) { showToast("Please select a configuration file", ToastType.WARNING); return }
        try {
            ConfigApiService.onboardService(domain, app, selectedFile)
            showToast("Service '$app' onboarded in domain '$domain'!", ToastType.SUCCESS)
            resetForm()
        } catch (e: Exception) {
            showToast(e.message ?: "Onboarding failed", ToastType.ERROR)
        }
    }

    private fun resetForm() {
        domainInput.value = ""; appInput.value = ""
        domainInput.getElement()?.asDynamic()?.value = ""
        appInput.getElement()?.asDynamic()?.value = ""
        fileLabel.content = "Drop your config file here or click to browse"
        fileLabel.getElement()?.asDynamic()?.style?.color = ""
        selectedFile = null
    }
}
