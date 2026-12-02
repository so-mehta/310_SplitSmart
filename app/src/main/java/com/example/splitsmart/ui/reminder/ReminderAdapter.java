package com.example.splitsmart.ui.reminder;

import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.example.splitsmart.R;
import com.example.splitsmart.model.Reminder;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Shows received reminders as cards: one sentence with the sender, amount and group,
 * and the date below it.
 * The screen that lists reminders creates this adapter and calls {@link #submit} with
 * the reminders it loaded. Pass an onClick to react to a tap on the card, and an onToggleRead
 * to show a "Mark as read" / "Mark as unread" button on each card (Simra).
 */
public class ReminderAdapter extends RecyclerView.Adapter<ReminderAdapter.Holder> {

    @Nullable
    private final Consumer<Reminder> onClick;
    @Nullable
    private final Consumer<Reminder> onToggleRead;
    private final List<Reminder> items = new ArrayList<>();

    public ReminderAdapter(@Nullable Consumer<Reminder> onClick) {
        this(onClick, null);
    }

    /**
     * @param onClick called when a card is tapped, or null
     * @param onToggleRead called with the reminder when its read/unread button is tapped;
     *        null hides the button
     */
    public ReminderAdapter(@Nullable Consumer<Reminder> onClick,
                           @Nullable Consumer<Reminder> onToggleRead) {
        this.onClick = onClick;
        this.onToggleRead = onToggleRead;
    }

    /** Replaces the shown reminders. */
    public void submit(List<Reminder> reminders) {
        items.clear();
        if (reminders != null) {
            items.addAll(reminders);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_reminder, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Reminder reminder = items.get(position);
        boolean unread = !reminder.isRead();

        holder.message.setText(ReminderFormatter.message(reminder));
        holder.message.setTypeface(null, unread ? Typeface.BOLD : Typeface.NORMAL);
        holder.unreadDot.setVisibility(unread ? View.VISIBLE : View.INVISIBLE);
        holder.date.setText(ReminderFormatter.dateLine(reminder));
        holder.itemView.setContentDescription(ReminderFormatter.contentDescription(reminder));

        if (onClick != null) {
            holder.itemView.setOnClickListener(v -> onClick.accept(reminder));
        } else {
            holder.itemView.setOnClickListener(null);
            holder.itemView.setClickable(false);
        }

        if (onToggleRead != null) {
            holder.toggleRead.setVisibility(View.VISIBLE);
            holder.toggleRead.setText(unread
                    ? R.string.reminder_mark_read : R.string.reminder_mark_unread);
            holder.toggleRead.setOnClickListener(v -> onToggleRead.accept(reminder));
        } else {
            holder.toggleRead.setVisibility(View.GONE);
            holder.toggleRead.setOnClickListener(null);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView message;
        final TextView date;
        final View unreadDot;
        final MaterialButton toggleRead;

        Holder(@NonNull View itemView) {
            super(itemView);
            unreadDot = itemView.findViewById(R.id.view_unread_dot);
            toggleRead = itemView.findViewById(R.id.btn_toggle_read);
            message = itemView.findViewById(R.id.tv_reminder_message);
            date = itemView.findViewById(R.id.tv_reminder_date);
        }
    }
}
