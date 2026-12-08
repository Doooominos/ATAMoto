package com.atamoto.controller;

import com.atamoto.dto.CategoryRequest;
import com.atamoto.dto.CategoryResponse;
import com.atamoto.service.CategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
@Tag(name = "Kategorie", description = "Kategorie samochodów. Odczyt publiczny, zapis tylko dla ADMIN.")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @Operation(summary = "Lista kategorii", description = "Endpoint publiczny.")
    @ApiResponse(responseCode = "200", description = "Lista kategorii")
    @SecurityRequirements
    @GetMapping
    public List<CategoryResponse> getAllCategories() {
        return categoryService.getAllCategories();
    }

    @Operation(summary = "Szczegóły kategorii", description = "Endpoint publiczny.")
    @ApiResponse(responseCode = "200", description = "Kategoria")
    @ApiResponse(responseCode = "404", description = "Nie znaleziono kategorii", content = @Content)
    @SecurityRequirements
    @GetMapping("/{id}")
    public CategoryResponse getCategoryById(@PathVariable Long id) {
        return categoryService.getCategoryById(id);
    }

    @Operation(summary = "Wyszukiwanie kategorii", description = "Fragment nazwy, bez rozróżniania wielkości liter (maks. 100 znaków).")
    @ApiResponse(responseCode = "200", description = "Pasujące kategorie")
    @ApiResponse(responseCode = "400", description = "Pusty lub zbyt długi parametr", content = @Content)
    @SecurityRequirements
    @GetMapping("/search")
    public List<CategoryResponse> searchCategories(
            @RequestParam @NotBlank @Size(max = 100) String name) {
        return categoryService.searchCategories(name);
    }

    @Operation(summary = "Dodanie kategorii", description = "Tylko ADMIN. Nazwa musi być unikalna (bez rozróżniania wielkości liter).")
    @ApiResponse(responseCode = "201", description = "Kategoria dodana")
    @ApiResponse(responseCode = "400", description = "Niepoprawne dane", content = @Content)
    @ApiResponse(responseCode = "401", description = "Brak lub nieprawidłowy token", content = @Content)
    @ApiResponse(responseCode = "403", description = "Wymagana rola ADMIN", content = @Content)
    @ApiResponse(responseCode = "409", description = "Kategoria o tej nazwie już istnieje", content = @Content)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse createCategory(
            @Valid @RequestBody CategoryRequest request) {
        return categoryService.createCategory(request);
    }

    @Operation(summary = "Edycja kategorii", description = "Tylko ADMIN.")
    @ApiResponse(responseCode = "200", description = "Kategoria zaktualizowana")
    @ApiResponse(responseCode = "400", description = "Niepoprawne dane", content = @Content)
    @ApiResponse(responseCode = "401", description = "Brak lub nieprawidłowy token", content = @Content)
    @ApiResponse(responseCode = "403", description = "Wymagana rola ADMIN", content = @Content)
    @ApiResponse(responseCode = "404", description = "Nie znaleziono kategorii", content = @Content)
    @ApiResponse(responseCode = "409", description = "Kategoria o tej nazwie już istnieje", content = @Content)
    @PutMapping("/{id}")
    public CategoryResponse updateCategory(
            @PathVariable Long id,
            @Valid @RequestBody CategoryRequest request) {
        return categoryService.updateCategory(id, request);
    }

    @Operation(summary = "Usunięcie kategorii", description = "Tylko ADMIN. Nie można usunąć kategorii przypisanej do samochodów.")
    @ApiResponse(responseCode = "204", description = "Kategoria usunięta")
    @ApiResponse(responseCode = "401", description = "Brak lub nieprawidłowy token", content = @Content)
    @ApiResponse(responseCode = "403", description = "Wymagana rola ADMIN", content = @Content)
    @ApiResponse(responseCode = "404", description = "Nie znaleziono kategorii", content = @Content)
    @ApiResponse(responseCode = "409", description = "Kategoria jest przypisana do samochodów", content = @Content)
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCategory(@PathVariable Long id) {
        categoryService.deleteCategory(id);
    }
}
