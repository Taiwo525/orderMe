package com.orderme.controller;

import com.orderme.model.User;
import com.orderme.service.OrderService;
import com.orderme.service.RestaurantService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminController {

    private final OrderService orderService;
    private final RestaurantService restaurantService;

    @GetMapping("/dashboard")
    public ResponseEntity<Map<String, Object>> getDashboard() {
        Map<String, Object> dashboard = new HashMap<>();
        dashboard.put("message", "Admin dashboard data");
        dashboard.put("status", "active");
        return ResponseEntity.ok(dashboard);
    }

    @PostMapping("/users/{userId}/lock")
    public ResponseEntity<String> lockUser(@PathVariable Long userId, @RequestParam String reason) {
        log.info("Admin locking user: {}", userId);
        return ResponseEntity.ok("User locked successfully");
    }

    @PostMapping("/users/{userId}/unlock")
    public ResponseEntity<String> unlockUser(@PathVariable Long userId) {
        log.info("Admin unlocking user: {}", userId);
        return ResponseEntity.ok("User unlocked successfully");
    }
}
