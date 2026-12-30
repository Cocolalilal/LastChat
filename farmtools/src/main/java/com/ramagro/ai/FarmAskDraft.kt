package com.ramagro.ai

import com.ramagro.ai.data.model.WeatherData
import com.ramagro.ai.data.model.WeatherLoadStatus
import com.ramagro.ai.data.model.ScanReport
import com.ramagro.ai.data.local.FarmEntity
import com.ramagro.ai.data.local.DiaryEntity
import com.ramagro.ai.data.local.CalculationEntity
import com.ramagro.ai.data.local.GrainLogEntity
import com.ramagro.ai.data.seed.AgriData
import java.util.Locale
import java.time.LocalDate

/** A local hand-off contract, not an API client. No provider key, URL, photo or database link fits it. */
object FarmAskDraftContract {
    const val ACTION = "me.rerere.rikkahub.action.FARM_REVIEWED_DRAFT"
    const val EXTRA_TEXT = "me.rerere.rikkahub.extra.FARM_REVIEWED_TEXT"
    const val MAX_DRAFT_LENGTH = 3600
    const val MAX_QUESTION_LENGTH = 1200
    fun validDraft(text: String?): Boolean = !text.isNullOrBlank() && text.length <= MAX_DRAFT_LENGTH

    /**
     * Recognize local data summaries produced by the reviewed farm composer.
     * Do not forward this context through tools. A person may edit/remove the
     * generated context before sending; ordinary free-text chats are unchanged.
     */
    fun containsReviewedLocalSummary(text: String): Boolean {
        if (!text.startsWith("Farm question: ") || !validDraft(text)) return false
        val paragraphs = text.split("\n\n").drop(1)
        val summaryPrefixes = listOf(
            "Public town model forecast (", "Saved observation (", "Local farm summary:",
            "Local diary summary:", "Saved fertilizer calculation,", "Saved seed calculation,",
            "Local saved record counts only:", "Selected saved/planned sowing date:",
            "Selected public town for crop advice (not device GPS):"
        )
        return paragraphs.any { paragraph -> summaryPrefixes.any(paragraph::startsWith) }
    }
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

    /** Only recorded numeric outputs and standardized crop/unit labels. No keys, IDs, notes or dates. */
    fun calculationSummary(entry: CalculationEntity?): String? = entry?.takeIf {
        it.type == "npk" && it.area.isFinite() && it.area in 0.0..100_000_000.0 && it.area > 0 &&
            it.unitLabel in AgriData.AREA_UNITS.map { unit -> unit.label } &&
            listOf(it.ureaKg, it.dapKg, it.mopKg).all { kg -> kg >= 0 }
    }?.let {
        "Saved fertilizer calculation, based on chosen inputs, NOT a recommendation: crop ${safeCrop(it.crop)}; area ${String.format(Locale.US, "%.2f", it.area)} ${it.unitLabel}; output urea ${it.ureaKg} kg, DAP ${it.dapKg} kg, MOP ${it.mopKg} kg. Verify crop, soil test and local guidance."
    }

    fun seedSummary(entry: GrainLogEntity?): String? = entry?.takeIf {
        it.areaBigha.isFinite() && it.areaBigha in 0.0..100_000_000.0 && it.areaBigha > 0 &&
            it.seedKg.isFinite() && it.seedKg in 0.0..100_000_000.0 && it.totalSeeds >= 0
    }?.let {
        "Saved seed calculation, not a recommended seed rate: crop ${safeCrop(it.crop)}; area ${String.format(Locale.US, "%.2f", it.areaBigha)} recorded local bigha; output ${String.format(Locale.US, "%.2f", it.seedKg)} kg and ${it.totalSeeds} seeds. Verify local bigha conversion and chosen seed rate."
    }

    fun recordsSummary(observations: Int, plots: Int, fertilizer: Int, seeds: Int, slips: Int): String? =
        listOf(observations, plots, fertilizer, seeds, slips).takeIf { counts -> counts.all { it >= 0 } && counts.any { it > 0 } }?.let {
            "Local saved record counts only: $observations crop observations; $plots plots; $fertilizer fertilizer calculations; $seeds seed calculations; $slips personal slips. No record content was shared."
        }

    /** Only a user-selected calendar date and whitelisted crop names, never farm names/boundaries. */
    fun calendarSummary(date: LocalDate?, cropLabels: List<String>): String? {
        if (date == null || cropLabels.isEmpty()) return null
        val crops = cropLabels.map(::safeCrop).distinct().take(12).joinToString(", ")
        return "Selected saved/planned sowing date: $date; ${cropLabels.size} local records; crops $crops. No farm name, precise location or boundary shared."
    }

    fun build(question: String, weather: String?, observation: String?, farms: String?, diary: String? = null, page: String? = null, region: String? = null): String? {
        val q = question.trim()
        if (q.isBlank() || q.length > FarmAskDraftContract.MAX_QUESTION_LENGTH) return null
        val text = buildString {
            append("Farm question: "); append(q)
            listOfNotNull(weather, observation, farms, diary, page, region).forEach { append("\n\n"); append(it.take(650)) }
            append("\n\nUse only this shared context. Distinguish model estimates from verified observations. Ask for missing information; do not invent diagnoses, sowing or harvest dates, pesticide doses, official alerts, prices, or perform actions. Answer in my language, using concise headings, bullets, and bold key points where useful. Include official reference links. Explicitly label Google Search or Images links as browser links, not retrieved results. Use public crop/topic terms only; never send private context to external searches.")
        }
        if (!FarmAskDraftContract.validDraft(text)) return null
        val reference = CropDiseaseReference.prompt(CropDiseaseReference.forQuestion(q, observation),
            FarmAskDraftContract.MAX_DRAFT_LENGTH - text.length - 2)
        return if (reference == null) text else "$text\n\n$reference"
    }
}
