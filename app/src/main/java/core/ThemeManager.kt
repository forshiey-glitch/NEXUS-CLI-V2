package com.nexus.cli.core

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.ImageView
import android.widget.TextView
import androidx.core.view.WindowCompat
import androidx.core.widget.ImageViewCompat
import com.nexus.cli.NexusAppearance
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * ThemeManager
 *
 * Pengelola tema global NEXUS-CLI.
 *
 * Menyimpan tema aktif menggunakan SharedPreferences dan menerapkannya
 * pada Activity tanpa melakukan restart aplikasi.
 *
 * Tema yang tersedia:
 * - cyberpunk
 * - debian
 * - matrix
 * - light
 *
 * Catatan:
 * Komponen Compose harus membaca konfigurasi tema yang sama agar
 * perubahan tema berlaku pada seluruh UI, termasuk drawer.
 */
object ThemeManager {

    private const val PREFS_NAME = "nexus_theme_preferences"
    private const val KEY_THEME = "active_theme"
    private const val PREFS_APPEARANCE = "nexus_appearance"
    private const val KEY_ACCENT = "accent_index"
    private const val KEY_GLASS = "glass_enabled"

    data class ThemeConfig(
        val name: String,
        val background: Int,
        val backgroundSecondary: Int,
        val surface: Int,
        val accent: Int,
        val textPrimary: Int,
        val textSecondary: Int,
        val error: Int,
        val isLight: Boolean
    )

    private val themes = mapOf(
        "cyberpunk" to ThemeConfig(
            name = "cyberpunk",
            background = Color.rgb(8, 13, 28),
            backgroundSecondary = Color.rgb(17, 25, 47),
            surface = Color.rgb(25, 36, 61),
            accent = Color.rgb(0, 229, 255),
            textPrimary = Color.rgb(242, 247, 255),
            textSecondary = Color.rgb(155, 174, 202),
            error = Color.rgb(255, 91, 110),
            isLight = false
        ),

        "debian" to ThemeConfig(
            name = "debian",
            background = Color.rgb(29, 15, 29),
            backgroundSecondary = Color.rgb(47, 25, 45),
            surface = Color.rgb(62, 34, 57),
            accent = Color.rgb(215, 10, 83),
            textPrimary = Color.rgb(255, 241, 247),
            textSecondary = Color.rgb(205, 169, 190),
            error = Color.rgb(255, 105, 105),
            isLight = false
        ),

        "matrix" to ThemeConfig(
            name = "matrix",
            background = Color.rgb(2, 12, 6),
            backgroundSecondary = Color.rgb(5, 24, 12),
            surface = Color.rgb(9, 35, 19),
            accent = Color.rgb(0, 230, 118),
            textPrimary = Color.rgb(220, 255, 229),
            textSecondary = Color.rgb(126, 190, 145),
            error = Color.rgb(255, 83, 83),
            isLight = false
        ),

        "light" to ThemeConfig(
            name = "light",
            background = Color.rgb(245, 247, 252),
            backgroundSecondary = Color.rgb(232, 237, 247),
            surface = Color.rgb(255, 255, 255),
            accent = Color.rgb(66, 87, 178),
            textPrimary = Color.rgb(25, 32, 51),
            textSecondary = Color.rgb(101, 112, 133),
            error = Color.rgb(195, 35, 55),
            isLight = true
        )
    )

    private val _themeFlow = MutableStateFlow<ThemeConfig>(
        themes["cyberpunk"]!!
    )
    val themeFlow: StateFlow<ThemeConfig> = _themeFlow.asStateFlow()

    fun initialize(context: Context) {
        _themeFlow.value = getTheme(context)
    }

    fun accentIndex(context: Context): Int {
        return context.applicationContext
            .getSharedPreferences(PREFS_APPEARANCE, Context.MODE_PRIVATE)
            .getInt(KEY_ACCENT, 0)
    }

    fun setAccent(context: Context, index: Int): Boolean {
        context.applicationContext
            .getSharedPreferences(PREFS_APPEARANCE, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_ACCENT, index)
            .apply()
        return true
    }

