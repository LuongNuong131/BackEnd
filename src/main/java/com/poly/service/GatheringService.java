package com.poly.service;

import java.math.BigDecimal;
import java.util.Map;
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
import com.poly.dto.GatheringPageDTO;
import com.poly.dto.GatheringResponseDTO;
import com.poly.model.CharacterGame;
import com.poly.model.CharacterGathering;
import com.poly.model.Item;
import com.poly.model.User;
import com.poly.model.UserItem;
import com.poly.model.Wallet;
import com.poly.repository.CharacterGameRepository;
import com.poly.repository.CharacterGatheringRepository;
import com.poly.repository.ItemRepository;
import com.poly.repository.UserItemRepository;
import com.poly.repository.UserRepository;
import com.poly.repository.WalletRepository;

@Service
public class GatheringService {

    private static final Logger logger = LoggerFactory.getLogger(GatheringService.class); 
    private final Random random = new Random(); 

    private static final int BASE_GATHERING_ENERGY_COST = 5; 
    private static final int BASE_GATHERING_EXP_GAIN = 10; 
    private static final double BASE_GATHERING_EXP_FOR_LEVEL = 50.0; 
    private static final double GATHERING_EXP_GROWTH_RATE = 1.2; 

    // Tên Item phải khớp với DB: Đá thô, Gỗ mục, Cá nhỏ, Quặng Sắt
    private static final Map<String, String> RESOURCE_TO_ITEM_NAME = Map.of(
            "stone", "Đá thô", 
            "wood", "Gỗ mục", 
            "fish", "Cá nhỏ", 
            "ore", "Quặng Sắt" 
    ); 
    private static final Map<String, String> RESOURCE_TO_ICON = Map.of(
            "stone", "🪨",
            "wood", "🌲",
            "fish", "🐟",
            "ore", "⛏️"
    ); 

    @Autowired private UserRepository userRepository; 
    @Autowired private CharacterGameRepository characterGameRepo; 
    @Autowired private CharacterGatheringRepository gatheringRepo; 
    @Autowired private WalletRepository walletRepo; 
    @Autowired private ItemRepository itemRepo; 
    @Autowired private UserItemRepository userItemRepo; 
    @Autowired private CharacterService characterService; 

