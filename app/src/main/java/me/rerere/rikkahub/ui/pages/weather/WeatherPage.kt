package me.rerere.rikkahub.ui.pages.weather

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.rerere.rikkahub.R
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.motion.LocalMotionPolicy
import me.rerere.rikkahub.utils.currentAppLocale
import me.rerere.rikkahub.weather.*
import org.koin.androidx.compose.koinViewModel
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun WeatherPage() {
    val vm: WeatherVM = koinViewModel()
    val state by vm.state.collectAsStateWithLifecycle()
    val results by vm.searchState.collectAsStateWithLifecycle()
    val nav = LocalNavController.current
    val locale = currentAppLocale()
    val use24 = android.text.format.DateFormat.is24HourFormat(LocalContext.current)
    var detail by rememberSaveable { mutableStateOf<WeatherDetail?>(null) }
    var dayParent by rememberSaveable { mutableStateOf<WeatherDetail?>(null) }
    var dayIndex by rememberSaveable { mutableIntStateOf(0) }
    var hours by rememberSaveable { mutableIntStateOf(12) }
    var city by rememberSaveable { mutableStateOf(false) }
    var forget by rememberSaveable { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    val holder = rememberSaveableStateHolder()
    val go: (WeatherDetail, Int) -> Unit = { next, index ->
        if (next == WeatherDetail.Day) { dayParent = detail; dayIndex = index }
        detail = next
    }
    val back: () -> Unit = {
        when(detail) {
            WeatherDetail.Day -> { detail = dayParent; dayParent = null }
            null -> { nav.popBackStack(); Unit }
            else -> { detail = null }
        }
    }
    BackHandler(enabled = detail != null && !city && !forget, onBack = back)
    Scaffold(containerColor = paper, contentColor = ink, topBar = {
        TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(containerColor = paper),
            navigationIcon = { IconButton(onClick = back) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.wx_back), tint = ink) } },
            title = { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (detail == null) WeatherGlyph(WeatherKind.PartlyCloudy, true, Modifier.size(26.dp))
                Text(stringResource(detail?.label() ?: R.string.wx_title), color=ink,
                    style=MaterialTheme.typography.titleMedium, fontWeight=FontWeight.Bold)
            } },
            actions = {
                Box {
                    IconButton(onClick={ menu=true }) { Icon(Icons.Rounded.MoreVert, stringResource(R.string.wx_menu), tint=ink) }
                    DropdownMenu(expanded=menu, onDismissRequest={menu=false}) {
                        DropdownMenuItem(text={Text(stringResource(R.string.wx_change))},onClick={menu=false;vm.resetSearch();city=true})
                        DropdownMenuItem(text={Text(stringResource(R.string.wx_refresh))},enabled=state.place!=null && !state.loading,
                            onClick={menu=false;vm.refresh()})
                        DropdownMenuItem(text={Text(stringResource(R.string.wx_source))},onClick={menu=false;go(WeatherDetail.Sources,0)})
                        if (state.place!=null) DropdownMenuItem(text={Text(stringResource(R.string.wx_forget))},onClick={menu=false;forget=true})
                    }
                }
            })
    }) { padding ->
        val duration = if (LocalMotionPolicy.current.reduceMotion) 0 else 170
        Crossfade(targetState=detail, modifier=Modifier.fillMaxSize().padding(padding),
            animationSpec=tween(duration), label="weather_detail") { shown ->
            if (shown == null) holder.SaveableStateProvider("dashboard") {
                ForecastDashboard(state,hours,{hours=it},locale,use24,{vm.resetSearch();city=true},vm::refresh,go)
            } else holder.SaveableStateProvider(shown.name + if (shown==WeatherDetail.Day) dayIndex else "") {
                WeatherDetails(shown,dayIndex,state,hours,{hours=it},locale,use24,{vm.resetSearch();city=true},go)
            }
        }
    }
    if (city) {
        var query by rememberSaveable { mutableStateOf("") }
        val keyboard = LocalSoftwareKeyboardController.current
        val close = { city=false; vm.resetSearch() }
        val submit = { if (query.trim().length>=2 && !results.searching) { keyboard?.hide(); vm.search(query, locale.language) } }
        AlertDialog(onDismissRequest=close,title={Text(stringResource(R.string.wx_choose))},
            text={
                Column(Modifier.heightIn(max=420.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.wx_privacy),style=MaterialTheme.typography.bodySmall)
                    OutlinedTextField(query,{query=it.take(100);vm.resetSearch()},singleLine=true,
                        label={Text(stringResource(R.string.wx_search_hint))}, modifier=Modifier.fillMaxWidth(),
                        keyboardOptions=KeyboardOptions(imeAction=ImeAction.Search),keyboardActions=KeyboardActions(onSearch={submit()}))
                    if (results.searching) LinearProgressIndicator(Modifier.fillMaxWidth())
                    results.issue?.let { Text(stringResource(it.label()),color=MaterialTheme.colorScheme.error) }
                    if (results.searched && results.places.isEmpty() && results.issue==null) Text(stringResource(R.string.wx_no_places))
                    results.places.forEach { p ->
                        Surface(modifier=Modifier.fillMaxWidth(),shape=round,tonalElevation=2.dp,
                            onClick={keyboard?.hide();vm.choose(p);city=false}) {
                            Text(p.label,Modifier.padding(14.dp),style=MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },confirmButton={TextButton(onClick=submit, enabled=query.trim().length>=2 && !results.searching){Text(stringResource(R.string.wx_search))}},
            dismissButton={TextButton(onClick=close){Text(stringResource(R.string.wx_cancel))}})
    }
    if (forget) AlertDialog(onDismissRequest={forget=false},title={Text(stringResource(R.string.wx_forget))},
        text={Text(stringResource(R.string.wx_forget_body))},
        confirmButton={TextButton(onClick={vm.forget();forget=false;detail=null}){Text(stringResource(R.string.wx_remove))}},
        dismissButton={TextButton(onClick={forget=false}){Text(stringResource(R.string.wx_cancel))}})
}

@Composable internal fun WeatherStatus(state: ForecastUi, onChoose: ()->Unit, onRetry:(()->Unit)?=null) {
    val snap=state.snapshot
    Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(4.dp)) {
        if (state.loading) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Hint(stringResource(R.string.wx_refreshing))
        }
        if (snap!=null) {
            val z=snap.report.zone
            val fmt=DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT).withLocale(currentAppLocale()).withZone(z)
            Hint(stringResource(when(snap.origin){
                WeatherOrigin.Network -> R.string.wx_updated; WeatherOrigin.RecentCache -> R.string.wx_cached
                WeatherOrigin.OfflineCache -> R.string.wx_offline
            },fmt.format(Instant.ofEpochMilli(snap.fetchedAtMs)),z.id))
            snap.refreshIssue?.let { Hint(stringResource(it.label())) }
        } else if (state.place==null) {
            Hint(stringResource(R.string.wx_choose_hint))
        } else if (!state.loading && state.issue!=null) {
            Hint(stringResource(state.issue.label()))
            if (onRetry!=null) OutlinedButton(onClick=onRetry){Text(stringResource(R.string.wx_retry))}
        }
    }
}
