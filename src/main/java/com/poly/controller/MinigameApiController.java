package com.poly.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.poly.dto.ApiResponse;
import com.poly.dto.MinigameAdventureResponse;
import com.poly.dto.MinigameDataDTO;
import com.poly.model.CharacterGame;
import com.poly.model.User;
import com.poly.model.Wallet;
import com.poly.repository.CharacterGameRepository;
import com.poly.repository.WalletRepository;
import com.poly.security.CustomUserDetails;
import com.poly.service.CharacterService;
import com.poly.service.MinigameService;
@RestController
@RequestMapping("/api/v1/minigame")
public class MinigameApiController {

    private static final Logger logger = LoggerFactory.getLogger(MinigameApiController.class);
    @Autowired 
    private CharacterGameRepository characterGameRepository;
    
    @Autowired 
    private WalletRepository walletRepository;
    @Autowired 
    private MinigameService minigameService;
    
    @Autowired 
    private CharacterService characterService;
    public record MinigamePageData(User user, CharacterGame character, long expToNextLevel) {}

    @GetMapping
    public ResponseEntity<?> showMinigame(@AuthenticationPrincipal CustomUserDetails userDetails) {
        try {
            User user = userDetails.getUser();
            CharacterGame character = characterGameRepository
                    .findFirstByUserIdOrderByCharacterIdAsc(user.getUserId())
                    .orElse(null);
            Wallet wallet = walletRepository.findByUser_UserId(user.getUserId())
                    .orElseThrow(() -> new RuntimeException("Wallet not found for user: " + user.getUserId()));
            user.setWallet(wallet);
            int currentLevel = character != null ? character.getLevel() : 1;
            long expToNext = characterService.calculateExpForNextLevel(currentLevel);

            return ResponseEntity.ok(new MinigamePageData(user, character, expToNext));
        } catch (Exception e) {
            logger.error("Error loading minigame page for user ID: {}", userDetails.getUser().getUserId(), e);
            return ResponseEntity.status(500).body("Không thể tải trang minigame: " + e.getMessage());
        }
    }

    @PostMapping("/adventure")
    public ApiResponse<MinigameAdventureResponse> adventure() {
        try {
            return minigameService.doAdventure();
        } catch (Exception e) {
            logger.error("Lỗi khi phiêu lưu", e);
            return ApiResponse.error("Lỗi khi phiêu lưu: " + e.getMessage());
        }
    }

    @PostMapping("/rest")
    public ApiResponse<MinigameDataDTO> rest() {
        try {
            return minigameService.doRest();
        } catch (Exception e) {
            logger.error("Lỗi khi nghỉ ngơi", e);
            return ApiResponse.error("Lỗi khi nghỉ ngơi: " + e.getMessage());
        }
    }
}