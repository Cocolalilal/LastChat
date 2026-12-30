package com.ramagro.ai.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.ramagro.ai.data.model.PestRadarReport
import com.ramagro.ai.data.model.PestReportCategory
import com.ramagro.ai.data.seed.AgriData
import com.ramagro.ai.ui.MainViewModel
import com.ramagro.ai.ui.components.*
import com.ramagro.ai.ui.theme.AgroTheme
import com.ramagro.ai.util.GeoMath
import com.ramagro.ai.util.IntentHelper
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.cos

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PestRadarScreen(
    vm: MainViewModel,
    lang: String,
    prefillCrop: String,
    prefillSymptoms: String,
    prefillPhoto: String,
    openSubmitInitially: Boolean,
    onBack: () -> Unit,
    onOpenMap: () -> Unit
) {
    val c = AgroTheme.colors
    val en = lang == "en"
    val context = LocalContext.current
    fun t(hi: String, enText: String) = if (en) enText else hi

    val coords by vm.coords.collectAsState()
    val selectedTown by vm.selectedTownIndex.collectAsState()
    val locationName by vm.locationName.collectAsState()
    val allReports by vm.radarReports.collectAsState()

    var viewMode by remember { mutableIntStateOf(0) } // 0 = list, 1 = radar map
    var distKmFilter by remember { mutableIntStateOf(50) }
    var daysFilter by remember { mutableIntStateOf(30) }
    var cropFilter by remember { mutableStateOf("सभी") }
    var categoryFilter by remember { mutableStateOf<PestReportCategory?>(null) }
    var severityFilter by remember { mutableStateOf("all") }
    var query by remember { mutableStateOf("") }

    var showSubmitForm by remember { mutableStateOf(openSubmitInitially) }
    var subCrop by remember { mutableStateOf(prefillCrop.ifBlank { "गेहूँ" }) }
    var subPest by remember { mutableStateOf("") }
    var subSymptoms by remember { mutableStateOf(prefillSymptoms) }
    var subStage by remember { mutableStateOf("वानस्पतिक अवस्था") }
    var subSeverity by remember { mutableStateOf("moderate") }
    var subDate by remember { mutableStateOf(GeoMath.todayIstDate()) }
    var subPhoto by remember { mutableStateOf(prefillPhoto) }
    var subConsent by remember { mutableStateOf(false) }

    var editTarget by remember { mutableStateOf<PestRadarReport?>(null) }
    var editSymptoms by remember { mutableStateOf("") }
    var editSeverity by remember { mutableStateOf("moderate") }
    var editNote by remember { mutableStateOf("") }
    var deleteConfirm by remember { mutableStateOf<PestRadarReport?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) subPhoto = uri.toString()
    }

    val crops = listOf("सभी", "गेहूँ", "सरसों", "टमाटर", "धान", "प्याज़", "बाजरा", "चना", "कपास")

    val todayMillis = remember { System.currentTimeMillis() }
    val sdf = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }

    val filtered = remember(allReports, distKmFilter, daysFilter, cropFilter, categoryFilter, severityFilter, query, coords, selectedTown) {
        allReports.filter { r ->
            val catOk = categoryFilter == null || r.category == categoryFilter
            val sevOk = severityFilter == "all" || r.severity == severityFilter
            val cropOk = cropFilter == "सभी" || r.crop.contains(cropFilter, true)
            val qOk = query.isBlank() ||
                r.pestOrDisease.contains(query, true) ||
                r.crop.contains(query, true) ||
                r.locationLabel.contains(query, true) ||
                r.symptoms.contains(query, true)
            val ageOk = runCatching {
                val parsed = sdf.parse(r.observationDate)?.time ?: return@runCatching true
                ((todayMillis - parsed) / (24 * 60 * 60 * 1000L)) <= daysFilter
            }.getOrDefault(true)
            // Apply distance filter ONLY when valid coordinates exist!
            val distOk = if (selectedTown != null && r.approxLat != null && r.approxLng != null && !r.isDistrictLevelOnly) {
                val km = GeoMath.distanceKm(coords.lat, coords.lng, r.approxLat, r.approxLng)
                km == null || km <= distKmFilter
            } else true
            catOk && sevOk && cropOk && qOk && ageOk && distOk
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(c.bg)) {
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            AppHeader(
                title = t("आसपास के कीट एवं रोग", "Pest & Disease Radar"),
                onBack = onBack,
                right = {
                    IconButton(onClick = { showSubmitForm = !showSubmitForm }, modifier = Modifier.testTag("radar_add_report")) {
                        Icon(if (showSubmitForm) Icons.Default.Close else Icons.Default.AddAlert, contentDescription = "Report issue", tint = c.primary)
                    }
                }
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Honest government surveillance status banner
            item {
                RaCard(containerColor = c.skyCard, padding = 12.dp) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = c.info, modifier = Modifier.size(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                t("सरकारी लाइव API अभी उपलब्ध नहीं", "Official Live Surveillance API Not Connected"),
                                fontWeight = FontWeight.Bold, fontSize = 13.sp, color = c.info
                            )
                            Text(
                                t(
                                    "आधिकारिक निगरानी जुड़ी नहीं है। यहाँ केवल आपके स्थानीय अवलोकन और अनुमति प्राप्त नगर मौसम के जोखिम अनुमान हैं; पुष्ट प्रकोप नहीं।",
                                    "No surveillance feed is connected. Only your on-device observations and risk estimates from an authorized town forecast are shown; no confirmed outbreaks."
                                ),
                                fontSize = 11.5.sp, color = c.text2
                            )
                        }
                    }
                }
            }

            // Category Legend (A / B / C)
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CategoryLegendPill(
                        label = t("A: सत्यापित सरकारी", "A: Official"),
                        color = Color(0xFF00875A),
                        selected = categoryFilter == PestReportCategory.VERIFIED_OFFICIAL,
                        onClick = { categoryFilter = if (categoryFilter == PestReportCategory.VERIFIED_OFFICIAL) null else PestReportCategory.VERIFIED_OFFICIAL },
                        modifier = Modifier.weight(1f)
                    )
                    CategoryLegendPill(
                        label = t("B: असत्यापित", "B: Unverified"),
                        color = Color(0xFFD97706),
                        selected = categoryFilter == PestReportCategory.UNVERIFIED_FARMER,
                        onClick = { categoryFilter = if (categoryFilter == PestReportCategory.UNVERIFIED_FARMER) null else PestReportCategory.UNVERIFIED_FARMER },
                        modifier = Modifier.weight(1f)
                    )
                    CategoryLegendPill(
                        label = t("C: मौसम जोखिम", "C: Wx Risk"),
                        color = Color(0xFF0284C7),
                        selected = categoryFilter == PestReportCategory.WEATHER_RISK,
                        onClick = { categoryFilter = if (categoryFilter == PestReportCategory.WEATHER_RISK) null else PestReportCategory.WEATHER_RISK },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Report Submission Form
            if (showSubmitForm) {
                item {
                    RaCard {
                        Text(t("कीट / रोग अवलोकन दर्ज करें (स्थानीय)", "Submit Observation (Local Only)"), style = MaterialTheme.typography.titleMedium, color = c.text)
                        Text(t("रिपोर्ट इसी फ़ोन पर रहती है, विशेषज्ञ या दूसरे किसानों को नहीं भेजी जाती। चुने हुए सार्वजनिक नगर का उपयोग वैकल्पिक है।", "Reports are stored on this device only and will not be sent for expert review. Using the selected public town centre is optional."), fontSize = 11.sp, color = c.textMuted)
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(crops.drop(1)) { cr -> FilterChipPill(cr, subCrop == cr, { subCrop = cr }) }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = subPest, onValueChange = { subPest = it }, label = { Text(t("कीट / रोग का नाम (अनुमानित)", "Suspected Pest / Disease")) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("radar_pest_input"))
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = subSymptoms, onValueChange = { subSymptoms = it }, label = { Text(t("लक्षण विवरण", "Symptoms")) }, minLines = 2, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = subStage, onValueChange = { subStage = it }, label = { Text(t("फ़सल अवस्था", "Stage")) }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = subDate, onValueChange = { subDate = it }, label = { Text(t("दिनांक", "Date")) }, singleLine = true, modifier = Modifier.weight(0.9f))
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("low" to t("हल्का", "Low"), "moderate" to t("मध्यम", "Moderate"), "high" to t("गंभीर", "High")).forEach { (k, lbl) ->
                                FilterChipPill(lbl, subSeverity == k, { subSeverity = k })
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = subConsent, onCheckedChange = { subConsent = it })
                            Text(
                                t("सहमति: मेरा अनुमानित स्थान (~1 km गोल करके) केवल रडार मानचित्र हेतु जोड़ें।", "Consent: attach approximate location (~1 km fuzzed grid) for radar map."),
                                fontSize = 11.5.sp, color = c.text2
                            )
                        }
                        if (subPhoto.isNotBlank()) {
                            AsyncImage(model = com.ramagro.ai.localFarmPhoto(subPhoto), contentDescription = "Attached leaf photo", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(10.dp)))
                            Spacer(Modifier.height(6.dp))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryButton(
                                text = t("फ़ोटो जोड़ें", "Photo"), icon = Icons.Default.Photo, variant = ButtonVariant.OUTLINE, compact = true,
                                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                modifier = Modifier.weight(1f)
                            )
                            PrimaryButton(
                                text = t("सेव करें", "Submit"), icon = Icons.Default.Save, compact = true,
                                onClick = {
                                    vm.submitFarmerPestReport(
                                        subCrop, subPest, subSymptoms, subStage, subSeverity, subDate, subPhoto, subConsent, locationName
                                    )
                                    subPest = ""; subSymptoms = ""; subPhoto = ""; showSubmitForm = false
                                },
                                modifier = Modifier.weight(1f).testTag("radar_submit_btn")
                            )
                        }
                    }
                }
            }

            // View toggle & Search
            item {
                SegmentedToggle(
                    options = listOf(t("सूची (${filtered.size})", "List (${filtered.size})"), t("रडार दृश्य", "Radar Map")),
                    selectedIndex = viewMode,
                    onSelect = { viewMode = it }
                )
            }
            item { SearchBar(query, { query = it }, t("कीट, रोग या ज़िला खोजें...", "Search pest, disease or district...")) }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf(5, 10, 25, 50)) { km -> FilterChipPill("${km} km", distKmFilter == km, { distKmFilter = km }) }
                    items(listOf(7, 15, 30)) { d -> FilterChipPill("${d}d", daysFilter == d, { daysFilter = d }) }
                }
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(crops) { cr -> FilterChipPill(cr, cropFilter == cr, { cropFilter = cr }) }
                }
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("all" to t("सभी स्तर", "All"), "low" to t("हल्का", "Low"), "moderate" to t("मध्यम", "Moderate"), "high" to t("गंभीर", "High"))) { (k, lbl) ->
                        FilterChipPill(lbl, severityFilter == k, { severityFilter = k })
                    }
                }
            }

            if (viewMode == 1 && selectedTown == null) {
                item { EmptyState(title = t("नगर चुनें", "Choose a town"), desc = t("स्थानीय रडार की क्षेत्रीय दूरी के लिए सार्वजनिक नगर चुनें।", "Select a public town for regional distance estimates."), icon = Icons.Default.LocationOn, actionLabel = t("नक्शा खोलें", "Open map"), onAction = onOpenMap) }
            }
            if (viewMode == 1 && selectedTown != null) {
                item {
                    RadarRingPreview(
                        centerLat = coords.lat,
                        centerLng = coords.lng,
                        radiusKm = distKmFilter,
                        reports = filtered,
                        en = en,
                        onOpenFullMap = onOpenMap
                    )
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyState(
                        title = t("फ़िल्टर अनुसार कोई रिपोर्ट नहीं", "No Matching Reports"),
                        desc = t("रिपोर्ट न मिलने का अर्थ यह नहीं कि क्षेत्र पूरी तरह रोग-मुक्त है। खेत का नियमित निरीक्षण करें।", "Absence of reports does not mean absence of disease. Continue field scouting."),
                        icon = Icons.Default.Radar,
                        actionLabel = t("अवलोकन दर्ज करें", "Submit Observation"),
                        onAction = { showSubmitForm = true }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { rep ->
                    val distKm = if (selectedTown != null && rep.approxLat != null && rep.approxLng != null && !rep.isDistrictLevelOnly) {
                        GeoMath.distanceKm(coords.lat, coords.lng, rep.approxLat, rep.approxLng)
                    } else null
                    val (catLabel, catTone) = when (rep.category) {
                        PestReportCategory.VERIFIED_OFFICIAL -> t("A · सत्यापित सरकारी", "A · Official") to BadgeTone.SUCCESS
                        PestReportCategory.UNVERIFIED_FARMER -> t("B · असत्यापित अवलोकन", "B · Unverified") to BadgeTone.WARNING
                        PestReportCategory.WEATHER_RISK -> t("C · मौसम जोखिम अनुमान", "C · Weather Risk") to BadgeTone.INFO
                    }
                    RaCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            StatusBadge(catLabel, catTone)
                            StatusBadge(
                                (if (rep.category == PestReportCategory.WEATHER_RISK) t("अनुमान: ", "Estimate: ") else if (rep.category == PestReportCategory.UNVERIFIED_FARMER) t("असत्यापित: ", "Unverified: ") else "") + when (rep.severity) { "high" -> t("गंभीर", "High"); "moderate" -> t("मध्यम", "Moderate"); else -> t("हल्का", "Low") },
                                when (rep.severity) { "high" -> BadgeTone.ERROR; "moderate" -> BadgeTone.WARNING; else -> BadgeTone.NEUTRAL }
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("${rep.pestOrDisease} · ${rep.crop}", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = c.text)
                        Text(
                            text = if (distKm != null) "${rep.locationLabel} (~${distKm} km, गोल स्थान) · ${rep.observationDate}"
                            else "${rep.locationLabel} (${t("ज़िला स्तर", "District level")}) · ${rep.observationDate}",
                            fontSize = 11.5.sp, color = c.textMuted
                        )
                        if (rep.symptoms.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(rep.symptoms, fontSize = 12.5.sp, color = c.text2)
                        }
                        if (rep.photoPath.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            AsyncImage(model = com.ramagro.ai.localFarmPhoto(rep.photoPath), contentDescription = "Report photo", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(10.dp)))
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("${t("स्रोत", "Source")}: ${rep.source}", fontSize = 11.sp, color = c.textMuted)
                        if (rep.guidance.isNotBlank()) {
                            Text("${t("सलाह", "Guidance")}: ${rep.guidance}", fontSize = 12.sp, color = c.primary, fontWeight = FontWeight.Medium)
                        }
                        if (rep.naturalAlternative.isNotBlank()) {
                            Text("${t("जैविक विकल्प", "Biological/Natural")}: ${rep.naturalAlternative}", fontSize = 11.5.sp, color = c.text2)
                        }
                        if (rep.revisionNote.isNotBlank()) {
                            Text("${t("संशोधन नोट", "Revision")}: ${rep.revisionNote}", fontSize = 11.sp, color = c.textMuted)
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (rep.isUserOwned) {
                                TextButton(onClick = {
                                    editTarget = rep; editSymptoms = rep.symptoms; editSeverity = rep.severity; editNote = rep.revisionNote
                                }) { Text(t("संपादित करें", "Edit"), fontSize = 12.sp) }
                                TextButton(onClick = { deleteConfirm = rep }) {
                                    Text(t("हटाएँ", "Withdraw"), fontSize = 12.sp, color = c.error)
                                }
                            }
                        }
                    }
                }
            }

            item {
                RaCard {
                    Text(t("आधिकारिक चेतावनी सेवा जुड़ी नहीं है", "Official alert feed not connected"), fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = c.text)
                    Text(t("इस स्क्रीन से कोई निजी अवलोकन अपलोड नहीं होता। सरकारी जानकारी के लिए नीचे के पोर्टल स्वयं खोलें।", "Private observations are never uploaded from this screen. Use the official portal links below if you choose."), fontSize = 11.5.sp, color = c.textMuted)
                }
            }
            item {
                PrimaryButton(
                    text = t("राष्ट्रीय कीट निगरानी पोर्टल खोलें", "Open the public pest surveillance portal"),
                    icon = Icons.Default.Info,
                    variant = ButtonVariant.DARK,
                    onClick = { IntentHelper.openUrl(context, "https://npss.dac.gov.in/") }
                )
            }

            // Official Government Surveillance Adapters & Portal Links
            item { SectionHeader(t("आधिकारिक सरकारी निगरानी पोर्टल", "Official Government Portals")) }
            items(AgriData.GOV_ADAPTERS, key = { it.id }) { ad ->
                RaCard(onClick = { IntentHelper.openUrl(context, ad.portalUrl) }) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ad.name, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = c.text)
                            Spacer(Modifier.height(3.dp))
                            StatusBadge(t("केवल बाहरी पोर्टल लिंक", "External portal link only"), BadgeTone.NEUTRAL)
                            Spacer(Modifier.height(4.dp))
                            Text(t("कोई पृष्ठभूमि कनेक्शन नहीं। टैप करने पर ब्राउज़र खुलेगा।", "Not connected in the background. Tap to open in browser."), fontSize = 11.5.sp, color = c.text2)
                        }
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open portal", tint = c.primary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    editTarget?.let { rep ->
        AlertDialog(
            onDismissRequest = { editTarget = null },
            containerColor = c.surface,
            title = { Text(t("रिपोर्ट संशोधित करें", "Update Observation")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(editSymptoms, { editSymptoms = it }, label = { Text(t("लक्षण", "Symptoms")) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(editNote, { editNote = it }, label = { Text(t("संशोधन नोट", "Correction Note")) }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("low", "moderate", "high").forEach { sev -> FilterChipPill(sev, editSeverity == sev, { editSeverity = sev }) }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { vm.updateFarmerPestReport(rep.id, editSymptoms, editSeverity, editNote); editTarget = null }) {
                    Text(t("अपडेट करें", "Save"))
                }
            },
            dismissButton = { TextButton(onClick = { editTarget = null }) { Text(t("रद्द", "Cancel")) } }
        )
    }

    deleteConfirm?.let { rep ->
        ConfirmDialog(
            title = t("रिपोर्ट हटाएँ व सहमति वापस लें?", "Delete & Withdraw Consent?"),
            message = "${rep.pestOrDisease} (${rep.crop})",
            confirmLabel = t("हटाएँ", "Delete"),
            cancelLabel = t("रद्द करें", "Cancel"),
            onConfirm = { vm.deleteFarmerPestReport(rep.id); deleteConfirm = null },
            onDismiss = { deleteConfirm = null }
        )
    }
}

@Composable
private fun CategoryLegendPill(
    label: String,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = AgroTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) color.copy(alpha = 0.16f) else c.surface,
        border = androidx.compose.foundation.BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) color else c.border),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
            Spacer(Modifier.width(4.dp))
            Text(label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = c.text, maxLines = 1)
        }
    }
}

