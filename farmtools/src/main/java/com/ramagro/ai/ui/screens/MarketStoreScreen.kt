package com.ramagro.ai.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ramagro.ai.data.model.AgriProduct
import com.ramagro.ai.data.model.MandiItem
import com.ramagro.ai.ui.MainViewModel
import com.ramagro.ai.ui.components.*
import com.ramagro.ai.ui.theme.AgroTheme
import com.ramagro.ai.util.GeoMath
import com.ramagro.ai.util.IntentHelper
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarketStoreScreen(
    vm: MainViewModel,
    lang: String,
    initialTab: Int,
    onBack: () -> Unit
) {
    val c = AgroTheme.colors
    val en = lang == "en"
    val context = LocalContext.current
    val prefs by vm.prefs.collectAsState()
    val cart by vm.cart.collectAsState()

    var tab by remember { mutableIntStateOf(initialTab.coerceIn(0, 2)) } // 0 = mandi, 1 = bazaar, 2 = dealers
    var mandiSearch by remember { mutableStateOf("") }
    var mandiCity by remember { mutableStateOf("सभी") }
    var sortHigh by remember { mutableStateOf(true) }

    var bazaarCat by remember { mutableStateOf("all") }
    var detailProduct by remember { mutableStateOf<AgriProduct?>(null) }

    val cities = remember { listOf("सभी") + vm.mandiItems.map { it.market }.distinct() }
    val filteredMandi = remember(mandiSearch, mandiCity, sortHigh) {
        vm.mandiItems
            .filter { (mandiCity == "सभी" || it.market == mandiCity) }
            .filter { mandiSearch.isBlank() || it.commodity.contains(mandiSearch, true) || it.market.contains(mandiSearch, true) }
            .let { list -> if (sortHigh) list.sortedByDescending { it.price } else list.sortedBy { it.price } }
    }

    val categories = listOf(
        "all" to if (en) "All" else "सभी",
        "insecticide" to if (en) "Insecticide" else "कीटनाशक",
        "fertilizer" to if (en) "Fertilizer" else "उर्वरक/खाद",
        "organic" to if (en) "Organic" else "जैविक",
        "seeds" to if (en) "Seeds" else "बीज"
    )
    val filteredProducts = remember(bazaarCat) {
        if (bazaarCat == "all") vm.products else vm.products.filter { it.category == bazaarCat }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
    ) {
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            AppHeader(
                title = if (en) "Market & Bazaar" else "मंडी भाव व कृषि बाज़ार",
                onBack = onBack,
                right = {
                    if (tab == 0) {
                        IconButton(onClick = { IntentHelper.openUrl(context, "https://enam.gov.in") }) {
                            Icon(Icons.Default.OpenInNew, contentDescription = "e-NAM", tint = c.primary)
                        }
                    }
                }
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SegmentedToggle(
                    options = listOf(
                        if (en) "Mandi" else "मंडी भाव",
                        if (en) "Bazaar" else "कृषि बाज़ार",
                        if (en) "Dealers" else "केंद्र/डीलर"
                    ),
                    selectedIndex = tab,
                    onSelect = { tab = it }
                )
            }

            item {
                RaCard {
                    Text(if (en) "Bundled reference data • not live" else "ऑफ़लाइन संदर्भ • लाइव नहीं", style = MaterialTheme.typography.titleSmall, color = c.text)
                    Text(if (en) "Prices, product availability and directory entries are unverified. Check the official portal or your supplier for current information." else "भाव, उपलब्धता और केंद्र विवरण असत्यापित हैं। मौजूदा जानकारी के लिए आधिकारिक पोर्टल या विक्रेता से पुष्टि करें।", fontSize = 12.sp, color = c.textMuted)
                }
            }
            when (tab) {
                0 -> {
                    item {
                        SearchBar(
                            value = mandiSearch,
                            onValueChange = { mandiSearch = it },
                            placeholder = if (en) "Search crop or mandi..." else "फ़सल या मंडी खोजें..."
                        )
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(cities) { city ->
                                FilterChipPill(
                                    text = city,
                                    selected = mandiCity == city,
                                    onClick = { mandiCity = city }
                                )
                            }
                            item {
                                FilterChipPill(
                                    text = if (sortHigh) (if (en) "High→Low" else "ऊँचा→नीचा") else (if (en) "Low→High" else "नीचा→ऊँचा"),
                                    selected = false,
                                    icon = Icons.Default.SwapVert,
                                    onClick = { sortHigh = !sortHigh }
                                )
                            }
                        }
                    }
                    if (filteredMandi.isNotEmpty()) {
                        item {
                            MandiBarChart(filteredMandi.take(5), en)
                        }
                    }
                    items(filteredMandi, key = { it.id }) { m ->
                        val favKey = "mandi:${m.id}"
                        val isFav = prefs.favorites.contains(favKey)
                        RaCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(m.commodity, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = c.text)
                                    Text("${m.market} · ${m.date} • ${if (en) "Reference" else "संदर्भ"}", fontSize = 12.sp, color = c.text2)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "₹${GeoMath.formatInr(m.price)}/${m.unit}",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp,
                                        color = c.text
                                    )
                                    val chgColor = when {
                                        m.change > 0 -> c.success
                                        m.change < 0 -> c.error
                                        else -> c.textMuted
                                    }
                                    Text(
                                        text = "${if (m.change > 0) "+" else ""}${m.change}%",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = chgColor
                                    )
                                }
                                IconButton(onClick = { vm.toggleFavorite(favKey) }) {
                                    Icon(
                                        imageVector = if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        contentDescription = "Favorite",
                                        tint = if (isFav) c.error else c.textMuted
                                    )
                                }
                            }
                        }
                    }
                    item {
                        PrimaryButton(
                            text = if (en) "Check Live Prices on e-NAM" else "e-NAM पर लाइव मंडी भाव देखें",
                            icon = Icons.Default.OpenInNew,
                            variant = ButtonVariant.SOFT,
                            compact = true,
                            onClick = { IntentHelper.openUrl(context, "https://enam.gov.in") }
                        )
                    }
                }
                1 -> {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(categories) { (key, label) ->
                                FilterChipPill(
                                    text = label,
                                    selected = bazaarCat == key,
                                    onClick = { bazaarCat = key }
                                )
                            }
                        }
                    }
                    items(filteredProducts, key = { it.id }) { p ->
                        val qty = cart[p.id] ?: 0
                        RaCard(onClick = { detailProduct = p }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        StatusBadge(p.categoryHi, BadgeTone.SUCCESS)
                                        StatusBadge(if (en) "Reference" else "संदर्भ", BadgeTone.NEUTRAL)
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(p.name, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = c.text)
                                    Text(p.brand, fontSize = 12.sp, color = c.text2)
                                    Spacer(Modifier.height(6.dp))
                                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("₹${GeoMath.formatInr(p.price)}", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = c.primary)
                                        Text(
                                            "₹${GeoMath.formatInr(p.mrp)}",
                                            fontSize = 12.5.sp,
                                            color = c.textMuted,
                                            textDecoration = TextDecoration.None
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    if (qty == 0) {
                                        Surface(
                                            onClick = { vm.addToCart(p) },
                                            shape = RoundedCornerShape(10.dp),
                                            color = c.primary,
                                            contentColor = if (c.isDark) Color(0xFF06281E) else Color.White,
                                            modifier = Modifier.minimumInteractiveComponentSize().testTag("add_cart_${p.id}")
                                        ) {
                                            Text(
                                                text = if (en) "+ Add" else "+ जोड़ें",
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                            )
                                        }
                                    } else {
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(c.greenTint)
                                                .border(1.dp, c.primary.copy(alpha = 0.3f), RoundedCornerShape(10.dp)),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            IconButton(onClick = { vm.decCart(p.id) }) {
                                                Icon(Icons.Default.Remove, contentDescription = "Remove", tint = c.primary)
                                            }
                                            Text("$qty", fontWeight = FontWeight.Bold, color = c.primary, fontSize = 14.sp)
                                            IconButton(onClick = { vm.addToCart(p) }) {
                                                Icon(Icons.Default.Add, contentDescription = "Add", tint = c.primary)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    items(vm.dealers, key = { it.id }) { d ->
                        RaCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(d.name, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = c.text)
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(if (en) "Unverified directory reference" else "असत्यापित केंद्र संदर्भ", fontSize = 12.sp, color = c.primary, fontWeight = FontWeight.SemiBold)
                                    Text(d.address, fontSize = 12.sp, color = c.text2)
                                    Spacer(Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        d.stock.forEach { StatusBadge(it, BadgeTone.NEUTRAL) }
                                    }
                                }
                                IconButton(onClick = { IntentHelper.openUrl(context, "https://rajkisan.rajasthan.gov.in") }) {
                                    Icon(Icons.Default.OpenInNew, contentDescription = "Check official directory", tint = c.primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    detailProduct?.let { p ->
        ModalBottomSheet(
            onDismissRequest = { detailProduct = null },
            containerColor = c.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatusBadge(p.categoryHi, BadgeTone.SUCCESS)
                Text(p.name, style = MaterialTheme.typography.titleLarge, color = c.text)
                Text("${p.brand} · ${p.sizes} pack sizes", color = c.text2, fontSize = 13.sp)
                Text(
                    text = if (en) "Check registered product label and local expert; no dose is recommended here." else "पंजीकृत उत्पाद लेबल और विशेषज्ञ सलाह देखें; यहाँ मात्रा निर्धारित नहीं है।",
                    fontWeight = FontWeight.SemiBold,
                    color = c.primary,
                    fontSize = 13.5.sp
                )
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("₹${GeoMath.formatInr(p.price)}", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = c.text)
                    Text("MRP ₹${GeoMath.formatInr(p.mrp)}", fontSize = 13.sp, color = c.textMuted, textDecoration = TextDecoration.None)
                    StatusBadge(if (en) "Reference" else "संदर्भ", BadgeTone.NEUTRAL)
                }
                PrimaryButton(
                    text = if (en) "Add to Inquiry List" else "पूछताछ सूची में जोड़ें",
                    icon = Icons.Default.AddShoppingCart,
                    onClick = {
                        vm.addToCart(p)
                        detailProduct = null
                    }
                )
            }
        }
    }
}

@Composable
private fun MandiBarChart(items: List<MandiItem>, en: Boolean) {
    val c = AgroTheme.colors
    val maxPrice = remember(items) { max(1, items.maxOf { it.price }) }
    RaCard {
        Text(
            text = if (en) "Reference Price Comparison (₹/Quintal)" else "संदर्भ भाव तुलना (₹/क्विंटल)",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = c.text
        )
        Spacer(Modifier.height(10.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
        ) {
            val count = items.size
            val gap = 14.dp.toPx()
            val barW = (size.width - gap * (count - 1)) / count
            items.forEachIndexed { idx, item ->
                val ratio = item.price.toFloat() / maxPrice.toFloat()
                val h = (size.height * 0.85f * ratio).coerceAtLeast(10f)
                val x = idx * (barW + gap)
                drawRoundRect(
                    color = if (item.change >= 0) Color(0xFF00875A) else Color(0xFFDC2626),
                    topLeft = Offset(x, size.height - h),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(8f, 8f)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            items.forEach { item ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text(
                        item.commodity.substringBefore(" "),
                        fontSize = 10.5.sp,
                        color = c.text2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text("₹${item.price}", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = c.text)
                }
            }
        }
    }
}
