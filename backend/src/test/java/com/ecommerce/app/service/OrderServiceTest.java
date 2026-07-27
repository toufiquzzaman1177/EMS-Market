package com.ecommerce.app.service;

import com.ecommerce.app.dto.OrderDto;
import com.ecommerce.app.dto.OrderRequest;
import com.ecommerce.app.entity.Cart;
import com.ecommerce.app.entity.CartItem;
import com.ecommerce.app.entity.Payment;
import com.ecommerce.app.entity.Product;
import com.ecommerce.app.entity.User;
import com.ecommerce.app.repository.CartRepository;
import com.ecommerce.app.repository.PaymentRepository;
import com.ecommerce.app.repository.ProductRepository;
import com.ecommerce.app.repository.UserRepository;
import com.ecommerce.app.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.ArrayList;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private CartRepository cartRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CartService cartService;

    @InjectMocks
    private OrderService orderService;

    @Test
    void placeOrderShouldCreateOrderAndPaymentSlipWhenCartIsMissing() {
        Long userId = 10L;
        User user = new User();
        user.setUserId(userId);
        user.setEmail("customer@example.com");

        Product product = new Product();
        product.setProductId(7L);
        product.setProductName("Laptop");
        product.setQuantity(5);
        product.setPrice(1000.0);

        CartItem cartItem = CartItem.builder()
                .product(product)
                .quantity(1)
                .discount(0.0)
                .productPrice(1000.0)
                .build();

        Cart cart = Cart.builder()
                .cartId(99L)
                .user(user)
                .totalPrice(1000.0)
                .build();
        cart.setCartItems(new ArrayList<>());
        cart.getCartItems().add(cartItem);

        when(cartService.getCart(userId)).thenReturn(cart);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> {
            Payment payment = invocation.getArgument(0);
            payment.setPaymentId(55L);
            return payment;
        });
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(orderRepository.save(any())).thenAnswer(invocation -> {
            Object arg = invocation.getArgument(0);
            if (arg instanceof com.ecommerce.app.entity.Order order) {
                order.setOrderId(200L);
            }
            return arg;
        });

        OrderRequest request = new OrderRequest();
        request.setPaymentMethod("BKASH");

        OrderDto dto = orderService.placeOrder(userId, request);

        assertNotNull(dto);
        assertTrue(dto.getPaymentSlip().contains("Payment Reference"));
        verify(cartService).clearCart(cart);
    }
}
