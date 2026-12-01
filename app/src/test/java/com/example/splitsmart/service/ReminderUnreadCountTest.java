package com.example.splitsmart.service;

import com.example.splitsmart.exception.ValidationException;
import com.example.splitsmart.repository.GroupRepository;
import com.example.splitsmart.repository.ReminderRepository;
import com.example.splitsmart.repository.UserRepository;

import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** The unread-reminder count shown on the group list's reminders icon. */
public class ReminderUnreadCountTest {

    private ReminderRepository reminderRepository;
    private ReminderService reminderService;

    @Before
    public void setUp() {
        reminderRepository = mock(ReminderRepository.class);
        reminderService = new ReminderService(reminderRepository, mock(GroupRepository.class),
                mock(UserRepository.class), mock(BalanceService.class));
    }

    @Test
    public void returnsTheRepositoryCountForTheUser() {
        when(reminderRepository.countUnread("bob")).thenReturn(3);
        assertEquals(3, reminderService.countUnreadReminders("bob"));
    }

    @Test
    public void returnsZeroWhenNothingUnread() {
        when(reminderRepository.countUnread("bob")).thenReturn(0);
        assertEquals(0, reminderService.countUnreadReminders("bob"));
    }

    @Test
    public void rejectsMissingUser() {
        assertThrows(ValidationException.class, () -> reminderService.countUnreadReminders(null));
        assertThrows(ValidationException.class, () -> reminderService.countUnreadReminders("  "));
        verify(reminderRepository, never()).countUnread(any());
    }
}
