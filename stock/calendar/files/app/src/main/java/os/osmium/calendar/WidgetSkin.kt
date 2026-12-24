/*
 * SPDX-FileCopyrightText: Osmium
 * SPDX-License-Identifier: GPL-3.0-only
 */
package os.osmium.calendar

import android.content.Context
import android.content.res.ColorStateList
import android.os.Build
import android.widget.RemoteViews
import ws.xsoh.etar.R

/** The home screen draws a widget with the app's plain resources, so the theme's colours are sent as numbers. */
object WidgetSkin {
    @JvmStatic fun header(c: Context, v: RemoteViews, title: Int, below: Int, settings: Int) {
        val s = Osmium.skin(c)
        v.setTextColor(below, s.mute)
        v.setTextColor(title, s.fg)
        v.setInt(settings, "setColorFilter", s.mute)
        // Before Android 12 a widget's shape cannot be coloured from here: it stays grey, with a white plus.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            v.setColorStateList(R.id.iv_add, "setBackgroundTintList", ColorStateList.valueOf(s.accent))
            v.setInt(R.id.iv_add, "setColorFilter", s.onAccent)
        } else v.setInt(R.id.iv_add, "setColorFilter", Skin.WHITE)
    }

    /** Today's date: on a round spot in the accent, or only in the accent before Android 12. */
    @JvmStatic fun today(c: Context, v: RemoteViews, day: Int) {
        val s = Osmium.skin(c)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            v.setInt(day, "setBackgroundResource", R.drawable.month_widget_today_circle)
            v.setColorStateList(day, "setBackgroundTintList", ColorStateList.valueOf(s.accent))
            v.setTextColor(day, s.onAccent)
        } else {
            v.setInt(day, "setBackgroundResource", 0)
            v.setTextColor(day, if (s.accent == s.fg) s.second else s.accent)
        }
    }
}
