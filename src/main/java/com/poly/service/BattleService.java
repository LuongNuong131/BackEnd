package com.poly.service;

import java.math.BigDecimal;
import java.util.List;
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
import com.poly.dto.BattleActionResponseDTO;
import com.poly.dto.BattleStateDTO;
import com.poly.dto.EffectiveStatsDTO;
import com.poly.model.CharacterGame;
import com.poly.model.Enemy;
import com.poly.model.Item;
import com.poly.model.User;
import com.poly.model.UserItem;
import com.poly.model.Wallet;
import com.poly.repository.CharacterGameRepository;
import com.poly.repository.EnemyRepository;
import com.poly.repository.UserItemRepository;
import com.poly.repository.UserRepository;
import com.poly.repository.WalletRepository;

@Service
public class BattleService {

    private static final Logger logger = LoggerFactory.getLogger(BattleService.class); // [cite: 660, 661]
    private final Random random = new Random(); // [cite: 664]

    @Autowired private UserRepository userRepository; // [cite: 664]
    @Autowired private CharacterGameRepository characterGameRepo; // [cite: 664, 665]
    @Autowired private EnemyRepository enemyRepo; // [cite: 665]
    @Autowired private WalletRepository walletRepo; // [cite: 665]
    @Autowired private UserItemRepository userItemRepo; // [cite: 665, 666]
    @Autowired private CharacterService characterService; // [cite: 666]

