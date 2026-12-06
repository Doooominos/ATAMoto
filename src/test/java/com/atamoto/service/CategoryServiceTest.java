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

        when(categoryRepository.save(any(Category.class)))
                .thenAnswer(invocation -> {
                    Category saved = invocation.getArgument(0);
                    saved.setId(2L);
                    return saved;
                });

        CategoryResponse result = categoryService.createCategory(request);

        assertEquals(2L, result.id());
        assertEquals("Sedan", result.name());

        verify(categoryRepository).save(any(Category.class));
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
}
