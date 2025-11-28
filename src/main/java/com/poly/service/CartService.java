package com.poly.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.poly.dto.ApiResponse;
import com.poly.dto.CartItemDTO;
import com.poly.model.*;
import com.poly.repository.*;

@Service
public class CartService {

    @Autowired private CartItemRepository cartRepo;
    @Autowired private MarketListingRepository listingRepo;
    @Autowired private UserRepository userRepo;
    @Autowired private WalletRepository walletRepo;
    @Autowired private UserItemRepository userItemRepo;

    @Transactional(readOnly = true)
    public List<CartItemDTO> getMyCart(Integer userId) {
        return cartRepo.findByUser_UserIdOrderByAddedAtDesc(userId)
                .stream().map(this::convertToDTO).collect(Collectors.toList());
    }

    @Transactional
    public ApiResponse<String> addToCart(Integer userId, Integer listingId, Integer quantity) {
        MarketListing listing = listingRepo.findById(listingId)
                .orElseThrow(() -> new RuntimeException("Listing không tồn tại!"));

        if (!"Active".equals(listing.getStatus())) {
            return ApiResponse.error("Vật phẩm này không còn bán nữa.");
        }
        if (listing.getSeller().getUserId().equals(userId) && "Player".equals(listing.getPriceType())) {
            return ApiResponse.error("Không thể tự mua hàng của mình.");
        }
        if (listing.getQuantity() < quantity) {
            return ApiResponse.error("Số lượng trong kho không đủ.");
        }

        CartItem cartItem = cartRepo.findByUser_UserIdAndMarketListing_ListingId(userId, listingId)
                .orElse(new CartItem());
        
        if (cartItem.getCartItemId() == null) {
            User user = userRepo.findById(userId).orElseThrow();
            cartItem.setUser(user);
            cartItem.setMarketListing(listing);
            cartItem.setQuantity(quantity);
        } else {
            int newQty = cartItem.getQuantity() + quantity;
            if (newQty > listing.getQuantity()) return ApiResponse.error("Tổng số lượng vượt quá kho.");
            cartItem.setQuantity(newQty);
        }

        cartRepo.save(cartItem);
        return ApiResponse.success("Đã thêm vào giỏ hàng!", null);
    }

    @Transactional
    public ApiResponse<String> removeFromCart(Integer userId, Integer cartItemId) {
        CartItem item = cartRepo.findById(cartItemId).orElse(null);
        if (item != null && item.getUser().getUserId().equals(userId)) {
            cartRepo.delete(item);
            return ApiResponse.success("Đã xóa khỏi giỏ.", null);
        }
        return ApiResponse.error("Lỗi khi xóa.");
    }

    @Transactional
    public ApiResponse<String> checkout(Integer userId) {
        List<CartItem> cartItems = cartRepo.findByUser_UserIdOrderByAddedAtDesc(userId);
        if (cartItems.isEmpty()) return ApiResponse.error("Giỏ hàng trống!");

        User buyer = userRepo.findById(userId).orElseThrow();
        Wallet buyerWallet = walletRepo.findByUser_UserId(userId).orElseThrow();
        
        BigDecimal totalCost = BigDecimal.ZERO;
        List<String> errors = new ArrayList<>();

        for (CartItem ci : cartItems) {
            MarketListing listing = ci.getMarketListing();
            if (!"Active".equals(listing.getStatus())) {
                errors.add("Item '" + listing.getItem().getName() + "' không còn bán.");
                continue;
            }
            if (listing.getQuantity() < ci.getQuantity()) {
                errors.add("Item '" + listing.getItem().getName() + "' không đủ hàng.");
                continue;
            }
            totalCost = totalCost.add(listing.getPrice().multiply(new BigDecimal(ci.getQuantity())));
        }

        if (!errors.isEmpty()) {
            return ApiResponse.error("Lỗi giỏ hàng: " + String.join(", ", errors));
        }

        if (buyerWallet.getBalance().compareTo(totalCost) < 0) {
            return ApiResponse.error("Số dư không đủ! Cần: " + totalCost + " Gold.");
        }

        buyerWallet.setBalance(buyerWallet.getBalance().subtract(totalCost));
        walletRepo.save(buyerWallet);

        for (CartItem ci : cartItems) {
            processSingleItemCheckout(buyer, ci);
        }

        cartRepo.deleteAll(cartItems);
        return ApiResponse.success("Thanh toán thành công! Tổng: " + totalCost + " Gold.", null);
    }

    private void processSingleItemCheckout(User buyer, CartItem ci) {
        MarketListing listing = ci.getMarketListing();
        int qtyToBuy = ci.getQuantity();
        BigDecimal cost = listing.getPrice().multiply(new BigDecimal(qtyToBuy));

        listing.setQuantity(listing.getQuantity() - qtyToBuy);
        if (listing.getQuantity() == 0 && "Player".equals(listing.getPriceType())) {
            listing.setStatus("Sold");
            listing.setSoldAt(LocalDateTime.now());
        }
        listingRepo.save(listing);

        if ("Player".equals(listing.getPriceType())) {
            Wallet sellerWallet = walletRepo.findByUser_UserId(listing.getSeller().getUserId()).orElseThrow();
            BigDecimal fee = cost.multiply(new BigDecimal("0.05")); 
            sellerWallet.setBalance(sellerWallet.getBalance().add(cost.subtract(fee)));
            walletRepo.save(sellerWallet);
        }

        Optional<UserItem> existingItem = userItemRepo.findByUser_UserIdAndItem_ItemId(buyer.getUserId(), listing.getItem().getItemId());
        if (existingItem.isPresent()) {
            UserItem ui = existingItem.get();
            ui.setQuantity(ui.getQuantity() + qtyToBuy);
            userItemRepo.save(ui);
        } else {
            UserItem ui = new UserItem();
            ui.setUser(buyer);
            ui.setItem(listing.getItem());
            ui.setQuantity(qtyToBuy);
            ui.setIsEquipped(false);
            userItemRepo.save(ui);
        }
    }

    private CartItemDTO convertToDTO(CartItem ci) {
        CartItemDTO dto = new CartItemDTO();
        dto.setCartItemId(ci.getCartItemId());
        dto.setListingId(ci.getMarketListing().getListingId());
        dto.setItemName(ci.getMarketListing().getItem().getName());
        dto.setItemImageUrl(ci.getMarketListing().getItem().getImageUrl());
        dto.setPrice(ci.getMarketListing().getPrice());
        dto.setQuantity(ci.getQuantity());
        dto.setStockAvailable(ci.getMarketListing().getQuantity());
        dto.setTotalPrice(ci.getMarketListing().getPrice().multiply(new BigDecimal(ci.getQuantity())));
        dto.setSellerName(ci.getMarketListing().getSeller().getUsername());
        return dto;
    }
}