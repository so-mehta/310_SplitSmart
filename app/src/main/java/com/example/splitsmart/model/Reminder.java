package com.example.splitsmart.model;

/**
 * A payment reminder one group member sends to another member who owes them money.
 * The sender's name, the group's name and the amount are copied in when the reminder is sent,
 * so the recipient's list can show them without loading the group or the sender's profile,
 * and the amount stays what was owed at that moment.
 */
public class Reminder {
    private String reminderId;
    private String groupId;
    private String groupName;
    private String senderId;
    private String senderName;
    private String recipientId;
    private long amountCents;
    private long createdAtMillis;
    private boolean read;

    public Reminder() {
    }

    public Reminder(String reminderId, String groupId, String groupName, String senderId,
                    String senderName, String recipientId, long amountCents,
                    long createdAtMillis, boolean read) {
        this.reminderId = reminderId;
        this.groupId = groupId;
        this.groupName = groupName;
        this.senderId = senderId;
        this.senderName = senderName;
        this.recipientId = recipientId;
        this.amountCents = amountCents;
        this.createdAtMillis = createdAtMillis;
        this.read = read;
    }

    public String getReminderId() {
        return reminderId;
    }

    public void setReminderId(String reminderId) {
        this.reminderId = reminderId;
    }

    public String getGroupId() {
        return groupId;
    }

    public void setGroupId(String groupId) {
        this.groupId = groupId;
    }

    public String getGroupName() {
        return groupName;
    }

    public void setGroupName(String groupName) {
        this.groupName = groupName;
    }

    public String getSenderId() {
        return senderId;
    }

    public void setSenderId(String senderId) {
        this.senderId = senderId;
    }

    public String getSenderName() {
        return senderName;
    }

    public void setSenderName(String senderName) {
        this.senderName = senderName;
    }

    public String getRecipientId() {
        return recipientId;
    }

    public void setRecipientId(String recipientId) {
        this.recipientId = recipientId;
    }

    /** The amount the recipient owed the sender when the reminder was sent. */
    public long getAmountCents() {
        return amountCents;
    }

    public void setAmountCents(long amountCents) {
        this.amountCents = amountCents;
    }

    public long getCreatedAtMillis() {
        return createdAtMillis;
    }

    public void setCreatedAtMillis(long createdAtMillis) {
        this.createdAtMillis = createdAtMillis;
    }

    /** False when sent; the recipient can mark it read or unread. */
    public boolean isRead() {
        return read;
    }

    public void setRead(boolean read) {
        this.read = read;
    }
}
