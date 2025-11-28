package com.poly.model;

import java.time.LocalDateTime;

public class Notification {
    private Long id;
    private String type;     // SALE, UPDATE, EVENT, SYSTEM
    private String message;
    private LocalDateTime createdAt;
    private boolean isRead;
    private String linkName; // Tên route trong Vue Router
    
    // 💡 TRƯỜNG MỚI: Liên kết thông báo với người dùng
    private Integer userId; 
    
    // Constructor ĐÃ CẬP NHẬT để bao gồm userId
    public Notification(Long id, String type, String message, LocalDateTime createdAt, boolean isRead, String linkName, Integer userId) {
        this.id = id;
        this.type = type;
        this.message = message;
        this.createdAt = createdAt;
        this.isRead = isRead;
        this.linkName = linkName;
        this.userId = userId; // Gán userId
    }
    
    // Constructor mặc định (cần thiết cho JPA/Hibernate nếu bạn chuyển sang DB thật)
    public Notification() {}
    
    // Getters
    public Long getId() { return id; }
    public String getType() { return type; }
    public String getMessage() { return message; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public boolean isRead() { return isRead; }
    public String getLinkName() { return linkName; }
    // 💡 GETTER MỚI
    public Integer getUserId() { return userId; }
    
    // Setters cần thiết cho việc cập nhật trạng thái
    public void setRead(boolean read) { isRead = read; }
    // 💡 SETTER MỚI (và các setter khác nếu cần)
    public void setUserId(Integer userId) { this.userId = userId; }
    public void setId(Long id) { this.id = id; }
    public void setType(String type) { this.type = type; }
    public void setMessage(String message) { this.message = message; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public void setLinkName(String linkName) { this.linkName = linkName; }
}