package com.ramagro.ai

/** Native destinations; onboarding is the first-run gate. No URL handlers or exported route shortcuts. */
internal object FarmDestinations {
    val pages = setOf("home", "weather", "scanner", "report", "reports", "farms", "map", "radar",
        "calculator", "graincalc", "token", "bazaar", "natural", "community", "agrigpt", "dealers",
        "schemes", "articles", "profile", "notifications", "search", "services")
    fun restore(saved: List<String>): List<String> =
        listOf("home") + saved.filter { it in pages && it != "home" }.takeLast(63)
}
