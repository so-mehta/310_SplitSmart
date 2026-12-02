package com.example.splitsmart.service;

import com.example.splitsmart.exception.PermissionException;
import com.example.splitsmart.exception.ValidationException;
import com.example.splitsmart.model.Reminder;
import com.example.splitsmart.repository.GroupRepository;
import com.example.splitsmart.repository.ReminderRepository;
import com.example.splitsmart.repository.UserRepository;

import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Simra: the recipient marks a received reminder read or unread. */
public class SimraReminderReadStatusTest {

    private static final String SIMRA = "simra";
    private static final String ALEX = "alex";

    private ReminderRepository repository;
    private ReminderService service;

    @Before
    public void setUp() {
        repository = mock(ReminderRepository.class);
        service = new ReminderService(repository, mock(GroupRepository.class),
                mock(UserRepository.class), mock(BalanceService.class));
    }

    @Test
    public void markAsRead_savesTheReadFlagAndKeepsTheOriginalDetails() {
        Reminder stored = reminder("r1", SIMRA, false);
        when(repository.findById("r1")).thenReturn(stored);

        Reminder result = service.markAsRead(SIMRA, "r1");

        ArgumentCaptor<Reminder> saved = ArgumentCaptor.forClass(Reminder.class);
        verify(repository).update(saved.capture());
        assertSame(stored, result);
        assertTrue(saved.getValue().isRead());
        assertEquals("r1", saved.getValue().getReminderId());
        assertEquals(ALEX, saved.getValue().getSenderId());
        assertEquals("Alex", saved.getValue().getSenderName());
        assertEquals("Roommates", saved.getValue().getGroupName());
        assertEquals(2450L, saved.getValue().getAmountCents());
        assertEquals(1000L, saved.getValue().getCreatedAtMillis());
        verify(repository, never()).save(any());
    }

    @Test
    public void markAsUnread_turnsAReadReminderBackToUnread() {
        when(repository.findById("r1")).thenReturn(reminder("r1", SIMRA, true));

        Reminder result = service.markAsUnread(SIMRA, "r1");

        assertFalse(result.isRead());
        verify(repository).update(result);
    }

    @Test
    public void settingTheSameStateTwiceWritesNothing() {
        when(repository.findById("read")).thenReturn(reminder("read", SIMRA, true));
        when(repository.findById("unread")).thenReturn(reminder("unread", SIMRA, false));

        assertTrue(service.markAsRead(SIMRA, "read").isRead());
        assertFalse(service.markAsUnread(SIMRA, "unread").isRead());

        verify(repository, never()).update(any());
    }

    @Test
    public void onlyTheRecipientCanChangeTheReadState() {
        Reminder sentToSomeoneElse = reminder("r1", "christine", false);
        when(repository.findById("r1")).thenReturn(sentToSomeoneElse);

        // Even the sender of the reminder cannot mark it read for the recipient.
        assertThrows(PermissionException.class, () -> service.markAsRead(ALEX, "r1"));
        assertThrows(PermissionException.class, () -> service.markAsRead(SIMRA, "r1"));

        assertFalse(sentToSomeoneElse.isRead());
        verify(repository, never()).update(any());
    }

    @Test
    public void aMissingReminderIsRejected() {
        when(repository.findById("gone")).thenReturn(null);

        assertThrows(ValidationException.class, () -> service.markAsRead(SIMRA, "gone"));
        verify(repository, never()).update(any());
    }

    @Test
    public void blankIdsAreRejectedBeforeAnyLookup() {
        for (String blank : new String[]{null, "", "   "}) {
            assertThrows(ValidationException.class,
                    () -> service.setReminderRead(blank, "r1", true));
            assertThrows(ValidationException.class,
                    () -> service.setReminderRead(SIMRA, blank, true));
        }
        verify(repository, never()).findById(anyString());
        verify(repository, never()).update(any());
    }

    private static Reminder reminder(String id, String recipientId, boolean read) {
        return new Reminder(id, "g1", "Roommates", ALEX, "Alex", recipientId, 2450L, 1000L, read);
    }
}
