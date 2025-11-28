package com.poly.controller;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.poly.dto.AuthResponse;
import com.poly.dto.LoginRequest;
import com.poly.dto.VueRegisterRequest;
import com.poly.model.CharacterGame;
import com.poly.model.CharacterGathering;
import com.poly.model.Role;
import com.poly.model.User;
import com.poly.model.Wallet;
import com.poly.repository.CharacterGameRepository;
import com.poly.repository.RoleRepository;
import com.poly.repository.UserRepository;
import com.poly.repository.WalletRepository;
import com.poly.security.JwtTokenProvider;
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private static final Logger logger = LoggerFactory.getLogger(AuthController.class);

    @Autowired private AuthenticationManager authenticationManager;
    @Autowired private JwtTokenProvider tokenProvider;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private WalletRepository walletRepository;
    @Autowired private CharacterGameRepository characterGameRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @PostMapping("/login")
    public ResponseEntity<?> authenticateUser(@RequestBody LoginRequest loginRequest) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            loginRequest.getUsername(),
              
                            loginRequest.getPassword()
                    )
            );
            SecurityContextHolder.getContext().setAuthentication(authentication);
            String jwt = tokenProvider.generateToken(authentication);
            logger.info("User {} logged in successfully", loginRequest.getUsername());
            return ResponseEntity.ok(new AuthResponse("Login successful", jwt));
        } catch (Exception e) {
            logger.error("Login failed for username: {}", loginRequest.getUsername(), e);
            return ResponseEntity.badRequest().body("Invalid username or password");
        }
    }

    @PostMapping("/register")
    @Transactional
    public ResponseEntity<?> doRegister(@RequestBody VueRegisterRequest req) {
        logger.info("Registration attempt for username: {}", req.getUsername());
// Validation
        if (req.getPassword() == null || req.getPassword().trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Mật khẩu không được để trống!");
        }
        if (!req.getPassword().equals(req.getConfirm())) {
            return ResponseEntity.badRequest().body("Mật khẩu xác nhận không khớp!");
        }
        if (userRepository.findByUsername(req.getUsername()).isPresent()) {
            return ResponseEntity.badRequest().body("Tên đăng nhập đã tồn tại!");
        }
        if (userRepository.findByEmail(req.getEmail()).isPresent()) {
            return ResponseEntity.badRequest().body("Email đã tồn tại!");
        }

        try {
            // Create User
            User user = new User();
            user.setUsername(req.getUsername());
            user.setEmail(req.getEmail());
            user.setFullName(req.getFull_name());
            user.setPasswordHash(passwordEncoder.encode(req.getPassword()));
            user.setActive(true);
            user.setCreatedAt(LocalDateTime.now());

            // Assign Player role
            Role playerRole = roleRepository.findByRoleName("Player")
                    .orElseThrow(() -> new RuntimeException("Role 'Player' không tồn tại trong database!"));
            user.setRole(playerRole);

            User savedUser = userRepository.save(user);
            logger.info("User created successfully: {}", req.getUsername());
// Create Wallet
            Wallet wallet = new Wallet();
            wallet.setUser(savedUser);
            walletRepository.save(wallet);
            logger.info("Wallet created for user: {}", req.getUsername());

            // Create Character
            CharacterGame character = new CharacterGame();
            character.setUser(savedUser);
            character.setName(savedUser.getUsername());

            // Initialize gathering levels
            Set<CharacterGathering> gatheringLevels = new HashSet<>();
            CharacterGathering stone = new CharacterGathering();
            stone.setCharacter(character);
            stone.setResourceType("stone");
            gatheringLevels.add(stone);

            CharacterGathering wood = new CharacterGathering();
            wood.setCharacter(character);
            wood.setResourceType("wood");
            gatheringLevels.add(wood);
            CharacterGathering fish = new CharacterGathering();
            fish.setCharacter(character);
            fish.setResourceType("fish");
            gatheringLevels.add(fish);

            CharacterGathering ore = new CharacterGathering();
            ore.setCharacter(character);
            ore.setResourceType("ore");
            gatheringLevels.add(ore);

            character.setGatheringLevels(gatheringLevels);
            characterGameRepository.save(character);
            logger.info("Character created for user: {}", req.getUsername());

            return ResponseEntity.ok("Đăng ký thành công!");
        } catch (Exception e) {
            logger.error("Error during registration for username {}: {}", req.getUsername(), e.getMessage(), e);
            return ResponseEntity.status(500).body("Lỗi hệ thống khi đăng ký.");
        }
    }
}