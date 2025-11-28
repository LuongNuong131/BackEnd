package com.poly.service;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.Random;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.poly.dto.ApiResponse;
import com.poly.dto.MinigameAdventureResponse;
import com.poly.dto.MinigameDataDTO;
import com.poly.model.CharacterGame;
import com.poly.model.Enemy;
import com.poly.model.User;
import com.poly.model.Wallet;
import com.poly.repository.CharacterGameRepository;
import com.poly.repository.EnemyRepository;
import com.poly.repository.UserRepository;
import com.poly.repository.WalletRepository;

@Service
public class MinigameService {

    private static final Logger logger = LoggerFactory.getLogger(MinigameService.class); // [cite: 958, 959]
    private final Random random = new Random(); // [cite: 959]

    // --- Configuration ---
    private static final int ADVENTURE_ENERGY_COST = 10; // [cite: 959, 960]
    private static final int REST_ENERGY_GAIN = 20; // [cite: 960]
    private static final int REST_HP_GAIN = 10; // [cite: 960, 961]
    // Encounter Probabilities
    private static final double ENEMY_CHANCE = 0.20; // [cite: 961, 962]
    private static final double RESOURCE_CHANCE = 0.40; // [cite: 962, 963]
    private static final double GOLD_CHANCE = 0.25; // [cite: 963, 964]
    // Remaining 15% is EXP_CHANCE


    @Autowired private UserRepository userRepository; // [cite: 964]
    @Autowired private CharacterGameRepository characterGameRepo; // [cite: 965]
    @Autowired private WalletRepository walletRepo; // [cite: 965]
    @Autowired private EnemyRepository enemyRepo; // [cite: 965]
    @Autowired private CharacterService characterService; // [cite: 966]