    fun setGlassEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_APPEARANCE, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_GLASS, enabled)
            .apply()
    }

    private fun preferences(context: Context) =
        context.applicationContext.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

    fun availableThemes(): List<String> {
        return themes.keys.sorted()
    }

    fun getTheme(context: Context): ThemeConfig {
        val name = preferences(context)
            .getString(KEY_THEME, "cyberpunk")
            ?: "cyberpunk"

        return themes[name.lowercase()]
            ?: themes.getValue("cyberpunk")
    }

    fun getTheme(context: Context, name: String): ThemeConfig? {
        return themes[name.lowercase()]
    }

    fun saveTheme(context: Context, name: String): Boolean {
        val config = themes[name.lowercase()] ?: return false

        preferences(context)
            .edit()
            .putString(KEY_THEME, config.name)
            .apply()

        _themeFlow.value = config
        return true
    }

    /**
     * Menyimpan dan menerapkan tema pada Activity aktif.
     */
    fun setTheme(
        context: Context,
        name: String
    ): Boolean {
        if (!saveTheme(context, name)) {
            return false
        }

        if (context is Activity) {
            applyTheme(context)
        }
        return true
    }

    /**
     * Menerapkan tema yang tersimpan.
     *
     * Tidak memanggil recreate() sehingga Activity tidak direstart.
     */
    fun applyTheme(activity: Activity) {
        val config = getTheme(activity)

        activity.runOnUiThread {
            applyWindowTheme(activity.window, config)

            val root = activity.window.decorView
            applyViewTree(root, config)

            root.invalidate()
            root.requestLayout()
        }
    }

    private fun applyWindowTheme(
        window: Window,
        config: ThemeConfig
    ) {
        window.statusBarColor = config.background
        window.navigationBarColor = config.background

        WindowCompat.getInsetsController(
            window,
            window.decorView
        ).apply {
            isAppearanceLightStatusBars = config.isLight
            isAppearanceLightNavigationBars = config.isLight
        }

        window.decorView.setBackgroundColor(config.background)
    }

    private fun applyViewTree(
        root: View,
        config: ThemeConfig
    ) {
        val oldAccentColors = setOf(
            Color.rgb(139, 156, 255),
            Color.rgb(101, 214, 196),
            Color.rgb(255, 184, 107),
            Color.rgb(232, 154, 199),
            Color.rgb(155, 206, 117),
            Color.rgb(139, 216, 199),
            Color.rgb(157, 183, 245)
        )

        val oldPrimaryColors = setOf(
            Color.rgb(241, 244, 250),
            Color.rgb(243, 245, 250),
            Color.rgb(234, 240, 250)
        )

        val oldSecondaryColors = setOf(
            Color.rgb(154, 166, 186),
            Color.rgb(154, 167, 186),
            Color.rgb(154, 166, 186)
        )

        fun visit(view: View) {
            if (view is TextView) {
                val currentColor = view.currentTextColor

                when {
                    currentColor in oldAccentColors -> {
                        view.setTextColor(config.accent)
                    }

                    currentColor in oldPrimaryColors -> {
                        view.setTextColor(config.textPrimary)
                    }

                    currentColor in oldSecondaryColors -> {
                        view.setTextColor(config.textSecondary)
                    }
                }
            }

            if (view is ImageView) {
                val tint = ImageViewCompat.getImageTintList(view)

                if (tint != null && tint.defaultColor in oldAccentColors) {
                    ImageViewCompat.setImageTintList(
                        view,
                        android.content.res.ColorStateList.valueOf(
                            config.accent
                        )
                    )
                }
            }

            val background = view.background?.mutate()

            if (background is GradientDrawable) {
                background.setStroke(
                    dp(view, 1),
                    config.accent
                )
            }

            if (view is ViewGroup) {
                for (index in 0 until view.childCount) {
                    visit(view.getChildAt(index))
                }
            }
        }

        visit(root)
    }

    private fun dp(
        view: View,
        value: Int
    ): Int {
        return (
                value * view.resources.displayMetrics.density
                ).toInt().coerceAtLeast(1)
    }
}