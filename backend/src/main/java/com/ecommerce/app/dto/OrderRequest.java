package com.ecommerce.app.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class OrderRequest {
    @NotBlank
    private String paymentMethod; // COD, CARD, BKASH, NAGAD

    // simple shipping info (optional - can be extended to full Address entity)
    private String street;
    private String city;
    private String state;
    private String pincode;
    private String country;
    private String buildingName;
}
