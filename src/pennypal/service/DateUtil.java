package pennypal.service;

/**
 * Small date helpers using the ISO yyyy-MM-dd format stored in text files.
 * Implemented manually (no date libraries needed) with simple parsing.
 */
public class DateUtil {

    /** Parses "yyyy-MM-dd" into day number (days since a fixed epoch). Returns -999999999 on bad input. */
    public static long toDayNumber(String date) {
        if (date == null || date.length() != 10 || date.charAt(4) != '-' || date.charAt(7) != '-') {
            return -999999999L;
        }
        try {
            int year = Integer.parseInt(date.substring(0, 4));
            int month = Integer.parseInt(date.substring(5, 7));
            int day = Integer.parseInt(date.substring(8, 10));
            if (month < 1 || month > 12 || day < 1 || day > 31) {
                return -999999999L;
            }
            return year * 372L + (month - 1) * 31L + (day - 1);
        } catch (NumberFormatException e) {
            return -999999999L;
        }
    }

    /** Returns negative when a is before b, 0 when equal, positive when a is after b. */
    public static int compareDates(String a, String b) {
        long da = toDayNumber(a);
        long db = toDayNumber(b);
        if (da < db) {
            return -1;
        }
        if (da > db) {
            return 1;
        }
        return 0;
    }

    /** Returns date shifted by n days (approximate calendar math good enough for due dates). */
    public static String addDays(String date, int n) {
        long d = toDayNumber(date);
        if (d == -999999999L) {
            return date;
        }
        long total = d + n;
        long year = total / 372L;
        long rem = total % 372L;
        long month = rem / 31L + 1;
        long day = rem % 31L + 1;
        return String.format("%04d-%02d-%02d", year, month, day);
    }

    public static String today() {
        java.time.LocalDate ld = java.time.LocalDate.now();
        return String.format("%04d-%02d-%02d", ld.getYear(), ld.getMonthValue(), ld.getDayOfMonth());
    }
}
