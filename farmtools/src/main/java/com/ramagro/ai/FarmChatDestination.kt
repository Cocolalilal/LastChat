package com.ramagro.ai

/** Private chat links: exact parameter-free identifiers, never external intents or actions. */
enum class FarmChatDestination(val route: String) {
    HOME("home"), WEATHER("weather"), SCANNER("scanner"), MAP("map"), FARMS("farms"), REPORTS("reports"), CALCULATOR("calculator"),
    AGRIGPT("agrigpt"), SCHEMES("schemes"), CALENDAR("calendar"), DIARY("diary"), SEED_WATER("graincalc"), PEST_OBSERVATION("radar"),
    PERSONAL_SLIP("token"), NATURAL("natural"), ARTICLES("articles"), PRIVATE_NOTES("community"), NOTICES("notifications"), PROFILE("profile");
    val url: String get() = "lastchat://farm/$route"
    companion object {
        const val EXTRA_ROUTE = "com.ramagro.ai.extra.FARM_CHAT_ROUTE"
        fun fromUrl(url: String): FarmChatDestination? = entries.firstOrNull { it.url == url }
        fun fromRoute(route: String?): FarmChatDestination? = entries.firstOrNull { it.route == route }
        val replyGuidance: String = "For farming questions answer in the user's language, with concise headings, bullets, and bold facts. " +
            "If app data was not explicitly shared, say you cannot read it. Do not claim to have opened a screen or inspected a field; claim information was retrieved only if a successful search result supports it. " +
            "Offer relevant native page links for the user to tap: " + entries.joinToString(", ") { "${if (it == AGRIGPT) "farming_references" else it.route}=${it.url}" } +
            ". Only these exact links work; add no parameters. Public references include ICAR (https://icar.org.in/), local KVK, Open-Meteo (https://open-meteo.com/) and IMD warnings (https://mausam.imd.gov.in/). If public research was explicitly requested and successful search results are available, cite their actual source URLs. Otherwise label Google Search or Google Images links as browser links, not fetched evidence; use only public crop/topic terms, never private names, location, notes or photo data. Do not automatically upload photos or perform actions. Never invent diagnoses, alerts, prices or pesticide doses."
    }
}
