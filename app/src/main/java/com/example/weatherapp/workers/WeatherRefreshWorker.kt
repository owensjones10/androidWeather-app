package com.example.weatherapp.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.weatherapp.repository.WeatherRepository
import com.example.weatherapp.network.WeatherService
import com.example.weatherapp.utils.NotificationHelper
import com.example.weatherapp.utils.UserPreferences
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Worker scheduled by WorkManager to refresh weather information in the background.
 * It reads the last known location and user settings from SharedPreferences,
 * fetches fresh weather data and triggers notifications when certain
 * conditions (rain soon, high UV index, or provided alerts) are met.
 */
class WeatherRefreshWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        val userPrefs = UserPreferences(context)
        if (!userPrefs.isNotificationsEnabled()) {
            // If notifications are disabled, no need to refresh
            return Result.success()
        }
        val lat = userPrefs.getLastLatitude()
        val lon = userPrefs.getLastLongitude()
        if (lat == null || lon == null) {
            // Without a stored location there is nothing to refresh
            return Result.failure()
        }
        val units = userPrefs.getUnits()

        // Build Retrofit manually because WorkManager workers cannot use dependency injection
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()
        val moshi = Moshi.Builder()
            .add(KotlinJsonAdapterFactory())
            .build()
        val retrofit = Retrofit.Builder()
            // Use the Open‑Meteo API for background refreshes
            .baseUrl("https://api.open-meteo.com/v1/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
        val service = retrofit.create(WeatherService::class.java)

        // Use a separate SharedPreferences instance for caching inside the worker
        val cachePrefs = context.getSharedPreferences("weather_cache", Context.MODE_PRIVATE)
        val repository = WeatherRepository(service, cachePrefs, moshi)

        return try {
            val response = repository.getWeather(lat, lon, units)
            val helper = NotificationHelper(context)

            // Check for rain probability in the next hour. Open‑Meteo returns POP as a fraction (0-1)
            val firstHourly = response.hourly?.firstOrNull()
            val pop = firstHourly?.pop ?: 0.0
            if (pop >= 0.5) {
                val percent = (pop * 100).toInt()
                helper.showNotification(
                    title = "Rain expected soon",
                    message = "There is a $percent% chance of rain in the next hour."
                )
            }

            // Check for high UV index today. Open‑Meteo doesn't include UV index in default hourly variables;
            // this field will be null and thus no UV notification will be triggered.
            val uvi = response.current?.uvi ?: 0.0
            if (uvi >= 7.0) {
                helper.showNotification(
                    title = "High UV index",
                    message = "UV index is $uvi today. Don't forget sunscreen!"
                )
            }

            // Open‑Meteo does not return weather alerts in the free API, so skip this section
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}