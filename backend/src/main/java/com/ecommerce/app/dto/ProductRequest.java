package com.ecommerce.app.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ProductRequest {
    @NotBlank
    private String productName;
    private String description;
    @NotNull
    private Double price;
    private Double discount;
    private Double specialPrice;
    private Integer quantity;
    private String image;
    @NotNull
    private Long categoryId;
}
