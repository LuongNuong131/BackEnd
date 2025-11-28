package com.poly.controller;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Random;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.poly.model.User;
import com.poly.repository.UserRepository;
import com.poly.service.EmailService;
@RestController
@RequestMapping("/api/v1")
public class ForgotPasswordController {

    @Autowired
    private UserRepository userRepository;
    @Autowired
    private EmailService emailService;

    @Autowired
    private PasswordEncoder passwordEncoder;
// Gửi mã OTP
    @PostMapping("/forgot-password")
    @Transactional
    public ResponseEntity<?> sendOtp(@RequestBody Map<String, String> payload) {
        String email = payload.get("email");
        if (email == null || email.trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Email không được để trống!");
        }

        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null) {
            return ResponseEntity.badRequest().body("Email không tồn tại!");
        }

        // Sinh mã OTP ngẫu nhiên 4 chữ số
        String otp = String.format("%04d", new Random().nextInt(10000));
        user.setOtpCode(otp);
        user.setOtpExpiry(LocalDateTime.now().plusMinutes(5)); // hết hạn sau 5 phút
        userRepository.save(user);
// Gửi mail
        String subject = "Mã xác thực GameFi - Quên mật khẩu";
        String content = "Xin chào " + user.getUsername() + ",\n\n"
                + "Mã OTP của bạn là: " + otp + "\n"
                + "Mã có hiệu lực trong 5 phút.\n\n"
                + "Trân trọng,\nGameFi Team.";
        try {
             emailService.sendMail(email, subject, content);
            return ResponseEntity.ok(Map.of("message", "Đã gửi mã OTP đến email!"));
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Lỗi hệ thống khi gửi email.");
        }
    }

    // Xác thực OTP
    @PostMapping("/verify-otp")
    @Transactional
    public ResponseEntity<?> verifyOtp(@RequestBody Map<String, String> payload) {
        String email = payload.get("email");
        String otp = payload.get("otp");
        String password = payload.get("password");
        String confirm = payload.get("confirm");

        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null) {
            return ResponseEntity.badRequest().body("Email không tồn tại!");
        }

        if (user.getOtpCode() == null || !user.getOtpCode().equals(otp)) {
            return ResponseEntity.badRequest().body("Mã OTP không đúng!");
        }

        if (user.getOtpExpiry().isBefore(LocalDateTime.now())) {
            return ResponseEntity.badRequest().body("Mã OTP đã hết hạn!");
        }

        if (password == null || password.isEmpty() || !password.equals(confirm)) {
            return ResponseEntity.badRequest().body("Mật khẩu xác nhận không khớp!");
        }

        // Đặt lại mật khẩu
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setOtpCode(null);
        user.setOtpExpiry(null);
        userRepository.save(user);

        return ResponseEntity.ok(Map.of("message", "Đặt lại mật khẩu thành công! Hãy đăng nhập lại."));
    }
}