package com.poly.controller;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity; // <-- THÊM
import org.springframework.web.bind.annotation.GetMapping; // <-- THÊM
import org.springframework.web.bind.annotation.PathVariable; // <-- THÊM
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.poly.dto.ApiResponse;
import com.poly.dto.GatheringPageDTO; // <-- THÊM
import com.poly.dto.GatheringResponseDTO;
import com.poly.service.GatheringService;
@RestController
@RequestMapping("/api/v1/gathering") // <-- ĐÃ SỬA
public class GatheringApiController {

    @Autowired
    private GatheringService gatheringService;
// === FIX: BỔ SUNG HÀM GET ĐỂ TẢI TRANG ===
    @GetMapping("/{resourceType}")
    public ResponseEntity<GatheringPageDTO> getGatheringPageData(@PathVariable String resourceType) {
         try {
            GatheringPageDTO data = gatheringService.getGatheringPageData(resourceType);
            return ResponseEntity.ok(data);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(null);
        }
    }
    // === KẾT THÚC FIX ===

    @PostMapping("/gather")
    public ApiResponse<GatheringResponseDTO> gather(@RequestParam String resourceType) {
        try {
            return gatheringService.doGather(resourceType);
        } catch (Exception e) {
            return ApiResponse.error("Lỗi khi thu thập: " + e.getMessage());
        }
    }
}