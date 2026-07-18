package com.ecommerce.app.service;

import com.ecommerce.app.dto.OrderRequest;
import com.ecommerce.app.entity.*;
import com.ecommerce.app.exception.ApiException;
import com.ecommerce.app.exception.ResourceNotFoundException;
import com.ecommerce.app.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;
    private final CartService cartService;

    @Transactional
    public com.ecommerce.app.dto.OrderDto placeOrder(Long userId, OrderRequest request) {
        log.info("Placing order for userId={} paymentMethod={}", userId, request.getPaymentMethod());
        Cart cart = cartRepository.findByUser_UserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart not found for user"));

        if (cart.getCartItems().isEmpty()) {
            throw new ApiException("Your cart is empty!");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Payment payment = Payment.builder().paymentMethod(request.getPaymentMethod()).build();
        payment = paymentRepository.save(payment);

        Order order = Order.builder()
                .email(user.getEmail())
                .orderDate(LocalDate.now())
                .orderStatus(OrderStatus.PENDING.name())
                .totalAmount(cart.getTotalPrice())
                .payment(payment)
                .build();

        for (CartItem cartItem : cart.getCartItems()) {
            Product product = cartItem.getProduct();

            if (product.getQuantity() < cartItem.getQuantity()) {
                throw new ApiException("Insufficient stock for: " + product.getProductName());
            }

            // reduce stock
            product.setQuantity(product.getQuantity() - cartItem.getQuantity());
            productRepository.save(product);

            OrderItem orderItem = OrderItem.builder()
                    .order(order)
                    .product(product)
                    .quantity(cartItem.getQuantity())
                    .discount(cartItem.getDiscount())
                    .orderedProductPrice(cartItem.getProductPrice())
                    .build();

            order.getOrderItems().add(orderItem);
        }

        Order savedOrder = orderRepository.save(order);
        log.info("Order saved id={}", savedOrder.getOrderId());

        // clear the cart after successful order
        cartService.clearCart(cart);

        // build DTO response including a simple payment slip/instructions
        List<com.ecommerce.app.dto.OrderItemDto> items = new java.util.ArrayList<>();
        for (OrderItem oi : savedOrder.getOrderItems()) {
            items.add(com.ecommerce.app.dto.OrderItemDto.builder()
                    .orderItemId(oi.getOrderItemId())
                    .productId(oi.getProduct().getProductId())
                    .productName(oi.getProduct().getProductName())
                    .quantity(oi.getQuantity())
                    .orderedProductPrice(oi.getOrderedProductPrice())
                    .discount(oi.getDiscount())
                    .build());
        }

        String slip;
        String method = payment.getPaymentMethod();
        if ("COD".equalsIgnoreCase(method)) {
            slip = "Cash on Delivery — pay ৳" + String.format("%.2f", savedOrder.getTotalAmount()) + " upon delivery.";
        } else {
            // generate a simple payment reference
            String ref = "PMT" + System.currentTimeMillis();
            slip = "Please send ৳" + String.format("%.2f", savedOrder.getTotalAmount()) + " via " + method + ".\nReference: " + ref + "\nAfter payment, upload the TXN id in your orders page.";
        }

        com.ecommerce.app.dto.OrderDto dto = toDto(savedOrder);

        return dto;
    }

    private com.ecommerce.app.dto.OrderItemDto mapItem(OrderItem oi) {
        return com.ecommerce.app.dto.OrderItemDto.builder()
                .orderItemId(oi.getOrderItemId())
                .productId(oi.getProduct().getProductId())
                .productName(oi.getProduct().getProductName())
                .quantity(oi.getQuantity())
                .orderedProductPrice(oi.getOrderedProductPrice())
                .discount(oi.getDiscount())
                .build();
    }

    private com.ecommerce.app.dto.OrderDto toDto(Order savedOrder) {
        java.util.List<com.ecommerce.app.dto.OrderItemDto> items = new java.util.ArrayList<>();
        for (OrderItem oi : savedOrder.getOrderItems()) {
            items.add(mapItem(oi));
        }

        Payment p = savedOrder.getPayment();
        String slip;
        String method = p != null ? p.getPaymentMethod() : null;
        if ("COD".equalsIgnoreCase(method)) {
            slip = "Cash on Delivery — pay ৳" + String.format("%.2f", savedOrder.getTotalAmount()) + " upon delivery.";
        } else {
            String ref = "PMT" + System.currentTimeMillis();
            slip = "Please send ৳" + String.format("%.2f", savedOrder.getTotalAmount()) + " via " + method + ".\nReference: " + ref;
        }

        return com.ecommerce.app.dto.OrderDto.builder()
                .orderId(savedOrder.getOrderId())
                .email(savedOrder.getEmail())
                .orderDate(savedOrder.getOrderDate())
                .orderStatus(savedOrder.getOrderStatus())
                .totalAmount(savedOrder.getTotalAmount())
                .paymentMethod(p != null ? p.getPaymentMethod() : null)
                .paymentSlip(slip)
                .items(items)
                .build();
    }

    public java.util.List<com.ecommerce.app.dto.OrderDto> getOrdersByEmail(String email) {
        java.util.List<Order> orders = orderRepository.findByEmailOrderByOrderDateDesc(email);
        java.util.List<com.ecommerce.app.dto.OrderDto> dtos = new java.util.ArrayList<>();
        for (Order o : orders) dtos.add(toDto(o));
        return dtos;
    }

    public com.ecommerce.app.dto.OrderDto getById(Long orderId) {
        Order o = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + orderId));
        return toDto(o);
    }

    public com.ecommerce.app.dto.OrderDto updateStatus(Long orderId, String status) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + orderId));
        order.setOrderStatus(status);
        Order updated = orderRepository.save(order);
        return toDto(updated);
    }

    public java.util.List<com.ecommerce.app.dto.OrderDto> getAll() {
        java.util.List<Order> orders = orderRepository.findAll();
        java.util.List<com.ecommerce.app.dto.OrderDto> dtos = new java.util.ArrayList<>();
        for (Order o : orders) dtos.add(toDto(o));
        return dtos;
    }

    public String getPaymentSlipText(Long orderId) {
        Order o = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + orderId));
        com.ecommerce.app.dto.OrderDto dto = toDto(o);
        StringBuilder sb = new StringBuilder();
        sb.append("Zaman Market\n");
        sb.append("Order ID: ").append(dto.getOrderId()).append("\n");
        sb.append("Date: ").append(dto.getOrderDate()).append("\n");
        sb.append("Email: ").append(dto.getEmail()).append("\n\n");
        sb.append("Items:\n");
        for (com.ecommerce.app.dto.OrderItemDto it : dto.getItems()) {
            sb.append("- ").append(it.getProductName()).append(" x").append(it.getQuantity())
                    .append(" @ ").append(String.format("৳%.2f", it.getOrderedProductPrice())).append("\n");
        }
        sb.append("\nTotal: ").append(String.format("৳%.2f", dto.getTotalAmount())).append("\n\n");
        sb.append("Payment Method: ").append(dto.getPaymentMethod()).append("\n\n");
        if (dto.getPaymentSlip() != null) {
            sb.append("Payment Instructions:\n");
            sb.append(dto.getPaymentSlip()).append("\n");
        }
        return sb.toString();
    }
}
