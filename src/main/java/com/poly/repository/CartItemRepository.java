package com.poly.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.poly.model.CartItem;

@Repository
public interface CartItemRepository extends JpaRepository<CartItem, Integer> {
    List<CartItem> findByUser_UserIdOrderByAddedAtDesc(Integer userId);
    Optional<CartItem> findByUser_UserIdAndMarketListing_ListingId(Integer userId, Integer listingId);
    void deleteByUser_UserId(Integer userId);
}