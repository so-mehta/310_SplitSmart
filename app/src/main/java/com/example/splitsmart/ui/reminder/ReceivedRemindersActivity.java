package com.example.splitsmart.ui.reminder;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.splitsmart.R;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;

/**
 * Christine's received-reminders screen, using Rosy's existing card adapter and formatter.
 * Each card can be marked read or unread (Simra); the group list's badge updates on return.
 */
public class ReceivedRemindersActivity extends AppCompatActivity {
    private ReceivedRemindersViewModel viewModel;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_received_reminders);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.root), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(view -> finish());
        viewModel = new ViewModelProvider(this).get(ReceivedRemindersViewModel.class);
        // Simra: each card has a button that marks it read or unread.
        ReminderAdapter adapter = new ReminderAdapter(null, viewModel::toggleRead);
        RecyclerView recycler = findViewById(R.id.recycler);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);
        TextView status = findViewById(R.id.tv_reminder_status);
        View progress = findViewById(R.id.progress);
        MaterialButton refresh = findViewById(R.id.btn_refresh_reminders);
        refresh.setOnClickListener(view -> viewModel.refresh());
        viewModel.getState().observe(this, state -> {
            adapter.submit(state.reminders);
            progress.setVisibility(state.loading ? View.VISIBLE : View.GONE);
            refresh.setEnabled(!state.loading);
            if (state.loading) {
                status.setText(R.string.reminders_loading);
            } else if (state.error != null) {
                status.setText(state.error);
            } else {
                status.setText(state.reminders.isEmpty() ? getString(R.string.reminders_empty) : "");
            }
            status.setVisibility(state.loading || state.error != null || state.reminders.isEmpty()
                    ? View.VISIBLE : View.GONE);
        });
        viewModel.getMarkResult().observe(this, message -> {
            if (message != null) {
                Snackbar.make(findViewById(R.id.root), message, Snackbar.LENGTH_SHORT).show();
                viewModel.markResultShown();
            }
        });
    }

    @Override protected void onResume() {
        super.onResume();
        viewModel.refresh();
    }
}
