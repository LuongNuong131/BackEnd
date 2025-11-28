package com.poly.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query; // <-- ĐÃ THÊM
import org.springframework.stereotype.Repository;

import com.poly.model.User;
import com.poly.model.Wallet;

@Repository
public interface WalletRepository extends JpaRepository<Wallet, Integer> {

    // Find a wallet by the User entity
    Optional<Wallet> findByUser(User user);
    // Find a wallet by the user's ID
    Optional<Wallet> findByUser_UserId(Integer userId);
    
    // === NÂNG CẤP: THÊM HÀM MỚI CHO ADMIN DASHBOARD ===
    /**
     * Tính tổng số dư của tất cả các ví thuộc về User có role là 'Player'.
     * @return Tổng số dư, hoặc null nếu không có player nào.
     */
    @Query("SELECT SUM(w.balance) FROM Wallet w JOIN w.user u WHERE u.role.roleName = 'Player'") // [cite: 620]
    Double sumTotalPlayerGold(); // [cite: 619]
}