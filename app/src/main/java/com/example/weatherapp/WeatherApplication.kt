package com.example.weatherapp

import android.app.Application
import com.example.weatherapp.network.WeatherService
import com.example.weatherapp.repository.WeatherRepository
import com.example.weatherapp.utils.UserPreferences
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Custom [Application] class used for lazy instantiation of singletons such as
 * the Retrofit service, repository and user preferences. By centralizing
 * creation here we avoid duplicating configuration throughout the app and can
 * easily access these objects from fragments and ViewModels.
 */
class WeatherApplication : Application() {

    // Shared preferences for user settings
    val userPreferences: UserPreferences by lazy { UserPreferences(this) }

    // JSON parser with Kotlin support
    private val moshi: Moshi by lazy {
        Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    }

    // Configure OkHttp with basic logging to aid debugging network calls
    private val httpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    // Retrofit service for the Open‑Meteo API. Note that the geocoding
    // endpoint lives on a different subdomain but Retrofit allows full
    // URLs in method annotations, so a single base URL suffices here.
    val weatherService: WeatherService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/v1/")
            .client(httpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(WeatherService::class.java)
    }

    // SharedPreferences dedicated to caching API responses
    private val cachePrefs by lazy {
        getSharedPreferences("weather_cache", MODE_PRIVATE)
    }

    // Repository combining the service, cache and JSON parser
    val repository: WeatherRepository by lazy {
        WeatherRepository(weatherService, cachePrefs, moshi)
    }
}