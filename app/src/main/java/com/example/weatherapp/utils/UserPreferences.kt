package com.example.weatherapp.utils

import android.content.Context
import android.content.SharedPreferences

/**
 * Wrapper around SharedPreferences for storing user-adjustable settings such as
 * preferred units, whether to use the device's current location or a manual
 * ZIP code, and whether notifications should be shown. Default values are
 * provided for each preference.
 */
class UserPreferences(context: Context) {
    // Use a named SharedPreferences file instead of PreferenceManager, which requires
    // the androidx.preference dependency. This avoids adding an additional library.
    private val prefs: SharedPreferences = context.getSharedPreferences("user_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_USE_DEVICE_LOCATION = "use_device_location"
        private const val KEY_MANUAL_ZIP = "manual_zip"
        private const val KEY_UNITS = "units"
        private const val KEY_NOTIFICATIONS_ENABLED = "notifications_enabled"
        private const val KEY_LAST_LAT = "last_lat"
        private const val KEY_LAST_LON = "last_lon"
    }

    fun setUseDeviceLocation(use: Boolean) {
        prefs.edit().putBoolean(KEY_USE_DEVICE_LOCATION, use).apply()
    }

    fun isUseDeviceLocation(): Boolean = prefs.getBoolean(KEY_USE_DEVICE_LOCATION, true)

    fun setManualZip(zip: String?) {
        prefs.edit().putString(KEY_MANUAL_ZIP, zip).apply()
    }

    fun getManualZip(): String? = prefs.getString(KEY_MANUAL_ZIP, null)

    /**
     * Stores units preference (either "metric" or "imperial").
     */
    fun setUnits(units: String) {
        prefs.edit().putString(KEY_UNITS, units).apply()
    }

    fun getUnits(): String = prefs.getString(KEY_UNITS, "metric") ?: "metric"

    fun setNotificationsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NOTIFICATIONS_ENABLED, enabled).apply()
    }

    fun isNotificationsEnabled(): Boolean = prefs.getBoolean(KEY_NOTIFICATIONS_ENABLED, true)

    /**
     * Stores the last known latitude and longitude. These values are updated
     * whenever the app successfully fetches the device's location and can be
     * used by background workers that cannot access location directly.
     */
    fun setLastLocation(lat: Double, lon: Double) {
        prefs.edit().putString(KEY_LAST_LAT, lat.toString()).putString(KEY_LAST_LON, lon.toString()).apply()
    }

    fun getLastLatitude(): Double? = prefs.getString(KEY_LAST_LAT, null)?.toDoubleOrNull()

    fun getLastLongitude(): Double? = prefs.getString(KEY_LAST_LON, null)?.toDoubleOrNull()
}