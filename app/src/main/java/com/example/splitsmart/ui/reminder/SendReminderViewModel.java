package com.example.splitsmart.ui.reminder;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;

import com.example.splitsmart.R;
import com.example.splitsmart.SplitSmartApp;
import com.example.splitsmart.exception.PermissionException;
import com.example.splitsmart.exception.ValidationException;
import com.example.splitsmart.model.Reminder;
import com.example.splitsmart.service.ReminderService;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Sends a payment reminder from the Balances tab. The service call runs on a background
 * thread (K3). Results arrive once on {@link #sent} or {@link #error}; the screen calls
 * {@link #resultShown()} after showing one so it is not shown again after a rotation.
 */
public class SendReminderViewModel extends AndroidViewModel {

    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final ReminderService reminderService;

    /** The reminder that was just sent, or null. */
    public final MutableLiveData<Reminder> sent = new MutableLiveData<>();
    /** Why the reminder was not sent, or null. */
    public final MutableLiveData<String> error = new MutableLiveData<>();
    public final MutableLiveData<Boolean> sending = new MutableLiveData<>(false);

    public SendReminderViewModel(@NonNull Application application) {
        super(application);
        reminderService = ((SplitSmartApp) application).getReminderService();
    }

    /** Sends a reminder unless one is already being sent, so a double tap sends only one. */
    public void send(String groupId, String senderId, String recipientId) {
        if (Boolean.TRUE.equals(sending.getValue())) {
            return;
        }
        sending.setValue(true);
        io.execute(() -> {
            try {
                sent.postValue(reminderService.sendReminder(senderId, groupId, recipientId));
            } catch (ValidationException | PermissionException e) {
                error.postValue(e.getMessage());
            } catch (RuntimeException e) {
                error.postValue(getApplication().getString(R.string.error_generic));
            } finally {
                sending.postValue(false);
            }
        });
    }

    /** Clears the last result once the screen has shown it. */
    public void resultShown() {
        sent.setValue(null);
        error.setValue(null);
    }

    @Override
    protected void onCleared() {
        io.shutdown();
    }
}
