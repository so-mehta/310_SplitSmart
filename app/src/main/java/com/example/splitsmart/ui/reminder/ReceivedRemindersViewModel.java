package com.example.splitsmart.ui.reminder;

import android.app.Application;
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
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Loads the authenticated user's inbox off the main thread; viewing never marks it read. */
public class ReceivedRemindersViewModel extends AndroidViewModel {
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final ReminderService reminders;
    private final AccountService accounts;
    private final MutableLiveData<InboxState> state = new MutableLiveData<>(
            new InboxState(Collections.emptyList(), false, null));

    public ReceivedRemindersViewModel(@NonNull Application application) {
        super(application);
        SplitSmartApp app = (SplitSmartApp) application;
        reminders = app.getReminderService();
        accounts = app.getAccountService();
    }

    public LiveData<InboxState> getState() { return state; }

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
