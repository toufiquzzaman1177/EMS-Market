package com.ecommerce.app.controller;

import com.ecommerce.app.config.CustomUserDetails;
import com.ecommerce.app.dto.OrderRequest;
import com.ecommerce.app.entity.Order;
import com.ecommerce.app.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@Slf4j
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<?> placeOrder(@AuthenticationPrincipal CustomUserDetails user,
                                             @Valid @RequestBody OrderRequest request) {
        try {
            if (user == null) {
                log.warn("Unauthorized order attempt: user is null");
                Map<String, String> err = new HashMap<>();
                err.put("message", "Unauthorized: Please login to place an order");
                return ResponseEntity.status(401).body(err);
            }
            
            log.info("Received placeOrder request from user={} (id={}) paymentMethod={}", 
                user.getEmail(), user.getUserId(), request.getPaymentMethod());
            
            com.ecommerce.app.dto.OrderDto result = orderService.placeOrder(user.getUserId(), request);
            log.info("Order placed successfully: orderId={}", result.getOrderId());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("Error placing order", e);
            Map<String, String> err = new HashMap<>();
            err.put("message", e.getMessage() != null ? e.getMessage() : "Failed to place order");
            err.put("error", e.getClass().getSimpleName());
            return ResponseEntity.status(500).body(err);
        }
    }

    @GetMapping("/my")
    public ResponseEntity<java.util.List<com.ecommerce.app.dto.OrderDto>> myOrders(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(orderService.getOrdersByEmail(user.getEmail()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<com.ecommerce.app.dto.OrderDto> getById(@PathVariable Long id) {
        return ResponseEntity.ok(orderService.getById(id));
    }

    @GetMapping("/{id}/slip")
    public ResponseEntity<String> getSlip(@AuthenticationPrincipal CustomUserDetails user, @PathVariable Long id) {
        if (user == null) {
            return ResponseEntity.status(401).body("Unauthorized: please login to download your order slip.");
        }
        boolean isAdmin = user.getAuthorities().stream().anyMatch(a -> String.valueOf(a.getAuthority()).contains("ADMIN") || String.valueOf(a.getAuthority()).contains("SELLER"));
        com.ecommerce.app.dto.OrderDto dto = orderService.getById(id);
        if (!isAdmin && !dto.getEmail().equalsIgnoreCase(user.getEmail())) {
            return ResponseEntity.status(403).body("Forbidden: you are not allowed to access this order slip.");
        }
        String slip = orderService.getPaymentSlipText(id);
        return ResponseEntity.ok()
                .header("Content-Type", "text/plain; charset=utf-8")
                .header("Content-Disposition", "attachment; filename=\"order-slip-" + id + ".txt\"")
                .body(slip);
    }

    @GetMapping
    public ResponseEntity<java.util.List<com.ecommerce.app.dto.OrderDto>> getAll() {
        return ResponseEntity.ok(orderService.getAll());
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<com.ecommerce.app.dto.OrderDto> updateStatus(@PathVariable Long id, @RequestParam String status) {
        return ResponseEntity.ok(orderService.updateStatus(id, status));
    }
}
