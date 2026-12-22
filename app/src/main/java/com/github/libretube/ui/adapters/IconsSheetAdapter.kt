package com.github.libretube.ui.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.recyclerview.widget.RecyclerView
import com.github.libretube.R
import com.github.libretube.constants.PreferenceKeys
import com.github.libretube.databinding.AppIconItemBinding
import com.github.libretube.helpers.PreferenceHelper
import com.github.libretube.helpers.ThemeHelper
import com.github.libretube.ui.viewholders.IconsSheetViewHolder

class IconsSheetAdapter : RecyclerView.Adapter<IconsSheetViewHolder>() {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): IconsSheetViewHolder {
        val binding = AppIconItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return IconsSheetViewHolder(binding)
    }

    override fun getItemCount() = availableIcons.size

    override fun onBindViewHolder(holder: IconsSheetViewHolder, position: Int) {
        val appIcon = availableIcons[position]
        holder.binding.apply {
            iconIV.setImageResource(appIcon.iconResource)
            iconName.text = root.context.getString(appIcon.nameResource)
            root.setOnClickListener {
                PreferenceHelper.putString(PreferenceKeys.APP_ICON, appIcon.activityAlias)
                ThemeHelper.changeIcon(root.context, appIcon.activityAlias)
            }
        }
    }

    companion object {
        sealed class AppIcon(
            @StringRes val nameResource: Int,
            @DrawableRes val iconResource: Int,
            val activityAlias: String
        ) {
            object Default :
                AppIcon(R.string.yolo_icon_violet, R.mipmap.ic_launcher, "Default")

            object DefaultLight :
                AppIcon(R.string.yolo_icon_light, R.mipmap.ic_launcher_light, "DefaultLight")

            object Legacy : AppIcon(R.string.yolo_icon_blue, R.mipmap.ic_legacy, "IconLegacy")
            object Gradient :
                AppIcon(R.string.yolo_icon_gradient, R.mipmap.ic_gradient, "IconGradient")

            object Fire : AppIcon(R.string.yolo_icon_red, R.mipmap.ic_fire, "IconFire")
            object Torch : AppIcon(R.string.yolo_icon_orange, R.mipmap.ic_torch, "IconTorch")
            object Shaped : AppIcon(R.string.yolo_icon_green, R.mipmap.ic_shaped, "IconShaped")
            object Flame : AppIcon(R.string.yolo_icon_pink, R.mipmap.ic_flame, "IconFlame")
            object Bird : AppIcon(R.string.yolo_icon_black, R.mipmap.ic_bird, "IconBird")
        }

        val availableIcons = listOf(
            AppIcon.Default,
            AppIcon.DefaultLight,
            AppIcon.Legacy,
            AppIcon.Gradient,
            AppIcon.Fire,
            AppIcon.Torch,
            AppIcon.Shaped,
            AppIcon.Flame,
            AppIcon.Bird
        )
    }
}
