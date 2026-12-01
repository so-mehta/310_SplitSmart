package com.example.splitsmart.repository.firebase;

import com.example.splitsmart.model.Reminder;
import com.example.splitsmart.repository.ReminderRepository;
import com.google.firebase.firestore.AggregateQuerySnapshot;
import com.google.firebase.firestore.AggregateSource;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * ReminderRepository backed by the top-level Firestore "reminders" collection.
 * Money is stored as long cents and times as epoch milliseconds. The field names below are
 * the stored format; reads must use the same names.
 */
public class FirebaseReminderRepository implements ReminderRepository {

    private static final String REMINDERS = "reminders";
    private static final String FIELD_GROUP_ID = "groupId";
    private static final String FIELD_GROUP_NAME = "groupName";
    private static final String FIELD_SENDER_ID = "senderId";
    private static final String FIELD_SENDER_NAME = "senderName";
    private static final String FIELD_RECIPIENT_ID = "recipientId";
    private static final String FIELD_AMOUNT_CENTS = "amountCents";
    private static final String FIELD_CREATED_AT = "createdAt";
    private static final String FIELD_READ = "read";

    private final CollectionReference reminders;

    public FirebaseReminderRepository() {
        this(FirebaseFirestore.getInstance());
    }

    public FirebaseReminderRepository(FirebaseFirestore db) {
        this.reminders = db.collection(REMINDERS);
    }

    @Override
    public void save(Reminder reminder) {
        if (reminder.getReminderId() == null) {
            reminder.setReminderId(reminders.document().getId());
        }
        FirebaseTasks.await(reminders.document(reminder.getReminderId()).set(toMap(reminder)));
    }

    // TODO(Somya): implement update, findById and findByRecipient (newest first), and add their
    //  read and update rules for "reminders" in firestore.rules.
    @Override
    public void update(Reminder reminder) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Override
    public Reminder findById(String reminderId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Override
    public List<Reminder> findByRecipient(String recipientId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** Asks the server for the count only, so no reminder documents are downloaded. */
    @Override
    public int countUnread(String recipientId) {
        AggregateQuerySnapshot result = FirebaseTasks.await(reminders
                .whereEqualTo(FIELD_RECIPIENT_ID, recipientId)
                .whereEqualTo(FIELD_READ, false)
                .count()
                .get(AggregateSource.SERVER));
        return (int) Math.min(result.getCount(), Integer.MAX_VALUE);
    }

    private static Map<String, Object> toMap(Reminder reminder) {
        Map<String, Object> map = new HashMap<>();
        map.put(FIELD_GROUP_ID, reminder.getGroupId());
        map.put(FIELD_GROUP_NAME, reminder.getGroupName());
        map.put(FIELD_SENDER_ID, reminder.getSenderId());
        map.put(FIELD_SENDER_NAME, reminder.getSenderName());
        map.put(FIELD_RECIPIENT_ID, reminder.getRecipientId());
        map.put(FIELD_AMOUNT_CENTS, reminder.getAmountCents());
        map.put(FIELD_CREATED_AT, reminder.getCreatedAtMillis());
        map.put(FIELD_READ, reminder.isRead());
        return map;
    }
}
