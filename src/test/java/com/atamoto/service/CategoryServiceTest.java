package com.atamoto.service;

import com.atamoto.dto.CategoryRequest;
import com.atamoto.dto.CategoryResponse;
import com.atamoto.model.Category;
import com.atamoto.repository.CarRepository;
import com.atamoto.repository.CategoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private CarRepository carRepository;

    @InjectMocks
    private CategoryService categoryService;

    private Category category;

    @BeforeEach
    void setUp() {
        category = new Category(1L, "SUV", "Samochody terenowe");
    }

    @Test
    void shouldGetAllCategories() {
        when(categoryRepository.findAll()).thenReturn(List.of(category));

        List<CategoryResponse> result = categoryService.getAllCategories();

        assertEquals(1, result.size());
        assertEquals("SUV", result.get(0).name());
        verify(categoryRepository).findAll();
    }

    @Test
    void shouldGetCategoryById() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));

        CategoryResponse result = categoryService.getCategoryById(1L);

        assertEquals(1L, result.id());
        assertEquals("SUV", result.name());
    }

    @Test
    void shouldReturnNotFoundWhenCategoryDoesNotExist() {
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(
                ResponseStatusException.class,
                () -> categoryService.getCategoryById(99L)
        );
    }

    @Test
    void shouldCreateCategory() {
        CategoryRequest request = new CategoryRequest(
                "Sedan",
                "Samochody osobowe"
        );

        when(categoryRepository.existsByNameIgnoreCase("Sedan"))
                .thenReturn(false);

        when(categoryRepository.saveAndFlush(any(Category.class)))
                .thenAnswer(invocation -> {
                    Category saved = invocation.getArgument(0);
                    saved.setId(2L);
                    return saved;
                });

        CategoryResponse result = categoryService.createCategory(request);

        assertEquals(2L, result.id());
        assertEquals("Sedan", result.name());

        verify(categoryRepository).saveAndFlush(any(Category.class));
    }

    @Test
    void shouldDeleteCategory() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(carRepository.existsByCategory_Id(1L)).thenReturn(false);

        categoryService.deleteCategory(1L);

        verify(categoryRepository).delete(category);
    }

    @Test
    void shouldNotDeleteCategoryThatIsUsedByCars() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(carRepository.existsByCategory_Id(1L)).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> categoryService.deleteCategory(1L)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(categoryRepository, never()).delete(any(Category.class));
    }

    @Test
    void shouldSearchCategoriesIgnoringCase() {
        when(categoryRepository.findByNameContainingIgnoreCase("suv"))
                .thenReturn(List.of(category));

        List<CategoryResponse> result = categoryService.searchCategories("suv");

        assertEquals(1, result.size());
        assertEquals("SUV", result.get(0).name());
    }

    @Test
    void shouldNotCreateCategoryWithExistingName() {
        when(categoryRepository.existsByNameIgnoreCase("SUV")).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> categoryService.createCategory(new CategoryRequest("SUV", "x"))
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(categoryRepository, never()).saveAndFlush(any(Category.class));
    }

    @Test
    void shouldReturnConflictWhenDatabaseRejectsDuplicateNameOnCreate() {
        when(categoryRepository.existsByNameIgnoreCase("Sedan")).thenReturn(false);
        when(categoryRepository.saveAndFlush(any(Category.class)))
                .thenThrow(new DataIntegrityViolationException("uk_category_name"));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> categoryService.createCategory(new CategoryRequest("Sedan", "x"))
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
    }

    @Test
    void shouldUpdateCategory() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(categoryRepository.existsByNameIgnoreCaseAndIdNot("Kombi", 1L))
                .thenReturn(false);
        when(categoryRepository.saveAndFlush(any(Category.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CategoryResponse result = categoryService.updateCategory(
                1L,
                new CategoryRequest(" Kombi ", "Nadwozie kombi")
        );

        assertEquals("Kombi", result.name());
        assertEquals("Nadwozie kombi", result.description());
    }

    @Test
    void shouldReturnConflictWhenDatabaseRejectsDuplicateNameOnUpdate() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(categoryRepository.existsByNameIgnoreCaseAndIdNot("Kombi", 1L))
                .thenReturn(false);
        when(categoryRepository.saveAndFlush(any(Category.class)))
                .thenThrow(new DataIntegrityViolationException("uk_category_name"));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> categoryService.updateCategory(1L, new CategoryRequest("Kombi", "x"))
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
    }
}
