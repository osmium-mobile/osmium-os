package os.osmium.home;

import java.text.DateFormatSymbols;
import java.util.Calendar;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The alarm shown under the clock. Other apps also set "alarm clocks" for their own work, such as a calendar redrawing its widget at midnight. */
final class AlarmLine {
    private static final Pattern TIME = Pattern.compile("(\\d{1,2})[:.](\\d{2})");

    private AlarmLine() { }

    /**
     * @param fromClock whether a clock app set the alarm that Android reports
     * @param own       that alarm's time as Home writes it
     * @param at        that alarm's time
     * @param system    what the phone itself calls the next alarm (NEXT_ALARM_FORMATTED), or null
     */
    static String text(boolean fromClock, String own, long at, String system) {
        if (fromClock) return "Alarm " + own;
        // Android gives only the earliest alarm. Some phones (MIUI) still name the clock app's one here; others repeat the wrong one.
        if (system == null || system.trim().isEmpty() || same(system, at)) return "";
        return "Alarm " + system.trim().replace(",", "");
    }

    /** Whether this text, in 12 or 24 hours, names the time of day of that moment. */
    static boolean same(String text, long at) {
        Matcher m = TIME.matcher(text);
        if (!m.find()) return false;
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(at);
        int hour = Integer.parseInt(m.group(1)), h24 = c.get(Calendar.HOUR_OF_DAY);
        if (Integer.parseInt(m.group(2)) != c.get(Calendar.MINUTE)) return false;
        String[] half = DateFormatSymbols.getInstance().getAmPmStrings();
        String low = text.toLowerCase();
        boolean am = low.contains(half[0].toLowerCase()), pm = low.contains(half[1].toLowerCase());
        if (am == pm) return hour == h24;
        return hour % 12 == h24 % 12 && pm == h24 >= 12;
    }
}
