package com.poly.controller;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import com.poly.dto.AddToCartRequest;
import com.poly.dto.ApiResponse;
import com.poly.dto.CartItemDTO;
import com.poly.security.CustomUserDetails;
import com.poly.service.CartService;

@RestController
@RequestMapping("/api/v1/cart")
public class CartController {

    @Autowired private CartService cartService;

    @GetMapping
    public List<CartItemDTO> getCart(@AuthenticationPrincipal CustomUserDetails userDetails) {
        return cartService.getMyCart(userDetails.getUser().getUserId());
    }

    @PostMapping("/add")
    public ApiResponse<String> addToCart(@AuthenticationPrincipal CustomUserDetails userDetails, 
                                         @RequestBody AddToCartRequest req) {
        return cartService.addToCart(userDetails.getUser().getUserId(), req.getListingId(), req.getQuantity());
    }

    @DeleteMapping("/{cartItemId}")
    public ApiResponse<String> remove(@AuthenticationPrincipal CustomUserDetails userDetails, 
                                      @PathVariable Integer cartItemId) {
        return cartService.removeFromCart(userDetails.getUser().getUserId(), cartItemId);
    }

    @PostMapping("/checkout")
    public ApiResponse<String> checkout(@AuthenticationPrincipal CustomUserDetails userDetails) {
        return cartService.checkout(userDetails.getUser().getUserId());
    }
}