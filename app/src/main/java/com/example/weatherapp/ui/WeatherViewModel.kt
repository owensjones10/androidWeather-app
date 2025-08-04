package com.example.weatherapp.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.weatherapp.WeatherApplication
import com.example.weatherapp.models.WeatherResponse
import kotlinx.coroutines.launch

/**
 * ViewModel providing weather data to the UI. It wraps calls to the
 * [WeatherRepository] and exposes LiveData for the current weather
 * response, loading state and any error messages. The repository and
 * preferences are obtained from the [WeatherApplication] instance.
 */
class WeatherViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as WeatherApplication).repository
    private val userPrefs = (application as WeatherApplication).userPreferences

    val weather = MutableLiveData<WeatherResponse?>()
    val loading = MutableLiveData<Boolean>()
    val error = MutableLiveData<String?>()

    /**
     * Fetches weather data for the supplied coordinates. Results are posted
     * to [weather]. Any thrown exception will update [error]. Loading state
     * is toggled appropriately.
     */
    fun loadWeather(lat: Double, lon: Double) {
        viewModelScope.launch {
            loading.value = true
            try {
                val units = userPrefs.getUnits()
                val response = repository.getWeather(lat, lon, units)
                // Persist the location for background refreshes
                userPrefs.setLastLocation(lat, lon)
                weather.value = response
                error.value = null
            } catch (e: Exception) {
                error.value = e.message
            } finally {
                loading.value = false
            }
        }
    }
}