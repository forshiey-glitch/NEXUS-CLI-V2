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
        "midnight" to ThemeConfig("midnight", Color.rgb(16, 19, 28), Color.rgb(25, 30, 43), Color.rgb(35, 41, 57), Color.rgb(135, 152, 201), Color.rgb(229, 233, 242), Color.rgb(165, 174, 193), Color.rgb(205, 105, 115), false),
        "graphite" to ThemeConfig("graphite", Color.rgb(20, 22, 27), Color.rgb(30, 33, 40), Color.rgb(42, 46, 55), Color.rgb(176, 181, 190), Color.rgb(235, 237, 241), Color.rgb(169, 175, 185), Color.rgb(205, 105, 115), false),
        "ocean" to ThemeConfig("ocean", Color.rgb(14, 23, 32), Color.rgb(22, 35, 47), Color.rgb(31, 47, 61), Color.rgb(120, 169, 162), Color.rgb(230, 238, 240), Color.rgb(164, 184, 190), Color.rgb(205, 105, 115), false),
        "sage" to ThemeConfig("sage", Color.rgb(20, 25, 23), Color.rgb(30, 38, 34), Color.rgb(42, 51, 46), Color.rgb(145, 167, 125), Color.rgb(232, 238, 230), Color.rgb(174, 187, 170), Color.rgb(205, 105, 115), false),
        "plum" to ThemeConfig("plum", Color.rgb(27, 22, 31), Color.rgb(39, 31, 45), Color.rgb(52, 42, 59), Color.rgb(181, 143, 165), Color.rgb(241, 233, 240), Color.rgb(190, 174, 190), Color.rgb(205, 105, 115), false),
        "light" to ThemeConfig("light", Color.rgb(245, 247, 250), Color.rgb(235, 238, 244), Color.rgb(255, 255, 255), Color.rgb(91, 111, 164), Color.rgb(31, 37, 49), Color.rgb(103, 112, 128), Color.rgb(185, 65, 75), true),
        "obsidian" to ThemeConfig("obsidian", Color.rgb(12, 14, 18), Color.rgb(21, 24, 30), Color.rgb(31, 35, 43), Color.rgb(140, 154, 168), Color.rgb(232, 236, 241), Color.rgb(157, 166, 178), Color.rgb(205, 105, 115), false),
        "aurora" to ThemeConfig("aurora", Color.rgb(17, 23, 31), Color.rgb(26, 35, 46), Color.rgb(38, 49, 62), Color.rgb(141, 167, 189), Color.rgb(232, 239, 245), Color.rgb(168, 185, 199), Color.rgb(205, 105, 115), false),
        "ember" to ThemeConfig("ember", Color.rgb(28, 23, 21), Color.rgb(41, 33, 29), Color.rgb(55, 44, 38), Color.rgb(181, 142, 121), Color.rgb(242, 235, 229), Color.rgb(192, 174, 162), Color.rgb(205, 105, 115), false),
        "arctic" to ThemeConfig("arctic", Color.rgb(18, 25, 31), Color.rgb(27, 37, 45), Color.rgb(39, 52, 62), Color.rgb(138, 175, 192), Color.rgb(232, 241, 245), Color.rgb(169, 190, 200), Color.rgb(205, 105, 115), false),
        "dusk" to ThemeConfig("dusk", Color.rgb(25, 23, 32), Color.rgb(37, 34, 47), Color.rgb(51, 46, 63), Color.rgb(166, 154, 191), Color.rgb(239, 236, 246), Color.rgb(188, 180, 204), Color.rgb(205, 105, 115), false),
        // Backward-compatible aliases for previously saved theme names.
        "cyberpunk" to ThemeConfig("cyberpunk", Color.rgb(16, 19, 28), Color.rgb(25, 30, 43), Color.rgb(35, 41, 57), Color.rgb(135, 152, 201), Color.rgb(229, 233, 242), Color.rgb(165, 174, 193), Color.rgb(205, 105, 115), false),
        "debian" to ThemeConfig("debian", Color.rgb(27, 22, 31), Color.rgb(39, 31, 45), Color.rgb(52, 42, 59), Color.rgb(181, 143, 165), Color.rgb(241, 233, 240), Color.rgb(190, 174, 190), Color.rgb(205, 105, 115), false),
        "matrix" to ThemeConfig("matrix", Color.rgb(20, 25, 23), Color.rgb(30, 38, 34), Color.rgb(42, 51, 46), Color.rgb(145, 167, 125), Color.rgb(232, 238, 230), Color.rgb(174, 187, 170), Color.rgb(205, 105, 115), false)
    )

    private val _themeFlow = MutableStateFlow<ThemeConfig>(
        themes["midnight"]!!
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
            .getString(KEY_THEME, "midnight")
            ?: "midnight"

        return themes[name.lowercase()]
            ?: themes.getValue("midnight")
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