package com.example.splitsmart.ui.group;

import android.app.Application;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;

import com.example.splitsmart.R;
import com.example.splitsmart.SplitSmartApp;
import com.example.splitsmart.exception.PermissionException;
import com.example.splitsmart.exception.ValidationException;
import com.example.splitsmart.model.Group;
import com.example.splitsmart.service.GroupService;
import com.example.splitsmart.service.ReminderService;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** ViewModel for GroupListActivity (SD2). Service calls run on a background thread (K3). */
public class GroupListViewModel extends AndroidViewModel {

    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private static final String TAG = "GroupListViewModel";

    private final GroupService groupService;
    private final ReminderService reminderService;

    /** Every group the user is in. An empty list means the empty state is shown. */
    final MutableLiveData<List<Group>> groups = new MutableLiveData<>();
    final MutableLiveData<String> error = new MutableLiveData<>();
    final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    /** Unread reminders for the badge; null when the count could not be loaded. */
    final MutableLiveData<Integer> unreadReminders = new MutableLiveData<>();

    public GroupListViewModel(@NonNull Application application) {
        super(application);
        SplitSmartApp app = (SplitSmartApp) application;
        groupService = app.getGroupService();
        reminderService = app.getReminderService();
    }

    void load(String userId) {
        loading.setValue(true);
        io.execute(() -> {
            try {
                groups.postValue(groupService.getGroupsForUser(userId));
            } catch (ValidationException | PermissionException e) {
                error.postValue(e.getMessage());
            } catch (RuntimeException e) {
                error.postValue(getApplication().getString(R.string.error_generic));
            } finally {
                loading.postValue(false);
            }
        });
    }

    /**
     * Loads how many reminders the user has not read yet, for the badge on the reminders icon.
     * On failure the count is set to null and the badge is hidden; the group list still works.
     */
    void loadUnreadReminders(String userId) {
        io.execute(() -> {
            try {
                unreadReminders.postValue(reminderService.countUnreadReminders(userId));
            } catch (RuntimeException e) {
                Log.w(TAG, "Could not load the unread reminder count", e);
                unreadReminders.postValue(null);
            }
        });
    }

    @Override
    protected void onCleared() {
        io.shutdown();
    }
}
