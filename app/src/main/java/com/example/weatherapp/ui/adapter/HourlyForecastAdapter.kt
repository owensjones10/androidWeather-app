package com.example.weatherapp.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.weatherapp.databinding.ItemHourlyForecastBinding
import com.example.weatherapp.models.HourlyWeather
import com.example.weatherapp.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Adapter used by [CurrentWeatherFragment] to display a horizontally scrolling
 * list of upcoming hourly forecasts. Each item shows the hour, weather
 * condition icon and the expected temperature.
 */
class HourlyForecastAdapter : RecyclerView.Adapter<HourlyForecastAdapter.HourlyViewHolder>() {

    private var items: List<HourlyWeather> = emptyList()

    fun submitList(list: List<HourlyWeather>) {
        items = list
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HourlyViewHolder {
        val binding = ItemHourlyForecastBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return HourlyViewHolder(binding)
    }

    override fun onBindViewHolder(holder: HourlyViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class HourlyViewHolder(private val binding: ItemHourlyForecastBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: HourlyWeather) {
            // Format time to device locale (e.g. "3PM")
            val date = Date(item.dt * 1000)
            val formatter = SimpleDateFormat("ha", Locale.getDefault())
            binding.textHour.text = formatter.format(date)

            // Temperature rounded to nearest whole number
            val temp = item.temp.toInt()
            binding.textTemp.text = "$temp°"

            // Determine icon based on weather code
            val iconCode = item.weather?.firstOrNull()?.icon
            val iconRes = getIconRes(iconCode)
            binding.imageIcon.setImageResource(iconRes)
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
}