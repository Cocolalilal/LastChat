package me.rerere.rikkahub.ui.pages.weather

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.rerere.rikkahub.weather.*

internal data class ForecastUi(
    val place: WeatherPlace? = null, val snapshot: WeatherSnapshot? = null,
    val loading: Boolean = false, val issue: WeatherIssue? = null,
)
internal data class PlaceSearchUi(
    val places: List<WeatherPlace> = emptyList(), val searching: Boolean = false,
    val searched: Boolean = false, val issue: WeatherIssue? = null,
)

/** No implicit geocoding, GPS or account lookup. Search is explicit and independent of live chat. */
internal class WeatherVM(private val repository: WeatherRepository) : ViewModel() {
    private val forecast = MutableStateFlow(ForecastUi())
    val state: StateFlow<ForecastUi> = forecast.asStateFlow()
    private val placeSearch = MutableStateFlow(PlaceSearchUi())
    val searchState: StateFlow<PlaceSearchUi> = placeSearch.asStateFlow()
    private var lookup: Job? = null
    private var fetch: Job? = null

    init { repository.selectedPlace()?.let { load(it, false) } }
    fun resetSearch() { lookup?.cancel(); placeSearch.value = PlaceSearchUi() }
    fun search(query: String, language: String) {
        resetSearch()
        if (query.trim().length < 2) return
        placeSearch.value = PlaceSearchUi(searching = true)
        lookup = viewModelScope.launch {
            try {
                val found = withContext(Dispatchers.IO) { repository.search(query, language) }
                placeSearch.value = PlaceSearchUi(places = found, searched = true)
            } catch (e: CancellationException) { throw e }
            catch (e: WeatherFailure) { placeSearch.value = PlaceSearchUi(searched = true, issue = e.issue) }
        }
    }

    fun choose(place: WeatherPlace) {
        resetSearch()
        repository.choose(place)
        load(place, false)
    }
    fun refresh() { if (!state.value.loading) state.value.place?.let { load(it, true) } }
    fun forget() { fetch?.cancel(); resetSearch(); repository.forget(); forecast.value = ForecastUi() }
    private fun load(place: WeatherPlace, force: Boolean) {
        fetch?.cancel()
        val prior = forecast.value.snapshot?.takeIf { it.place == place }
        forecast.value = ForecastUi(place, prior, loading = true)
        fetch = viewModelScope.launch {
            try {
                val cached = withContext(Dispatchers.IO) { repository.cachedHomeSnapshot() }
                if (cached?.place == place) forecast.value = ForecastUi(place, cached, loading = true)
                val actual = withContext(Dispatchers.IO) { repository.load(place, forceRefresh = force) }
                forecast.value = ForecastUi(place, actual)
            } catch (e: CancellationException) { throw e }
            catch (e: WeatherFailure) { forecast.update { it.copy(snapshot = null, loading = false, issue = e.issue) } }
        }
    }
}
