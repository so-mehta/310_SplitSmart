package com.example.splitsmart.service;

import com.example.splitsmart.exception.ValidationException;
import com.example.splitsmart.model.Reminder;
import com.example.splitsmart.repository.GroupRepository;
import com.example.splitsmart.repository.ReminderRepository;
import com.example.splitsmart.repository.UserRepository;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;

/** Christine: received-inbox behavior, independent of the sender and Firestore. */
public class ReceivedRemindersTest {
    private ReminderRepository repository;
    private ReminderService service;

    @Before public void setUp() {
        repository = mock(ReminderRepository.class);
        service = new ReminderService(repository, mock(GroupRepository.class),
                mock(UserRepository.class), mock(BalanceService.class));
    }

    @Test public void queriesOnlyTheRequestedRecipient() {
        when(repository.findByRecipient("christine")).thenReturn(Collections.emptyList());
        service.getReceivedReminders("christine");
        verify(repository).findByRecipient("christine");
        verifyNoMoreInteractions(repository);
    }

    @Test public void missingRecipientFailsBeforeQuery() {
        for (String id : new String[]{null, "", "   "}) {
            assertThrows(ValidationException.class, () -> service.getReceivedReminders(id));
        }
        verify(repository, never()).findByRecipient(anyString());
    }

    @Test public void emptyInboxHasNoInventedRecords() {
        when(repository.findByRecipient("christine")).thenReturn(Collections.emptyList());
        assertTrue(service.getReceivedReminders("christine").isEmpty());
    }

    @Test public void includesBothReadStatesAcrossGroupsWithoutWriting() {
        Reminder read = reminder("read", "christine", "trip", 2, true);
        Reminder unread = reminder("unread", "christine", "roommates", 1, false);
        when(repository.findByRecipient("christine")).thenReturn(Arrays.asList(read, unread));
        assertEquals(Arrays.asList(read, unread), service.getReceivedReminders("christine"));
        assertTrue(read.isRead());
        assertFalse(unread.isRead());
        verify(repository, never()).save(any());
        verify(repository, never()).update(any());
    }

    @Test public void sortsNewestFirstWithStableTiesWithoutMutatingInput() {
        Reminder old = reminder("old", "christine", "g", 1, false);
        Reminder b = reminder("b", "christine", "g", 3, false);
        Reminder a = reminder("a", "christine", "g", 3, false);
        List<Reminder> stored = Collections.unmodifiableList(Arrays.asList(old, b, a));
        when(repository.findByRecipient("christine")).thenReturn(stored);
        assertEquals(Arrays.asList(a, b, old), service.getReceivedReminders("christine"));
        assertEquals(Arrays.asList(old, b, a), stored);
    }

    @Test public void excludesAnotherRecipientsRecord() {
        Reminder mine = reminder("mine", "christine", "g", 1, false);
        Reminder other = reminder("other", "simra", "g", 2, false);
        when(repository.findByRecipient("christine")).thenReturn(Arrays.asList(mine, other));
        assertEquals(Collections.singletonList(mine), service.getReceivedReminders("christine"));
    }

    @Test public void queryFailureIsNotMisrepresentedAsAnEmptyInbox() {
        RuntimeException failure = new RuntimeException("Network unavailable");
        when(repository.findByRecipient("christine")).thenThrow(failure);
        assertSame(failure, assertThrows(RuntimeException.class,
                () -> service.getReceivedReminders("christine")));
    }

    private Reminder reminder(String id, String recipient, String group, long time, boolean read) {
        return new Reminder(id, group, "Demo Group", "alex", "Alex", recipient, 1100, time, read);
    }
}
