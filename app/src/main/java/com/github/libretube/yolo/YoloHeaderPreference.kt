package com.github.libretube.yolo

import android.content.Context
import android.util.AttributeSet
import android.widget.TextView
import androidx.preference.Preference
import androidx.preference.PreferenceViewHolder
import com.github.libretube.BuildConfig
import com.github.libretube.R

/** Top of the settings: icon, version and the local statistics. */
class YoloHeaderPreference(context: Context, attrs: AttributeSet?) : Preference(context, attrs) {
    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)

        holder.setText(android.R.id.title, context.getString(R.string.app_name))
        holder.setText(
            android.R.id.summary,
            context.getString(R.string.yolo_tagline, BuildConfig.VERSION_NAME)
        )
        holder.setText(R.id.stat_saved, formatDuration(YoloStats.savedMs))
        holder.setText(R.id.stat_watched, formatDuration(YoloStats.watchedMs))
    }

    private fun PreferenceViewHolder.setText(id: Int, text: String) {
        val view = findViewById(id) as TextView
        view.text = text
        view.visibility = TextView.VISIBLE
    }

    private fun formatDuration(ms: Long): String {
        val minutes = ms / 60_000
        return if (minutes < 60) {
            context.getString(R.string.yolo_minutes, minutes)
        } else {
            context.getString(R.string.yolo_hours, minutes / 60, minutes % 60)
        }
    }
}
