package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class OpenMeteoForecastResponse(
    val latitude: Double,
    val longitude: Double,
    val current: CurrentDto?,
    val hourly: HourlyDto?,
    val daily: DailyDto?
)

@JsonClass(generateAdapter = true)
data class CurrentDto(
    val time: String?,
    @Json(name = "temperature_2m") val temperature2m: Double?,
    @Json(name = "relative_humidity_2m") val relativeHumidity2m: Int?,
    @Json(name = "apparent_temperature") val apparentTemperature: Double?,
    @Json(name = "is_day") val isDay: Int?,
    val precipitation: Double?,
    val rain: Double?,
    val showers: Double?,
    val snowfall: Double?,
    @Json(name = "weather_code") val weatherCode: Int?,
    @Json(name = "cloud_cover") val cloudCover: Int?,
    @Json(name = "surface_pressure") val surfacePressure: Double?,
    @Json(name = "wind_speed_10m") val windSpeed10m: Double?,
    @Json(name = "wind_direction_10m") val windDirection10m: Double?,
    @Json(name = "wind_gusts_10m") val windGusts10m: Double?
)

@JsonClass(generateAdapter = true)
data class HourlyDto(
    val time: List<String>?,
    @Json(name = "temperature_2m") val temperature2m: List<Double?>?,
    @Json(name = "precipitation_probability") val precipitationProbability: List<Int?>?,
    val precipitation: List<Double?>?,
    @Json(name = "weather_code") val weatherCode: List<Int?>?,
    @Json(name = "wind_speed_10m") val windSpeed10m: List<Double?>?,
    @Json(name = "wind_direction_10m") val windDirection10m: List<Double?>?,
    val visibility: List<Double?>?,
    @Json(name = "uv_index") val uvIndex: List<Double?>?,
    @Json(name = "is_day") val isDay: List<Int?>?
)

@JsonClass(generateAdapter = true)
data class DailyDto(
    val time: List<String>?,
    @Json(name = "weather_code") val weatherCode: List<Int?>?,
    @Json(name = "temperature_2m_max") val temperature2mMax: List<Double?>?,
    @Json(name = "temperature_2m_min") val temperature2mMin: List<Double?>?,
    val sunrise: List<String?>?,
    val sunset: List<String?>?,
    @Json(name = "uv_index_max") val uvIndexMax: List<Double?>?,
    @Json(name = "precipitation_sum") val precipitationSum: List<Double?>?,
    @Json(name = "precipitation_probability_max") val precipitationProbabilityMax: List<Int?>?,
    @Json(name = "wind_speed_10m_max") val windSpeed10mMax: List<Double?>?,
    @Json(name = "wind_gusts_10m_max") val windGusts10mMax: List<Double?>?,
    @Json(name = "wind_direction_10m_dominant") val windDirection10mDominant: List<Double?>?
)

@JsonClass(generateAdapter = true)
data class GeocodingSearchResponse(
    val results: List<GeocodingResultDto>?
)

@JsonClass(generateAdapter = true)
data class GeocodingResultDto(
    val id: Long?,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val country: String?,
    val admin1: String?
)

@JsonClass(generateAdapter = true)
data class NominatimReverseResponse(
    val name: String?,
    val address: NominatimAddressDto?
)

@JsonClass(generateAdapter = true)
data class NominatimAddressDto(
    val neighbourhood: String?,
    val suburb: String?,
    val city: String?,
    val town: String?,
    val village: String?,
    val state: String?,
    val country: String?,
    val postcode: String?
)

@JsonClass(generateAdapter = true)
data class UsnoOneDayResponse(
    val properties: UsnoPropertiesDto?
)

@JsonClass(generateAdapter = true)
data class UsnoPropertiesDto(
    val data: UsnoDataDto?
)

@JsonClass(generateAdapter = true)
data class UsnoDataDto(
    val curphase: String?,
    val fracillum: String?,
    val closestphase: UsnoClosestPhaseDto?,
    val sundata: List<UsnoPhenomenonDto>?,
    val moondata: List<UsnoPhenomenonDto>?
)

@JsonClass(generateAdapter = true)
data class UsnoClosestPhaseDto(
    val phase: String?,
    val date: String?,
    val time: String?
)

@JsonClass(generateAdapter = true)
data class UsnoPhenomenonDto(
    val phen: String?,
    val time: String?
)

@JsonClass(generateAdapter = true)
data class ZippopotamResponse(
    @Json(name = "post code") val postCode: String?,
    val country: String?,
    @Json(name = "country abbreviation") val countryAbbreviation: String?,
    val places: List<ZippopotamPlaceDto>?
)

@JsonClass(generateAdapter = true)
data class ZippopotamPlaceDto(
    @Json(name = "place name") val placeName: String?,
    val longitude: String?,
    val state: String?,
    @Json(name = "state abbreviation") val stateAbbreviation: String?,
    val latitude: String?
)

interface OpenMeteoForecastApi {
    @GET("v1/forecast")
    suspend fun getForecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "temperature_2m,relative_humidity_2m,apparent_temperature,is_day,precipitation,rain,showers,snowfall,weather_code,cloud_cover,surface_pressure,wind_speed_10m,wind_direction_10m,wind_gusts_10m",
        @Query("hourly") hourly: String = "temperature_2m,precipitation_probability,precipitation,weather_code,wind_speed_10m,wind_direction_10m,visibility,uv_index,is_day",
        @Query("daily") daily: String = "weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset,uv_index_max,precipitation_sum,precipitation_probability_max,wind_speed_10m_max,wind_gusts_10m_max,wind_direction_10m_dominant",
        @Query("timezone") timezone: String = "auto",
        @Query("forecast_days") forecastDays: Int = 7
    ): OpenMeteoForecastResponse
}

interface OpenMeteoGeocodingApi {
    @GET("v1/search")
    suspend fun searchPlaces(
        @Query("name") query: String,
        @Query("count") count: Int = 8,
        @Query("language") language: String = "en",
        @Query("format") format: String = "json"
    ): GeocodingSearchResponse
}

interface NominatimApi {
    @GET("reverse")
    suspend fun reverseGeocode(
        @Query("format") format: String = "jsonv2",
        @Query("lat") latitude: Double,
        @Query("lon") longitude: Double
    ): NominatimReverseResponse
}

interface UsnoAstronomyApi {
    @GET("api/rstt/oneday")
    suspend fun getOneDay(
        @Query("date") date: String,
        @Query("coords") coords: String
    ): UsnoOneDayResponse
}

interface ZippopotamApi {
    @GET("us/{zip}")
    suspend fun lookupUsZip(
        @Path("zip") zipCode: String
    ): ZippopotamResponse
}

@JsonClass(generateAdapter = true)
data class RainViewerResponse(
    val host: String?,
    val radar: RainViewerRadarDto?
)

@JsonClass(generateAdapter = true)
data class RainViewerRadarDto(
    val past: List<RainViewerFrameDto>?,
    val nowcast: List<RainViewerFrameDto>?
)

@JsonClass(generateAdapter = true)
data class RainViewerFrameDto(
    val time: Long,
    val path: String
)

interface RainViewerApi {
    @GET("public/weather-maps.json")
    suspend fun getWeatherMaps(): RainViewerResponse
}

