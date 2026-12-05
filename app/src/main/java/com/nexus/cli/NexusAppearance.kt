package com.nexus.cli

import android.content.Context
import android.graphics.Color

/** Accent presets and a user-owned three-color palette for the NEXUS launcher. */
object NexusAppearance {
    const val CUSTOM_ACCENT_INDEX = 8
    private const val PREFS = "nexus_appearance"
    private const val KEY_CUSTOM_PRIMARY = "custom_accent_primary"
    private const val KEY_CUSTOM_SECONDARY = "custom_accent_secondary"
    private const val KEY_CUSTOM_HIGHLIGHT = "custom_accent_highlight"

    val accents: List<Int> = listOf(
        0xFF8798C9.toInt(), // slate indigo
        0xFF78A9A2.toInt(), // muted teal
        0xFFB49A78.toInt(), // warm sand
        0xFFB58FA5.toInt(), // dusty rose
        0xFF91A77D.toInt(), // sage
        0xFF8DA7BD.toInt(), // steel blue
        0xFFA69ABF.toInt(), // soft lavender
        0xFFB0B5BE.toInt()  // silver
    )

    fun customPalette(context: Context): List<Int> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return listOf(
            prefs.getInt(KEY_CUSTOM_PRIMARY, 0xFF8798C9.toInt()),
            prefs.getInt(KEY_CUSTOM_SECONDARY, 0xFF78A9A2.toInt()),
            prefs.getInt(KEY_CUSTOM_HIGHLIGHT, 0xFFB49A78.toInt())
        )
    }

    fun accentFor(context: Context, index: Int): Int =
        if (index == CUSTOM_ACCENT_INDEX) customPalette(context).first()
        else accents.getOrElse(index) { accents.first() }

    /** Save exactly three valid ARGB colors. Returns false for an invalid palette. */
    fun saveCustomPalette(context: Context, colors: List<Int>): Boolean {
        if (colors.size != 3) return false
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt(KEY_CUSTOM_PRIMARY, colors[0])
            .putInt(KEY_CUSTOM_SECONDARY, colors[1])
            .putInt(KEY_CUSTOM_HIGHLIGHT, colors[2])
            .apply()
        return true
    }

    fun parseHexColor(value: String): Int? = runCatching {
        val normalized = value.trim().let { if (it.startsWith("#")) it else "#$it" }
        require(normalized.matches(Regex("#(?:[0-9a-fA-F]{6}|[0-9a-fA-F]{8})")))
        Color.parseColor(normalized)
    }.getOrNull()

    fun toHex(color: Int): String = String.format("#%06X", 0xFFFFFF and color)
}
