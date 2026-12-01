package com.example.data.repository

import android.content.Context
import com.example.data.location.LocationTracker
import com.example.data.remote.NominatimApi
import com.example.data.remote.OpenMeteoForecastApi
import com.example.data.remote.OpenMeteoGeocodingApi
import com.example.data.remote.RainViewerApi
import com.example.data.remote.UsnoAstronomyApi
import com.example.data.remote.WeatherMappers
import com.example.data.remote.ZippopotamApi
import com.example.domain.model.GeoLocation
import com.example.domain.model.RadarFrame
import com.example.domain.model.WeatherBundle
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit

class WeatherRepository(context: Context) {

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val apiClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val req = chain.request().newBuilder()
                .header("User-Agent", "SkyScapeWeatherAndroid/1.0")
                .build()
            chain.proceed(req)
        }
        .build()

    private val forecastApi: OpenMeteoForecastApi = Retrofit.Builder()
        .baseUrl("https://api.open-meteo.com/")
        .client(apiClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OpenMeteoForecastApi::class.java)

    private val geocodingApi: OpenMeteoGeocodingApi = Retrofit.Builder()
        .baseUrl("https://geocoding-api.open-meteo.com/")
        .client(apiClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OpenMeteoGeocodingApi::class.java)

    private val nominatimApi: NominatimApi = Retrofit.Builder()
        .baseUrl("https://nominatim.openstreetmap.org/")
        .client(apiClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(NominatimApi::class.java)

    private val usnoApi: UsnoAstronomyApi = Retrofit.Builder()
        .baseUrl("https://aa.usno.navy.mil/")
        .client(apiClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(UsnoAstronomyApi::class.java)

    private val zippopotamApi: ZippopotamApi = Retrofit.Builder()
        .baseUrl("https://api.zippopotam.us/")
        .client(apiClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(ZippopotamApi::class.java)

    private val rainViewerApi: RainViewerApi = Retrofit.Builder()
        .baseUrl("https://api.rainviewer.com/")
        .client(apiClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(RainViewerApi::class.java)

    val locationTracker = LocationTracker(context.applicationContext, nominatimApi)

    suspend fun fetchWeatherForCoordinates(
        latitude: Double,
        longitude: Double,
        isLiveGps: Boolean,
        knownLocation: GeoLocation? = null
    ): WeatherBundle = coroutineScope {
        val locDeferred = async {
            knownLocation ?: locationTracker.reverseGeocode(latitude, longitude, isLiveGps)
        }
        val forecastDeferred = async {
            forecastApi.getForecast(latitude = latitude, longitude = longitude)
        }
        val astronomyDeferred = async {
            val today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
            val coords = "%.4f,%.4f".format(latitude, longitude)
            runCatching { usnoApi.getOneDay(date = today, coords = coords) }.getOrNull()
        }

        val location = locDeferred.await()
        val forecast = forecastDeferred.await()
        val usno = astronomyDeferred.await()

        WeatherMappers.mapForecastResponse(
            response = forecast,
            location = location,
            usnoResponse = usno
        )
    }

    suspend fun fetchRadarFrames(): List<RadarFrame> {
        val resp = runCatching { rainViewerApi.getWeatherMaps() }.getOrNull() ?: return emptyList()
        val host = resp.host?.takeIf { it.isNotBlank() } ?: "https://tilecache.rainviewer.com"
        val timeFmt = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())
            .withZone(ZoneId.systemDefault())

        val pastDtos = resp.radar?.past.orEmpty().takeLast(8)
        val past = pastDtos.mapIndexed { index, dto ->
            val label = if (index == pastDtos.lastIndex && resp.radar?.nowcast.isNullOrEmpty()) {
                "Now"
            } else {
                timeFmt.format(Instant.ofEpochSecond(dto.time))
            }
            RadarFrame(
                timestampSec = dto.time,
                tileUrlTemplate = "$host${dto.path}/256/{z}/{x}/{y}/2/1_1.png",
                timeLabel = label,
                isForecast = false
            )
        }

        val nowcast = resp.radar?.nowcast.orEmpty().take(3).map { dto ->
            RadarFrame(
                timestampSec = dto.time,
                tileUrlTemplate = "$host${dto.path}/256/{z}/{x}/{y}/2/1_1.png",
                timeLabel = "${timeFmt.format(Instant.ofEpochSecond(dto.time))} (Est)",
                isForecast = true
            )
        }

        val combined = past + nowcast
        return if (combined.isNotEmpty()) {
            combined.mapIndexed { idx, frame ->
                if (!frame.isForecast && idx == past.lastIndex) frame.copy(timeLabel = "Now") else frame
            }
        } else {
            emptyList()
        }
    }

    suspend fun lookupZipCode(rawZip: String): GeoLocation? {
        val cleanZip = rawZip.trim().take(10)
        if (cleanZip.isBlank()) return null

        if (Regex("^\\d{5}$").matches(cleanZip)) {
            val zipResp = runCatching { zippopotamApi.lookupUsZip(cleanZip) }.getOrNull()
            val place = zipResp?.places?.firstOrNull()
            val lat = place?.latitude?.toDoubleOrNull()
            val lon = place?.longitude?.toDoubleOrNull()
            if (place != null && lat != null && lon != null) {
                return GeoLocation(
                    name = place.placeName ?: cleanZip,
                    region = place.stateAbbreviation ?: place.state.orEmpty(),
                    country = zipResp.countryAbbreviation ?: zipResp.country.orEmpty(),
                    latitude = lat,
                    longitude = lon,
                    isLiveGps = false,
                    zipCode = cleanZip
                )
            }
        }

        return searchLocations(cleanZip).firstOrNull()?.copy(zipCode = cleanZip)
    }

    suspend fun searchLocations(query: String): List<GeoLocation> {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return emptyList()

        if (Regex("^\\d{5}$").matches(trimmed)) {
            val zipHit = lookupZipCode(trimmed)
            if (zipHit != null) return listOf(zipHit)
        }

        val resp = geocodingApi.searchPlaces(trimmed)
        return resp.results.orEmpty().map { dto ->
            GeoLocation(
                name = dto.name,
                region = dto.admin1.orEmpty(),
                country = dto.country.orEmpty(),
                latitude = dto.latitude,
                longitude = dto.longitude,
                isLiveGps = false
            )
        }
    }
}
