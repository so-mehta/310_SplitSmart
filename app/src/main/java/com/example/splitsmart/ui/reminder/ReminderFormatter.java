package com.example.splitsmart.ui.reminder;

import com.example.splitsmart.model.Reminder;
import com.example.splitsmart.ui.common.MoneyFormatter;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Turns a {@link Reminder} into the text the recipient sees: one sentence naming the sender,
 * the amount and the group, and a separate line with the date it was sent. Plain Java, so it
 * can be unit tested without Android.
 */
public final class ReminderFormatter {

    static final String UNKNOWN_SENDER = "a group member";

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("MMM d, yyyy 'at' h:mm a", Locale.US);

    private ReminderFormatter() {}

    /**
     * For example {@code You owe Alex $24.50 in group "Apartment 4B"}.
     * Falls back to "a group member" when the sender's name is missing, and leaves out
     * the group's name when it is missing.
     */
    public static String message(Reminder reminder) {
        String sender = isBlank(reminder.getSenderName())
                ? UNKNOWN_SENDER : reminder.getSenderName().trim();
        String group = isBlank(reminder.getGroupName())
                ? "in a group" : "in group \"" + reminder.getGroupName().trim() + "\"";
        return "You owe " + sender + " "
                + MoneyFormatter.format(reminder.getAmountCents()) + " " + group;
    }

    /** For example "Nov 30, 2026 at 8:47 PM", in the device's time zone. */
    public static String dateLine(Reminder reminder) {
        return dateLine(reminder, ZoneId.systemDefault());
    }

    /** Same as {@link #dateLine(Reminder)} in the given time zone; used by tests. */
    static String dateLine(Reminder reminder, ZoneId zone) {
        return DATE_FORMAT.format(Instant.ofEpochMilli(reminder.getCreatedAtMillis()).atZone(zone));
    }

    /** What screen readers announce for the whole card, with the read state at the end. */
    public static String contentDescription(Reminder reminder) {
        return message(reminder) + ". Sent " + dateLine(reminder) + ". "
                + (reminder.isRead() ? "Read" : "Unread") + ".";
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
