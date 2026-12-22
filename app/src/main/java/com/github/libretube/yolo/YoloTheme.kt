package com.github.libretube.yolo

import android.app.Activity
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ScrollView
import androidx.core.graphics.ColorUtils
import androidx.core.view.allViews
import androidx.core.view.isGone
import androidx.core.view.updatePadding
import androidx.core.widget.NestedScrollView
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.navigation.fragment.NavHostFragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.github.libretube.R
import com.github.libretube.constants.PreferenceKeys
import com.github.libretube.extensions.dpToPx
import com.github.libretube.helpers.PreferenceHelper
import com.github.libretube.helpers.ThemeHelper
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.color.DynamicColors
import com.google.android.material.color.DynamicColorsOptions
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.navigation.NavigationBarView

/** Look and feel of the app: palette, corners, density and the floating navigation bar. */
object YoloTheme {
    const val ACCENT_YOLO = "yolo"
    const val ACCENT_CUSTOM = "custom"

    /** Accents that get a full tonal palette generated from a single color, if supported */
    private val seeds = mapOf(
        "red" to 0xFFD8443C,
        "blue" to 0xFF2F6FE0,
        "yellow" to 0xFFE0A800,
        "green" to 0xFF3C9A4E,
        "purple" to 0xFFB03FC0,
        "violet" to 0xFF714AAA
    ).mapValues { it.value.toInt() }

    fun seedFor(accent: String) = if (accent == ACCENT_CUSTOM) YoloPrefs.seedColor else seeds[accent]

    fun applySeed(activity: Activity, seed: Int) = DynamicColors.applyToActivityIfAvailable(
        activity,
        DynamicColorsOptions.Builder().setContentBasedSource(seed).build()
    )

    /** Changes whenever activities have to be recreated to apply the current settings */
    fun signature() = listOf(
        PreferenceHelper.getString(PreferenceKeys.ACCENT_COLOR, ACCENT_YOLO),
        PreferenceHelper.getBoolean(PreferenceKeys.PURE_THEME, false),
        YoloPrefs.seedColor, YoloPrefs.corners, YoloPrefs.density, YoloPrefs.cards,
        YoloPrefs.floatingNav, YoloPrefs.navLabels
    )

    fun applyOverlays(activity: Activity) = with(activity.theme) {
        applyStyle(
            when (YoloPrefs.corners) {
                "sharp" -> R.style.Yolo_Corners_Sharp
                "soft" -> R.style.Yolo_Corners_Soft
                "max" -> R.style.Yolo_Corners_Max
                else -> R.style.Yolo_Corners_Round
            }, true
        )
        applyStyle(
            when (YoloPrefs.density) {
                "normal" -> R.style.Yolo_Density_Normal
                "roomy" -> R.style.Yolo_Density_Roomy
                else -> R.style.Yolo_Density_Compact
            }, true
        )
        if (!YoloPrefs.cards) applyStyle(R.style.Yolo_NoCards, true)
    }

    /**
     * Draw the navigation bar as a pill that floats above the content. The view itself still
     * covers the full width and the system bar, so that all the player transitions keep working.
     */
    fun styleNavBar(nav: BottomNavigationView, systemBarBottom: Int) {
        nav.labelVisibilityMode = if (YoloPrefs.navLabels) {
            NavigationBarView.LABEL_VISIBILITY_LABELED
        } else {
            NavigationBarView.LABEL_VISIBILITY_UNLABELED
        }

        if (!YoloPrefs.floatingNav) {
            nav.updatePadding(bottom = systemBarBottom)
            return
        }

        val side = 12f.dpToPx()
        val top = 8f.dpToPx()
        val bottom = systemBarBottom + 8f.dpToPx()

        val background = ThemeHelper.getThemeColor(nav.context, android.R.attr.colorBackground)
        val fade = GradientDrawable(
            GradientDrawable.Orientation.BOTTOM_TOP,
            intArrayOf(
                background,
                ColorUtils.setAlphaComponent(background, 0xD0),
                ColorUtils.setAlphaComponent(background, 0)
            )
        )
        val pill = GradientDrawable().apply {
            cornerRadius = 36f.dpToPx().toFloat()
            setColor(
                ThemeHelper.getThemeColor(
                    nav.context,
                    com.google.android.material.R.attr.colorSurfaceContainerHigh
                )
            )
        }
        nav.elevation = 0f
        nav.background = LayerDrawable(arrayOf(fade, InsetDrawable(pill, side, top, side, bottom)))
        nav.setPadding(side, top, side, bottom)
    }

    /**
     * Keeps the last items of all lists and the floating buttons reachable above the floating
     * navigation bar and the mini player.
     */
    class NavBarSpacer(private val nav: View) : FragmentManager.FragmentLifecycleCallbacks() {
        /** Views with the bottom padding or margin they have on their own */
        private val views = mutableMapOf<View, Int>()

        var isMiniPlayerVisible = false
            set(value) {
                field = value
                updateAll()
            }

        init {
            nav.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> nav.post(::updateAll) }
        }

        override fun onFragmentViewCreated(
            fm: FragmentManager,
            f: Fragment,
            v: View,
            savedInstanceState: Bundle?
        ) {
            // dialogs and the player aren't covered by the navigation bar
            if (f is DialogFragment || fm.findFragmentById(R.id.container) === f) return
            if (generateSequence(f.parentFragment) { it.parentFragment }.none { it is NavHostFragment }) return

            v.allViews
                .filter { it is FloatingActionButton || isOuterScrollView(it, v) }
                .forEach {
                    if (it in views) return@forEach
                    views[it] = if (it is FloatingActionButton) 0 else it.paddingBottom
                    update(it)
                }
            v.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
                override fun onViewAttachedToWindow(view: View) = Unit
                override fun onViewDetachedFromWindow(view: View) {
                    views.keys.removeAll { it === v || it.isDescendantOf(v) }
                }
            })
        }

        private fun updateAll() = views.keys.toList().forEach(::update)

        private fun update(view: View) {
            val navHeight = if (nav.isGone) 0 else nav.height
            val space = navHeight + if (isMiniPlayerVisible) MINI_PLAYER_HEIGHT.dpToPx() else 0
            if (view is FloatingActionButton) {
                view.translationY = -space.toFloat()
                return
            }
            (view as? ViewGroup)?.clipToPadding = false
            view.updatePadding(bottom = views.getValue(view) + space)
        }

        private fun View.isDescendantOf(other: View) =
            generateSequence(parent) { it.parent }.any { it === other }

        private fun isScrollView(view: View) = when (view) {
            is RecyclerView -> view.parent !is ViewPager2 &&
                (view.layoutManager as? LinearLayoutManager)?.orientation != RecyclerView.HORIZONTAL

            else -> view is ScrollView || view is NestedScrollView
        }

        private fun isOuterScrollView(view: View, root: View): Boolean {
            if (!isScrollView(view)) return false
            if (view === root) return true
            return generateSequence(view.parent) { it.parent.takeIf { _ -> it !== root } }
                .none { it is View && isScrollView(it) }
        }

        private companion object {
            const val MINI_PLAYER_HEIGHT = 64f
        }
    }
}
