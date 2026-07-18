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

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@Slf4j
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<com.ecommerce.app.dto.OrderDto> placeOrder(@AuthenticationPrincipal CustomUserDetails user,
                                             @Valid @RequestBody OrderRequest request) {
        log.info("Received placeOrder request from user={} paymentMethod={}", user != null ? user.getEmail() : "anonymous", request.getPaymentMethod());
        return ResponseEntity.ok(orderService.placeOrder(user.getUserId(), request));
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
        return ResponseEntity.ok().header("Content-Type", "text/plain; charset=utf-8").body(slip);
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
