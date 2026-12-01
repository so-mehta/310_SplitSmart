package com.example.splitsmart.service;

import com.example.splitsmart.exception.PermissionException;
import com.example.splitsmart.exception.ValidationException;
import com.example.splitsmart.model.Group;
import com.example.splitsmart.model.Reminder;
import com.example.splitsmart.model.User;
import com.example.splitsmart.repository.GroupRepository;
import com.example.splitsmart.repository.ReminderRepository;
import com.example.splitsmart.repository.UserRepository;

import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class ReminderServiceTest {

    private static final String GROUP_ID = "group-1";
    private static final String ALICE = "alice";
    private static final String BOB = "bob";
    private static final String CAROL = "carol";
    private static final String OUTSIDER = "outsider";

    private ReminderRepository reminderRepository;
    private GroupRepository groupRepository;
    private UserRepository userRepository;
    private BalanceService balanceService;
    private ReminderService reminderService;

    @Before
    public void setUp() {
        reminderRepository = mock(ReminderRepository.class);
        groupRepository = mock(GroupRepository.class);
        userRepository = mock(UserRepository.class);
        balanceService = mock(BalanceService.class);
        reminderService = new ReminderService(reminderRepository, groupRepository,
                userRepository, balanceService);

        when(groupRepository.findById(GROUP_ID)).thenReturn(new Group(GROUP_ID, "Roommates", "",
                ALICE, Arrays.asList(ALICE, BOB, CAROL)));
        when(userRepository.findById(ALICE))
                .thenReturn(new User(ALICE, "Alice", "alice@usc.edu", "1234567890"));
        // Bob owes Alice $12.50; Alice owes Carol $4.00.
        when(balanceService.getIndividualBalance(GROUP_ID, ALICE, BOB)).thenReturn(1250L);
        when(balanceService.getIndividualBalance(GROUP_ID, ALICE, CAROL)).thenReturn(-400L);
    }

    @Test
    public void sendReminder_savesAnUnreadReminderForTheAmountOwedNow() {
        long before = System.currentTimeMillis();

        Reminder returned = reminderService.sendReminder(ALICE, GROUP_ID, BOB);

        ArgumentCaptor<Reminder> saved = ArgumentCaptor.forClass(Reminder.class);
        verify(reminderRepository).save(saved.capture());
        Reminder reminder = saved.getValue();
        assertSame(reminder, returned);
        assertEquals(GROUP_ID, reminder.getGroupId());
        assertEquals("Roommates", reminder.getGroupName());
        assertEquals(ALICE, reminder.getSenderId());
        assertEquals("Alice", reminder.getSenderName());
        assertEquals(BOB, reminder.getRecipientId());
        assertEquals(1250L, reminder.getAmountCents());
        assertFalse(reminder.isRead());
        assertTrue(reminder.getCreatedAtMillis() >= before);
        assertNull("the repository assigns the ID", reminder.getReminderId());
    }

    @Test
    public void sendReminder_rejectsAMemberWhoOwesNothingOrIsOwedMoney() {
        when(balanceService.getIndividualBalance(GROUP_ID, ALICE, BOB)).thenReturn(0L);

        assertRejected(ValidationException.class, ALICE, GROUP_ID, BOB);
        assertRejected(ValidationException.class, ALICE, GROUP_ID, CAROL);
    }

    @Test
    public void sendReminder_rejectsRemindingYourself() {
        assertRejected(ValidationException.class, ALICE, GROUP_ID, ALICE);
    }

    @Test
    public void sendReminder_rejectsASenderOutsideTheGroup() {
        assertRejected(PermissionException.class, OUTSIDER, GROUP_ID, BOB);
        assertRejected(PermissionException.class, null, GROUP_ID, BOB);
    }

    @Test
    public void sendReminder_rejectsARecipientOutsideTheGroup() {
        when(balanceService.getIndividualBalance(GROUP_ID, ALICE, OUTSIDER)).thenReturn(500L);

        assertRejected(ValidationException.class, ALICE, GROUP_ID, OUTSIDER);
    }

    @Test
    public void sendReminder_rejectsAMissingGroupOrBlankIds() {
        assertRejected(ValidationException.class, ALICE, "missing-group", BOB);
        assertRejected(ValidationException.class, ALICE, " ", BOB);
        assertRejected(ValidationException.class, ALICE, null, BOB);
        assertRejected(ValidationException.class, ALICE, GROUP_ID, "");
        assertRejected(ValidationException.class, ALICE, GROUP_ID, null);
    }

    @Test
    public void sendReminder_stillSendsWhenTheSenderProfileIsMissing() {
        when(userRepository.findById(ALICE)).thenReturn(null);

        Reminder reminder = reminderService.sendReminder(ALICE, GROUP_ID, BOB);

        assertNull(reminder.getSenderName());
        verify(reminderRepository).save(reminder);
    }

    private void assertRejected(Class<? extends RuntimeException> expected, String senderId,
                                String groupId, String recipientId) {
        assertThrows(expected, () -> reminderService.sendReminder(senderId, groupId, recipientId));
        verify(reminderRepository, never()).save(any());
    }
}
