package com.example.weatherapp.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.weatherapp.databinding.ItemDailyForecastBinding
import com.example.weatherapp.models.DailyWeather
import com.example.weatherapp.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Adapter used by [DailyForecastFragment] to display a vertical list of daily
 * forecasts. Each row shows the day of week, a weather icon and the high
 * and low temperatures for that day.
 */
class DailyForecastAdapter : RecyclerView.Adapter<DailyForecastAdapter.DailyViewHolder>() {
    private var items: List<DailyWeather> = emptyList()

    fun submitList(list: List<DailyWeather>) {
        items = list
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DailyViewHolder {
        val binding = ItemDailyForecastBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return DailyViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DailyViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class DailyViewHolder(private val binding: ItemDailyForecastBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(item: DailyWeather) {
            // Format day of week, e.g. "Mon"
            val date = Date(item.dt * 1000)
            val dayFormat = SimpleDateFormat("EEE", Locale.getDefault())
            binding.textDay.text = dayFormat.format(date)

            // High and low temperatures
            val high = item.temp.max?.toInt() ?: 0
            val low = item.temp.min?.toInt() ?: 0
            binding.textTempHigh.text = "$high°"
            binding.textTempLow.text = "$low°"

            // Icon
            val iconCode = item.weather?.firstOrNull()?.icon
            val resId = getIconRes(iconCode)
            binding.imageIcon.setImageResource(resId)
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