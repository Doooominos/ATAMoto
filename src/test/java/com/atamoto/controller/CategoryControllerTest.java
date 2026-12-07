package com.atamoto.controller;

import com.atamoto.dto.CategoryRequest;
import com.atamoto.dto.CategoryResponse;
import com.atamoto.security.JwtConfig;
import com.atamoto.security.JwtRoleConverter;
import com.atamoto.security.SecurityConfig;
import com.atamoto.service.CategoryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import java.util.List;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(value = CategoryController.class, properties = "atamoto.jwt.secret=01234567890123456789012345678901")
@Import({SecurityConfig.class, JwtConfig.class, JwtRoleConverter.class})
class CategoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CategoryService categoryService;

    @Test
    void getAllCategoriesShouldReturnCategories() throws Exception {

        CategoryResponse category = new CategoryResponse(
                1L,
                "SUV",
                "Samochody terenowe"
        );

        when(categoryService.getAllCategories())
                .thenReturn(List.of(category));

        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("SUV"))
                .andExpect(jsonPath("$[0].description").value("Samochody terenowe"));

        verify(categoryService).getAllCategories();
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createCategoryShouldCreateCategory() throws Exception {

        CategoryResponse response = new CategoryResponse(
                1L,
                "Sedan",
                "Samochody osobowe"
        );

        String requestJson = """
                {
                    "name": "Sedan",
                    "description": "Samochody osobowe"
                }
                """;

        when(categoryService.createCategory(any(CategoryRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Sedan"))
                .andExpect(jsonPath("$.description").value("Samochody osobowe"));

        verify(categoryService).createCategory(any(CategoryRequest.class));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createCategoryShouldReturnBadRequestWhenNameIsBlank() throws Exception {

        String invalidRequest = """
                {
                    "name": "",
                    "description": "Samochody osobowe"
                }
                """;

        mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidRequest))
                .andExpect(status().isBadRequest());

        verify(categoryService, never())
                .createCategory(any(CategoryRequest.class));
    }

    @Test
    void searchCategoriesShouldReturnBadRequestWhenNameIsBlank() throws Exception {
        mockMvc.perform(get("/api/categories/search").param("name", " "))
                .andExpect(status().isBadRequest());

        verify(categoryService, never()).searchCategories(any());
    }

    @Test
    @WithMockUser(roles = "USER")
    void createCategoryShouldBeForbiddenForUser() throws Exception {
        mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Sedan\", \"description\": \"x\"}"))
                .andExpect(status().isForbidden());

        verify(categoryService, never()).createCategory(any(CategoryRequest.class));
    }
}
