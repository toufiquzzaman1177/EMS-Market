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
import java.util.Locale;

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
        log.info("Starting placeOrder: userId={} paymentMethod={}", userId, request.getPaymentMethod());
        
        if (userId == null || userId <= 0) {
            throw new ApiException("Invalid user ID");
        }
        
        Cart cart = cartService.getCart(userId);
        log.info("Cart retrieved for user {}: items count = {}", userId, cart.getCartItems().size());
        
        if (cart.getCartItems().isEmpty()) {
            throw new ApiException("Your cart is empty!");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
        log.info("User found: email={}", user.getEmail());

        String paymentMethod = normalizePaymentMethod(request.getPaymentMethod());
        String paymentReference = createPaymentReference(paymentMethod);
        log.info("Payment method normalized: {} -> {}, reference: {}", request.getPaymentMethod(), paymentMethod, paymentReference);
        
        Payment payment = Payment.builder()
                .paymentMethod(paymentMethod)
                .paymentReference(paymentReference)
                .paymentStatus(PaymentStatus.PENDING)
                .build();
        payment = paymentRepository.save(payment);
        log.info("Payment record created: paymentId={}", payment.getPaymentId());

        Order order = Order.builder()
                .email(user.getEmail())
                .orderDate(LocalDate.now())
                .orderStatus(OrderStatus.PENDING.name())
                .totalAmount(cart.getTotalPrice())
            .buildingName(request.getBuildingName())
            .street(request.getStreet())
            .city(request.getCity())
            .state(request.getState())
            .pincode(request.getPincode())
            .country(request.getCountry())
                .payment(payment)
                .build();
        log.info("Order entity prepared: email={}, totalAmount={}", user.getEmail(), cart.getTotalPrice());

        int itemsProcessed = 0;
        for (CartItem cartItem : cart.getCartItems()) {
            if (cartItem == null || cartItem.getProduct() == null) {
                log.warn("Invalid cart item: {}", cartItem);
                continue;
            }
            
            Product product = cartItem.getProduct();
            log.info("Processing cart item: productId={}, productName={}, quantity={}, availableStock={}", 
                product.getProductId(), product.getProductName(), cartItem.getQuantity(), product.getQuantity());

            if (product.getQuantity() < cartItem.getQuantity()) {
                throw new ApiException("Insufficient stock for: " + product.getProductName() + 
                    " (available: " + product.getQuantity() + ", requested: " + cartItem.getQuantity() + ")");
            }

            // reduce stock
            product.setQuantity(product.getQuantity() - cartItem.getQuantity());
            productRepository.save(product);
            log.info("Stock updated for product {}: new stock = {}", product.getProductId(), product.getQuantity());

            OrderItem orderItem = OrderItem.builder()
                    .order(order)
                    .product(product)
                    .quantity(cartItem.getQuantity())
                    .discount(cartItem.getDiscount() != null ? cartItem.getDiscount() : 0.0)
                    .orderedProductPrice(cartItem.getProductPrice())
                    .build();

                orderItem.setOrder(order);

            order.getOrderItems().add(orderItem);
            itemsProcessed++;
        }
        log.info("Processed {} cart items", itemsProcessed);

        Order savedOrder = orderRepository.save(order);
        log.info("Order saved to database: orderId={}, itemsCount={}", savedOrder.getOrderId(), savedOrder.getOrderItems().size());

        // clear the cart after successful order
        cartService.clearCart(cart);
        log.info("Cart cleared for user {}", userId);

        com.ecommerce.app.dto.OrderDto dto = toDto(savedOrder);
        log.info("Order DTO created: orderId={}", dto.getOrderId());
        return dto;
    }

    private String normalizePaymentMethod(String paymentMethod) {
        if (paymentMethod == null || paymentMethod.isBlank()) {
            return "COD";
        }
        return paymentMethod.trim().toUpperCase(Locale.ROOT);
    }

    private String createPaymentReference(String paymentMethod) {
        String prefix = "COD".equals(paymentMethod) ? "COD" : paymentMethod;
        return prefix + "-" + System.currentTimeMillis();
    }

    private String buildPaymentSlip(Double totalAmount, String paymentMethod, String paymentReference) {
        String method = normalizePaymentMethod(paymentMethod);
        if ("COD".equals(method)) {
            return "Cash on Delivery — pay ৳" + String.format("%.2f", totalAmount) + " upon delivery.";
        }
        return "Please send ৳" + String.format("%.2f", totalAmount) + " via " + method + ".\nPayment Reference: " + paymentReference + "\nAfter payment, upload the transaction ID in your orders page.";
    }

    private String formatShippingAddress(Order order) {
        java.util.List<String> lines = new java.util.ArrayList<>();
        if (order.getBuildingName() != null && !order.getBuildingName().isBlank()) {
            lines.add(order.getBuildingName());
        }
        if (order.getStreet() != null && !order.getStreet().isBlank()) {
            lines.add(order.getStreet());
        }

        java.util.List<String> cityParts = new java.util.ArrayList<>();
        if (order.getCity() != null && !order.getCity().isBlank()) cityParts.add(order.getCity());
        if (order.getState() != null && !order.getState().isBlank()) cityParts.add(order.getState());
        if (order.getPincode() != null && !order.getPincode().isBlank()) cityParts.add(order.getPincode());
        if (order.getCountry() != null && !order.getCountry().isBlank()) cityParts.add(order.getCountry());
        if (!cityParts.isEmpty()) {
            lines.add(String.join(", ", cityParts));
        }

        return String.join("\n", lines);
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
        String method = p != null ? normalizePaymentMethod(p.getPaymentMethod()) : "COD";
        String paymentReference = p != null && p.getPaymentReference() != null ? p.getPaymentReference() : createPaymentReference(method);
        String slip = buildPaymentSlip(savedOrder.getTotalAmount(), method, paymentReference);

        return com.ecommerce.app.dto.OrderDto.builder()
                .orderId(savedOrder.getOrderId())
                .email(savedOrder.getEmail())
                .orderDate(savedOrder.getOrderDate())
                .orderStatus(savedOrder.getOrderStatus())
                .totalAmount(savedOrder.getTotalAmount())
            .buildingName(savedOrder.getBuildingName())
            .street(savedOrder.getStreet())
            .city(savedOrder.getCity())
            .state(savedOrder.getState())
            .pincode(savedOrder.getPincode())
            .country(savedOrder.getCountry())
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
        String shippingAddress = formatShippingAddress(o);
        if (!shippingAddress.isBlank()) {
            sb.append("Shipping Address:\n");
            sb.append(shippingAddress).append("\n\n");
        }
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
