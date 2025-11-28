package com.poly.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.poly.dto.ApiResponse;
import com.poly.dto.BattleActionResponseDTO;
import com.poly.dto.BattleStateDTO;
import com.poly.service.BattleService;
@RestController
@RequestMapping("/api/v1/battle") // <-- ĐÃ SỬA
public class BattleApiController {

    @Autowired
    private BattleService battleService;
// === FIX: BỔ SUNG HÀM GET ĐỂ TẢI TRANG ===
    @GetMapping("/{enemyId}")
    public ResponseEntity<BattleStateDTO> getBattleState(@PathVariable Integer enemyId) {
        try {
            BattleStateDTO data = battleService.getBattleState(enemyId);
            return ResponseEntity.ok(data);
        } catch (Exception e) {
            // Hoặc trả về một lỗi 404/500 tùy ý
            return ResponseEntity.status(500).body(null);
        }
    }
    // === KẾT THÚC FIX ===

    @PostMapping("/attack")
    public ApiResponse<BattleActionResponseDTO> attack(
            @RequestParam Integer enemyId,
            @RequestParam Integer enemyHp) { // Current enemy HP from frontend
        try {
            return battleService.doAttack(enemyId, enemyHp);
        } catch (Exception e) {
            return ApiResponse.error("Lỗi khi tấn công: " + e.getMessage());
        }
    }

    @PostMapping("/use-item")
    public ApiResponse<BattleActionResponseDTO> useItem(
            @RequestParam Integer userItemId,
            @RequestParam Integer enemyId,
            @RequestParam Integer enemyHp) { // Current enemy HP from frontend
         try {
             return battleService.doUseItem(userItemId, enemyId, enemyHp);
         } catch (Exception e) {
             return ApiResponse.error("Lỗi khi dùng vật phẩm: " + e.getMessage());
         }
    }

    @PostMapping("/flee")
    public ApiResponse<BattleActionResponseDTO> flee() {
        BattleActionResponseDTO response = new BattleActionResponseDTO();
        response.setBattleStatus(3); // 3 = Fled
        response.addLog("Bạn đã bỏ chạy!");
        return ApiResponse.success("Bỏ chạy thành công", response);
    }
}