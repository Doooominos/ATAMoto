package com.atamoto.service;

import com.atamoto.dto.CategoryRequest;
import com.atamoto.dto.CategoryResponse;
import com.atamoto.model.Category;
import com.atamoto.repository.CategoryRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    public List<CategoryResponse> getAllCategories() {
        return categoryRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public CategoryResponse getCategoryById(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Nie znaleziono kategorii o ID: " + id
                ));

        return toResponse(category);
    }

    public CategoryResponse createCategory(CategoryRequest request) {
        checkName(request.name(), null);

        Category category = new Category();
        category.setName(request.name().trim());
        category.setDescription(request.description());

        return toResponse(categoryRepository.save(category));
    }

    @Transactional
    public CategoryResponse updateCategory(Long id, CategoryRequest request) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Nie znaleziono kategorii o ID: " + id
                ));

        checkName(request.name(), id);

        category.setName(request.name().trim());
        category.setDescription(request.description());

        return toResponse(categoryRepository.save(category));
    }

    @Transactional
    public void deleteCategory(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Nie znaleziono kategorii o ID: " + id
                ));

        categoryRepository.delete(category);
    }

    public List<CategoryResponse> searchCategories(String name) {
        return categoryRepository.findByNameContainingIgnoreCase(name)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private void checkName(String name, Long currentId) {
        boolean exists = categoryRepository.existsByNameIgnoreCase(name.trim());

        if (exists) {
            boolean sameCategory = currentId != null
                    && categoryRepository.findByNameContainingIgnoreCase(name.trim())
                    .stream()
                    .anyMatch(category -> category.getId().equals(currentId));

            if (!sameCategory) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Kategoria o podanej nazwie już istnieje"
                );
            }
        }
    }

    private CategoryResponse toResponse(Category category) {
        return new CategoryResponse(
                category.getId(),
                category.getName(),
                category.getDescription()
        );
    }
}
