package com.example.weatherapp.models

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * Collection of data models representing the structure of the JSON returned
 * by the OpenWeatherMap One Call API. Moshi adapters are generated for
 * these classes using the @JsonClass annotation.
 */

@JsonClass(generateAdapter = true)
data class WeatherResponse(
    val lat: Double,
    val lon: Double,
    val timezone: String?,
    @Json(name = "timezone_offset") val timezoneOffset: Int?,
    val current: CurrentWeather?,
    val hourly: List<HourlyWeather>?,
    val daily: List<DailyWeather>?,
    val alerts: List<WeatherAlert>?
)

@JsonClass(generateAdapter = true)
data class CurrentWeather(
    val dt: Long,
    val sunrise: Long?,
    val sunset: Long?,
    val temp: Double,
    @Json(name = "feels_like") val feelsLike: Double?,
    val pressure: Int?,
    val humidity: Int?,
    val uvi: Double?,
    val clouds: Int?,
    val visibility: Int?,
    @Json(name = "wind_speed") val wind_speed: Double?,
    @Json(name = "wind_deg") val wind_deg: Int?,
    val weather: List<WeatherDescription>?,
    val rain: Precipitation?,
    val snow: Precipitation?
)

@JsonClass(generateAdapter = true)
data class HourlyWeather(
    val dt: Long,
    val temp: Double,
    @Json(name = "feels_like") val feelsLike: Double?,
    val pressure: Int?,
    val humidity: Int?,
    val uvi: Double?,
    val clouds: Int?,
    val visibility: Int?,
    @Json(name = "wind_speed") val wind_speed: Double?,
    @Json(name = "wind_deg") val wind_deg: Int?,
    @Json(name = "wind_gust") val wind_gust: Double?,
    val weather: List<WeatherDescription>?,
    val pop: Double?,
    val rain: Precipitation?,
    val snow: Precipitation?
)

@JsonClass(generateAdapter = true)
data class DailyWeather(
    val dt: Long,
    val sunrise: Long?,
    val sunset: Long?,
    val moonrise: Long?,
    val moonset: Long?,
    @Json(name = "moon_phase") val moonPhase: Double?,
    val temp: Temperature,
    @Json(name = "feels_like") val feelsLike: FeelsLike,
    val pressure: Int?,
    val humidity: Int?,
    @Json(name = "wind_speed") val wind_speed: Double?,
    @Json(name = "wind_deg") val wind_deg: Int?,
    @Json(name = "wind_gust") val wind_gust: Double?,
    val weather: List<WeatherDescription>?,
    val clouds: Int?,
    val pop: Double?,
    val rain: Double?,
    val snow: Double?,
    val uvi: Double?
)

@JsonClass(generateAdapter = true)
data class Temperature(
    val day: Double?,
    val min: Double?,
    val max: Double?,
    val night: Double?,
    val eve: Double?,
    val morn: Double?
)

@JsonClass(generateAdapter = true)
data class FeelsLike(
    val day: Double?,
    val night: Double?,
    val eve: Double?,
    val morn: Double?
)

@JsonClass(generateAdapter = true)
data class WeatherDescription(
    val id: Int?,
    val main: String?,
    val description: String?,
    val icon: String?
)

@JsonClass(generateAdapter = true)
data class WeatherAlert(
    @Json(name = "sender_name") val senderName: String?,
    val event: String?,
    val start: Long?,
    val end: Long?,
    val description: String?
)

@JsonClass(generateAdapter = true)
data class Precipitation(
    @Json(name = "1h") val oneHour: Double?,
    @Json(name = "3h") val threeHour: Double?
)