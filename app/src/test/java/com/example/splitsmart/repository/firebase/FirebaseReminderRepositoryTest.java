package com.example.splitsmart.repository.firebase;

import com.example.splitsmart.model.Reminder;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Checks the Firestore storage contract; real-server/rules tests are in testing/reminders. */
public class FirebaseReminderRepositoryTest {
    private CollectionReference collection;
    private DocumentReference document;
    private FirebaseReminderRepository repository;
    private MockedStatic<FirebaseTasks> tasks;
    private Task<Void> write;

    @Before @SuppressWarnings("unchecked") public void setUp() {
        FirebaseFirestore db = mock(FirebaseFirestore.class);
        collection = mock(CollectionReference.class);
        document = mock(DocumentReference.class);
        when(db.collection("reminders")).thenReturn(collection);
        when(collection.document(anyString())).thenReturn(document);
        repository = new FirebaseReminderRepository(db);
        write = mock(Task.class);
        when(document.set(anyMap())).thenReturn(write);
        when(document.update(eq("read"), anyBoolean())).thenReturn(write);
        // Avoid Android's main-thread Task check in JVM tests; mock only task completion.
        tasks = mockStatic(FirebaseTasks.class);
        tasks.when(() -> FirebaseTasks.await(any())).thenAnswer(call ->
                ((Task<?>) call.getArgument(0)).getResult());
    }

    @After public void tearDown() { tasks.close(); }

    @Test @SuppressWarnings({"unchecked", "rawtypes"})
    public void save_assignsAnIdAndStoresEveryFieldWithExactCents() {
        DocumentReference generated = mock(DocumentReference.class);
        when(collection.document()).thenReturn(generated);
        when(generated.getId()).thenReturn("new-id");
        Reminder reminder = reminder(null, 100, false);
        repository.save(reminder);
        assertEquals("new-id", reminder.getReminderId());
        verify(collection).document("new-id");
        ArgumentCaptor<Map<String, Object>> data = ArgumentCaptor.forClass((Class) Map.class);
        verify(document).set(data.capture());
        Map<String, Object> stored = data.getValue();
        assertEquals(8, stored.size());
        assertEquals("group", stored.get("groupId"));
        assertEquals("Roommates", stored.get("groupName"));
        assertEquals("alice", stored.get("senderId"));
        assertEquals("Alice", stored.get("senderName"));
        assertEquals("bob", stored.get("recipientId"));
        assertEquals(1251L, stored.get("amountCents"));
        assertEquals(100L, stored.get("createdAt"));
        assertEquals(false, stored.get("read"));
        tasks.verify(() -> FirebaseTasks.await(write));
    }

    @Test public void save_keepsAnExistingId() {
        repository.save(reminder("existing", 100, false));
        verify(collection, never()).document();
        verify(collection).document("existing");
    }

    @Test public void findById_restoresAllStoredFieldsAndDocumentId() {
        stubGet(snapshot("stored-id", 456L, true));
        Reminder found = repository.findById("stored-id");
        assertEquals("stored-id", found.getReminderId());
        assertEquals("group", found.getGroupId());
        assertEquals("Roommates", found.getGroupName());
        assertEquals("alice", found.getSenderId());
        assertEquals("Alice", found.getSenderName());
        assertEquals("bob", found.getRecipientId());
        assertEquals(1251L, found.getAmountCents());
        assertEquals(456L, found.getCreatedAtMillis());
        assertTrue(found.isRead());
    }

    @Test public void findById_returnsNullForAMissingDocument() {
        stubGet(mock(DocumentSnapshot.class));
        assertNull(repository.findById("missing"));
    }

    @Test public void findById_defaultsMissingLegacyNumbersAndReadFlag() {
        DocumentSnapshot doc = snapshot("legacy", null, null);
        when(doc.getLong("amountCents")).thenReturn(null);
        stubGet(doc);
        Reminder found = repository.findById("legacy");
        assertEquals(0, found.getAmountCents());
        assertEquals(0, found.getCreatedAtMillis());
        assertFalse(found.isRead());
    }

