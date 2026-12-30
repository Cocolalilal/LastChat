package com.ramagro.ai

import com.ramagro.ai.data.model.WeatherData
import com.ramagro.ai.data.model.WeatherLoadStatus
import com.ramagro.ai.data.model.ScanReport
import com.ramagro.ai.data.local.FarmEntity
import com.ramagro.ai.data.local.DiaryEntity
import com.ramagro.ai.data.seed.AgriData
import java.util.Locale

/** A local hand-off contract, not an API client. No provider key, URL, photo or database link fits it. */
object FarmAskDraftContract {
    const val ACTION = "me.rerere.rikkahub.action.FARM_REVIEWED_DRAFT"
    const val EXTRA_TEXT = "me.rerere.rikkahub.extra.FARM_REVIEWED_TEXT"
    const val MAX_DRAFT_LENGTH = 3600
    const val MAX_QUESTION_LENGTH = 1200
    fun validDraft(text: String?): Boolean = !text.isNullOrBlank() && text.length <= MAX_DRAFT_LENGTH
}

internal object FarmAskDraft {
    private fun safeCrop(value: String): String = value.takeIf { it in AgriData.SCAN_CROPS } ?: "Other / unspecified"
    private val modes = setOf("disease", "pest", "nutrient", "weed", "plant")
    private val parts = setOf("leaf", "stem", "fruit", "root")

    fun weatherSummary(data: WeatherData, town: String, nowMillis: Long = System.currentTimeMillis()): String? {
        if (data.status != WeatherLoadStatus.READY || data.temp == null || town.isBlank()) return null
        return buildString {
            append("Public town model forecast (Open-Meteo; not a field sensor or official warning): ")
            append(town.take(180)); append("; temperature ${data.temp}°C")
            data.humidity?.let { append("; humidity $it%") }; data.wind?.let { append("; wind $it km/h") }
            data.rainProb?.let { append("; rain probability $it%") }; data.rainMm?.let { append("; model precipitation $it mm") }
            if (data.modelTimeIso.isNotBlank()) append("; model time ${data.modelTimeIso.take(30)}")
            append(if (data.isStale || (data.cacheExpiresAtMillis > 0 && nowMillis >= data.cacheExpiresAtMillis)) "; stale cache — not current" else if (!data.live) "; cached" else "; updated model")
        }
    }

    /** Only selected standardized observation fields; no notes, diagnosis claims, IDs, location, photos or user name. */
    fun observationSummary(report: ScanReport?): String? = report?.let {
        "Saved observation (not image diagnosis): crop ${safeCrop(it.crop)}; category ${it.category.takeIf(modes::contains) ?: "unspecified"}; plant part ${it.affectedPart.takeIf(parts::contains) ?: "unspecified"}."
    }

    /** A count and aggregate area only, plus recognized crop labels; no farm names, boundary, IDs or diary text. */
    fun farmsSummary(farms: List<FarmEntity>): String? = farms.takeIf { it.isNotEmpty() }?.let { entries ->
        val totalAcres = entries.map { it.areaAcre }.filter { it.isFinite() && it >= 0 }.sum()
        val crops = entries.map { safeCrop(it.crop) }.distinct().take(12).joinToString(", ")
        "Local farm summary: ${entries.size} saved plots; recorded total area ${String.format(Locale.US, "%.2f", totalAcres)} acres; crops $crops."
    }

    /** Only aggregate diary count and standardized crop labels; no notes, dates, farms or personal details. */
    fun diarySummary(entries: List<DiaryEntity>): String? = entries.takeIf { it.isNotEmpty() }?.let {
        val crops = it.map { entry -> safeCrop(entry.crop) }.distinct().take(12).joinToString(", ")
        "Local diary summary: ${it.size} recorded activities; crops $crops. Details and notes were not shared."
    }

    fun build(question: String, weather: String?, observation: String?, farms: String?, diary: String? = null): String? {
        val q = question.trim()
        if (q.isBlank() || q.length > FarmAskDraftContract.MAX_QUESTION_LENGTH) return null
        val text = buildString {
            append("Farm question: "); append(q)
            listOfNotNull(weather, observation, farms, diary).forEach { append("\n\n"); append(it.take(650)) }
            append("\n\nUse only this shared context. Distinguish model estimates from verified observations. Ask for missing information; do not invent diagnoses, pesticide doses, official alerts, prices, or perform actions. Answer in my language, using concise headings, bullets, and bold key points where useful. Include relevant reference links, without claiming to have fetched them.")
        }
        if (!FarmAskDraftContract.validDraft(text)) return null
        val reference = CropDiseaseReference.prompt(CropDiseaseReference.forQuestion(q, observation),
            FarmAskDraftContract.MAX_DRAFT_LENGTH - text.length - 2)
        return if (reference == null) text else "$text\n\n$reference"
    }
}
