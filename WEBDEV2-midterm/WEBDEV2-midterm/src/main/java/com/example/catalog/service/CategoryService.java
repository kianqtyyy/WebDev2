package com.example.catalog.service;

import com.example.catalog.dto.CategoryRequestDTO;
import com.example.catalog.dto.CategoryResponseDTO;
import com.example.catalog.exception.ResourceNotFoundException;
import com.example.catalog.model.Category;
import com.example.catalog.repository.CategoryRepository;
import com.example.catalog.repository.ProductRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    public CategoryService(CategoryRepository categoryRepository, ProductRepository productRepository) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
    }

    private CategoryResponseDTO toDTO(Category category) {
        int count = category.getProducts() != null ? category.getProducts().size() : 0;
        return new CategoryResponseDTO(category.getId(), category.getName(), category.getDescription(), count);
    }

    @Transactional(readOnly = true)
    public List<CategoryResponseDTO> getAllCategories() {
        return categoryRepository.findAll().stream()
                .map(this::toDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public CategoryResponseDTO getCategoryById(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category with ID " + id + " not found"));
        return toDTO(category);
    }

    @Transactional
    public CategoryResponseDTO createCategory(CategoryRequestDTO request) {
        String trimmedName = request.getName().trim();
        if (categoryRepository.existsByNameIgnoreCase(trimmedName)) {
            throw new DataIntegrityViolationException("Category name '" + trimmedName + "' already exists");
        }
        Category category = new Category(
                trimmedName,
                request.getDescription() != null ? request.getDescription().trim() : null
        );
        return toDTO(categoryRepository.save(category));
    }

    @Transactional
    public CategoryResponseDTO updateCategory(Long id, CategoryRequestDTO request) {
        Category existing = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category with ID " + id + " not found"));
        String trimmedName = request.getName().trim();
        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(trimmedName, id)) {
            throw new DataIntegrityViolationException("Category name '" + trimmedName + "' already exists");
        }
        existing.setName(trimmedName);
        existing.setDescription(request.getDescription() != null ? request.getDescription().trim() : null);
        return toDTO(categoryRepository.save(existing));
    }

    @Transactional
    public void deleteCategory(Long id) {
        Category existing = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category with ID " + id + " not found"));
        if (productRepository.existsByCategoryId(id)) {
            throw new DataIntegrityViolationException(
                    "Cannot delete category ID " + id + " because it still has associated products");
        }
        categoryRepository.delete(existing);
    }
}
