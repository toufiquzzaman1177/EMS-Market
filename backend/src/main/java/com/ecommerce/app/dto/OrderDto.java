package com.ecommerce.app.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderDto {
    private Long orderId;
    private String email;
    private LocalDate orderDate;
    private String orderStatus;
    private Double totalAmount;
    private String buildingName;
    private String street;
    private String city;
    private String state;
    private String pincode;
    private String country;
    private String paymentMethod;
    private String paymentSlip; // simple text/instructions
    private List<OrderItemDto> items;
}
