package com.example.donutpay;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads chat messages and figures out if they are "someone paid you" messages.
 *
 * If DonutSMP ever changes its message wording, edit the patterns below.
 * Message example this expects:  Steve paid you $1.5M
 */
public class PaymentParser {

    public record Payment(String name, double amount) {}

    // "<Name> paid you $1.5M"  (optional [Rank] prefix allowed)
    private static final Pattern PAID_YOU = Pattern.compile(
            "^(?:\\[[^\\]]*\\]\\s*)?(\\w{3,16}) paid you \\$?([\\d,]+(?:\\.\\d+)?)([kKmMbBtT])?(?![A-Za-z])");

    // Backup wording: "You received $1.5M from <Name>"
    private static final Pattern RECEIVED = Pattern.compile(
            "^(?:\\[[^\\]]*\\]\\s*)?[Yy]ou received \\$?([\\d,]+(?:\\.\\d+)?)([kKmMbBtT])?(?![A-Za-z]) from (\\w{3,16})");

    // Used by the /donutpay test command, e.g. "1.5m", "$2b", "250k"
    private static final Pattern SHORT_AMOUNT = Pattern.compile(
            "^\\$?([\\d,]+(?:\\.\\d+)?)([kKmMbBtT])?$");

    /** Returns the payment, or null if the message isn't a payment message. */
    public static Payment parse(String message) {
        Matcher m = PAID_YOU.matcher(message.trim());
        if (m.find()) {
            return new Payment(m.group(1), toNumber(m.group(2), m.group(3)));
        }
        m = RECEIVED.matcher(message.trim());
        if (m.find()) {
            return new Payment(m.group(3), toNumber(m.group(1), m.group(2)));
        }
        return null;
    }

    /** Turns text like "1.5m" into 1500000. Returns -1 if it can't be understood. */
    public static double parseAmount(String text) {
        Matcher m = SHORT_AMOUNT.matcher(text.trim());
        if (!m.matches()) return -1;
        return toNumber(m.group(1), m.group(2));
    }

    private static double toNumber(String digits, String suffix) {
        double value = Double.parseDouble(digits.replace(",", ""));
        if (suffix == null) return value;
        switch (suffix.toLowerCase(Locale.ROOT)) {
            case "k": return value * 1_000d;
            case "m": return value * 1_000_000d;
            case "b": return value * 1_000_000_000d;
            case "t": return value * 1_000_000_000_000d;
            default:  return value;
        }
    }

    /** Turns 1500000 into "1.5M" for display. */
    public static String format(double amount) {
        String[] names = {"", "K", "M", "B", "T"};
        double v = amount;
        int i = 0;
        while (v >= 1000 && i < names.length - 1) {
            v /= 1000;
            i++;
        }
        String s = String.format(Locale.ROOT, "%.2f", v);
        if (s.contains(".")) {
            s = s.replaceAll("0+$", "").replaceAll("\\.$", "");
        }
        return s + names[i];
    }
}
