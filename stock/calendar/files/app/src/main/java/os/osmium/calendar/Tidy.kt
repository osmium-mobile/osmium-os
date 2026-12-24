/*
 * SPDX-FileCopyrightText: Osmium
 * SPDX-License-Identifier: GPL-3.0-only
 */
package os.osmium.calendar

import android.accounts.Account
import android.content.ContentResolver
import android.content.Context
import android.database.Cursor
import android.database.CursorWrapper
import android.provider.CalendarContract
import android.provider.CalendarContract.Instances
import android.text.format.DateUtils
import com.android.calendar.Utils
import com.android.calendar.settings.GeneralPreferences
import com.android.calendar.settings.ViewDetailsPreferences
import com.android.calendar.calendarcommon2.Time
import ws.xsoh.etar.R

/** Keeps the calendar free of repeats, old reminders and names meant for machines. */
object Tidy {
    const val KEY_ONCE = "osmium_once"
    private const val KEY_TIDIED = "osmium_tidied"

    @JvmStatic fun showsOnce(c: Context): Boolean =
        GeneralPreferences.getSharedPreferences(c).getBoolean(KEY_ONCE, true)

    /** The same for two events that a person would call one: same name, same start, same end. */
    @JvmStatic fun key(title: String?, begin: Long, end: Long, allDay: Boolean): String =
        "$begin $end $allDay ${title.orEmpty().trim().lowercase()}"

    /**
     * Hides an event that another calendar already shows, such as a holiday that comes with two accounts.
     * Two equal events in one calendar both stay: somebody put them there.
     */
    @JvmStatic fun once(c: Context, all: Cursor?): Cursor? {
        if (all == null || all.count < 2 || !showsOnce(c)) return all
        val title = all.getColumnIndex(Instances.TITLE)
        val begin = all.getColumnIndex(Instances.BEGIN)
        val end = all.getColumnIndex(Instances.END)
        val allDay = all.getColumnIndex(Instances.ALL_DAY)
        val calendar = all.getColumnIndex(Instances.CALENDAR_ID)
        if (minOf(title, begin, end, allDay, calendar) < 0) return all

        val shownBy = HashMap<String, Long>()
        val rows = ArrayList<Int>(all.count)
        all.moveToPosition(-1)
        while (all.moveToNext()) {
            val name = all.getString(title)
            val from = all.getLong(calendar)
            // Events without a name are not known to be the same.
            if (name.isNullOrBlank() || shownBy.getOrPut(
                    key(name, all.getLong(begin), all.getLong(end), all.getInt(allDay) != 0)) { from } == from) {
                rows.add(all.position)
            }
        }
        all.moveToPosition(-1)
        return if (rows.size == all.count) all else Some(all, rows.toIntArray())
    }

    /** A cursor with only some of its rows. */
    private class Some(all: Cursor, private val rows: IntArray) : CursorWrapper(all) {
        private var at = -1

        override fun getCount() = rows.size
        override fun getPosition() = at
        override fun moveToPosition(position: Int): Boolean {
            at = position.coerceIn(-1, rows.size)
            return at in rows.indices && super.moveToPosition(rows[at])
        }
        override fun move(offset: Int) = moveToPosition(at + offset)
        override fun moveToFirst() = moveToPosition(0)
        override fun moveToLast() = moveToPosition(rows.size - 1)
        override fun moveToNext() = moveToPosition(at + 1)
        override fun moveToPrevious() = moveToPosition(at - 1)
        override fun isFirst() = at == 0 && rows.isNotEmpty()
        override fun isLast() = at == rows.size - 1 && rows.isNotEmpty()
        override fun isBeforeFirst() = at < 0
        override fun isAfterLast() = at >= rows.size
    }

    /**
     * When a reminder has nothing more to say: the event is over. A reminder that rang (or was snoozed) near
     * or after the end stays for an hour, or it would vanish before it is read.
     */
    @JvmStatic fun reminderEnds(end: Long, alarm: Long, allDay: Boolean): Long {
        val over = if (allDay) Utils.convertAlldayUtcToLocal(Time(), end, Utils.getCurrentTimezone()) else end
        return maxOf(over, alarm + DateUtils.HOUR_IN_MILLIS)
    }

    /** Some phones name their own calendar for machines, not for people. */
    @JvmStatic fun name(c: Context, name: String?): String? = when (name) {
        "calendar_displayname_local" -> c.getString(R.string.osmium_phone_calendar)
        "account_name_local" -> c.getString(R.string.osmium_on_this_phone)
        else -> name
    }

    /** One line on whether an account keeps itself up to date, or null when it never leaves the phone. */
    @JvmStatic fun sync(c: Context, name: String, type: String): String? {
        if (type == CalendarContract.ACCOUNT_TYPE_LOCAL) return null
        val account = Account(name, type)
        val id = when {
            ContentResolver.getIsSyncable(account, CalendarContract.AUTHORITY) <= 0 -> R.string.osmium_sync_none
            !ContentResolver.getMasterSyncAutomatically() -> R.string.osmium_sync_phone_off
            !ContentResolver.getSyncAutomatically(account, CalendarContract.AUTHORITY) -> R.string.osmium_sync_off
            else -> R.string.osmium_sync_on
        }
        return c.getString(id)
    }

    /**
     * When a new event should start. In the day and week screens it is the hour that was picked. The other
     * screens know only a date: the next full hour, today, or the date shown when that is still to come.
     */
    @JvmStatic fun newEvent(shown: Long, dateOnly: Boolean, zone: String): Long {
        val t = Time(zone)
        t.set(shown)
        val now = Time(zone)
        now.set(System.currentTimeMillis())
        if (dateOnly) {
            if (shown < now.toMillis() || (t.year == now.year && t.month == now.month)) t.set(now)
            t.hour = now.hour + 1
            t.minute = 0
        } else if (t.minute > 30) {
            t.hour = t.hour + 1
            t.minute = 0
        } else if (t.minute > 0) {
            t.minute = 30
        }
        t.second = 0
        return t.normalize()
    }

    /** Version 1.0 let one event take seven lines of a day. Changes that only where nobody chose it. */
    @JvmStatic fun settle(c: Context) {
        val p = GeneralPreferences.getSharedPreferences(c)
        if (p.getBoolean(KEY_TIDIED, false)) return
        val e = p.edit().putBoolean(KEY_TIDIED, true)
        for (k in listOf(ViewDetailsPreferences.KEY_MAX_NUMBER_OF_LINES_V_PREF,
                ViewDetailsPreferences.KEY_MAX_NUMBER_OF_LINES_H_PREF)) {
            if (p.getString(k, null) == "7") e.putString(k, "2")
        }
        e.apply()
    }
}
