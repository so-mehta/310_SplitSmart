package com.example.splitsmart.ui.reminder;

import com.example.splitsmart.model.Reminder;

import org.junit.Test;

import java.time.ZoneId;
import java.time.ZonedDateTime;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class ReminderFormatterTest {

    private static final ZoneId LA = ZoneId.of("America/Los_Angeles");
    private static final long NOV_30_2026_847PM =
            ZonedDateTime.of(2026, 11, 30, 20, 47, 0, 0, LA).toInstant().toEpochMilli();

    private static Reminder reminder(String senderName, String groupName, long cents, boolean read) {
        return new Reminder("r1", "g1", groupName, "u1", senderName, "u2", cents,
                NOV_30_2026_847PM, read);
    }

    @Test
    public void messageNamesSenderAmountAndGroup() {
        assertEquals("You owe Alex $24.50 in group \"Apartment 4B\"",
                ReminderFormatter.message(reminder("Alex", "Apartment 4B", 2450, false)));
    }

    @Test
    public void messageFormatsSmallAndLargeAmounts() {
        assertEquals("You owe Alex $0.05 in group \"G\"",
                ReminderFormatter.message(reminder("Alex", "G", 5, false)));
        assertEquals("You owe Alex $1,234.00 in group \"G\"",
                ReminderFormatter.message(reminder("Alex", "G", 123400, false)));
    }

    @Test
    public void messageFallsBackWhenSenderNameMissing() {
        String expected = "You owe a group member $24.50 in group \"Apartment 4B\"";
        assertEquals(expected, ReminderFormatter.message(reminder(null, "Apartment 4B", 2450, false)));
        assertEquals(expected, ReminderFormatter.message(reminder("  ", "Apartment 4B", 2450, false)));
    }

    @Test
    public void messageLeavesOutGroupNameWhenMissing() {
        String expected = "You owe Alex $24.50 in a group";
        assertEquals(expected, ReminderFormatter.message(reminder("Alex", null, 2450, false)));
        assertEquals(expected, ReminderFormatter.message(reminder("Alex", "", 2450, false)));
    }

    @Test
    public void messageTrimsNames() {
        assertEquals("You owe Alex $24.50 in group \"Apartment 4B\"",
                ReminderFormatter.message(reminder("  Alex ", " Apartment 4B ", 2450, false)));
    }

    @Test
    public void showsSentDate() {
        assertEquals("Nov 30, 2026 at 8:47 PM",
                ReminderFormatter.dateLine(reminder("Alex", "G", 2450, false), LA));
    }

    @Test
    public void contentDescriptionIncludesMessageAndReadState() {
        String unread = ReminderFormatter.contentDescription(reminder("Alex", "Apartment 4B", 2450, false));
        assertTrue(unread.startsWith("You owe Alex $24.50 in group \"Apartment 4B\". Sent "));
        assertTrue(unread.endsWith("Unread."));
        assertTrue(ReminderFormatter.contentDescription(reminder("Alex", "G", 1, true)).endsWith("Read."));
    }
}
