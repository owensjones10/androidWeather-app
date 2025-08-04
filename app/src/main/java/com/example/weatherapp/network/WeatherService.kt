package com.example.weatherapp.network

import com.example.weatherapp.models.WeatherResponse
import com.example.weatherapp.models.MeteoForecastResponse
import com.example.weatherapp.models.GeocodingResponse
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Retrofit service defining endpoints for interacting with the OpenWeatherMap API.
 *
 * The One Call endpoint returns current, hourly and daily forecast data in a single
 * response. A geocoding endpoint is also provided to translate ZIP codes into
 * latitude/longitude coordinates so that weather data can be fetched for manually
 * entered locations.
 */
interface WeatherService {
    /**
     * Retrieves weather forecast data from the Open‑Meteo API. The API
     * automatically selects the best underlying model based on the provided
     * latitude and longitude. Hourly and daily variables are specified via
     * comma‑separated lists. See https://open-meteo.com/en/docs for details.
     *
     * @param lat Latitude of the location
     * @param lon Longitude of the location
     * @param hourly List of hourly variables to include (comma separated)
     * @param daily List of daily variables to include (comma separated)
     * @param forecastDays Number of days of forecast to return (default 7)
     * @param timezone Timezone identifier or "auto" to infer from coordinates
     * @param models Specific model name (e.g. "gfs_seamless") or leave blank
     *
     * @return [MeteoForecastResponse] containing raw hourly and daily data.
     */
    @GET("forecast")
    suspend fun getWeather(
        @Query("latitude") lat: Double,
        @Query("longitude") lon: Double,
        @Query("hourly") hourly: String = "temperature_2m,precipitation_probability,weathercode,wind_speed_10m",
        @Query("daily") daily: String = "temperature_2m_max,temperature_2m_min,precipitation_probability_max,weathercode,wind_speed_10m_max",
        @Query("forecast_days") forecastDays: Int = 7,
        @Query("timezone") timezone: String = "auto",
        @Query("models") models: String = "gfs_seamless"
    ): MeteoForecastResponse

    /**
     * Searches for a location by name or postal code using the Open‑Meteo
     * geocoding API. A maximum of one result is returned by default. The
     * returned object contains latitude and longitude which can be passed
     * directly to [getWeather].
     *
     * @param query The search string (city name, postal code, etc.)
     * @param count Number of results to return (default 1)
     * @param language Language code for result names (default "en")
     * @param format Response format (default "json")
     */
    @GET("https://geocoding-api.open-meteo.com/v1/search")
    suspend fun getCoordinatesForZip(
        @Query("name") query: String,
        @Query("count") count: Int = 1,
        @Query("language") language: String = "en",
        @Query("format") format: String = "json"
    ): GeocodingResponse
}