/*
 * SPDX-FileCopyrightText: Osmium
 * SPDX-License-Identifier: GPL-3.0-only
 */
package os.osmium.gallery

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Bundle
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.graphics.ColorUtils
import com.google.android.material.color.ColorResourcesOverride
import os.osmium.ui.Look
import os.osmium.ui.Skin
import java.util.WeakHashMap
import com.google.android.material.R as MaterialR

/** Gives every screen of the stock gallery the colours of Osmium Themes, and its popups the chosen surface. */
object Osmium {
    private val worn = WeakHashMap<Activity, Pair<Skin, Look>>()

    private fun night(s: Skin) = AppCompatDelegate.setDefaultNightMode(
        if (s.light) AppCompatDelegate.MODE_NIGHT_NO else AppCompatDelegate.MODE_NIGHT_YES
    )

    /** Dresses each screen as it opens, and again when the theme was changed meanwhile. */
    fun watch(app: Application) {
        night(Skin.shared(app))
        app.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            /** Must run before the screen reads its first colour. */
            override fun onActivityPreCreated(a: Activity, b: Bundle?) {
                val s = Skin.shared(a)
                worn[a] = s to Look.chosen(a)
                ColorResourcesOverride.getInstance()?.applyIfPossible(a, material(s))
            }

            override fun onActivityResumed(a: Activity) {
                val (skin, look) = worn[a] ?: return
                val now = Skin.shared(a)
                if (now.same(skin) && Look.chosen(a).same(look)) return
                worn.remove(a) // once is enough: changing between light and dark may already make it anew
                night(now)
                a.recreate()
            }

            override fun onActivityCreated(a: Activity, b: Bundle?) {}
            override fun onActivityStarted(a: Activity) {}
            override fun onActivityPaused(a: Activity) {}
            override fun onActivityStopped(a: Activity) {}
            override fun onActivitySaveInstanceState(a: Activity, b: Bundle) {}
            override fun onActivityDestroyed(a: Activity) {}
        })
    }

    fun activity(c: Context): Activity {
        var at = c
        while (at !is Activity) at = (at as ContextWrapper).baseContext
        return at
    }

    /** The body of a popup. */
    fun sheet(c: Context): Drawable {
        val px = c.resources.displayMetrics.density
        return Look.chosen(c).sheet(Skin.shared(c), 28 * px, px)
    }

    /** The body of a popup that rises from the lower edge: its lower corners lie below the screen. It covers the white buttons, so nothing shines through. */
    fun bottomSheet(c: Context): Drawable {
        val s = Skin.shared(c)
        val round = 28 * c.resources.displayMetrics.density
        val back = GradientDrawable().apply {
            setColor(if (Look.chosen(c).surface == Look.OUTLINE) s.bg else s.card)
            cornerRadius = round
        }
        return InsetDrawable(LayerDrawable(arrayOf(back, sheet(c))), 0, 0, 0, -round.toInt())
    }

    private fun material(s: Skin): Map<Int, Int> {
        val on = Skin.on(s.accent)
        val high = Look.mix(s.card, s.fg, .06f)
        return mapOf(
            MaterialR.color.material_personalized_color_primary to s.accent,
            MaterialR.color.material_personalized_color_on_primary to on,
            MaterialR.color.material_personalized_color_primary_inverse to s.accent,
            MaterialR.color.material_personalized_color_primary_container to s.accent,
            MaterialR.color.material_personalized_color_on_primary_container to on,
            MaterialR.color.material_personalized_color_secondary to s.accent,
            MaterialR.color.material_personalized_color_on_secondary to on,
            MaterialR.color.material_personalized_color_secondary_container to high,
            MaterialR.color.material_personalized_color_on_secondary_container to s.fg,
            MaterialR.color.material_personalized_color_tertiary to s.accent,
            MaterialR.color.material_personalized_color_on_tertiary to on,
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
            MaterialR.color.material_personalized_color_control_highlight to ColorUtils.setAlphaComponent(s.fg, 0x28),
        )
    }
}
