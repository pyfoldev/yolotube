package com.github.libretube.yolo

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.ViewGroup.MarginLayoutParams
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.res.use
import androidx.core.view.isVisible
import androidx.core.view.setPadding
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.preference.Preference
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceGroup
import androidx.preference.PreferenceGroupAdapter
import androidx.preference.PreferenceViewHolder
import com.github.libretube.R
import com.github.libretube.extensions.dpToPx
import com.github.libretube.helpers.ThemeHelper
import com.google.android.material.R as MaterialR

/** Shows the preferences as groups of rounded cards, with the icons on colored tiles. */
@SuppressLint("RestrictedApi")
class YoloPreferenceAdapter(group: PreferenceGroup) : PreferenceGroupAdapter(group) {
    private fun isRow(position: Int) = position in 0 until itemCount &&
        getItem(position).let { it != null && it !is PreferenceCategory && it !is YoloHeaderPreference }

    override fun onBindViewHolder(holder: PreferenceViewHolder, position: Int) {
        super.onBindViewHolder(holder, position)

        when (val preference = getItem(position)) {
            is YoloHeaderPreference -> Unit
            is PreferenceCategory -> styleCategory(holder, preference)
            null -> Unit
            else -> {
                styleRow(holder, isFirst = !isRow(position - 1), isLast = !isRow(position + 1))
                styleIcon(holder, preference)
            }
        }
    }

    private fun styleCategory(holder: PreferenceViewHolder, category: PreferenceCategory) {
        val hasTitle = !category.title.isNullOrEmpty()
        val view = holder.itemView
        view.minimumHeight = 0
        view.updatePadding(
            top = (if (hasTitle) 16f else 5f).dpToPx(),
            bottom = (if (hasTitle) 6f else 5f).dpToPx()
        )
        (holder.findViewById(android.R.id.title) as? TextView)?.isVisible = hasTitle
    }

    private fun styleRow(holder: PreferenceViewHolder, isFirst: Boolean, isLast: Boolean) {
        val view = holder.itemView
        val context = view.context
        val outer = resolveRadius(context)
        val inner = 6f.dpToPx().toFloat()
        val top = if (isFirst) outer else inner
        val bottom = if (isLast) outer else inner

        fun shape(color: Int) = GradientDrawable().apply {
            cornerRadii = floatArrayOf(top, top, top, top, bottom, bottom, bottom, bottom)
            setColor(color)
        }
        view.background = RippleDrawable(
            ColorStateList.valueOf(
                ThemeHelper.getThemeColor(context, androidx.appcompat.R.attr.colorControlHighlight)
            ),
            shape(ThemeHelper.getThemeColor(context, R.attr.yoloCardColor)),
            shape(Color.BLACK)
        )
        view.updateLayoutParams<MarginLayoutParams> {
            marginStart = 12f.dpToPx()
            marginEnd = 12f.dpToPx()
            topMargin = 1f.dpToPx()
            bottomMargin = 1f.dpToPx()
        }
    }

    private fun resolveRadius(context: Context) =
        context.obtainStyledAttributes(intArrayOf(R.attr.yoloCardRadius)).use {
            it.getDimension(0, 28f.dpToPx().toFloat())
        }

    private fun styleIcon(holder: PreferenceViewHolder, preference: Preference) {
        val icon = holder.findViewById(android.R.id.icon) as? ImageView ?: return
        if (preference.icon == null) return

        val context = icon.context
        icon.setBackgroundResource(R.drawable.yolo_tile)
        icon.imageTintList = ColorStateList.valueOf(
            ThemeHelper.getThemeColor(context, MaterialR.attr.colorOnPrimaryContainer)
        )
        icon.setPadding(9f.dpToPx())
        icon.updateLayoutParams {
            width = 40f.dpToPx()
            height = 40f.dpToPx()
        }
    }
}
