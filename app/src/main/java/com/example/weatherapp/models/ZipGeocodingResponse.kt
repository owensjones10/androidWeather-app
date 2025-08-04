package com.example.weatherapp.models

import com.squareup.moshi.JsonClass

/**
 * Response from OpenWeatherMap geocoding endpoint when resolving a ZIP code.
 * Fields are optional because the API may omit them for invalid requests. Only
 * latitude and longitude are strictly required to query the weather endpoint.
 */
@JsonClass(generateAdapter = true)
data class ZipGeocodingResponse(
    val zip: String?,
    val name: String?,
    val lat: Double?,
    val lon: Double?,
    val country: String?
)