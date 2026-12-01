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

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Shows received reminders as cards: one sentence with the sender, amount and group,
 * and the date below it.
 * The screen that lists reminders creates this adapter and calls {@link #submit} with
 * the reminders it loaded. Pass an onClick to react to a tap, for example to mark it read.
 */
public class ReminderAdapter extends RecyclerView.Adapter<ReminderAdapter.Holder> {

    @Nullable
    private final Consumer<Reminder> onClick;
    private final List<Reminder> items = new ArrayList<>();

    public ReminderAdapter(@Nullable Consumer<Reminder> onClick) {
        this.onClick = onClick;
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
        holder.date.setText(ReminderFormatter.dateLine(reminder));
        holder.itemView.setContentDescription(ReminderFormatter.contentDescription(reminder));

        if (onClick != null) {
            holder.itemView.setOnClickListener(v -> onClick.accept(reminder));
        } else {
            holder.itemView.setOnClickListener(null);
            holder.itemView.setClickable(false);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView message;
        final TextView date;

        Holder(@NonNull View itemView) {
            super(itemView);
            message = itemView.findViewById(R.id.tv_reminder_message);
            date = itemView.findViewById(R.id.tv_reminder_date);
        }
    }
}