@Composable
private fun RadarRingPreview(
    centerLat: Double,
    centerLng: Double,
    radiusKm: Int,
    reports: List<PestRadarReport>,
    en: Boolean,
    onOpenFullMap: () -> Unit
) {
    val c = AgroTheme.colors
    val geoReports = reports.filter { it.approxLat != null && it.approxLng != null && !it.isDistrictLevelOnly }
    RaCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(if (en) "Radar Scope (${radiusKm} km)" else "रडार दायरा (${radiusKm} km)", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = c.text)
            TextButton(onClick = onOpenFullMap) { Text(if (en) "Full Map →" else "पूरा नक्शा →", fontSize = 12.sp) }
        }
        Box(
            modifier = Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(12.dp)).background(c.sageCard),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val ctr = Offset(size.width / 2f, size.height / 2f)
                val maxR = minOf(size.width, size.height) * 0.44f
                listOf(0.33f, 0.66f, 1.0f).forEach { frac ->
                    drawCircle(c.primary.copy(alpha = 0.28f), radius = maxR * frac, center = ctr, style = Stroke(width = 2f))
                }
                drawCircle(c.primary, radius = 8f, center = ctr)
                val degPerKmLat = 1.0 / 111.32
                val degPerKmLng = 1.0 / (111.32 * cos(Math.toRadians(centerLat)).coerceAtLeast(0.2))
                geoReports.forEach { rep ->
                    val dy = ((rep.approxLat!! - centerLat) / (radiusKm * degPerKmLat)).toFloat()
                    val dx = ((rep.approxLng!! - centerLng) / (radiusKm * degPerKmLng)).toFloat()
                    val px = (ctr.x + dx * maxR).coerceIn(14f, size.width - 14f)
                    val py = (ctr.y - dy * maxR).coerceIn(14f, size.height - 14f)
                    val col = when (rep.category) {
                        PestReportCategory.VERIFIED_OFFICIAL -> Color(0xFF00875A)
                        PestReportCategory.UNVERIFIED_FARMER -> Color(0xFFD97706)
                        PestReportCategory.WEATHER_RISK -> Color(0xFF0284C7)
                    }
                    drawCircle(col.copy(alpha = 0.28f), radius = 16f, center = Offset(px, py))
                    drawCircle(col, radius = 6.5f, center = Offset(px, py))
                }
            }
            if (geoReports.isEmpty()) {
                Text(
                    if (en) "No geo-located reports inside ${radiusKm} km" else "${radiusKm} km में कोई स्थान-आधारित रिपोर्ट नहीं",
                    fontSize = 11.5.sp, color = c.text2,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(8.dp)
                )
            }
        }
    }
}
