package com.example.login;

public class Message {
    private String sender;
    private String text;
    private long timestamp;
    private boolean read;
    private String type; // e.g., TEXT, IMAGE, VIDEO, AUDIO
    private String fileUrl;

    public Message() {
        // Required for Firebase
    }

    public Message(String sender, String text, long timestamp, String type, String fileUrl) {
        this.sender = sender;
        this.text = text;
        this.timestamp = timestamp;
        this.read = false;
        this.type = type;
        this.fileUrl = fileUrl;
    }

    // Getters and setters for all fields
    public String getSender() { return sender; }
    public String getText() { return text; }
    public long getTimestamp() { return timestamp; }
    public boolean isRead() { return read; }
    public String getType() { return type; }
    public String getFileUrl() { return fileUrl; }

    public void setSender(String sender) { this.sender = sender; }
    public void setText(String text) { this.text = text; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
    public void setRead(boolean read) { this.read = read; }
    public void setType(String type) { this.type = type; }
    public void setFileUrl(String fileUrl) { this.fileUrl = fileUrl; }
}
