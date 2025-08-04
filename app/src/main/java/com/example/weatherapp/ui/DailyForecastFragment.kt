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
import com.example.weatherapp.databinding.FragmentDailyForecastBinding
import com.example.weatherapp.ui.adapter.DailyForecastAdapter
import com.example.weatherapp.utils.UserPreferences
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.launch

/**
 * Fragment showing the 7-day forecast. It shares the [WeatherViewModel] with
 * other fragments so that weather data does not need to be re-fetched on
 * configuration changes. It will load weather if no data exists yet.
 */
class DailyForecastFragment : Fragment() {

    private var _binding: FragmentDailyForecastBinding? = null
    private val binding get() = _binding!!

    private val viewModel: WeatherViewModel by activityViewModels()
    private lateinit var userPrefs: UserPreferences

    private val dailyAdapter = DailyForecastAdapter()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDailyForecastBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val application = requireActivity().application as WeatherApplication
        userPrefs = application.userPreferences

        binding.recyclerDaily.layoutManager = LinearLayoutManager(context)
        binding.recyclerDaily.adapter = dailyAdapter

        viewModel.weather.observe(viewLifecycleOwner) { weatherResponse ->
            val daily = weatherResponse?.daily ?: emptyList()
            dailyAdapter.submitList(daily)
        }

        viewModel.error.observe(viewLifecycleOwner) { error ->
            if (error != null) {
                binding.textDailyLabel.text = "Error: $error"
            }
        }

        // Load weather if it hasn't been loaded yet
        if (viewModel.weather.value == null) {
            getWeather()
        }
    }

    private fun getWeather() {
        if (userPrefs.isUseDeviceLocation()) {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
            ) {
                fetchLastKnownLocation()
            } else {
                locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            }
        } else {
            val zip = userPrefs.getManualZip()
            if (zip.isNullOrBlank()) {
                viewModel.error.value = "Please enter a ZIP code in settings"
                return
            }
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

    private val locationPermissionLauncher = registerForActivityResult(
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
                fusedLocationClient.getCurrentLocation(
                    com.google.android.gms.location.Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                    null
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
}