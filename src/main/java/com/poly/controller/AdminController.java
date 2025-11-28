package com.poly.controller;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize; 
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.poly.dto.AdminSummaryDTO; 
import com.poly.model.Item;
import com.poly.model.MarketListing;
import com.poly.model.Role;
import com.poly.model.User;
import com.poly.repository.ItemRepository;
import com.poly.repository.MarketListingRepository;
import com.poly.repository.RoleRepository;
import com.poly.repository.UserRepository;
import com.poly.repository.WalletRepository; 
import com.poly.security.CustomUserDetails;

import jakarta.validation.Valid;
@RestController
@RequestMapping("/api/v1/admin")
// 💡 FIX LỖI PHÂN QUYỀN: Thay hasRole('Admin') bằng hasAuthority('ROLE_ADMIN')
@PreAuthorize("hasAuthority('ROLE_ADMIN')") 
public class AdminController {

    @Autowired private UserRepository userRepository;
    @Autowired private ItemRepository itemRepository;
    @Autowired private MarketListingRepository marketListingRepository;
    @Autowired private RoleRepository roleRepository;
    
    @Autowired private WalletRepository walletRepository;
// === API CHO TRANG TỔNG QUAN (DASHBOARD) ===
    @GetMapping("/summary")
    public ResponseEntity<AdminSummaryDTO> getAdminSummary() {
        
        long totalUsers = userRepository.count();
        long totalItems = itemRepository.count();
        
        // Cần có hàm countByStatus("Active") trong MarketListingRepository
        long activeListings = marketListingRepository.countByStatus("Active");
        // Cần có hàm sumTotalPlayerGold() trong WalletRepository
        Double totalGold = walletRepository.sumTotalPlayerGold();
        AdminSummaryDTO summary = new AdminSummaryDTO(
            totalUsers,
            totalItems,
            activeListings,
            totalGold != null ? totalGold : 0.0
        );
        return ResponseEntity.ok(summary);
    }

    // === USER CRUD ===
    @GetMapping("/users")
    public ResponseEntity<List<User>> getAllUsers() {
        List<User> users = userRepository.findAll();
        return ResponseEntity.ok(users);
    }

    @PostMapping("/users/{id}/toggle-status")
    public ResponseEntity<?> toggleUserStatus(@PathVariable Integer id, @AuthenticationPrincipal CustomUserDetails admin) {
        if (id.equals(admin.getUser().getUserId())) {
            return ResponseEntity.badRequest().body(Map.of("message", "Không thể tự vô hiệu hóa tài khoản của mình!"));
        }
        User user = userRepository.findById(id).orElseThrow(() -> new RuntimeException("Không tìm thấy User"));
        // Sử dụng setter/getter chuẩn của Lombok
        user.setActive(!user.getActive()); 

        userRepository.save(user);
        return ResponseEntity.ok(user);
    }

    @PostMapping("/users/{id}/change-role")
    public ResponseEntity<?> changeUserRole(@PathVariable Integer id, @RequestParam String roleName, @AuthenticationPrincipal CustomUserDetails admin) {
        if (id.equals(admin.getUser().getUserId())) {
            return ResponseEntity.badRequest().body(Map.of("message", "Không thể tự thay đổi quyền của mình!"));
        }
        User user = userRepository.findById(id).orElseThrow(() -> new RuntimeException("Không tìm thấy User"));
        // Lấy Role mới (Giả định RoleName là chính xác)
        Role newRole = roleRepository.findByRoleName(roleName).orElseThrow(() -> new RuntimeException("Không tìm thấy Role"));
        user.setRole(newRole);
        userRepository.save(user);
        return ResponseEntity.ok(user);
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<?> deleteUser(@PathVariable Integer id, @AuthenticationPrincipal CustomUserDetails admin) {
        if (id.equals(admin.getUser().getUserId())) {
            return ResponseEntity.badRequest().body(Map.of("message", "Không thể tự xóa tài khoản của mình!"));
        }
        User user = userRepository.findById(id).orElseThrow(() -> new RuntimeException("Không tìm thấy User"));
        userRepository.delete(user);
        return ResponseEntity.ok(Map.of("message", "Đã xóa User " + user.getUsername() + " thành công."));
    }

    // === ITEM CRUD ===
    @GetMapping("/items")
    public ResponseEntity<List<Item>> getAllItems() {
        List<Item> items = itemRepository.findAll();
        return ResponseEntity.ok(items);
    }

    @PostMapping("/items")
    public ResponseEntity<Item> createItem(@Valid @RequestBody Item newItem, @AuthenticationPrincipal CustomUserDetails admin) {
        newItem.setCreatedBy(admin.getUser().getUserId());
        newItem.setCreatedAt(LocalDateTime.now());
        // Đảm bảo không có trường null
        if (newItem.getBasePrice() == null) newItem.setBasePrice(java.math.BigDecimal.ZERO);
        if (newItem.getGameAtk() == null) newItem.setGameAtk(0);
        if (newItem.getGameDef() == null) newItem.setGameDef(0);
        if (newItem.getGameHeal() == null) newItem.setGameHeal(0);

        Item savedItem = itemRepository.save(newItem);
        return ResponseEntity.ok(savedItem);
    }

    @PutMapping("/items/{id}")
    public ResponseEntity<Item> updateItem(@PathVariable Integer id, @Valid @RequestBody Item itemDetails) {
        Item item = itemRepository.findById(id).orElseThrow(() -> new RuntimeException("Không tìm thấy Item"));
        // Cập nhật các trường
        item.setName(itemDetails.getName());
        item.setDescription(itemDetails.getDescription());
        item.setRarity(itemDetails.getRarity());
        item.setBasePrice(itemDetails.getBasePrice());
        item.setItemCategory(itemDetails.getItemCategory());
        item.setGameSlot(itemDetails.getGameSlot());
        item.setGameAtk(itemDetails.getGameAtk());
        item.setGameDef(itemDetails.getGameDef());
        item.setGameHeal(itemDetails.getGameHeal());
        item.setImageUrl(itemDetails.getImageUrl());
        
        Item updatedItem = itemRepository.save(item);
        return ResponseEntity.ok(updatedItem);
    }

    @DeleteMapping("/items/{id}")
    public ResponseEntity<?> deleteItem(@PathVariable Integer id) {
        Item item = itemRepository.findById(id).orElseThrow(() -> new RuntimeException("Không tìm thấy Item"));
        try {
            itemRepository.delete(item);
        } catch (Exception e) {
             return ResponseEntity.badRequest().body(Map.of("message", "Không thể xóa Item. Nó đang được sử dụng ở Market hoặc Kho đồ."));
        }
        return ResponseEntity.ok(Map.of("message", "Đã xóa Item " + item.getName() + " thành công."));
    }


    // === LISTING CRUD ===
    @GetMapping("/listings")
    public ResponseEntity<List<MarketListing>> getAllListings() {
        List<MarketListing> listings = marketListingRepository.findAll();
        return ResponseEntity.ok(listings);
    }

    @DeleteMapping("/listings/{id}")
    public ResponseEntity<?> deleteListing(@PathVariable Integer id) {
        MarketListing listing = marketListingRepository.findById(id).orElseThrow(() -> new RuntimeException("Không tìm thấy Listing"));
        marketListingRepository.delete(listing);
        return ResponseEntity.ok(Map.of("message", "Đã xóa Listing " + id + " thành công."));
    }
}