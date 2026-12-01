package com.example.splitsmart.repository.firebase;

import com.example.splitsmart.model.Reminder;
import com.example.splitsmart.repository.ReminderRepository;
import com.google.firebase.firestore.AggregateQuerySnapshot;
import com.google.firebase.firestore.AggregateSource;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.Comparator;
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

    /**
     * Only the read flag is mutable. A field update preserves the original sender, amount,
     * group snapshot and timestamp, and fails rather than creating a missing reminder.
     */
    @Override
    public void update(Reminder reminder) {
        FirebaseTasks.await(reminders.document(reminder.getReminderId())
                .update(FIELD_READ, reminder.isRead()));
    }

    @Override
    public Reminder findById(String reminderId) {
        DocumentSnapshot doc = FirebaseTasks.await(reminders.document(reminderId).get());
        return doc.exists() ? fromDocument(doc) : null;
    }

    @Override
    public List<Reminder> findByRecipient(String recipientId) {
        QuerySnapshot result = FirebaseTasks.await(reminders
                .whereEqualTo(FIELD_RECIPIENT_ID, recipientId).get());
        List<Reminder> found = new ArrayList<>();
        for (DocumentSnapshot doc : result.getDocuments()) {
            found.add(fromDocument(doc));
        }
        // Sort the recipient's results locally, like the existing history repositories.
        // This avoids requiring a composite recipientId/createdAt Firestore index.
        found.sort(Comparator.comparingLong(Reminder::getCreatedAtMillis).reversed()
                .thenComparing(Reminder::getReminderId));
        return found;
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

    private static Reminder fromDocument(DocumentSnapshot doc) {
        Long amountCents = doc.getLong(FIELD_AMOUNT_CENTS);
        Long createdAt = doc.getLong(FIELD_CREATED_AT);
        return new Reminder(doc.getId(),
                doc.getString(FIELD_GROUP_ID), doc.getString(FIELD_GROUP_NAME),
                doc.getString(FIELD_SENDER_ID), doc.getString(FIELD_SENDER_NAME),
                doc.getString(FIELD_RECIPIENT_ID), amountCents != null ? amountCents : 0L,
                createdAt != null ? createdAt : 0L, Boolean.TRUE.equals(doc.getBoolean(FIELD_READ)));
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
