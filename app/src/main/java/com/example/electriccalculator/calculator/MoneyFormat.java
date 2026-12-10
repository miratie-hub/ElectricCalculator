package com.example.electriccalculator.calculator;

import java.util.Locale;

/** Formats amounts for display, e.g. 30.4 -> "RM 30.40". */
public final class MoneyFormat {

    private MoneyFormat() {
        // Utility class
    }

    public static String rm(double amount) {
        return String.format(Locale.US, "RM %,.2f", amount);
    }

    /** e.g. 5.0 -> "5%", 2.5 -> "2.5%". */
    public static String percent(double value) {
        if (value == Math.rint(value)) {
            return String.format(Locale.US, "%d%%", (long) value);
        }
        return String.format(Locale.US, "%.1f%%", value);
    }
}
