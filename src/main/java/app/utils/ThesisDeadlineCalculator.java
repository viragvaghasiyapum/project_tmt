package app.utils;

import java.time.LocalDate;
import java.util.Locale;

/** Calculates the standard thesis deadline for degrees with a defined duration. */
public final class ThesisDeadlineCalculator {

    private ThesisDeadlineCalculator() {
    }

    /**
     * Returns the default end date for a supported degree.
     * Bachelor theses run for four months and Master theses for six months.
     * Unknown or missing degrees deliberately have no automatic deadline.
     */
    public static LocalDate calculate(LocalDate startDate, String degree) {
        if (startDate == null || degree == null || degree.isBlank()) {
            return null;
        }

        return switch (degree.trim().toLowerCase(Locale.ROOT)) {
            case "bachelor" -> startDate.plusMonths(4);
            case "master" -> startDate.plusMonths(6);
            default -> null;
        };
    }
}