    private User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication(); // [cite: 666]
        String username = auth.getName();
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username)); // [cite: 667, 668]
    }

    private CharacterGame getCharacter(Integer userId) {
        return characterGameRepo.findFirstByUserIdOrderByCharacterIdAsc(userId)
                .orElseThrow(() -> new RuntimeException("Character not found for user ID: " + userId)); // [cite: 668, 669]
    }

    @Transactional(readOnly = true)
    public BattleStateDTO getBattleState(Integer enemyId) {
        User user = getCurrentUser(); // [cite: 669, 670]
        CharacterGame character = getCharacter(user.getUserId()); // [cite: 670]
        Enemy enemy = enemyRepo.findById(enemyId)
                .orElseThrow(() -> new RuntimeException("Enemy not found with ID: " + enemyId)); // [cite: 670, 671]
        
        EffectiveStatsDTO effectiveStats = characterService.getEffectiveStats(character.getCharacterId()); // [cite: 671]
        List<UserItem> potions = userItemRepo.findByUser_UserIdAndItem_ItemCategoryAndQuantityGreaterThan(user.getUserId(), "potion", 0); // [cite: 671]

        logger.info("Starting battle for user {} against enemy {}", user.getUsername(), enemy.getName()); // [cite: 671, 672]
        return BattleStateDTO.from(character, enemy, effectiveStats, potions); // [cite: 672]
    }

    @Transactional
    public ApiResponse<BattleActionResponseDTO> doAttack(Integer enemyId, Integer currentEnemyHp) {
        User user = getCurrentUser(); // [cite: 672, 673]
        CharacterGame character = getCharacter(user.getUserId()); // [cite: 673]
        Enemy enemy = enemyRepo.findById(enemyId).orElseThrow(() -> new RuntimeException("Enemy not found")); // [cite: 673, 674]
        Wallet wallet = walletRepo.findByUser_UserId(user.getUserId()).orElseThrow(() -> new RuntimeException("Wallet not found")); // [cite: 674]

        BattleActionResponseDTO response = new BattleActionResponseDTO(); // [cite: 674]
        EffectiveStatsDTO playerStats = characterService.getEffectiveStats(character.getCharacterId()); // [cite: 674, 675]

        // 1. Player attacks enemy
        int playerDmg = Math.max(1, playerStats.getAtk() - enemy.getDef()); // [cite: 675, 676]
        currentEnemyHp = Math.max(0, currentEnemyHp - playerDmg); // [cite: 676]
        response.addLog(String.format("⚔️ Bạn tấn công %s, gây %d sát thương!", enemy.getName(), playerDmg)); // [cite: 676]
        response.setEnemyHp(currentEnemyHp); // [cite: 676]

        // 2. Check if enemy is defeated
        if (currentEnemyHp <= 0) {
            return handleVictory(character, enemy, wallet, response); // [cite: 677]
        }

        // 3. Enemy attacks player
        int enemyDmg = Math.max(1, enemy.getAtk() - playerStats.getDef()); // [cite: 678, 679]
        character.setHealth(Math.max(0, character.getHealth() - enemyDmg)); // [cite: 679]
        response.addLog(String.format("👹 %s tấn công, bạn nhận %d sát thương!", enemy.getName(), enemyDmg)); // [cite: 679, 680]
        response.setPlayerHp(character.getHealth()); // [cite: 680]

        // 4. Check if player is defeated
        if (character.getHealth() <= 0) {
            response.addLog("💀 Bạn đã bị đánh bại!"); // [cite: 680, 681]
            response.setBattleStatus(2); // Status: Lost // [cite: 681]
            character.setHealth(1); // Respawn with 1 HP // [cite: 681, 682]
        }

        if (response.getBattleStatus() == 0 || response.getBattleStatus() == 2) {
             characterGameRepo.save(character); // [cite: 682, 683]
        }

        logger.debug("Attack turn completed. Player HP: {}, Enemy HP: {}", character.getHealth(), currentEnemyHp); // [cite: 683, 684]
        return ApiResponse.success("Lượt đánh thành công", response); // [cite: 684]
    }

    @Transactional
    public ApiResponse<BattleActionResponseDTO> doUseItem(Integer userItemId, Integer enemyId, Integer currentEnemyHp) {
        User user = getCurrentUser(); // [cite: 684, 685]
        CharacterGame character = getCharacter(user.getUserId()); // [cite: 685]
        Enemy enemy = enemyRepo.findById(enemyId).orElseThrow(() -> new RuntimeException("Enemy not found")); // [cite: 685, 686]
        UserItem userItem = userItemRepo.findById(userItemId)
                .orElseThrow(() -> new RuntimeException("Vật phẩm không tồn tại trong kho đồ!")); // [cite: 686, 687]

        if (!userItem.getUser().getUserId().equals(user.getUserId())) {
            return ApiResponse.error("Không có quyền sử dụng vật phẩm này!"); // [cite: 687, 688]
        }

        // === FIX: Đảm bảo cast userItem.getItem() sang Item an toàn ===
        if (!(userItem.getItem() instanceof Item)) {
            logger.error("Lỗi nghiêm trọng: userItem.getItem() không phải là instance của Item. ID: {}", userItemId); // [cite: 688, 689]
            return ApiResponse.error("Lỗi dữ liệu vật phẩm!"); // [cite: 689]
        }
        Item item = (Item) userItem.getItem(); // [cite: 689, 690]
        // === KẾT THÚC FIX ===

        if (!"potion".equalsIgnoreCase(item.getItemCategory())) {
            return ApiResponse.error("Vật phẩm này không phải là Potion!"); // [cite: 690, 691]
        }
        if (userItem.getQuantity() <= 0) {
            return ApiResponse.error("Đã hết " + item.getName() + "!"); // [cite: 691, 692]
        }
        if (character.getHealth() >= character.getMaxHealth()) {
            return ApiResponse.error("Máu đã đầy!"); // [cite: 692, 693]
        }

        BattleActionResponseDTO response = new BattleActionResponseDTO(); // [cite: 693, 694]

        // 1. Apply Potion effect
        int healAmount = item.getGameHeal() != null ? item.getGameHeal() : 0; // [cite: 694, 695]
        int actualHeal = Math.min(healAmount, character.getMaxHealth() - character.getHealth()); // [cite: 695]
        character.setHealth(character.getHealth() + actualHeal); // [cite: 695, 696]
        response.addLog(String.format("💊 Bạn dùng %s, hồi %d HP!", item.getName(), actualHeal)); // [cite: 696]

        // 2. Consume Potion
        userItem.setQuantity(userItem.getQuantity() - 1); // [cite: 696, 697]
        response.setUserItemId(userItemId); // [cite: 697]
        response.setUpdatedPotionQty(userItem.getQuantity()); // [cite: 697]
        
        if (userItem.getQuantity() <= 0) {
            userItemRepo.delete(userItem); // [cite: 697, 698]
            logger.info("Deleted empty potion stack: {}", item.getName()); // [cite: 698]
        } else {
            userItemRepo.save(userItem); // [cite: 698, 699]
        }

        // 3. Enemy attacks player
        EffectiveStatsDTO playerStats = characterService.getEffectiveStats(character.getCharacterId()); // [cite: 699, 700]
        int enemyDmg = Math.max(1, enemy.getAtk() - playerStats.getDef()); // [cite: 700, 701]
        character.setHealth(Math.max(0, character.getHealth() - enemyDmg)); // [cite: 701]
        response.addLog(String.format("👹 %s tấn công khi bạn đang dùng item, nhận %d sát thương!", enemy.getName(), enemyDmg)); // [cite: 701, 702]

        // 4. Update response HP and check defeat
        response.setPlayerHp(character.getHealth()); // [cite: 702]
        response.setEnemyHp(currentEnemyHp); // [cite: 702]

        if (character.getHealth() <= 0) {
            response.addLog("💀 Bạn đã bị đánh bại ngay sau khi dùng Potion!"); // [cite: 703, 704]
            response.setBattleStatus(2); // Lost // [cite: 704]
            character.setHealth(1); // Respawn // [cite: 704, 705]
        }

        characterGameRepo.save(character); // [cite: 705, 706]
        logger.debug("Use Item turn completed. Player HP: {}, Enemy HP: {}", character.getHealth(), currentEnemyHp); // [cite: 706]
        return ApiResponse.success("Dùng vật phẩm thành công", response); // [cite: 707]
    }

    @Transactional
    private ApiResponse<BattleActionResponseDTO> handleVictory(CharacterGame character, Enemy enemy, Wallet wallet, BattleActionResponseDTO response) {
        response.addLog("🎉 " + enemy.getName() + " đã bị đánh bại!"); // [cite: 707, 708]
        response.setBattleStatus(1); // Status: Won // [cite: 708]

        int expGained = 0; // [cite: 708, 709]
        if (enemy.getRewardExpMin() != null && enemy.getRewardExpMax() != null && enemy.getRewardExpMax() >= enemy.getRewardExpMin()) {
             expGained = random.nextInt(enemy.getRewardExpMax() - enemy.getRewardExpMin() + 1) + enemy.getRewardExpMin(); // [cite: 709, 710]
        }

        int goldGained = 0; // [cite: 710, 711]
        if(enemy.getRewardGoldMin() != null && enemy.getRewardGoldMax() != null && enemy.getRewardGoldMax() >= enemy.getRewardGoldMin()){
             goldGained = random.nextInt(enemy.getRewardGoldMax() - enemy.getRewardGoldMin() + 1) + enemy.getRewardGoldMin(); // [cite: 711, 712]
        }

        character.setExperience(character.getExperience() + expGained); // [cite: 712]
        wallet.setBalance(wallet.getBalance().add(new BigDecimal(goldGained))); // [cite: 712]

        boolean leveledUp = characterService.checkAndProcessLevelUp(character.getCharacterId()); // [cite: 712]

        response.setRewardExp(expGained); // [cite: 712, 713]
        response.setRewardGold(new BigDecimal(goldGained)); // [cite: 713]
        response.addLog(String.format("Bạn nhận được %d EXP và %d Vàng!", expGained, goldGained)); // [cite: 713]

        if (leveledUp) {
             CharacterGame updatedCharacter = characterGameRepo.findById(character.getCharacterId()).orElse(character); // [cite: 714, 715]
             response.addLog(String.format("✨ CHÚC MỪNG BẠN ĐÃ LÊN CẤP %d! Bạn nhận được điểm nâng cấp.", updatedCharacter.getLevel())); // [cite: 715, 716]
        } else {
             characterGameRepo.save(character); // [cite: 716, 717]
        }

        walletRepo.save(wallet); // [cite: 717]

        logger.info("User {} defeated enemy {} and gained {} EXP, {} Gold. Leveled up: {}",
                 character.getUser().getUsername(), enemy.getName(), expGained, goldGained, leveledUp); // [cite: 717, 718]
        return ApiResponse.success("Chiến thắng!", response); // [cite: 718]
     }
}