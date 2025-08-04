package com.example.weatherapp.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.weatherapp.databinding.FragmentSettingsBinding
import com.example.weatherapp.WeatherApplication
import com.example.weatherapp.utils.UserPreferences
import com.example.weatherapp.workers.WeatherRefreshWorker
import java.util.concurrent.TimeUnit

/**
 * Fragment allowing the user to adjust settings like location source, units
 * preference and whether notifications are enabled. After changes are saved,
 * WorkManager is configured accordingly.
 */
class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!
    private lateinit var userPrefs: UserPreferences

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val application = requireActivity().application as WeatherApplication
        userPrefs = application.userPreferences

        // Populate UI with current preferences
        binding.switchUseLocation.isChecked = userPrefs.isUseDeviceLocation()
        binding.editZip.setText(userPrefs.getManualZip())
        val units = userPrefs.getUnits()
        binding.radioMetric.isChecked = units == "metric"
        binding.radioImperial.isChecked = units == "imperial"
        binding.switchNotifications.isChecked = userPrefs.isNotificationsEnabled()

        // Enable or disable ZIP field depending on use location switch
        binding.editZip.isEnabled = !binding.switchUseLocation.isChecked
        binding.switchUseLocation.setOnCheckedChangeListener { _, isChecked ->
            binding.editZip.isEnabled = !isChecked
        }

        binding.buttonSave.setOnClickListener {
            savePreferences()
        }
    }

    private fun savePreferences() {
        val useLocation = binding.switchUseLocation.isChecked
        userPrefs.setUseDeviceLocation(useLocation)

        val zip = binding.editZip.text?.toString()?.trim()
        if (!useLocation) {
            if (!zip.isNullOrEmpty()) {
                userPrefs.setManualZip(zip)
            }
        }

        val units = if (binding.radioMetric.isChecked) "metric" else "imperial"
        userPrefs.setUnits(units)

        val notificationsEnabled = binding.switchNotifications.isChecked
        userPrefs.setNotificationsEnabled(notificationsEnabled)

        configureWork(notificationsEnabled)
    }

    /**
     * Schedule or cancel the background worker based on whether
     * notifications are enabled. The worker runs every hour when the device
     * is connected to the internet.
     */
    private fun configureWork(notificationsEnabled: Boolean) {
        val workManager = WorkManager.getInstance(requireContext())
        val workName = "weather_refresh"
        if (notificationsEnabled) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<WeatherRefreshWorker>(1, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()
            workManager.enqueueUniquePeriodicWork(
                workName,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        } else {
            workManager.cancelUniqueWork(workName)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}