package com.example.weatherapp.models

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * Data models for the Open‑Meteo geocoding API. When searching for a
 * location (city or postal code), the API returns a list of results. Each
 * result contains basic metadata about the matching place. For our
 * purposes we only care about the latitude and longitude but other
 * properties are included should you wish to display more details in
 * future versions of the app.
 */

@JsonClass(generateAdapter = true)
data class GeocodingResponse(
    val results: List<GeocodingResult>?
)

@JsonClass(generateAdapter = true)
data class GeocodingResult(
    val id: Int?,
    val name: String?,
    val latitude: Double?,
    val longitude: Double?,
    val elevation: Double?,
    @Json(name = "feature_code") val featureCode: String?,
    @Json(name = "country_code") val countryCode: String?,
    val country: String?,
    val admin1: String?,
    val timezone: String?
)