    private User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication(); 
        String username = auth.getName();
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username)); 
    }

    @Transactional(readOnly = true)
    public GatheringPageDTO getGatheringPageData(String resourceType) {
        User user = getCurrentUser(); 
        
        // KIỂM TRA CHARACTER
        CharacterGame character = characterGameRepo.findFirstByUserIdOrderByCharacterIdAsc(user.getUserId())
                .orElseThrow(() -> new RuntimeException("Lỗi dữ liệu: Không tìm thấy nhân vật của user ID: " + user.getUserId())); 

        Wallet wallet = walletRepo.findByUser_UserId(user.getUserId())
                .orElseThrow(() -> new RuntimeException("Wallet not found")); 

        // Lấy thông tin cấp độ kỹ năng khai thác
        CharacterGathering cg = gatheringRepo.findByCharacter_CharacterIdAndResourceType(
                character.getCharacterId(), resourceType)
                .orElseThrow(() -> new RuntimeException("Lỗi dữ liệu: Kỹ năng thu thập '" + resourceType + "' chưa được khởi tạo cho nhân vật.")); 

        String itemName = RESOURCE_TO_ITEM_NAME.getOrDefault(resourceType, "Unknown Resource Item"); 
        
        // TÌM ITEM THEO TÊN
        Item item = itemRepo.findByNameIgnoreCase(itemName)
                .orElseThrow(() -> new RuntimeException("Lỗi dữ liệu: Vật phẩm '" + itemName + "' tương ứng với tài nguyên '" + resourceType + "' không tồn tại trong bảng Item.")); 
        
        String icon = RESOURCE_TO_ICON.getOrDefault(resourceType, "❓"); 

        logger.debug("Loading gathering page for user {}, resource {}", user.getUsername(), resourceType); 
        // Sử dụng DTO Factory method
        return GatheringPageDTO.from(cg, item, character, wallet, icon, characterService); 
    }

    @Transactional
    public ApiResponse<GatheringResponseDTO> doGather(String resourceType) {
        User user = getCurrentUser(); 

        Optional<CharacterGame> characterOpt = characterGameRepo.findFirstByUserIdOrderByCharacterIdAsc(user.getUserId()); 
        if (characterOpt.isEmpty()) {
            logger.error("NGHIÊM TRỌNG: User {} (ID: {}) không có character khi thu thập!", user.getUsername(), user.getUserId()); 
            return ApiResponse.error("Lỗi dữ liệu: Không tìm thấy nhân vật của bạn!"); 
        }
        CharacterGame character = characterOpt.get(); 
        
        Wallet wallet = walletRepo.findByUser_UserId(user.getUserId()).orElseThrow(); 
        
        // Lấy thông tin cấp độ kỹ năng khai thác
        CharacterGathering cg = gatheringRepo.findByCharacter_CharacterIdAndResourceType(
                character.getCharacterId(), resourceType)
                .orElseThrow(() -> new RuntimeException("Kỹ năng thu thập không tồn tại: " + resourceType)); 

        int energyCost = BASE_GATHERING_ENERGY_COST; 
        if (character.getEnergy() < energyCost) {
            logger.warn("User {} attempted to gather {} with insufficient energy ({} < {})",
                    user.getUsername(), resourceType, character.getEnergy(), energyCost); 
            return ApiResponse.error("Không đủ năng lượng!"); 
        }
        character.setEnergy(character.getEnergy() - energyCost); 

        String itemName = RESOURCE_TO_ITEM_NAME.get(resourceType); 
        Item item = itemRepo.findByNameIgnoreCase(itemName)
                .orElseThrow(() -> new RuntimeException("Item not found: " + itemName)); 
        
        int amount = 1 + random.nextInt(Math.max(1, cg.getLevel() / 2 + 1)); 
        addItemToInventory(user, item, amount); 

        int expGained = BASE_GATHERING_EXP_GAIN * cg.getLevel(); 
        cg.setExp(cg.getExp() + expGained); 

        boolean levelUp = checkGatheringLevelUp(cg); 

        characterGameRepo.save(character); 
        gatheringRepo.save(cg); 

        GatheringResponseDTO response = new GatheringResponseDTO(); 
        response.setMessage(String.format("Bạn nhận được +%d %s, +%d EXP!", amount, itemName, expGained)); 
        response.setLevel(cg.getLevel()); 
        response.setExp(cg.getExp()); 
        response.setLevelUp(levelUp); 
        response.setPlayerEnergy(character.getEnergy()); 
        response.setPlayerGold(wallet.getBalance()); 

        long expNeeded = calculateExpForGatheringNextLevel(cg.getLevel()); 
        response.setExpToNextLevel(expNeeded); 
        double expPercent = (expNeeded > 0) ? Math.min(100.0, (cg.getExp() / (double) expNeeded) * 100.0) : 0.0; 
        response.setExpPercent(expPercent); 

        if (levelUp) {
            response.setMessage(response.getMessage() +
                    String.format(" Kỹ năng %s đã lên cấp %d!", getSkillName(resourceType), cg.getLevel())); 
        }

        logger.info("User {} gathered {}: +{} {}, +{} EXP. Level up: {}",
                user.getUsername(), resourceType, amount, itemName, expGained, levelUp); 
        return ApiResponse.success(response.getMessage(), response); 
    }

    private void addItemToInventory(User user, Item item, int quantity) {
        if (quantity <= 0) return; 
        Optional<UserItem> existingOpt = this.userItemRepo.findByUser_UserIdAndItem_ItemId(
                user.getUserId(), item.getItemId()); 

        if (existingOpt.isPresent()) {
            UserItem ui = existingOpt.get(); 
            ui.setQuantity(ui.getQuantity() + quantity); 
            this.userItemRepo.save(ui); 
            logger.debug("Added {} quantity to existing UserItem {} for user {}",
                    quantity, item.getName(), user.getUsername()); 
        } else {
            UserItem ui = new UserItem(); 
            ui.setUser(user); 
            ui.setItem(item); 
            ui.setQuantity(quantity); 
            this.userItemRepo.save(ui); 
            logger.debug("Created new UserItem {} (x{}) for user {}",
                    item.getName(), quantity, user.getUsername()); 
        }
    }

    private boolean checkGatheringLevelUp(CharacterGathering cg) {
        boolean leveledUp = false; 
        long expNeeded = calculateExpForGatheringNextLevel(cg.getLevel()); 
        int currentExp = cg.getExp(); 

        while (currentExp >= expNeeded) {
            currentExp -= (int)expNeeded; 
            cg.setLevel(cg.getLevel() + 1); 
            leveledUp = true; 
            logger.info("Gathering skill {} leveled up to {} for character {}",
                    cg.getResourceType(), cg.getLevel(), cg.getCharacter().getCharacterId()); 
            expNeeded = calculateExpForGatheringNextLevel(cg.getLevel()); 
        }

        cg.setExp(currentExp); 
        return leveledUp; 
    }

    public long calculateExpForGatheringNextLevel(int currentLevel) {
        if (currentLevel < 1) {
            return (long) BASE_GATHERING_EXP_FOR_LEVEL; 
        }
        double expDouble = BASE_GATHERING_EXP_FOR_LEVEL * Math.pow(GATHERING_EXP_GROWTH_RATE, currentLevel - 1);
        return (long) Math.floor(expDouble); 
    }

    private String getSkillName(String resourceType) {
        return switch (resourceType) {
            case "stone" -> "Đào đá"; 
            case "wood" -> "Chặt gỗ"; 
            case "fish" -> "Câu cá"; 
            case "ore" -> "Khai khoáng"; 
            default -> "Thu thập";
        };
    }
}