    @Test public void findByRecipient_queriesOnlyThatRecipientAndSortsNewestFirstWithStableTies() {
        stubQuery(Arrays.asList(snapshot("b", 200L, false), snapshot("old", 100L, true),
                snapshot("legacy", null, null), snapshot("a", 200L, true)));
        List<Reminder> found = repository.findByRecipient("bob");
        verify(collection).whereEqualTo("recipientId", "bob");
        assertEquals(4, found.size());
        assertEquals("a", found.get(0).getReminderId());
        assertEquals("b", found.get(1).getReminderId());
        assertEquals("old", found.get(2).getReminderId());
        assertEquals("legacy", found.get(3).getReminderId());
    }

    @Test public void findByRecipient_returnsAnEmptyListForNoReminders() {
        stubQuery(Collections.emptyList());
        assertTrue(repository.findByRecipient("bob").isEmpty());
    }

    @Test public void update_writesOnlyReadStateInBothDirections() {
        Reminder reminder = reminder("stored", 100, true);
        reminder.setAmountCents(999999); // A stale/changed snapshot must not replace the original.
        repository.update(reminder);
        reminder.setRead(false);
        repository.update(reminder);
        verify(document).update("read", true);
        verify(document).update("read", false);
        verify(document, never()).set(anyMap());
        tasks.verify(() -> FirebaseTasks.await(write), times(2));
    }

    @Test public void failures_propagateInsteadOfReportingASuccessOrEmptyInbox() {
        RuntimeException failure = new RuntimeException("permission denied");
        when(write.getResult()).thenThrow(failure);
        assertSame(failure, assertThrows(RuntimeException.class,
                () -> repository.save(reminder("stored", 100, false))));
        assertSame(failure, assertThrows(RuntimeException.class,
                () -> repository.update(reminder("stored", 100, true))));
        when(document.get()).thenThrow(failure);
        assertSame(failure, assertThrows(RuntimeException.class,
                () -> repository.findById("stored")));
        when(collection.whereEqualTo("recipientId", "bob")).thenThrow(failure);
        assertSame(failure, assertThrows(RuntimeException.class,
                () -> repository.findByRecipient("bob")));
    }

    private static Reminder reminder(String id, long time, boolean read) {
        return new Reminder(id, "group", "Roommates", "alice", "Alice", "bob", 1251, time, read);
    }

    private DocumentSnapshot snapshot(String id, Long time, Boolean read) {
        DocumentSnapshot doc = mock(DocumentSnapshot.class);
        when(doc.exists()).thenReturn(true);
        when(doc.getId()).thenReturn(id);
        when(doc.getString("groupId")).thenReturn("group");
        when(doc.getString("groupName")).thenReturn("Roommates");
        when(doc.getString("senderId")).thenReturn("alice");
        when(doc.getString("senderName")).thenReturn("Alice");
        when(doc.getString("recipientId")).thenReturn("bob");
        when(doc.getLong("amountCents")).thenReturn(1251L);
        when(doc.getLong("createdAt")).thenReturn(time);
        when(doc.getBoolean("read")).thenReturn(read);
        return doc;
    }

    @SuppressWarnings("unchecked") private void stubGet(DocumentSnapshot doc) {
        Task<DocumentSnapshot> task = mock(Task.class);
        when(task.getResult()).thenReturn(doc);
        when(document.get()).thenReturn(task);
    }

    @SuppressWarnings("unchecked") private void stubQuery(List<DocumentSnapshot> docs) {
        Query query = mock(Query.class);
        QuerySnapshot result = mock(QuerySnapshot.class);
        Task<QuerySnapshot> task = mock(Task.class);
        when(collection.whereEqualTo("recipientId", "bob")).thenReturn(query);
        when(query.get()).thenReturn(task);
        when(task.getResult()).thenReturn(result);
        when(result.getDocuments()).thenReturn(docs);
    }
}
