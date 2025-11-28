package com.poly.controller;


import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.poly.dto.BugReportRequest;
import com.poly.service.EmailService;
@RestController
@RequestMapping("/api/v1/support")
public class SupportController {

    @Autowired
    private EmailService emailService;
// Địa chỉ email đích (để kiểm tra)
    private static final String EXPECTED_TARGET_EMAIL = "echommofpoly@gmail.com";
    @PostMapping("/bug-report")
    public ResponseEntity<?> handleBugReport(@RequestBody BugReportRequest request) {
        
        // 1. Kiểm tra bảo mật: Đảm bảo yêu cầu gửi đến đúng địa chỉ đích
        if (!EXPECTED_TARGET_EMAIL.equals(request.getTarget_email())) {
            return ResponseEntity.badRequest().body("Invalid target email address.");
        }

        try {
            // 2. Gọi Service để gửi email
            emailService.sendBugReport(
                request.getEmail(), 
                request.getSubject(), 
                request.getContent()
           
            );

            // 3. Phản hồi thành công
            return ResponseEntity.ok().body("Bug report sent successfully.");
        } catch (Exception e) {
            // 4. Phản hồi lỗi
            e.printStackTrace();
            return ResponseEntity.internalServerError().body("Failed to send bug report.");
        }
    }
}