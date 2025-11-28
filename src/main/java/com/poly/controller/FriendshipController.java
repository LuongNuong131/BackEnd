package com.poly.controller;

import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import com.poly.security.CustomUserDetails;
import com.poly.service.FriendshipService;
@RestController
@RequestMapping("/api/v1/friends")
public class FriendshipController {

    @Autowired
    private FriendshipService service;
    @PostMapping("/add")
    @ResponseBody
    public Map<String,Object> addFriend(@RequestParam String username,
                                            @AuthenticationPrincipal CustomUserDetails principal) {
        boolean success = service.sendFriendRequest(principal.getUsername(), username);
        String message = success ? "✅ Đã gửi lời mời!" : "❌ Không thể gửi lời mời.";
        return Map.of("success", success, "message", message);
    }

    @PostMapping("/respond")
    @ResponseBody
    public String respondFriend(@RequestParam int friendshipId,
                                @RequestParam boolean accept) {
        return service.respondRequest(friendshipId, accept);
    }
}