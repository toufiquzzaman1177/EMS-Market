package com.ecommerce.app.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductDto {
    private Long productId;
    private String description;
    private Double discount;
    private String image;
    private Double price;
    private String productName;
    private Integer quantity;
    private Double specialPrice;
    private CategoryDto category;
}
