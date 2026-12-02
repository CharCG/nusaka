package com.nusaka.app.ui.common

object LanguageNames {
    private val known = mapOf(
        "jav" to "Jawa",
        "sun" to "Sunda",
        "ban" to "Bali",
        "min" to "Minang",
        "bug" to "Bugis",
    )

    fun short(code: String?, serverName: String = ""): String = known[code] ?: serverName.ifBlank { code.orEmpty() }

    fun full(code: String?, serverName: String = ""): String = "Bahasa " + short(code, serverName)
}
