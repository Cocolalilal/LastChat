package com.ramagro.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ramagro.ai.data.local.FarmEntity
import com.ramagro.ai.ui.components.AppHeader
import com.ramagro.ai.ui.theme.AgroTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Uses only user-entered sowing dates. No general crop-stage or regional recommendations are inferred. */
@Composable
fun FarmCalendarScreen(farms: List<FarmEntity>, lang: String, onBack: () -> Unit, onManage: () -> Unit) {
    val c = AgroTheme.colors
    val en = lang == "en"
    val today = LocalDate.now()
    val format = DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.MEDIUM)
    Column(Modifier.fillMaxSize().background(c.bg).padding(horizontal = 16.dp)) {
        AppHeader(if (en) "Crop Calendar" else "फसल कैलेंडर", onBack)
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text(today.format(format), color = c.text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(if (en) "Your saved sowing dates and crop age. No estimated harvest date." else
                    "आपकी सहेजी हुई बुवाई तिथियाँ और फसल की उम्र। अनुमानित कटाई तिथि नहीं।",
                    color = c.text2, style = MaterialTheme.typography.bodyMedium)
                TextButton(onManage) { Text(if (en) "Manage farms and sowing dates" else "खेत और बुवाई की तिथियाँ सँभालें") }
            }
            if (farms.isEmpty()) item {
                Text(if (en) "Add a farm with its actual sowing date to populate your calendar." else
                    "कैलेंडर के लिए असली बुवाई तिथि के साथ खेत जोड़ें।", color = c.text2)
            }
            items(farms.sortedBy { savedSowingDate(it.sowingDate) ?: LocalDate.MAX }, key = { it.id }) { farm ->
                val date = savedSowingDate(farm.sowingDate)
                val age = date?.let { cropAge(it, today) }
                Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(farm.name, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                        Text(farm.crop, style = MaterialTheme.typography.bodyMedium)
                        Text(date?.let { (if (en) "Sowing: " else "बुवाई: ") + it.format(format) }
                            ?: if (en) "No valid sowing date recorded" else "बुवाई तिथि दर्ज नहीं है")
                        if (age != null) Text(if (en) "Crop age: $age days" else "फसल की उम्र: $age दिन")
                        else if (date != null) Text(if (en) "Sowing is planned for a future date" else "बुवाई की योजना भविष्य की है")
                    }
                }
            }
        }
    }
}
