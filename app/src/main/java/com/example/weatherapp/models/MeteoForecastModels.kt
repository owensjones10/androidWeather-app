package com.example.weatherapp.models

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * Models representing the structure of the Open‑Meteo weather forecast
 * response. The API returns separate objects for hourly and daily data,
 * along with units for each variable. These models are kept simple and
 * mirror the field names of the JSON response closely. Converting this
 * format into the application's unified [WeatherResponse] happens in
 * [com.example.weatherapp.repository.WeatherRepository].
 */

@JsonClass(generateAdapter = true)
data class MeteoForecastResponse(
    val latitude: Double?,
    val longitude: Double?,
    val elevation: Double?,
    @Json(name = "generationtime_ms") val generationTimeMs: Double?,
    @Json(name = "utc_offset_seconds") val utcOffsetSeconds: Int?,
    val timezone: String?,
    @Json(name = "timezone_abbreviation") val timezoneAbbreviation: String?,
    val hourly: MeteoHourly?,
    @Json(name = "hourly_units") val hourlyUnits: MeteoHourlyUnits?,
    val daily: MeteoDaily?,
    @Json(name = "daily_units") val dailyUnits: MeteoDailyUnits?
)

@JsonClass(generateAdapter = true)
data class MeteoHourly(
    val time: List<String>?,
    @Json(name = "temperature_2m") val temperature2m: List<Double>?,
    @Json(name = "precipitation_probability") val precipitationProbability: List<Double>?,
    @Json(name = "weathercode") val weatherCode: List<Int>?,
    @Json(name = "wind_speed_10m") val windSpeed10m: List<Double>?
)

@JsonClass(generateAdapter = true)
data class MeteoHourlyUnits(
    @Json(name = "time") val time: String?,
    @Json(name = "temperature_2m") val temperature2m: String?,
    @Json(name = "precipitation_probability") val precipitationProbability: String?,
    @Json(name = "weathercode") val weatherCode: String?,
    @Json(name = "wind_speed_10m") val windSpeed10m: String?
)

@JsonClass(generateAdapter = true)
data class MeteoDaily(
    val time: List<String>?,
    @Json(name = "temperature_2m_max") val temperatureMax: List<Double>?,
    @Json(name = "temperature_2m_min") val temperatureMin: List<Double>?,
    @Json(name = "precipitation_probability_max") val precipitationProbabilityMax: List<Double>?,
    @Json(name = "weathercode") val weatherCode: List<Int>?,
    @Json(name = "wind_speed_10m_max") val windSpeed10mMax: List<Double>?
)

@JsonClass(generateAdapter = true)
data class MeteoDailyUnits(
    @Json(name = "time") val time: String?,
    @Json(name = "temperature_2m_max") val temperatureMax: String?,
    @Json(name = "temperature_2m_min") val temperatureMin: String?,
    @Json(name = "precipitation_probability_max") val precipitationProbabilityMax: String?,
    @Json(name = "weathercode") val weatherCode: String?,
    @Json(name = "wind_speed_10m_max") val windSpeed10mMax: String?
)