    private User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication(); // [cite: 967]
        String username = auth.getName();
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username)); // [cite: 968, 969]
    }

    /**
     * Handles the "Adventure" action. Deducts energy, determines encounter,
     * updates state (if gold/exp found), and returns encounter details.
     */
    @Transactional
    public ApiResponse<MinigameAdventureResponse> doAdventure() {
        User user = getCurrentUser(); // [cite: 971, 972]

        // === FIX: KIỂM TRA CHARACTER "XỊN" ===
        Optional<CharacterGame> characterOpt = characterGameRepo.findFirstByUserIdOrderByCharacterIdAsc(user.getUserId()); // [cite: 972, 973]
        if (characterOpt.isEmpty()) {
            logger.error("NGHIÊM TRỌNG: User {} (ID: {}) không có character khi phiêu lưu!", user.getUsername(), user.getUserId()); // [cite: 973, 974]
            return ApiResponse.error("Lỗi dữ liệu: Không tìm thấy nhân vật của bạn!"); // [cite: 974, 975]
        }
        CharacterGame character = characterOpt.get(); // [cite: 975, 976]
        // === KẾT THÚC FIX ===

        Wallet wallet = walletRepo.findByUser_UserId(user.getUserId())
                .orElseThrow(() -> new RuntimeException("Wallet not found")); // [cite: 976, 977]

        // 1. Check Energy
        if (character.getEnergy() < ADVENTURE_ENERGY_COST) {
            logger.warn("User {} tried to adventure with insufficient energy.", user.getUsername()); // [cite: 977, 978]
            return ApiResponse.error("Không đủ năng lượng! Hãy nghỉ ngơi."); // [cite: 978]
        }
        character.setEnergy(character.getEnergy() - ADVENTURE_ENERGY_COST); // [cite: 978, 979]
        logger.debug("User {} starts adventure, energy reduced to {}", user.getUsername(), character.getEnergy()); // [cite: 979]

        double encounterRoll = random.nextDouble(); // [cite: 979, 980]
        MinigameAdventureResponse response = new MinigameAdventureResponse();
        boolean stateChanged = true; // Assume state changed initially (energy deduction) // [cite: 980]

        // 2. Determine Encounter Type
        if (encounterRoll < ENEMY_CHANCE) { // Enemy Encounter // [cite: 980, 981]
            Enemy enemy = enemyRepo.findRandomEnemy()
                    .orElseThrow(() -> new RuntimeException("Không có quái vật nào trong CSDL!")); // [cite: 981]
            response.setMessage("Bạn gặp " + enemy.getName() + "!"); // [cite: 981]
            response.setEncounterIcon(enemy.getEmojiIcon()); // [cite: 981]
            response.setEncounterRedirect("/battle/" + enemy.getEnemyId()); // [cite: 981, 982]
            logger.info("User {} encountered enemy {}", user.getUsername(), enemy.getName()); // [cite: 982, 983]

        } else if (encounterRoll < ENEMY_CHANCE + RESOURCE_CHANCE) { // Resource Encounter // [cite: 983]
            String[] resources = {"stone", "wood", "fish", "ore"}; // [cite: 983, 984]
            String[] icons = {"🪨", "🌲", "🐟", "⛏️"}; // [cite: 984, 985]
            int index = random.nextInt(resources.length); // [cite: 985]
            String foundResource = resources[index];

            response.setMessage("Bạn tìm thấy khu vực có " + getResourceName(foundResource) + "!"); // [cite: 985, 986]
            response.setEncounterIcon(icons[index]); // [cite: 986]
            response.setEncounterRedirect("/gathering/" + foundResource); // [cite: 986]
            logger.info("User {} found resource node: {}", user.getUsername(), foundResource); // [cite: 986, 987]

        } else if (encounterRoll < ENEMY_CHANCE + RESOURCE_CHANCE + GOLD_CHANCE) { // Gold Found // [cite: 987]
            int goldGained = random.nextInt(11) + 10; // [cite: 988]
            wallet.setBalance(wallet.getBalance().add(new BigDecimal(goldGained))); // [cite: 988]
            walletRepo.save(wallet); // [cite: 988, 989]
            response.setMessage("Bạn nhặt được " + goldGained + " vàng!"); // [cite: 989, 990]
            response.setEncounterIcon("🪙"); // [cite: 990]
            logger.info("User {} found {} gold", user.getUsername(), goldGained); // [cite: 990]

        } else { // EXP Found
            int expGained = random.nextInt(21) + 15; // [cite: 991]
            character.setExperience(character.getExperience() + expGained); // [cite: 991, 992]
            response.setMessage("Bạn nhận được " + expGained + " EXP!"); // [cite: 992]
            response.setEncounterIcon("✨"); // [cite: 992]
            logger.info("User {} gained {} EXP", user.getUsername(), expGained); // [cite: 993]
            
            // Kiểm tra và xử lý lên cấp
            boolean leveledUp = characterService.checkAndProcessLevelUp(character.getCharacterId()); // [cite: 993]
            if (leveledUp) {
                CharacterGame updatedCharacter = characterGameRepo.findById(character.getCharacterId()).orElse(character); // [cite: 993, 994]
                response.setMessage(response.getMessage() + String.format(" Chúc mừng lên cấp %d!", updatedCharacter.getLevel())); // [cite: 994]
                 stateChanged = false; // [cite: 994, 995]
            }
        }

        if (stateChanged) {
             characterGameRepo.save(character); // [cite: 995, 996]
        }

        long expToNext = characterService.calculateExpForNextLevel(character.getLevel()); // [cite: 996]
        response.setUpdatedStats(MinigameDataDTO.from(character, wallet.getBalance(), expToNext)); // [cite: 997]
        return ApiResponse.success(response.getMessage(), response); // [cite: 997]
    }

    /**
     * Handles the "Rest" action. Recovers HP and Energy.
     */
    @Transactional
    public ApiResponse<MinigameDataDTO> doRest() {
        User user = getCurrentUser(); // [cite: 998, 999]

        // === FIX: KIỂM TRA CHARACTER "XỊN" ===
        Optional<CharacterGame> characterOpt = characterGameRepo.findFirstByUserIdOrderByCharacterIdAsc(user.getUserId()); // [cite: 999, 1000]
        if (characterOpt.isEmpty()) {
            logger.error("NGHIÊM TRỌNG: User {} (ID: {}) không có character khi nghỉ ngơi!", user.getUsername(), user.getUserId()); // [cite: 1000, 1001]
            return ApiResponse.error("Lỗi dữ liệu: Không tìm thấy nhân vật của bạn!"); // [cite: 1001, 1002]
        }
        CharacterGame character = characterOpt.get(); // [cite: 1002, 1003]
        // === KẾT THÚC FIX ===
        
        Wallet wallet = walletRepo.findByUser_UserId(user.getUserId()).orElseThrow(); // [cite: 1003, 1004]
        
        boolean alreadyFull = character.getEnergy() >= character.getMaxEnergy() &&
                              character.getHealth() >= character.getMaxHealth(); // [cite: 1004, 1005]
        long expToNext = characterService.calculateExpForNextLevel(character.getLevel()); // [cite: 1005]
        
        if (alreadyFull) {
            logger.debug("User {} attempted to rest while already full.", user.getUsername()); // [cite: 1005, 1006]
            return ApiResponse.success("Năng lượng và Máu đã đầy!", MinigameDataDTO.from(character, wallet.getBalance(), expToNext)); // [cite: 1006, 1007]
        }

        int energyGained = Math.min(REST_ENERGY_GAIN, character.getMaxEnergy() - character.getEnergy()); // [cite: 1007, 1008]
        int hpGained = Math.min(REST_HP_GAIN, character.getMaxHealth() - character.getHealth()); // [cite: 1008]

        character.setEnergy(character.getEnergy() + energyGained); // [cite: 1008]
        character.setHealth(character.getHealth() + hpGained); // [cite: 1008]

        characterGameRepo.save(character); // [cite: 1009]
        logger.info("User {} rested. Gained {} energy, {} HP.", user.getUsername(), energyGained, hpGained); // [cite: 1009, 1010]
        
        return ApiResponse.success(String.format("Nghỉ ngơi... +%d Energy, +%d HP", energyGained, hpGained),
                                MinigameDataDTO.from(character, wallet.getBalance(), expToNext)); // [cite: 1010, 1011]
    }

    // Helper to get resource name for messages
    private String getResourceName(String resourceType) {
        return switch (resourceType) {
            case "stone" -> "Đá"; // [cite: 1012]
            case "wood" -> "Gỗ"; // [cite: 1012]
            case "fish" -> "Cá"; // [cite: 1012]
            case "ore" -> "Quặng"; // [cite: 1012]
            default -> "Tài nguyên";
        };
    }
}