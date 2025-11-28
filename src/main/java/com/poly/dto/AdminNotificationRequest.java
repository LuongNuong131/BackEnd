package com.poly.dto;

// Dùng để nhận dữ liệu từ form Admin
public class AdminNotificationRequest {
    private String message;
    private String type;     // SALE, UPDATE, EVENT, SYSTEM
    private String linkName; // Tên route trong Vue Router

    // Getters and Setters
    public String getMessage() { 
        return message; 
    }
    public void setMessage(String message) { 
        this.message = message; 
    }
    public String getType() { 
        return type; 
    }
    public void setType(String type) { 
        this.type = type; 
    }
    public String getLinkName() { 
        return linkName; 
    }
    public void setLinkName(String linkName) { 
        this.linkName = linkName; 
    }
}