package com.ecommerce.app.service;

import com.ecommerce.app.dto.CategoryRequest;
import com.ecommerce.app.entity.Category;
import com.ecommerce.app.exception.ResourceNotFoundException;
import com.ecommerce.app.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public List<Category> getAll() {
        return categoryRepository.findAll();
    }

    public Category getById(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + id));
    }

    public Category create(CategoryRequest request) {
        Category category = Category.builder().categoryName(request.getCategoryName()).build();
        return categoryRepository.save(category);
    }

    public Category update(Long id, CategoryRequest request) {
        Category category = getById(id);
        category.setCategoryName(request.getCategoryName());
        return categoryRepository.save(category);
    }

    public void delete(Long id) {
        categoryRepository.delete(getById(id));
    }
}
