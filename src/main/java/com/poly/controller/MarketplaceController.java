package com.poly.controller;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication; 
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import com.poly.dto.ApiResponse;
import com.poly.dto.BuyItemRequest;
import com.poly.dto.CreateListingRequest;
import com.poly.dto.MarketListingDTO;
import com.poly.dto.SellToSystemRequest;
import com.poly.model.User;
import com.poly.repository.UserRepository;
import com.poly.service.MarketplaceService;
@RestController
@RequestMapping("/api/v1/marketplace")
public class MarketplaceController {

    @Autowired private MarketplaceService marketplaceService;
    @Autowired private UserRepository userRepository;
    private User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));
    }

    // API thay thế trang marketplace index
    @GetMapping
    public ResponseEntity<Page<MarketListingDTO>> showMarketplace(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "ALL") String category,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int 
size) {

        BigDecimal effectiveMaxPrice = (maxPrice == null) ?
            new BigDecimal("999999999999.99") : maxPrice;
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<MarketListingDTO> listings = marketplaceService.getActiveListings(
                search, category, effectiveMaxPrice, pageable);
        return ResponseEntity.ok(listings);
    }

    // API thay thế trang /my-listings
    @GetMapping("/my-listings")
    public ResponseEntity<List<MarketListingDTO>> myListings() {
        List<MarketListingDTO> listings = marketplaceService.getMyListings();
        return ResponseEntity.ok(listings);
    }

    // API: Create a listing
    @PostMapping("/create")
    public ApiResponse<Integer> createListing(@RequestBody CreateListingRequest request) {
        return marketplaceService.createPlayerListing(request);
    }

    // API: Cancel a listing
    @PostMapping("/cancel/{listingId}")
    public ApiResponse<Void> cancelListing(@PathVariable Integer listingId) {
        return marketplaceService.cancelListing(listingId);
    }

    // API: Buy an item from a listing
    @PostMapping("/buy")
    public ApiResponse<Void> buyItem(@RequestBody BuyItemRequest request) {
        return marketplaceService.buyItem(request);
    }

    // API: Sell an item directly to the system
    @PostMapping("/sell-to-system")
    public ApiResponse<BigDecimal> sellToSystem(@RequestBody SellToSystemRequest request) {
        return marketplaceService.sellToSystem(request);
    }
}