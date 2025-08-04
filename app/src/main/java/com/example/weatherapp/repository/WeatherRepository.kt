package com.example.weatherapp.repository

import android.content.SharedPreferences
import com.example.weatherapp.models.*
import com.example.weatherapp.network.WeatherService
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.ZoneOffset
import kotlin.math.roundToInt

/**
 * Repository responsible for fetching weather data from the network and
 * providing caching using SharedPreferences. Caching reduces API calls by
 * returning previously fetched data if it is still fresh (default 10 minutes).
 *
 * The repository should be instantiated with a Retrofit service, a
 * SharedPreferences instance and a Moshi instance (for JSON serialization).
 */
class WeatherRepository(
    private val service: WeatherService,
    private val prefs: SharedPreferences,
    private val moshi: Moshi
) {

    companion object {
        private const val PREF_LAST_RESPONSE = "pref_last_response"
        private const val PREF_LAST_TIMESTAMP = "pref_last_timestamp"
        // Duration (in ms) before cached data is considered stale
        private const val CACHE_EXPIRY_MS = 10 * 60 * 1000L
    }

    /**
     * Returns weather data for the given coordinates. If a cached response
     * exists and is not older than [CACHE_EXPIRY_MS], the cached data will
     * be returned instead of performing a network request.
     */
    suspend fun getWeather(lat: Double, lon: Double, units: String): WeatherResponse {
        return withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val lastTimestamp = prefs.getLong(PREF_LAST_TIMESTAMP, 0L)
            val cachedJson = prefs.getString(PREF_LAST_RESPONSE, null)
            // If cached data exists and is still valid, return it
            if (cachedJson != null && (now - lastTimestamp) < CACHE_EXPIRY_MS) {
                val adapter = moshi.adapter(WeatherResponse::class.java)
                val cached = adapter.fromJson(cachedJson)
                if (cached != null) {
                    return@withContext cached
                }
            }
            // Fetch from Open‑Meteo and convert to our unified model
            val meteoResponse = service.getWeather(lat, lon)
            val weatherResponse = convertMeteoToWeatherResponse(meteoResponse, units)
            // Persist the JSON string and timestamp to SharedPreferences
            prefs.edit().apply {
                putString(PREF_LAST_RESPONSE, moshi.adapter(WeatherResponse::class.java).toJson(weatherResponse))
                putLong(PREF_LAST_TIMESTAMP, now)
                apply()
            }
            weatherResponse
        }
    }

    /**
     * Resolves a ZIP code to its corresponding latitude and longitude.
     */
    suspend fun getCoordinatesForZip(zip: String): GeocodingResponse {
        return withContext(Dispatchers.IO) { service.getCoordinatesForZip(zip) }
    }

    /**
     * Converts a [MeteoForecastResponse] into the app's unified [WeatherResponse].
     * This mapping extracts the first hourly entry as the current weather and
     * constructs lists of [HourlyWeather] and [DailyWeather] based on the
     * provided arrays. Many fields not supported by Open‑Meteo are left null.
     *
     * @param meteo The raw response from Open‑Meteo
     * @param units User‑selected units ("metric" or "imperial")
     * @return A populated [WeatherResponse] ready for presentation
     */
    private fun convertMeteoToWeatherResponse(meteo: MeteoForecastResponse, units: String): WeatherResponse {
        val offsetSeconds = meteo.utcOffsetSeconds ?: 0
        val zoneOffset = ZoneOffset.ofTotalSeconds(offsetSeconds)

        // Helper lambdas to convert units
        val celsiusToFahrenheit: (Double) -> Double = { c -> (c * 9 / 5) + 32 }
        val kmhToMph: (Double) -> Double = { k -> k * 0.621371 }

        // Determine current weather from the first hourly entry
        val firstTime = meteo.hourly?.time?.firstOrNull()
        val firstTempC = meteo.hourly?.temperature2m?.firstOrNull()
        val firstCode = meteo.hourly?.weatherCode?.firstOrNull()
        val firstWind = meteo.hourly?.windSpeed10m?.firstOrNull()
        val currentDt = if (firstTime != null) {
            try {
                val ldt = LocalDateTime.parse(firstTime)
                ldt.toEpochSecond(zoneOffset)
            } catch (e: Exception) {
                0L
            }
        } else 0L
        val currentTemp = if (firstTempC != null) {
            if (units == "imperial") celsiusToFahrenheit(firstTempC) else firstTempC
        } else 0.0
        val currentWind = if (firstWind != null) {
            if (units == "imperial") kmhToMph(firstWind) else firstWind
        } else null
        val currentWeatherDescList = firstCode?.let { code ->
            val info = mapWeatherCode(code)
            listOf(WeatherDescription(id = code, main = info.first, description = info.second, icon = info.third))
        } ?: emptyList()
        val current = CurrentWeather(
            dt = currentDt,
            sunrise = null,
            sunset = null,
            temp = currentTemp,
            feelsLike = null,
            pressure = null,
            humidity = null,
            uvi = null,
            clouds = null,
            visibility = null,
            wind_speed = currentWind,
            wind_deg = null,
            weather = currentWeatherDescList,
            rain = null,
            snow = null
        )

        // Build hourly list
        val hourlyList = mutableListOf<HourlyWeather>()
        val hourlyTimes = meteo.hourly?.time ?: emptyList()
        val hourlyTemps = meteo.hourly?.temperature2m ?: emptyList()
        val hourlyCodes = meteo.hourly?.weatherCode ?: emptyList()
        val hourlyPops = meteo.hourly?.precipitationProbability ?: emptyList()
        val hourlyWinds = meteo.hourly?.windSpeed10m ?: emptyList()
        for (i in hourlyTimes.indices) {
            val timeStr = hourlyTimes[i]
            // Parse ISO8601 with optional offset using OffsetDateTime when present
            val dt = try {
                java.time.OffsetDateTime.parse(timeStr).toEpochSecond()
            } catch (oe: Exception) {
                try {
                    val ldt = LocalDateTime.parse(timeStr)
                    ldt.toEpochSecond(zoneOffset)
                } catch (e: Exception) {
                    0L
                }
            }
            val tempC = hourlyTemps.getOrElse(i) { 0.0 }
            val tempVal = if (units == "imperial") celsiusToFahrenheit(tempC) else tempC
            val code = hourlyCodes.getOrNull(i)
            val windKmh = hourlyWinds.getOrNull(i)
            val windVal = windKmh?.let { if (units == "imperial") kmhToMph(it) else it }
            val pop = hourlyPops.getOrNull(i)?.let { it / 100.0 }
            val weatherList = code?.let { c ->
                val info = mapWeatherCode(c)
                listOf(WeatherDescription(id = c, main = info.first, description = info.second, icon = info.third))
            } ?: emptyList()
            hourlyList.add(
                HourlyWeather(
                    dt = dt,
                    temp = tempVal,
                    feelsLike = null,
                    pressure = null,
                    humidity = null,
                    uvi = null,
                    clouds = null,
                    visibility = null,
                    wind_speed = windVal,
                    wind_deg = null,
                    wind_gust = null,
                    weather = weatherList,
                    pop = pop,
                    rain = null,
                    snow = null
                )
            )
        }

        // Build daily list
        val dailyList = mutableListOf<DailyWeather>()
        val dailyTimes = meteo.daily?.time ?: emptyList()
        val dailyMax = meteo.daily?.temperatureMax ?: emptyList()
        val dailyMin = meteo.daily?.temperatureMin ?: emptyList()
        val dailyCodes = meteo.daily?.weatherCode ?: emptyList()
        val dailyWinds = meteo.daily?.windSpeed10mMax ?: emptyList()
        val dailyPops = meteo.daily?.precipitationProbabilityMax ?: emptyList()
        for (i in dailyTimes.indices) {
            val timeStr = dailyTimes[i]
            // Daily timestamps may omit the time portion (e.g. "2023-08-01").
            // When a time is present and includes an offset, parse with OffsetDateTime;
            // otherwise parse as a LocalDate and assume midnight local time.
            val dt = try {
                if (timeStr.contains("T")) {
                    java.time.OffsetDateTime.parse(timeStr).toEpochSecond()
                } else {
                    val date = java.time.LocalDate.parse(timeStr)
                    date.atStartOfDay().toEpochSecond(zoneOffset)
                }
            } catch (e: Exception) {
                0L
            }
            val maxC = dailyMax.getOrNull(i) ?: 0.0
            val minC = dailyMin.getOrNull(i) ?: 0.0
            val maxTemp = if (units == "imperial") celsiusToFahrenheit(maxC) else maxC
            val minTemp = if (units == "imperial") celsiusToFahrenheit(minC) else minC
            val tempObj = Temperature(day = null, min = minTemp, max = maxTemp, night = null, eve = null, morn = null)
            val feels = FeelsLike(day = null, night = null, eve = null, morn = null)
            val code = dailyCodes.getOrNull(i)
            val windKmh = dailyWinds.getOrNull(i)
            val windVal = windKmh?.let { if (units == "imperial") kmhToMph(it) else it }
            val pop = dailyPops.getOrNull(i)?.let { it / 100.0 }
            val weatherList = code?.let { c ->
                val info = mapWeatherCode(c)
                listOf(WeatherDescription(id = c, main = info.first, description = info.second, icon = info.third))
            } ?: emptyList()
            dailyList.add(
                DailyWeather(
                    dt = dt,
                    sunrise = null,
                    sunset = null,
                    moonrise = null,
                    moonset = null,
                    moonPhase = null,
                    temp = tempObj,
                    feelsLike = feels,
                    pressure = null,
                    humidity = null,
                    wind_speed = windVal,
                    wind_deg = null,
                    wind_gust = null,
                    weather = weatherList,
                    clouds = null,
                    pop = pop,
                    rain = null,
                    snow = null,
                    uvi = null
                )
            )
        }

        return WeatherResponse(
            lat = meteo.latitude ?: 0.0,
            lon = meteo.longitude ?: 0.0,
            timezone = meteo.timezone,
            timezoneOffset = offsetSeconds,
            current = current,
            hourly = hourlyList,
            daily = dailyList,
            alerts = null
        )
    }

    /**
     * Maps a WMO weather code from Open‑Meteo to a human readable main
     * condition, description and an OpenWeather‑style icon code. See
     * https://open-meteo.com/en/docs for the list of codes. The returned
     * Triple contains: main condition (e.g. "Clear"), descriptive text
     * (e.g. "clear sky") and an icon code (e.g. "01d").
     */
    private fun mapWeatherCode(code: Int): Triple<String, String, String> {
        return when (code) {
            0 -> Triple("Clear", "clear sky", "01d")
            1, 2, 3 -> Triple("Clouds", "partly cloudy", "03d")
            45, 48 -> Triple("Fog", "foggy", "50d")
            51, 53, 55, 56, 57, 80, 81, 82 -> Triple("Rain", "rain", "10d")
            61, 63, 65, 66, 67 -> Triple("Rain", "rain", "10d")
            71, 73, 75, 77, 85, 86 -> Triple("Snow", "snow", "13d")
            95, 96, 99 -> Triple("Thunderstorm", "thunderstorm", "11d")
            else -> Triple("Clouds", "cloudy", "03d")
        }
    }
}