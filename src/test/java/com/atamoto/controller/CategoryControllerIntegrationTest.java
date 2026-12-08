package com.atamoto.controller;

import com.atamoto.model.AppUser;
import com.atamoto.model.Car;
import com.atamoto.model.Category;
import com.atamoto.model.UserRole;
import com.atamoto.repository.CarRepository;
import com.atamoto.repository.CategoryRepository;
import com.atamoto.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@WithMockUser(roles = "ADMIN")
class CategoryControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private CarRepository carRepository;

    @Autowired
    private UserRepository userRepository;

    private Category suv;

    @BeforeEach
    void setUp() {
        suv = new Category();
        suv.setName("SUV");
        suv.setDescription("Samochody terenowe");
        suv = categoryRepository.save(suv);
    }

    @Test
    @WithMockUser(roles = "USER")
    void shouldGetAllCategoriesWithoutAdminRole() throws Exception {
        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("SUV"));
    }

    @Test
    void shouldGetCategoryById() throws Exception {
        mockMvc.perform(get("/api/categories/{id}", suv.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("SUV"))
                .andExpect(jsonPath("$.description").value("Samochody terenowe"));
    }

    @Test
    void shouldReturnNotFoundForUnknownCategory() throws Exception {
        mockMvc.perform(get("/api/categories/{id}", 999_999L))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldSearchCategoriesIgnoringCase() throws Exception {
        mockMvc.perform(get("/api/categories/search").param("name", "suv"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("SUV"));
    }

    @Test
    void shouldReturnBadRequestForBlankSearchName() throws Exception {
        mockMvc.perform(get("/api/categories/search").param("name", " "))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldCreateCategory() throws Exception {
        mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"  Sedan \", \"description\": \"Samochody osobowe\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Sedan"));
    }

    @Test
    void shouldReturnConflictForDuplicateNameIgnoringCase() throws Exception {
        mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"suv\", \"description\": \"duplikat\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void shouldReturnBadRequestForBlankName() throws Exception {
        mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"\", \"description\": \"x\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldUpdateCategory() throws Exception {
        mockMvc.perform(put("/api/categories/{id}", suv.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Crossover\", \"description\": \"Nowy opis\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Crossover"))
                .andExpect(jsonPath("$.description").value("Nowy opis"));
    }

    @Test
    void shouldAllowUpdatingCategoryWithItsOwnName() throws Exception {
        mockMvc.perform(put("/api/categories/{id}", suv.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"SUV\", \"description\": \"Zmieniony opis\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void shouldDeleteUnusedCategory() throws Exception {
        mockMvc.perform(delete("/api/categories/{id}", suv.getId()))
                .andExpect(status().isNoContent());

        assertFalse(categoryRepository.existsById(suv.getId()));
    }

    @Test
    void shouldNotDeleteCategoryAssignedToCar() throws Exception {
        AppUser owner = new AppUser();
        owner.setEmail("owner@test.com");
        owner.setPassword("hash");
        owner.setRole(UserRole.USER);
        owner = userRepository.save(owner);

        Car car = new Car();
        car.setBrand("Kia");
        car.setModel("Sportage");
        car.setYear(2021);
        car.setMileage(1000);
        car.setFuelType("Benzyna");
        car.setPrice(new BigDecimal("99000.00"));
        car.setAvailable(true);
        car.setOwner(owner);
        car.setCategory(suv);
        carRepository.save(car);

        mockMvc.perform(delete("/api/categories/{id}", suv.getId()))
                .andExpect(status().isConflict());

        assertTrue(categoryRepository.existsById(suv.getId()));
    }

    @Test
    @WithMockUser(roles = "USER")
    void shouldForbidModifyingCategoriesForUser() throws Exception {
        mockMvc.perform(delete("/api/categories/{id}", suv.getId()))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/categories/{id}", suv.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"X\", \"description\": \"x\"}"))
                .andExpect(status().isForbidden());
    }
}
