/*
 * SPDX-FileCopyrightText: Osmium
 * SPDX-License-Identifier: GPL-3.0-only
 */
package os.osmium.calendar

import android.app.Activity
import android.app.Application
import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.core.content.res.ResourcesCompat
import com.android.calendar.Utils
import com.google.android.material.color.ColorResourcesOverride
import com.google.android.material.R as MaterialR
import ws.xsoh.etar.R

/** The theme chosen in Osmium Themes. The same colours, in the same order, as os.osmium.ui.Skin. */
data class Skin(
    val bg: Int, val card: Int, val fg: Int, val mute: Int, val dim: Int,
    val accent: Int, val second: Int, val light: Boolean
) {
    /** Black or white, whichever reads better on the accent. */
    val onAccent: Int get() = if (contrast(accent, BLACK) >= contrast(accent, WHITE)) BLACK else WHITE

    companion object {
        const val BLACK = 0xFF000000.toInt()
        const val WHITE = 0xFFFFFFFF.toInt()
        val INK = Skin(BLACK, 0xFF171717.toInt(), 0xFFF5F5F5.toInt(), 0xFFA3A3A3.toInt(),
            0xFF3D3D3D.toInt(), 0xFFF5F5F5.toInt(), 0xFFA3A3A3.toInt(), false)

        private fun contrast(a: Int, b: Int): Double {
            val x = androidx.core.graphics.ColorUtils.calculateLuminance(a)
            val y = androidx.core.graphics.ColorUtils.calculateLuminance(b)
            return (maxOf(x, y) + .05) / (minOf(x, y) + .05)
        }
    }
}

/** Gives every screen of the calendar the colours and fonts of Osmium. */
object Osmium {
    private const val TAG = "Osmium"
    private val THEMES = Uri.parse("content://os.osmium.themes.current")

    @Volatile private var now: Skin? = null
    private var overrides: Map<Int, Int>? = null
    private var dots: Typeface? = null

    @JvmStatic fun skin(c: Context): Skin = now ?: refresh(c)

    /** Asks Osmium Themes again. Ink when that app is missing. */
    @JvmStatic @Synchronized fun refresh(c: Context): Skin {
        val s = read(c) ?: Skin.INK
        if (s != now) {
            now = s
            overrides = null
        }
        return s
    }

    private fun read(c: Context): Skin? = try {
        c.contentResolver.query(THEMES, null, null, null, null)?.use { q ->
            if (!q.moveToFirst()) null
            else Skin(q.getInt(1), q.getInt(2), q.getInt(3), q.getInt(4), q.getInt(5),
                q.getInt(6), q.getInt(7), q.getInt(8) == 1)
        }
    } catch (e: RuntimeException) {
        Log.w(TAG, "no theme from Osmium Themes")
        null
    }

    /** The dot font. Only for the heading and the dates of the month. */
    @JvmStatic fun dots(c: Context): Typeface =
        dots ?: (ResourcesCompat.getFont(c, R.font.doto) ?: Typeface.DEFAULT_BOLD).also { dots = it }

    @JvmStatic fun font(c: Context, bold: Boolean): Typeface =
        ResourcesCompat.getFont(c, if (bold) R.font.geist_semibold else R.font.geist_regular) ?: Typeface.DEFAULT

    private fun mix(a: Int, b: Int, t: Float) = androidx.core.graphics.ColorUtils.blendARGB(a, b, t)
    private fun clear(c: Int, much: Int) = androidx.core.graphics.ColorUtils.setAlphaComponent(c, much)

    /** What one of the calendar's own colours becomes, or null to leave it. The name has no _dark or _black. */
    @JvmStatic fun color(s: Skin, name: String): Int? = when (name) {
        "background_color", "bg", "app_bar", "month_bgcolor", "month_other_bgcolor", "month_focus_month_bgcolor",
        "mini_month_bg_color", "mini_month_today_outline_color", "calendar_hour_background",
        "calendar_future_bg_color", "agenda_general_background_color", "agenda_day_bar_background_color",
        "edit_event_color" -> s.bg

        "calendar_date_banner_background", "recurrence_picker_background", "recurrence_picker_background_up",
        "spinner_privacy_popupBackground", "agenda_past_days_bar_background_color",
        "month_selected_week_bgcolor", "chips_dropdown_background_pressed", "event_info_label_background_color",
        "colorSecondaryContainer" -> s.card

        "month_day_number", "month_mini_day_number", "month_event_color", "month_event_extra_color",
        "agenda_item_standard_color", "calendar_visible", "calendar_secondary_visible",
        "calendar_date_banner_text_color", "create_event_date_color", "edit_event_small", "event_info_label_color",
        "event_info_organizer_color", "recurrence_done", "spinner_button_color", "titleTextColor", "fg_dark_primary",
        "fg_black_primary", "month_dna_conflict_time_color" -> s.fg

        "calendar_hour_label", "month_day_names_color", "month_saturday", "month_sunday", "week_saturday",
        "week_sunday", "month_week_num_color", "month_event_other_color", "agenda_item_where_text_color",
        "agenda_day_item_text_color", "calendar_hidden", "calendar_secondary_hidden", "calendar_owner_text_color",
        "calendar_date_range_color", "calendar_view_switch_menu_text_color",
        "calendar_view_switch_menu_text_color_light", "create_event_more_details_color",
        "event_info_body_color", "event_info_description_color", "recurrence_bubble_text_normal",
        "fg_dark_secondary", "fg_black_secondary" -> s.mute

        // Readable, but clearly weaker than the days of this month.
        "month_day_number_other", "month_other_month_day_number", "month_event_extra_other_color",
        "agenda_item_declined_color", "agenda_item_where_declined_text_color",
        "calendar_item_disabled", "done_text_color_disabled" -> mix(s.mute, s.bg, .35f)

        "month_grid_lines", "grid_line", "calendar_grid_line_inner_horizontal_color",
        "calendar_grid_line_inner_vertical_color", "agenda_list_separator_color", "create_event_divider_color",
        "divider_select_calendars", "edit_event_separator", "autocomplete_divider_color" -> mix(s.dim, s.bg, .35f)

        "colorPrimary", "colorPrimaryDark", "colorAccent", "week_today", "calendar_grid_line_highlight_color",
        "month_widget_today_bg", "month_today_bgcolor", "agenda_past_present_separator_color",
        "agenda_selected_background_color", "chip_background", "chips_dropdown_background_activated",
        "chips_dropdown_permission_text", "calendar_grid_area_selected", "osmium_accent" -> s.accent

        "month_today_number", "month_widget_today_text", "agenda_selected_text_color", "new_event_hint_text_color",
        "chips_dropdown_text_activated", "chips_dropdown_text_default", "osmium_on_accent" -> s.onAccent

        "selection", "pressed", "day_event_clicked_background_color", "day_clicked_background_color" -> clear(s.accent, 0x50)
        "day_past_background_color" -> clear(s.fg, 0x0E)
        "today_highlight_color" -> clear(s.accent, 0)
        "staggered_event_shadow_color" -> s.bg
        else -> null
    }

