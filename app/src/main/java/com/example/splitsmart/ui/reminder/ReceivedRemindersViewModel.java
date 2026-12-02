package com.example.splitsmart.ui.reminder;

import android.app.Application;
import android.os.Handler;
import android.os.Looper;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.example.splitsmart.R;
import com.example.splitsmart.SplitSmartApp;
import com.example.splitsmart.model.Reminder;
import com.example.splitsmart.model.User;
import com.example.splitsmart.service.AccountService;
import com.example.splitsmart.service.ReminderService;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Loads the authenticated user's inbox off the main thread; viewing never marks it read.
 * {@link #toggleRead} marks one reminder read or unread (Simra).
 */
public class ReceivedRemindersViewModel extends AndroidViewModel {
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final ReminderService reminders;
    private final AccountService accounts;
    private final MutableLiveData<InboxState> state = new MutableLiveData<>(
            new InboxState(Collections.emptyList(), false, null));
    /** A one-time result of marking a reminder (string resource ID), or null once shown. */
    private final MutableLiveData<Integer> markResult = new MutableLiveData<>();
    private final Handler main = new Handler(Looper.getMainLooper());
    /** Reminders whose read state is being saved; touched only on the main thread. */
    private final Set<String> pending = new HashSet<>();

    public ReceivedRemindersViewModel(@NonNull Application application) {
        super(application);
        SplitSmartApp app = (SplitSmartApp) application;
        reminders = app.getReminderService();
        accounts = app.getAccountService();
    }

    public LiveData<InboxState> getState() { return state; }

    public LiveData<Integer> getMarkResult() { return markResult; }

    /** Clears the last mark result once the screen has shown it. */
    public void markResultShown() { markResult.setValue(null); }

    /**
     * Flips a reminder between read and unread. A second tap on the same reminder while the
     * first is still saving is ignored. On success only that card changes; on failure the
     * card keeps its old state and an error message is shown.
     */
    public void toggleRead(Reminder reminder) {
        String reminderId = reminder.getReminderId();
        if (reminderId == null || !pending.add(reminderId)) return;
        boolean newRead = !reminder.isRead();
        io.execute(() -> {
            Reminder updated = null;
            int message;
            try {
                User user = accounts.getCurrentUser();
                if (user == null) {
                    message = R.string.reminders_sign_in;
                } else {
                    updated = reminders.setReminderRead(user.getUserId(), reminderId, newRead);
                    message = newRead ? R.string.reminder_marked_read
                            : R.string.reminder_marked_unread;
                }
            } catch (RuntimeException error) {
                // Covers a deleted reminder, a permission refusal and a network failure alike.
                message = R.string.reminder_mark_error;
            }
            Reminder result = updated;
            int shown = message;
            main.post(() -> {
                pending.remove(reminderId);
                if (result != null) replace(result);
                markResult.setValue(shown);
            });
        });
    }

    /** Swaps in the updated copy of one reminder, leaving the rest of the inbox as it is. */
    private void replace(Reminder updated) {
        InboxState current = state.getValue();
        if (current == null || current.loading) return;
        List<Reminder> rows = new ArrayList<>(current.reminders);
        for (int i = 0; i < rows.size(); i++) {
            if (updated.getReminderId().equals(rows.get(i).getReminderId())) {
                rows.set(i, updated);
                state.setValue(new InboxState(rows, false, current.error));
                return;
            }
        }
    }

    public void refresh() {
        InboxState current = state.getValue();
        if (current != null && current.loading) return;
        // Clear old rows during reload so another session's inbox is never left on screen.
        state.setValue(new InboxState(Collections.emptyList(), true, null));
        io.execute(() -> {
            try {
                User user = accounts.getCurrentUser();
                if (user == null) {
                    state.postValue(new InboxState(Collections.emptyList(), false,
                            getApplication().getString(R.string.reminders_sign_in)));
                    return;
                }
                state.postValue(new InboxState(reminders.getReceivedReminders(user.getUserId()),
                        false, null));
            } catch (RuntimeException error) {
                state.postValue(new InboxState(Collections.emptyList(), false,
                        getApplication().getString(R.string.reminders_load_error)));
            }
        });
    }

    @Override protected void onCleared() { io.shutdownNow(); }

    /** One atomic state avoids a false empty-inbox message between loading and result updates. */
    public static final class InboxState {
        public final List<Reminder> reminders;
        public final boolean loading;
        public final String error;

        InboxState(List<Reminder> reminders, boolean loading, String error) {
            this.reminders = Collections.unmodifiableList(new ArrayList<>(reminders));
            this.loading = loading;
            this.error = error;
        }
    }
}
