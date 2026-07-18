package com.ecommerce.app.controller;

import com.ecommerce.app.config.CustomUserDetails;
import com.ecommerce.app.dto.AddToCartRequest;
import com.ecommerce.app.entity.Cart;
import com.ecommerce.app.service.CartService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @GetMapping
    public ResponseEntity<Cart> getCart(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(cartService.getCart(user.getUserId()));
    }

    @PostMapping("/add")
    public ResponseEntity<Cart> addItem(@AuthenticationPrincipal CustomUserDetails user,
                                         @Valid @RequestBody AddToCartRequest request) {
        return ResponseEntity.ok(cartService.addItem(user.getUserId(), request));
    }

    @PutMapping("/item/{cartItemId}")
    public ResponseEntity<Cart> updateItem(@AuthenticationPrincipal CustomUserDetails user,
                                            @PathVariable Long cartItemId,
                                            @RequestParam int quantity) {
        return ResponseEntity.ok(cartService.updateItemQuantity(user.getUserId(), cartItemId, quantity));
    }

    @DeleteMapping("/item/{cartItemId}")
    public ResponseEntity<Cart> removeItem(@AuthenticationPrincipal CustomUserDetails user,
                                            @PathVariable Long cartItemId) {
        return ResponseEntity.ok(cartService.removeItem(user.getUserId(), cartItemId));
    }
}
