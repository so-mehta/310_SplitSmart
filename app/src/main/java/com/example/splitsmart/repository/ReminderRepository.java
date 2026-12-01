package com.example.splitsmart.repository;

import com.example.splitsmart.model.Reminder;

import java.util.List;

/**
 * Stores payment reminders. Every method blocks, so none may run on the main thread.
 */
public interface ReminderRepository {

    /**
     * Saves a new reminder. Sets its reminderId when it has none.
     *
     * @param reminder the reminder to save
     */
    void save(Reminder reminder);

    /**
     * Updates the read flag of an existing reminder, preserving all original reminder details.
     *
     * @param reminder the stored reminder ID and its updated read flag
     */
    void update(Reminder reminder);

    /**
     * Finds a reminder by its ID.
     *
     * @param reminderId the ID of the reminder to find
     * @return the reminder, or null if none matches
     */
    Reminder findById(String reminderId);

    /**
     * Finds every reminder sent to a user, across all of their groups.
     *
     * @param recipientId the user who received the reminders
     * @return the reminders, newest first, or an empty list if there are none
     */
    List<Reminder> findByRecipient(String recipientId);

    /**
     * Counts the reminders sent to a user that are still unread, across all of their groups.
     *
     * @param recipientId the user who received the reminders
     * @return the number of unread reminders, 0 if there are none
     */
    int countUnread(String recipientId);
}