    /** The colours of the Material parts: dialogs, menus, switches, text fields. */
    private fun material(s: Skin): Map<Int, Int> {
        val high = mix(s.card, s.fg, .06f)
        return mapOf(
            MaterialR.color.material_personalized_color_primary to s.accent,
            MaterialR.color.material_personalized_color_on_primary to s.onAccent,
            MaterialR.color.material_personalized_color_primary_inverse to s.accent,
            MaterialR.color.material_personalized_color_primary_container to s.accent,
            MaterialR.color.material_personalized_color_on_primary_container to s.onAccent,
            MaterialR.color.material_personalized_color_secondary to s.accent,
            MaterialR.color.material_personalized_color_on_secondary to s.onAccent,
            MaterialR.color.material_personalized_color_secondary_container to high,
            MaterialR.color.material_personalized_color_on_secondary_container to s.fg,
            MaterialR.color.material_personalized_color_tertiary to s.accent,
            MaterialR.color.material_personalized_color_on_tertiary to s.onAccent,
            MaterialR.color.material_personalized_color_tertiary_container to high,
            MaterialR.color.material_personalized_color_on_tertiary_container to s.fg,
            MaterialR.color.material_personalized_color_background to s.bg,
            MaterialR.color.material_personalized_color_on_background to s.fg,
            MaterialR.color.material_personalized_color_surface to s.bg,
            MaterialR.color.material_personalized_color_on_surface to s.fg,
            MaterialR.color.material_personalized_color_surface_variant to s.card,
            MaterialR.color.material_personalized_color_on_surface_variant to s.mute,
            MaterialR.color.material_personalized_color_surface_inverse to s.fg,
            MaterialR.color.material_personalized_color_on_surface_inverse to s.bg,
            MaterialR.color.material_personalized_color_surface_bright to s.card,
            MaterialR.color.material_personalized_color_surface_dim to s.bg,
            MaterialR.color.material_personalized_color_surface_container to s.card,
            MaterialR.color.material_personalized_color_surface_container_low to s.card,
            MaterialR.color.material_personalized_color_surface_container_high to s.card,
            MaterialR.color.material_personalized_color_surface_container_lowest to s.bg,
            MaterialR.color.material_personalized_color_surface_container_highest to high,
            MaterialR.color.material_personalized_color_outline to s.mute,
            MaterialR.color.material_personalized_color_outline_variant to s.dim,
            MaterialR.color.material_personalized_color_control_activated to s.accent,
            MaterialR.color.material_personalized_color_control_normal to s.mute,
            MaterialR.color.material_personalized_color_control_highlight to clear(s.fg, 0x28),
        )
    }

    /** Every colour resource of the app that the theme changes. */
    private fun map(s: Skin): Map<Int, Int> = overrides ?: HashMap(material(s)).also { all ->
        for (f in R.color::class.java.fields) {
            if (f.name.startsWith("material_") || f.name.startsWith("m3_")) continue
            val c = color(s, f.name.removeSuffix("_dark").removeSuffix("_black")) ?: continue
            all[f.getInt(null)] = c
        }
        overrides = all
    }

    /** Must run before the screen reads its first colour. Android 10 cannot do this and keeps the plain colours. */
    private fun dress(a: Activity) {
        val s = refresh(a)
        ColorResourcesOverride.getInstance()?.applyIfPossible(a, map(s))
        a.window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(s.bg))
        worn[a] = s
    }

    private val worn = java.util.WeakHashMap<Activity, Skin>()

    /** Dresses each screen as it opens, and again when the theme was changed meanwhile. */
    @JvmStatic fun watch(app: Application) = app.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
        override fun onActivityPreCreated(a: Activity, b: Bundle?) = dress(a)
        override fun onActivityResumed(a: Activity) {
            val was = worn[a] ?: return
            if (refresh(a) != was) {
                Utils.sendUpdateWidgetIntent(a)
                a.recreate()
            }
        }
        override fun onActivityCreated(a: Activity, b: Bundle?) {}
        override fun onActivityStarted(a: Activity) {}
        override fun onActivityPaused(a: Activity) {}
        override fun onActivityStopped(a: Activity) {}
        override fun onActivitySaveInstanceState(a: Activity, b: Bundle) {}
        override fun onActivityDestroyed(a: Activity) {}
    })
}
