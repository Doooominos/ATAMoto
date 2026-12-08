package com.atamoto.service;

import com.atamoto.dto.CategoryRequest;
import com.atamoto.dto.CategoryResponse;
import com.atamoto.model.Category;
import com.atamoto.repository.CarRepository;
import com.atamoto.repository.CategoryRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final CarRepository carRepository;

    public CategoryService(
            CategoryRepository categoryRepository,
            CarRepository carRepository
    ) {
        this.categoryRepository = categoryRepository;
        this.carRepository = carRepository;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> getAllCategories() {
        return categoryRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CategoryResponse getCategoryById(Long id) {
        return toResponse(findCategoryById(id));
    }

    @Transactional
    public CategoryResponse createCategory(CategoryRequest request) {
        checkName(request.name(), null);

        Category category = new Category();
        category.setName(request.name().trim());
        category.setDescription(request.description());

        return saveAndFlush(category);
    }

    @Transactional
    public CategoryResponse updateCategory(Long id, CategoryRequest request) {
        Category category = findCategoryById(id);

        checkName(request.name(), id);

        category.setName(request.name().trim());
        category.setDescription(request.description());

        return saveAndFlush(category);
    }

    @Transactional
    public void deleteCategory(Long id) {
        Category category = findCategoryById(id);

        if (carRepository.existsByCategory_Id(id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Nie można usunąć kategorii, ponieważ jest przypisana do samochodów"
            );
        }

        categoryRepository.delete(category);
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> searchCategories(String name) {
        return categoryRepository.findByNameContainingIgnoreCase(name)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private CategoryResponse saveAndFlush(Category category) {
        try {
            return toResponse(categoryRepository.saveAndFlush(category));
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Kategoria o podanej nazwie już istnieje"
            );
        }
    }

    private Category findCategoryById(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Nie znaleziono kategorii o ID: " + id
                ));
    }

    private void checkName(String name, Long currentId) {
        String normalizedName = name.trim();

        boolean exists = currentId == null
                ? categoryRepository.existsByNameIgnoreCase(normalizedName)
                : categoryRepository.existsByNameIgnoreCaseAndIdNot(
                normalizedName,
                currentId
        );

        if (exists) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Kategoria o podanej nazwie już istnieje"
            );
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
