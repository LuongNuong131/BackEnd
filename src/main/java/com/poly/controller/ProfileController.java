package com.poly.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.poly.model.CharacterGame;
import com.poly.model.User;
import com.poly.repository.CharacterGameRepository;
import com.poly.repository.UserRepository;
import com.poly.service.CharacterService;

import java.util.Map;
import java.util.Optional;
// === NÂNG CẤP: Tách DTO ra ngoài làm public record ===
// (cho sạch sẽ và dễ quản lý)
record ProfileDTO(User user, CharacterGame character, Long expToNextLevel) {}
record UpdateProfileRequest(String fullName, String email) {}
record ChangePasswordRequest(String oldPassword, String newPassword, String confirmPassword) {}
record AllocateStatRequest(String statType) {}


@RestController
@RequestMapping("/api/v1/profile")
public class ProfileController {

    private static final Logger logger = LoggerFactory.getLogger(ProfileController.class);
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private CharacterGameRepository characterGameRepo;
    @Autowired private CharacterService characterService;
    private User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String username = authentication.getName();
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Không tìm thấy user: " + username));
    }
    
    // API thay thế trang /profile
    @GetMapping
    public ResponseEntity<ProfileDTO> showProfile() {
        User user = getCurrentUser();
        CharacterGame character = characterGameRepo.findFirstByUserIdOrderByCharacterIdAsc(user.getUserId())
                .orElse(null);
        long expToNextLevel = (character != null) ?
                characterService.calculateExpForNextLevel(character.getLevel()) :
                characterService.calculateExpForNextLevel(1);
        return ResponseEntity.ok(new ProfileDTO(user, character, expToNextLevel));
    }

    @PostMapping("/update")
    public ResponseEntity<?> updateProfile(@RequestBody UpdateProfileRequest request) {
        User user = getCurrentUser();
        if (request.email() == null || request.email().trim().isEmpty() || !request.email().contains("@")) {
            return ResponseEntity.badRequest().body("Email không hợp lệ!");
        }

        Optional<User> existingUserOpt = userRepository.findByEmail(request.email());
        if (existingUserOpt.isPresent() && !existingUserOpt.get().getUserId().equals(user.getUserId())) {
             return ResponseEntity.badRequest().body("Email đã được sử dụng bởi tài khoản khác!");
        }

        user.setFullName(request.fullName());
        user.setEmail(request.email());
        try {
            userRepository.save(user);
            logger.info("User {} updated profile info", user.getUsername());
            return ResponseEntity.ok(Map.of("message", "Cập nhật thông tin thành công!"));
        } catch (Exception e) {
             logger.error("Error updating profile for user {}: {}", user.getUsername(), e.getMessage(), e);
            return ResponseEntity.status(500).body("Lỗi CSDL khi cập nhật thông tin.");
        }
    }

    @PostMapping("/change-password")
    public ResponseEntity<?> changePassword(@RequestBody ChangePasswordRequest request) {
        User user = getCurrentUser();
        if (!passwordEncoder.matches(request.oldPassword(), user.getPasswordHash())) {
            return ResponseEntity.badRequest().body("Mật khẩu cũ không đúng!");
        }
        if (request.newPassword() == null || request.newPassword().length() < 3) {
             return ResponseEntity.badRequest().body("Mật khẩu mới phải có ít nhất 3 ký tự!");
        }
        if (!request.newPassword().equals(request.confirmPassword())) {
            return ResponseEntity.badRequest().body("Xác nhận mật khẩu mới không khớp!");
        }

        try {
            user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
            userRepository.save(user);
            logger.info("User {} changed password", user.getUsername());
            return ResponseEntity.ok(Map.of("message", "Đổi mật khẩu thành công!"));
        } catch (Exception e) {
             logger.error("Error changing password for user {}: {}", user.getUsername(), e.getMessage(), e);
            return ResponseEntity.status(500).body("Lỗi CSDL khi đổi mật khẩu.");
        }
    }

    @PostMapping("/allocate-stat")
    public ResponseEntity<?> allocateStat(@RequestBody AllocateStatRequest request) {
         User user = getCurrentUser();
         CharacterGame character = characterGameRepo.findFirstByUserIdOrderByCharacterIdAsc(user.getUserId())
                                      .orElse(null);
         if (character == null) {
             return ResponseEntity.status(404).body("Không tìm thấy nhân vật để nâng cấp!");
         }

         try {
             characterService.allocateStatPoint(character.getCharacterId(), request.statType());
             logger.info("User {} allocated stat point to {}", user.getUsername(), request.statType());
             return ResponseEntity.ok(Map.of("message", "Nâng cấp chỉ số '" + request.statType().toUpperCase() + "' thành công!"));
         } catch (RuntimeException e) {
             logger.warn("Failed allocation attempt by user {}: {}", user.getUsername(), e.getMessage());
             return ResponseEntity.badRequest().body(e.getMessage());
         } catch (Exception e) {
              logger.error("Error allocating stat point for user {}: {}", user.getUsername(), e.getMessage(), e);
             return ResponseEntity.status(500).body("Lỗi hệ thống khi nâng cấp chỉ số.");
         }
    }
}