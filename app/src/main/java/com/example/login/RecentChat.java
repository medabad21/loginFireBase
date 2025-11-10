package com.example.login;

public class RecentChat {
    private String name;
    private String lastMessage;
    private String email;
    private long timestamp;
    private boolean lastMessageRead;
    private String lastMessageSender;
    private boolean isOnline;

    public RecentChat() {}

    public RecentChat(String name, String lastMessage, String email, long timestamp, boolean lastMessageRead, String lastMessageSender) {
        this.name = name;
        this.lastMessage = lastMessage;
        this.email = email;
        this.timestamp = timestamp;
        this.lastMessageRead = lastMessageRead;
        this.lastMessageSender = lastMessageSender;
        this.isOnline = false;
    }

    public String getName() { return name; }
    public String getLastMessage() { return lastMessage; }
    public String getEmail() { return email; }
    public long getTimestamp() { return timestamp; }
    public boolean isLastMessageRead() { return lastMessageRead; }
    public String getLastMessageSender() { return lastMessageSender; }
    public boolean isOnline() { return isOnline; }

    public void setOnline(boolean online) { isOnline = online; }
}
