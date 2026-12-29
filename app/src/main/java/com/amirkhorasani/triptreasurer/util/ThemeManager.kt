package com.amirkhorasani.triptreasurer.util

import android.content.Context
import android.graphics.drawable.GradientDrawable
import androidx.annotation.ColorInt
import androidx.annotation.StringRes
import androidx.annotation.StyleRes
import com.amirkhorasani.triptreasurer.R
import com.amirkhorasani.triptreasurer.data.TripRepository

enum class ThemePalette(
    val id: String,
    @StyleRes val themeRes: Int,
    @ColorInt val primary: Int,
    @ColorInt val accent: Int,
    @ColorInt val dark: Int,
    @ColorInt val soft: Int,
    @StringRes val labelRes: Int
) {
    TEAL("teal", R.style.Theme_TripTreasurer_Teal, 0xFF0F766E.toInt(), 0xFF14B8A6.toInt(), 0xFF115E59.toInt(), 0xFFCCFBF1.toInt(), R.string.color_teal),
    OCEAN("ocean", R.style.Theme_TripTreasurer_Ocean, 0xFF1D4ED8.toInt(), 0xFF3B82F6.toInt(), 0xFF1E40AF.toInt(), 0xFFDBEAFE.toInt(), R.string.color_ocean),
    VIOLET("violet", R.style.Theme_TripTreasurer_Violet, 0xFF6D28D9.toInt(), 0xFF8B5CF6.toInt(), 0xFF5B21B6.toInt(), 0xFFEDE9FE.toInt(), R.string.color_violet),
    CORAL("coral", R.style.Theme_TripTreasurer_Coral, 0xFFC2410C.toInt(), 0xFFF97316.toInt(), 0xFF9A3412.toInt(), 0xFFFFEDD5.toInt(), R.string.color_coral),
    ROSE("rose", R.style.Theme_TripTreasurer_Rose, 0xFFBE123C.toInt(), 0xFFF43F5E.toInt(), 0xFF9F1239.toInt(), 0xFFFFE4E6.toInt(), R.string.color_rose),
    SLATE("slate", R.style.Theme_TripTreasurer_Slate, 0xFF334155.toInt(), 0xFF64748B.toInt(), 0xFF1E293B.toInt(), 0xFFE2E8F0.toInt(), R.string.color_slate);

    companion object {
        fun fromId(id: String?): ThemePalette = values().firstOrNull { it.id == id } ?: TEAL
    }
}

object ThemeManager {
    private const val KEY_PALETTE = "theme_palette"

    fun selected(context: Context): ThemePalette {
        val prefs = context.getSharedPreferences(TripRepository.PREFS_NAME, Context.MODE_PRIVATE)
        return ThemePalette.fromId(prefs.getString(KEY_PALETTE, ThemePalette.TEAL.id))
    }

    /** Call before super.onCreate() so the whole activity uses the selected palette theme. */
    fun applyTheme(context: Context): ThemePalette {
        val p = selected(context)
        context.setTheme(p.themeRes)
        return p
    }

    fun setPalette(context: Context, palette: ThemePalette) {
        context.getSharedPreferences(TripRepository.PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_PALETTE, palette.id).apply()
    }
}

object Ui {
    fun dp(ctx: Context, value: Float): Float = value * ctx.resources.displayMetrics.density

    fun heroBackground(ctx: Context): GradientDrawable {
        val p = ThemeManager.selected(ctx)
        val g = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(p.primary, p.accent))
        g.cornerRadius = dp(ctx, 20f)
        return g
    }

    fun pillBackground(ctx: Context, color: Int): GradientDrawable {
        val g = GradientDrawable()
        g.shape = GradientDrawable.RECTANGLE
        g.cornerRadius = dp(ctx, 50f)
        g.setColor(color)
        return g
    }
}
