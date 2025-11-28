package com.poly.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.poly.security.CustomUserDetails;
import com.poly.service.FriendshipService;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class HomeController {

    @Autowired
    private FriendshipService friendshipService;
    @GetMapping("/home-data")
    public ResponseEntity<?> getHomeData(@AuthenticationPrincipal CustomUserDetails principal) { 
        
        if (principal == null) {
            return ResponseEntity.status(401).body("User not authenticated");
        }
        
        String username = principal.getUsername();
        Map<String, Object> data = new HashMap<>();
        data.put("pendingRequests", friendshipService.getPendingRequests(username));
        data.put("sentRequests", friendshipService.getSentRequests(username));
        data.put("friendList", friendshipService.getFriends(username));
        data.put("currentUsername", username);

        return ResponseEntity.ok(data);
    }
}