package com.example.ui.viewmodel

import android.app.Application
import android.location.Location
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.remote.AstronomyCalculator
import com.example.data.remote.WeatherMappers
import com.example.data.repository.WeatherRepository
import com.example.domain.model.AstronomyInfo
import com.example.domain.model.CurrentWeather
import com.example.domain.model.GeoLocation
import com.example.domain.model.PressureUnit
import com.example.domain.model.ScenePreset
import com.example.domain.model.TempUnit
import com.example.domain.model.WeatherBundle
import com.example.domain.model.WindUnit
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WeatherUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val zipError: String? = null,
    val hasLocationPermission: Boolean = false,
    val isFollowingLiveGps: Boolean = true,
    val waitingForGpsFix: Boolean = false,
    val gpsTimedOut: Boolean = false,
    val weatherBundle: WeatherBundle? = null,
    val activeScenePreset: ScenePreset = ScenePreset.LIVE,
    val showSceneControls: Boolean = false,
    val searchQuery: String = "",
    val zipInput: String = "",
    val isZipSubmitting: Boolean = false,
    val searchResults: List<GeoLocation> = emptyList(),
    val isSearching: Boolean = false,
    val radarFrames: List<com.example.domain.model.RadarFrame> = emptyList(),
    val preferences: UserPreferences = UserPreferences()
) {
    val displayedCurrentWeather: CurrentWeather?
        get() = weatherBundle?.current?.let {
            WeatherMappers.applyScenePreset(it, activeScenePreset)
        }

    val displayedAstronomy: AstronomyInfo
        get() = weatherBundle?.astronomy ?: AstronomyCalculator.computeFallbackAstronomy()
}

class WeatherViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = WeatherRepository(application)
    private val preferencesRepo = UserPreferencesRepository(application)

    private val _uiState = MutableStateFlow(
        WeatherUiState(
            hasLocationPermission = repository.locationTracker.hasLocationPermission()
        )
    )
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    private var gpsJob: Job? = null
    private var gpsTimeoutJob: Job? = null
    private var searchJob: Job? = null
    private var lastLoadedLat: Double? = null
    private var lastLoadedLon: Double? = null

    init {
        viewModelScope.launch {
            val initialPrefs = preferencesRepo.preferencesFlow.first()
            _uiState.update { it.copy(preferences = initialPrefs) }

            if (initialPrefs.savedLocation != null) {
                loadWeather(
                    latitude = initialPrefs.savedLocation.latitude,
                    longitude = initialPrefs.savedLocation.longitude,
                    isLiveGps = false,
                    knownLocation = initialPrefs.savedLocation
                )
            } else if (_uiState.value.hasLocationPermission) {
                startLiveGpsTracking()
            }

            refreshRadar()

            preferencesRepo.preferencesFlow.collect { prefs ->
                _uiState.update { it.copy(preferences = prefs) }
            }
        }
    }

    fun refreshRadar() {
        viewModelScope.launch {
            val frames = runCatching { repository.fetchRadarFrames() }.getOrDefault(emptyList())
            if (frames.isNotEmpty()) {
                _uiState.update { it.copy(radarFrames = frames) }
            }
        }
    }

    fun onLocationPermissionResult(granted: Boolean) {
        _uiState.update {
            it.copy(
                hasLocationPermission = granted,
                isFollowingLiveGps = granted || it.isFollowingLiveGps
            )
        }
        if (granted) {
            startLiveGpsTracking()
        }
    }

    fun startLiveGpsTracking() {
        if (!repository.locationTracker.hasLocationPermission()) {
            _uiState.update { it.copy(waitingForGpsFix = false, gpsTimedOut = true) }
            return
        }
        gpsJob?.cancel()
        gpsTimeoutJob?.cancel()
        _uiState.update {
            it.copy(
                isFollowingLiveGps = true,
                waitingForGpsFix = it.weatherBundle == null,
                gpsTimedOut = false,
                errorMessage = null
            )
        }

        gpsTimeoutJob = viewModelScope.launch {
            delay(5_000L)
            if (_uiState.value.waitingForGpsFix && _uiState.value.weatherBundle == null) {
                _uiState.update {
                    it.copy(
                        waitingForGpsFix = false,
                        gpsTimedOut = true
                    )
                }
            }
        }

        gpsJob = viewModelScope.launch {
            repository.locationTracker.observeLocationUpdates()
                .catch { e ->
                    _uiState.update {
                        it.copy(
                            waitingForGpsFix = false,
                            gpsTimedOut = true,
                            errorMessage = e.localizedMessage ?: "Live GPS unavailable. Enter a ZIP code instead."
                        )
                    }
                }
                .collect { location ->
                    gpsTimeoutJob?.cancel()
                    val shouldReload = shouldRefreshForMove(location.latitude, location.longitude)
                    if (shouldReload && _uiState.value.isFollowingLiveGps) {
                        loadWeather(
                            latitude = location.latitude,
                            longitude = location.longitude,
                            isLiveGps = true,
                            knownLocation = null
                        )
                    }
                }
        }
    }

    private fun shouldRefreshForMove(newLat: Double, newLon: Double): Boolean {
        val prevLat = lastLoadedLat ?: return true
        val prevLon = lastLoadedLon ?: return true
        val results = FloatArray(1)
        Location.distanceBetween(prevLat, prevLon, newLat, newLon, results)
        return results[0] >= 150f
    }

    fun updateZipInput(zip: String) {
        val sanitized = zip.filter { it.isLetterOrDigit() || it == '-' || it == ' ' }.take(10)
        _uiState.update { it.copy(zipInput = sanitized, zipError = null) }
    }

    fun submitZipCode(onSuccess: (() -> Unit)? = null) {
        val zip = _uiState.value.zipInput.trim()
        if (zip.length < 3) {
            _uiState.update { it.copy(zipError = "Enter a valid 5-digit ZIP code") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isZipSubmitting = true, zipError = null, errorMessage = null) }
            val result = runCatching { repository.lookupZipCode(zip) }
            val loc = result.getOrNull()
            if (loc != null) {
                _uiState.update {
                    it.copy(
                        isZipSubmitting = false,
                        zipInput = "",
                        zipError = null,
                        isFollowingLiveGps = false,
                        waitingForGpsFix = false,
                        gpsTimedOut = false
                    )
                }
                preferencesRepo.saveLastLocation(loc)
                loadWeather(
                    latitude = loc.latitude,
                    longitude = loc.longitude,
                    isLiveGps = false,
                    knownLocation = loc
                )
                onSuccess?.invoke()
            } else {
                _uiState.update {
                    it.copy(
                        isZipSubmitting = false,
                        zipError = "Could not find ZIP code \"$zip\". Try another ZIP or city name."
                    )
                }
            }
        }
    }

    fun refreshCurrentLocation() {
        val currentLoc = _uiState.value.weatherBundle?.location
        if (_uiState.value.isFollowingLiveGps && _uiState.value.hasLocationPermission) {
            lastLoadedLat = null
            lastLoadedLon = null
            startLiveGpsTracking()
        } else if (currentLoc != null) {
            viewModelScope.launch {
                loadWeather(
                    latitude = currentLoc.latitude,
                    longitude = currentLoc.longitude,
                    isLiveGps = currentLoc.isLiveGps,
                    knownLocation = currentLoc
                )
            }
        }
    }

    fun selectManualLocation(location: GeoLocation) {
        _uiState.update {
            it.copy(
                isFollowingLiveGps = false,
                waitingForGpsFix = false,
                gpsTimedOut = false,
                searchQuery = "",
                searchResults = emptyList(),
                zipError = null
            )
        }
        viewModelScope.launch {
            preferencesRepo.saveLastLocation(location)
            loadWeather(
                latitude = location.latitude,
                longitude = location.longitude,
                isLiveGps = false,
                knownLocation = location
            )
        }
    }

    fun switchToLiveGps() {
        lastLoadedLat = null
        lastLoadedLon = null
        startLiveGpsTracking()
    }

    private suspend fun loadWeather(
        latitude: Double,
        longitude: Double,
        isLiveGps: Boolean,
        knownLocation: GeoLocation?
    ) {
        _uiState.update {
            it.copy(
                isLoading = true,
                waitingForGpsFix = false,
                gpsTimedOut = false,
                errorMessage = null
            )
        }
        lastLoadedLat = latitude
        lastLoadedLon = longitude

        val weatherResult = runCatching {
            repository.fetchWeatherForCoordinates(latitude, longitude, isLiveGps, knownLocation)
        }

        weatherResult.onSuccess { bundle ->
            _uiState.update {
                it.copy(
                    isLoading = false,
                    weatherBundle = bundle,
                    errorMessage = null
                )
            }
            if (isLiveGps) {
                preferencesRepo.saveLastLocation(bundle.location.copy(isLiveGps = false))
            }
        }.onFailure { err ->
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = err.localizedMessage ?: "Failed to fetch live weather data."
                )
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        searchJob?.cancel()
        if (query.trim().length < 2) {
            _uiState.update { it.copy(searchResults = emptyList(), isSearching = false) }
            return
        }
        searchJob = viewModelScope.launch {
            _uiState.update { it.copy(isSearching = true) }
            val results = runCatching { repository.searchLocations(query) }.getOrDefault(emptyList())
            _uiState.update { it.copy(searchResults = results, isSearching = false) }
        }
    }

    fun selectScenePreset(preset: ScenePreset) {
        _uiState.update { it.copy(activeScenePreset = preset) }
    }

    fun toggleSceneControls() {
        _uiState.update { it.copy(showSceneControls = !it.showSceneControls) }
    }

    fun setTempUnit(unit: TempUnit) {
        viewModelScope.launch { preferencesRepo.setTempUnit(unit) }
    }

    fun setWindUnit(unit: WindUnit) {
        viewModelScope.launch { preferencesRepo.setWindUnit(unit) }
    }

    fun setPressureUnit(unit: PressureUnit) {
        viewModelScope.launch { preferencesRepo.setPressureUnit(unit) }
    }

    fun setWeatherAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepo.setWeatherAlertsEnabled(enabled) }
    }
}
