package com.ecommerce.app.service;

import com.ecommerce.app.dto.ProductDto;
import com.ecommerce.app.dto.ProductRequest;
import com.ecommerce.app.entity.Category;
import com.ecommerce.app.entity.Product;
import com.ecommerce.app.exception.ResourceNotFoundException;
import com.ecommerce.app.repository.CategoryRepository;
import com.ecommerce.app.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    public Page<ProductDto> getAll(int page, int size, String sortBy, String sortDir) {
        Sort sort = sortDir.equalsIgnoreCase("desc") ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);
        return productRepository.findAll(pageable).map(this::toDto);
    }

    public Page<ProductDto> getByCategory(Long categoryId, int page, int size) {
        return productRepository.findByCategory_CategoryId(categoryId, PageRequest.of(page, size)).map(this::toDto);
    }

    public Page<ProductDto> search(String keyword, int page, int size) {
        return productRepository.findByProductNameContainingIgnoreCase(keyword, PageRequest.of(page, size)).map(this::toDto);
    }

    public ProductDto getById(Long id) {
        Product p = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
        return toDto(p);
    }

    public ProductDto create(ProductRequest request) {
        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + request.getCategoryId()));

        Product product = Product.builder()
                .productName(request.getProductName())
                .description(request.getDescription())
                .price(request.getPrice())
                .discount(request.getDiscount() != null ? request.getDiscount() : 0.0)
                .specialPrice(request.getSpecialPrice())
                .quantity(request.getQuantity() != null ? request.getQuantity() : 0)
                .image(request.getImage())
                .category(category)
                .build();

        Product saved = productRepository.save(product);
        return toDto(saved);
    }

    public ProductDto update(Long id, ProductRequest request) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + request.getCategoryId()));

        product.setProductName(request.getProductName());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
        product.setDiscount(request.getDiscount() != null ? request.getDiscount() : product.getDiscount());
        product.setSpecialPrice(request.getSpecialPrice());
        product.setQuantity(request.getQuantity() != null ? request.getQuantity() : product.getQuantity());
        if (request.getImage() != null) product.setImage(request.getImage());
        product.setCategory(category);

        Product updated = productRepository.save(product);
        return toDto(updated);
    }

    private ProductDto toDto(Product p) {
        Category c = p.getCategory();
        return ProductDto.builder()
                .productId(p.getProductId())
                .description(p.getDescription())
                .discount(p.getDiscount())
                .image(p.getImage())
                .price(p.getPrice())
                .productName(p.getProductName())
                .quantity(p.getQuantity())
                .specialPrice(p.getSpecialPrice())
                .category(c != null ? com.ecommerce.app.dto.CategoryDto.builder().categoryId(c.getCategoryId()).categoryName(c.getCategoryName()).build() : null)
                .build();
    }

    public void delete(Long id) {
        // find and delete by id
        Product p = productRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
        productRepository.delete(p);
    }
}
