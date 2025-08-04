package com.example.weatherapp.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.weatherapp.WeatherApplication
import com.example.weatherapp.databinding.FragmentCurrentWeatherBinding
import com.example.weatherapp.ui.adapter.HourlyForecastAdapter
import com.example.weatherapp.utils.UserPreferences
import com.example.weatherapp.R
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.launch

/**
 * Fragment responsible for displaying the current weather and the hourly
 * forecast. It requests the user's location if device location is enabled,
 * otherwise it uses the manually configured ZIP code to fetch coordinates.
 */
class CurrentWeatherFragment : Fragment() {

    private var _binding: FragmentCurrentWeatherBinding? = null
    private val binding get() = _binding!!

    // Shared ViewModel scoped to the activity
    private val viewModel: WeatherViewModel by activityViewModels()

    private lateinit var userPrefs: UserPreferences

    private val hourlyAdapter = HourlyForecastAdapter()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCurrentWeatherBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val application = requireActivity().application as WeatherApplication
        userPrefs = application.userPreferences

        // Setup RecyclerView for hourly forecast
        binding.recyclerHourly.apply {
            layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
            adapter = hourlyAdapter
        }

        // Observe weather data and update the UI accordingly
        viewModel.weather.observe(viewLifecycleOwner) { weatherResponse ->
            if (weatherResponse != null) {
                val current = weatherResponse.current
                // Show date/time label
                binding.textDate.text = "Today"
                // Temperature
                val temp = current?.temp?.toInt() ?: 0
                binding.textTemperature.text = "$temp°"
                // Condition description
                binding.textCondition.text = current?.weather?.firstOrNull()?.description?.replaceFirstChar { c -> c.uppercaseChar() } ?: "--"
                // Main icon
                val mainIconCode = current?.weather?.firstOrNull()?.icon
                val mainIconRes = getIconRes(mainIconCode)
                binding.imageMainIcon.setImageResource(mainIconRes)
                // Details: humidity, wind, UV
                val humidity = current?.humidity?.toString() ?: "--"
                binding.textHumidity.text = "$humidity% Hum"
                val wind = current?.wind_speed?.toInt()?.toString() ?: "--"
                binding.textWind.text = "$wind km/h"
                val uv = current?.uvi?.toString() ?: "--"
                binding.textUvIndex.text = "UV $uv"

                // Hourly list (limit to next 12 hours for brevity)
                val hourlyList = weatherResponse.hourly?.take(12) ?: emptyList()
                hourlyAdapter.submitList(hourlyList)
            }
        }

        viewModel.loading.observe(viewLifecycleOwner) { loading ->
            binding.textDate.visibility = if (loading) View.GONE else View.VISIBLE
            // We could show a progress indicator here in a real app
        }

        viewModel.error.observe(viewLifecycleOwner) { error ->
            if (error != null) {
                // In a production app you might show a Snackbar or Toast
                binding.textDate.text = "Error: $error"
            }
        }

        // Kick off initial weather load when fragment becomes visible
        getWeather()
    }

    private fun getWeather() {
        // Determine whether to use device location or manual zip
        if (userPrefs.isUseDeviceLocation()) {
            // Request location permission if needed
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
            ) {
                fetchLastKnownLocation()
            } else {
                // Register for permission result and request
                permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            }
        } else {
            val zip = userPrefs.getManualZip()
            if (zip.isNullOrBlank()) {
                // No zip specified; display error message
                viewModel.error.value = "Please enter a ZIP code in settings"
                return
            }
            // Resolve ZIP code to coordinates
            lifecycleScope.launch {
                val application = requireActivity().application as WeatherApplication
                try {
                    val response = application.repository.getCoordinatesForZip(zip)
                    val first = response.results?.firstOrNull()
                    val lat = first?.latitude
                    val lon = first?.longitude
                    if (lat != null && lon != null) {
                        viewModel.loadWeather(lat, lon)
                    } else {
                        viewModel.error.value = "Unable to resolve ZIP code"
                    }
                } catch (e: Exception) {
                    viewModel.error.value = e.message
                }
            }
        }
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted: Boolean ->
        if (granted) {
            fetchLastKnownLocation()
        } else {
            viewModel.error.value = "Location permission denied"
        }
    }

    private fun fetchLastKnownLocation() {
        val fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireContext())
        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                viewModel.loadWeather(location.latitude, location.longitude)
            } else {
                // If lastLocation is null, request a single current location update
                fusedLocationClient.getCurrentLocation(
                    com.google.android.gms.location.Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                    /* cancellationToken= */ null
                ).addOnSuccessListener { currentLocation ->
                    if (currentLocation != null) {
                        viewModel.loadWeather(currentLocation.latitude, currentLocation.longitude)
                    } else {
                        viewModel.error.value = "Could not obtain current location"
                    }
                }.addOnFailureListener { exception ->
                    viewModel.error.value = exception.message
                }
            }
        }.addOnFailureListener { exception ->
            viewModel.error.value = exception.message
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun getIconRes(iconCode: String?): Int {
        if (iconCode == null) return R.drawable.ic_cloudy
        val prefix = iconCode.take(2)
        return when (prefix) {
            "01" -> R.drawable.ic_clear_day
            "02", "03", "04" -> R.drawable.ic_cloudy
            "09", "10" -> R.drawable.ic_rain
            "11" -> R.drawable.ic_storm
            "13" -> R.drawable.ic_snow
            "50" -> R.drawable.ic_fog
            else -> R.drawable.ic_cloudy
        }
    }
}