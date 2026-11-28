package tindatrack.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Shared date formats used across the app. */
public final class DateUtil {

    public static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    public static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    public static final DateTimeFormatter LONG_DATE = DateTimeFormatter.ofPattern("MMMM d, yyyy");
    public static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMMM yyyy");
    public static final DateTimeFormatter RECEIPT = DateTimeFormatter.ofPattern("MMM dd, yyyy hh:mm a");

    private DateUtil() {
    }

    public static String format(LocalDateTime time) {
        return time == null ? "-" : time.format(DATE_TIME);
    }
}
