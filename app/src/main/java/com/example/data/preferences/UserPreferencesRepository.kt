package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.GeoLocation
import com.example.domain.model.PressureUnit
import com.example.domain.model.TempUnit
import com.example.domain.model.WindUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "skyscape_prefs")

data class UserPreferences(
    val tempUnit: TempUnit = TempUnit.FAHRENHEIT,
    val windUnit: WindUnit = WindUnit.MPH,
    val pressureUnit: PressureUnit = PressureUnit.INHG,
    val weatherAlertsEnabled: Boolean = true,
    val savedLocation: GeoLocation? = null
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val TEMP_UNIT = stringPreferencesKey("temp_unit")
        val WIND_UNIT = stringPreferencesKey("wind_unit")
        val PRESSURE_UNIT = stringPreferencesKey("pressure_unit")
        val WEATHER_ALERTS = booleanPreferencesKey("weather_alerts_enabled")
        val SAVED_LOC_NAME = stringPreferencesKey("saved_loc_name")
        val SAVED_LOC_REGION = stringPreferencesKey("saved_loc_region")
        val SAVED_LOC_COUNTRY = stringPreferencesKey("saved_loc_country")
        val SAVED_LOC_ZIP = stringPreferencesKey("saved_loc_zip")
        val SAVED_LOC_LAT = doublePreferencesKey("saved_loc_lat")
        val SAVED_LOC_LON = doublePreferencesKey("saved_loc_lon")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val temp = runCatching {
            TempUnit.valueOf(prefs[Keys.TEMP_UNIT] ?: TempUnit.FAHRENHEIT.name)
        }.getOrDefault(TempUnit.FAHRENHEIT)
        val wind = runCatching {
            WindUnit.valueOf(prefs[Keys.WIND_UNIT] ?: WindUnit.MPH.name)
        }.getOrDefault(WindUnit.MPH)
        val pressure = runCatching {
            PressureUnit.valueOf(prefs[Keys.PRESSURE_UNIT] ?: PressureUnit.INHG.name)
        }.getOrDefault(PressureUnit.INHG)
        val alertsEnabled = prefs[Keys.WEATHER_ALERTS] ?: true

        val lat = prefs[Keys.SAVED_LOC_LAT]
        val lon = prefs[Keys.SAVED_LOC_LON]
        val name = prefs[Keys.SAVED_LOC_NAME]
        val savedLocation = if (lat != null && lon != null && !name.isNullOrBlank()) {
            GeoLocation(
                name = name,
                region = prefs[Keys.SAVED_LOC_REGION].orEmpty(),
                country = prefs[Keys.SAVED_LOC_COUNTRY].orEmpty(),
                latitude = lat,
                longitude = lon,
                isLiveGps = false,
                zipCode = prefs[Keys.SAVED_LOC_ZIP]
            )
        } else {
            null
        }

        UserPreferences(
            tempUnit = temp,
            windUnit = wind,
            pressureUnit = pressure,
            weatherAlertsEnabled = alertsEnabled,
            savedLocation = savedLocation
        )
    }

    suspend fun setTempUnit(unit: TempUnit) {
        context.dataStore.edit { it[Keys.TEMP_UNIT] = unit.name }
    }

    suspend fun setWindUnit(unit: WindUnit) {
        context.dataStore.edit { it[Keys.WIND_UNIT] = unit.name }
    }

    suspend fun setPressureUnit(unit: PressureUnit) {
        context.dataStore.edit { it[Keys.PRESSURE_UNIT] = unit.name }
    }

    suspend fun setWeatherAlertsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.WEATHER_ALERTS] = enabled }
    }

    suspend fun saveLastLocation(location: GeoLocation) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SAVED_LOC_NAME] = location.name
            prefs[Keys.SAVED_LOC_REGION] = location.region
            prefs[Keys.SAVED_LOC_COUNTRY] = location.country
            prefs[Keys.SAVED_LOC_LAT] = location.latitude
            prefs[Keys.SAVED_LOC_LON] = location.longitude
            if (location.zipCode != null) {
                prefs[Keys.SAVED_LOC_ZIP] = location.zipCode
            } else {
                prefs.remove(Keys.SAVED_LOC_ZIP)
            }
        }
    }
}
