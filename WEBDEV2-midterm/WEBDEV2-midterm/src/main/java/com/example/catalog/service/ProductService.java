package com.example.catalog.service;

import com.example.catalog.dto.ProductRequestDTO;
import com.example.catalog.dto.ProductResponseDTO;
import com.example.catalog.exception.ResourceNotFoundException;
import com.example.catalog.model.Category;
import com.example.catalog.model.Product;
import com.example.catalog.model.ProductStatus;
import com.example.catalog.repository.CategoryRepository;
import com.example.catalog.repository.ProductRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProductService {

    private static final int MAX_PAGE_SIZE = 50;

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    public ProductService(ProductRepository productRepository, CategoryRepository categoryRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
    }

    private ProductResponseDTO toDTO(Product product) {
        return new ProductResponseDTO(
                product.getId(),
                product.getName(),
                product.getSku(),
                product.getPrice(),
                product.getStockQuantity(),
                product.getStatus(),
                product.getCategory().getId(),
                product.getCategory().getName()
        );
    }

    @Transactional(readOnly = true)
    public Page<ProductResponseDTO> getProducts(Pageable pageable, Long categoryId) {
        int safePage = Math.max(0, pageable.getPageNumber());
        int cappedSize = Math.max(1, Math.min(pageable.getPageSize(), MAX_PAGE_SIZE));
        Pageable cappedPageable = PageRequest.of(safePage, cappedSize, pageable.getSort());

        Page<Product> pageResult = (categoryId != null)
                ? productRepository.findByCategoryId(categoryId, cappedPageable)
                : productRepository.findAll(cappedPageable);

        return pageResult.map(this::toDTO);
    }

    @Transactional(readOnly = true)
    public ProductResponseDTO getProductById(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product with ID " + id + " not found"));
        return toDTO(product);
    }

    @Transactional(readOnly = true)
    public List<ProductResponseDTO> getProductsByStatus(ProductStatus status) {
        return productRepository.findByStatus(status).stream()
                .map(this::toDTO)
                .toList();
    }

    @Transactional
    public ProductResponseDTO createProduct(ProductRequestDTO request) {
        String normalizedSku = request.getSku().trim();
        if (productRepository.existsBySku(normalizedSku)) {
            throw new DataIntegrityViolationException("Product SKU '" + normalizedSku + "' already exists");
        }
        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Category with ID " + request.getCategoryId() + " not found"));

        ProductStatus status = request.getStatus() != null ? request.getStatus() : ProductStatus.ACTIVE;
        Product product = new Product(
                request.getName().trim(),
                normalizedSku,
                request.getPrice(),
                request.getStockQuantity(),
                status,
                category
        );
        return toDTO(productRepository.save(product));
    }

    @Transactional
    public ProductResponseDTO updateProduct(Long id, ProductRequestDTO request) {
        Product existing = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product with ID " + id + " not found"));

        String normalizedSku = request.getSku().trim();
        if (productRepository.existsBySkuAndIdNot(normalizedSku, id)) {
            throw new DataIntegrityViolationException("Product SKU '" + normalizedSku + "' already exists");
        }
        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Category with ID " + request.getCategoryId() + " not found"));

        existing.setName(request.getName().trim());
        existing.setSku(normalizedSku);
        existing.setPrice(request.getPrice());
        existing.setStockQuantity(request.getStockQuantity());
        existing.setStatus(request.getStatus() != null ? request.getStatus() : existing.getStatus());
        existing.setCategory(category);
        return toDTO(productRepository.save(existing));
    }

    @Transactional
    public void deleteProduct(Long id) {
        if (!productRepository.existsById(id)) {
            throw new ResourceNotFoundException("Product with ID " + id + " not found");
        }
        productRepository.deleteById(id);
    }
}
