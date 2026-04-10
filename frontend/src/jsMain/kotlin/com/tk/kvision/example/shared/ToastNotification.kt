package com.tk.kvision.example.shared

import kotlinx.browser.document
import kotlinx.browser.window
import org.w3c.dom.Element

enum class ToastType(val bgClass: String) {
    SUCCESS("background:#22c55e"),
    ERROR("background:#ef4444"),
    WARNING("background:#f59e0b"),
    INFO("background:#3b82f6")
}

private val toastContainer: Element by lazy {
    val el = document.createElement("div")
    el.setAttribute(
        "style",
        "position:fixed;top:1rem;right:1rem;z-index:9999;display:flex;flex-direction:column;gap:0.5rem;max-width:20rem;"
    )
    document.body?.appendChild(el)
    el
}

fun showToast(message: String, type: ToastType = ToastType.INFO) {
    val toast = document.createElement("div")
    toast.setAttribute(
        "style",
        "${type.bgClass};color:#fff;padding:0.75rem 1rem;border-radius:0.5rem;" +
                "box-shadow:0 4px 12px rgba(0,0,0,.2);font-size:.875rem;font-weight:500;" +
                "opacity:1;transition:opacity .4s;"
    )
    toast.textContent = message
    toastContainer.appendChild(toast)
    window.setTimeout({
        toast.asDynamic().style.opacity = "0"
        window.setTimeout({
            if (toastContainer.contains(toast)) toastContainer.removeChild(toast)
        }, 400)
    }, 3100)
}

