package com.example.splitsmart.service;

import com.example.splitsmart.exception.PermissionException;
import com.example.splitsmart.exception.ValidationException;
import com.example.splitsmart.model.Group;
import com.example.splitsmart.model.Reminder;
import com.example.splitsmart.model.User;
import com.example.splitsmart.repository.GroupRepository;
import com.example.splitsmart.repository.ReminderRepository;
import com.example.splitsmart.repository.UserRepository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Sends payment reminders and retrieves received reminders (In-App Reminders).
 * Repository-backed methods must not run on the main thread.
 *
 * <p>Read/unread actions can be added using {@link ReminderRepository#update}; viewing an
 * inbox does not change read state.
 */
public class ReminderService {

    private static final String ERROR_GROUP = "Choose a group.";
    private static final String ERROR_RECIPIENT = "Choose a member to remind.";
    private static final String ERROR_NO_GROUP = "Group does not exist.";
    private static final String ERROR_SENDER_NOT_MEMBER = "You are not a member of this group.";
    private static final String ERROR_RECIPIENT_NOT_MEMBER =
            "That person is not a member of this group.";
    private static final String ERROR_SELF = "You cannot send a reminder to yourself.";
    private static final String ERROR_NOTHING_OWED = "This member does not owe you money.";
    private static final String ERROR_NO_USER = "You are not signed in.";

    private final ReminderRepository reminderRepository;
    private final GroupRepository groupRepository;
    private final UserRepository userRepository;
    private final BalanceService balanceService;

    public ReminderService(ReminderRepository reminderRepository, GroupRepository groupRepository,
                           UserRepository userRepository, BalanceService balanceService) {
        this.reminderRepository = reminderRepository;
        this.groupRepository = groupRepository;
        this.userRepository = userRepository;
        this.balanceService = balanceService;
    }

    /**
     * Sends a reminder to a group member who owes the sender money. The reminder records the
     * amount owed right now, the group's name and the sender's name, and starts unread.
     *
     * @param senderId the user sending the reminder (the caller)
     * @param groupId the group the debt belongs to
     * @param recipientId the member who owes the sender
     * @return the saved reminder, with its reminderId set
     * @throws ValidationException if an ID is missing, the group does not exist, the recipient
     *         is the sender or not a member, or the recipient owes the sender nothing
     * @throws PermissionException if the sender is not a member of the group
     */
    public Reminder sendReminder(String senderId, String groupId, String recipientId) {
        if (isBlank(groupId)) {
            throw new ValidationException(ERROR_GROUP);
        }
        if (isBlank(recipientId)) {
            throw new ValidationException(ERROR_RECIPIENT);
        }
        if (recipientId.equals(senderId)) {
            throw new ValidationException(ERROR_SELF);
        }

        Group group = groupRepository.findById(groupId);
        if (group == null) {
            throw new ValidationException(ERROR_NO_GROUP);
        }
        if (isBlank(senderId) || !group.isMember(senderId)) {
            throw new PermissionException(ERROR_SENDER_NOT_MEMBER);
        }
        if (!group.isMember(recipientId)) {
            throw new ValidationException(ERROR_RECIPIENT_NOT_MEMBER);
        }

        // Positive means the recipient owes the sender.
        long owedCents = balanceService.getIndividualBalance(groupId, senderId, recipientId);
        if (owedCents <= 0) {
            throw new ValidationException(ERROR_NOTHING_OWED);
        }

        User sender = userRepository.findById(senderId);
        Reminder reminder = new Reminder(null, groupId, group.getName(), senderId,
                sender != null ? sender.getName() : null, recipientId, owedCents,
                System.currentTimeMillis(), false);
        reminderRepository.save(reminder);
        return reminder;
    }

    /**
     * Counts the reminders the user has received and not yet read, across all of their groups.
     * Shown as the badge on the reminders icon of the group list.
     *
     * @param userId the signed-in user
     * @return the number of unread reminders, 0 when there are none
     * @throws ValidationException if the user ID is missing
     */
    public int countUnreadReminders(String userId) {
        if (isBlank(userId)) {
            throw new ValidationException(ERROR_NO_USER);
        }
        return reminderRepository.countUnread(userId);
    }

    /**
     * Returns this recipient's inbox across groups, newest first, without changing read state.
     * The screen obtains userId from AccountService rather than trusting an Intent extra.
     */
    public List<Reminder> getReceivedReminders(String userId) {
        if (isBlank(userId)) {
            throw new ValidationException(ERROR_NO_USER);
        }
        List<Reminder> received = new ArrayList<>();
        for (Reminder reminder : reminderRepository.findByRecipient(userId)) {
            // Defense in depth: never display another recipient's record.
            if (userId.equals(reminder.getRecipientId())) {
                received.add(reminder);
            }
        }
        received.sort(Comparator.comparingLong(Reminder::getCreatedAtMillis).reversed()
                .thenComparing(Reminder::getReminderId));
        return received;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
