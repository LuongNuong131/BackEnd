package com.poly.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.poly.model.User;
import com.poly.security.CustomUserDetails;
// Import CustomUserDetails

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    /**
     * Lấy thông tin người dùng đang đăng nhập.
     * Trả về đối tượng User đã được tải (EAGER) cùng Role.
     */
    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()") // Chỉ cần xác thực (Authenticated)
    public ResponseEntity<User> getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Object principal = authentication.getPrincipal();
        User currentUser = null;

        if (principal instanceof CustomUserDetails) {
            currentUser = ((CustomUserDetails) principal).getUser();
        } else {
            // Lỗi xảy ra nếu người dùng chưa được xác thực đúng cách
             return ResponseEntity.status(401).build();
        }

        // LƯU Ý QUAN TRỌNG:
        // Entity User có các mối quan hệ LAZY (như userItems, characters).
        // Khi trả về User, Jackson sẽ cố gắng truy cập chúng, gây ra LazyInitializationException (L.I.E).
        // Giải pháp: Loại bỏ các mối quan hệ LAZY khỏi đối tượng trước khi serialization.
        // Chúng ta sử dụng cách 1: Ngắt kết nối các trường LAZY
        if (currentUser != null) {
            currentUser.setUserItems(null);
            currentUser.setCharacters(null);
            currentUser.setMarketListings(null);
        }

        // Quan hệ Role (ManyToOne) đã là EAGER, nên không cần set null.
        return ResponseEntity.ok(currentUser);
    }
}