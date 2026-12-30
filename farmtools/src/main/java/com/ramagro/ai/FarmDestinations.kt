package com.ramagro.ai

/** Native destinations; onboarding is the first-run gate. No URL handlers or exported route shortcuts. */
internal object FarmDestinations {
    val pages = setOf("home", "weather", "scanner", "report", "reports", "farms", "map", "radar",
        "calculator", "graincalc", "token", "natural", "community", "agrigpt",
        "schemes", "articles", "profile", "notifications", "search", "services", "calendar", "diary")
    fun restore(saved: List<String>): List<String> =
        listOf("home") + saved.filter { it in pages && it != "home" }.takeLast(63)

    /** Direct host launches exit the Farm activity when its initial native page is popped. */
    fun backAction(stack: List<String>, directHostEntry: Boolean): FarmBackAction = when {
        stack.size <= 1 -> FarmBackAction.Home
        directHostEntry && stack.size == 2 && stack.first() == "home" -> FarmBackAction.ExitHost
        else -> FarmBackAction.Pop
    }
}

internal enum class FarmBackAction { Home, ExitHost, Pop }

/** Explicit internal launch targets shared by host Home and the non-exported Farm activity. */
enum class FarmEntry(val route: String) {
    Home("home"), CropObservation("scanner"), FieldMap("map"),
    CropCalendar("calendar"), RainIrrigation("weather"), Fertilizer("calculator"),
    SeedWater("graincalc"), PestObservation("radar"), FarmDiary("diary"), GovtSchemes("schemes"),
    CropAdvice("agrigpt"), SavedRecords("reports");
    companion object {
        const val EXTRA = "com.ramagro.ai.FARM_ENTRY"
        fun parse(value: String?): FarmEntry = entries.firstOrNull { it.name == value } ?: Home
    }
}
