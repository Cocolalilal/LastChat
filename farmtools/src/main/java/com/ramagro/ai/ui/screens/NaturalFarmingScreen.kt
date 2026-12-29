package com.ramagro.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ramagro.ai.data.model.NaturalProduct
import com.ramagro.ai.data.seed.NaturalFarmingData
import com.ramagro.ai.ui.MainViewModel
import com.ramagro.ai.ui.components.*
import com.ramagro.ai.ui.theme.AgroTheme
import com.ramagro.ai.util.IntentHelper
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NaturalFarmingScreen(
    vm: MainViewModel,
    lang: String,
    onBack: () -> Unit
) {
    val c = AgroTheme.colors
    val en = lang == "en"
    val context = LocalContext.current

    var search by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("all") }
    var acres by remember { mutableDoubleStateOf(1.0) }
    var selected by remember { mutableStateOf<NaturalProduct?>(null) }

    val categories = listOf(
        "all" to if (en) "All (18)" else "सभी (18)",
        "soil" to if (en) "Soil" else "मिट्टी व खाद",
        "pest" to if (en) "Pest" else "कीट नियंत्रण",
        "disease" to if (en) "Disease" else "रोग नियंत्रण",
        "growth" to if (en) "Growth" else "वृद्धि टॉनिक",
        "seed" to if (en) "Seed" else "बीज उपचार"
    )

    val filtered = remember(search, category) {
        NaturalFarmingData.PRODUCTS.filter { p ->
            val catOk = category == "all" || p.category == category
            val qOk = search.isBlank() ||
                p.name.contains(search, true) ||
                p.nameEn.contains(search, true) ||
                p.purpose.contains(search, true) ||
                p.purposeEn.contains(search, true)
            catOk && qOk
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
    ) {
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            AppHeader(
                title = if (en) "Natural Farming Hub" else "प्राकृतिक व जैविक खेती",
                onBack = onBack
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Dosage calculator bar
            item {
                RaCard(containerColor = c.greenTint, borderColor = c.primary.copy(alpha = 0.25f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (en) "Dosage Calculator" else "खुराक कैलकुलेटर",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = c.text
                            )
                            Text(
                                text = if (en) "Auto-scales all 18 recipes" else "सभी 18 जैविक नुस्खों की मात्रा बदलें",
                                fontSize = 11.5.sp,
                                color = c.text2
                            )
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(c.surface)
                                .border(1.dp, c.border, RoundedCornerShape(10.dp)),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { acres = max(0.5, ((acres - 0.5) * 10).roundToInt() / 10.0) }) {
                                Icon(Icons.Default.Remove, contentDescription = "Decrease acres", tint = c.text)
                            }
                            Text(
                                text = "$acres ${if (en) "ac" else "एकड़"}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = c.primary
                            )
                            IconButton(onClick = { acres = ((acres + 0.5) * 10).roundToInt() / 10.0 }) {
                                Icon(Icons.Default.Add, contentDescription = "Increase acres", tint = c.text)
                            }
                        }
                    }
                }
            }

            item {
                SearchBar(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = if (en) "Search Jeevamrit, Neemastra..." else "जीवामृत, नीमास्त्र, पंचगव्य खोजें..."
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categories) { (k, label) ->
                        FilterChipPill(
                            text = label,
                            selected = category == k,
                            onClick = { category = k }
                        )
                    }
                }
            }

            items(filtered, key = { it.id }) { p ->
                val scaledDose = (p.dosePerAcre * acres * 10.0).roundToInt() / 10.0
                val doseStr = if (scaledDose % 1.0 == 0.0) "${scaledDose.toInt()} ${p.unit}" else "${"%.1f".format(Locale.US, scaledDose)} ${p.unit}"
                RaCard(onClick = { selected = p }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (en) p.nameEn else p.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = c.text)
                            Spacer(Modifier.height(2.dp))
                            Text(if (en) p.purposeEn else p.purpose, fontSize = 12.5.sp, color = c.text2)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusBadge("$doseStr / $acres ${if (en) "ac" else "एकड़"}", BadgeTone.SUCCESS)
                                StatusBadge(p.prepDays, BadgeTone.INFO)
                            }
                        }
                        Icon(Icons.Default.Eco, contentDescription = null, tint = if (c.isDark) lerp(Color(p.accentHex), c.text, .40f) else Color(p.accentHex), modifier = Modifier.size(24.dp))
                    }
                }
            }
        }
    }

    selected?.let { p ->
        val scaledDose = (p.dosePerAcre * acres * 10.0).roundToInt() / 10.0
        ModalBottomSheet(
            onDismissRequest = { selected = null },
            containerColor = c.surface
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 540.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(if (en) p.nameEn else p.name, style = MaterialTheme.typography.titleLarge, color = c.text)
                    Text(if (en) p.purposeEn else p.purpose, fontSize = 13.sp, color = c.text2)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusBadge("$scaledDose ${p.unit} ($acres ac)", BadgeTone.SUCCESS)
                        StatusBadge(p.prepDays, BadgeTone.INFO)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("${if (en) "Tank Dose" else "टंकी खुराक"}: ${p.tankDose}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.primary)
                }
                item {
                    Text(if (en) "Ingredients" else "आवश्यक सामग्री", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = c.text)
                    Spacer(Modifier.height(4.dp))
                    p.ingredients.forEach { ing ->
                        Text("• $ing", fontSize = 13.sp, color = c.text2, modifier = Modifier.padding(vertical = 2.dp))
                    }
                }
                item {
                    Text(if (en) "Preparation Steps" else "बनाने की विधि", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = c.text)
                    Spacer(Modifier.height(4.dp))
                    p.steps.forEachIndexed { idx, step ->
                        Text("${idx + 1}. $step", fontSize = 13.sp, color = c.text2, modifier = Modifier.padding(vertical = 2.dp))
                    }
                }
                item {
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PrimaryButton(
                            text = p.refLabel,
                            icon = Icons.Default.OpenInNew,
                            variant = ButtonVariant.SOFT,
                            compact = true,
                            onClick = { IntentHelper.openUrl(context, p.refUrl) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }
        }
    }
}
