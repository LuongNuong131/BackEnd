package com.poly.controller;

import com.poly.model.Notification;
import com.poly.service.NotificationService;
import com.poly.dto.AdminNotificationRequest;
import com.poly.security.CustomUserDetails;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController
@RequestMapping("/api/v1/notifications")
@CrossOrigin(origins = "http://localhost:5173")
public class NotificationController {

    @Autowired
    private NotificationService notificationService;
    /**
     * [USER] GET: Lấy tất cả thông báo của người dùng đang đăng nhập.
     */
    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<Notification>> getMyNotifications(
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        // Dùng Integer vì userId trong User.java là Integer
        Integer userId = userDetails.getUser().getUserId();
        List<Notification> notifications = notificationService.getUserNotifications(userId);
        return ResponseEntity.ok(notifications);
    }

    /**
     * [USER] POST: Đánh dấu tất cả thông báo là đã đọc.
     */
    @PostMapping("/mark-read")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> markAllAsRead(
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        Integer userId = userDetails.getUser().getUserId();
        notificationService.markAllAsRead(userId);
        return ResponseEntity.ok().body("All notifications marked as read.");
    }

    /**
     * [USER] POST: Đánh dấu một thông báo cụ thể là đã đọc.
     */
    @PostMapping("/mark-read/{notificationId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> markAsRead(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long notificationId) {

        Integer userId = userDetails.getUser().getUserId();
        notificationService.markAsRead(userId, notificationId);
        return ResponseEntity.ok().body("Notification " + notificationId + " marked as read.");
    }

    /**
     * [ADMIN] POST: Tạo thông báo dành cho Admin.
     */
    @PostMapping("/admin/create")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> createAdminNotification(@RequestBody AdminNotificationRequest request) {
        try {
            notificationService.saveAdminNotification(request);
            return ResponseEntity.ok().body("Admin notification created and sent to all users.");
        } catch (Exception e) {
            System.err.println("Error saving admin notification: " + e.getMessage());
            return ResponseEntity.status(500).body("Failed to create admin notification.");
        }
    }
}