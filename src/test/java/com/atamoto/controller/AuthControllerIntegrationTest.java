package com.atamoto.controller;

import com.atamoto.model.Category;
import com.atamoto.repository.CategoryRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CategoryRepository categoryRepository;

    @Test
    void registerShouldCreateUserAndReturnToken() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credentials("New.User@Test.COM", "password123")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.email").value("new.user@test.com"))
                .andExpect(jsonPath("$.role").value("USER"));
    }

    @Test
    void registerShouldReturnConflictForExistingEmail() throws Exception {
        register("dup@test.com", "password123");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credentials("DUP@test.com", "password123")))
                .andExpect(status().isConflict());
    }

    @Test
    void registerShouldReturnBadRequestForTooShortPassword() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credentials("short@test.com", "123")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void registerShouldReturnBadRequestForInvalidEmail() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credentials("to-nie-jest-email", "password123")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void loginShouldReturnTokenForValidCredentials() throws Exception {
        register("login@test.com", "password123");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credentials("login@test.com", "password123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.email").value("login@test.com"));
    }

    @Test
    void loginShouldReturnUnauthorizedForWrongPassword() throws Exception {
        register("wrong@test.com", "password123");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credentials("wrong@test.com", "zle-haslo-123")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginShouldReturnUnauthorizedForUnknownUser() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credentials("ghost@test.com", "password123")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void issuedTokenShouldAllowUserToCreateCar() throws Exception {
        String token = register("owner@test.com", "password123");
        Category category = saveCategory("Kombi");

        mockMvc.perform(post("/api/cars")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(carJson(category.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.brand").value("Skoda"))
                .andExpect(jsonPath("$.price").value(45000.5));
    }

    @Test
    void userTokenShouldNotAllowCreatingCategory() throws Exception {
        String token = register("plain@test.com", "password123");

        mockMvc.perform(post("/api/categories")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Coupe\", \"description\": \"x\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void requestWithoutTokenShouldBeUnauthorized() throws Exception {
        Category category = saveCategory("Hatchback");

        mockMvc.perform(post("/api/cars")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(carJson(category.getId())))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void requestWithGarbageTokenShouldBeUnauthorized() throws Exception {
        mockMvc.perform(delete("/api/cars/{id}", 1L)
                        .header("Authorization", "Bearer to.nie.jest.jwt"))
                .andExpect(status().isUnauthorized());
    }

    private String register(String email, String password) throws Exception {
        String body = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credentials(email, password)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return JsonPath.read(body, "$.token");
    }

    private Category saveCategory(String name) {
        Category category = new Category();
        category.setName(name);
        category.setDescription("Kategoria testowa");
        return categoryRepository.save(category);
    }

    private String credentials(String email, String password) {
        return "{\"email\": \"" + email + "\", \"password\": \"" + password + "\"}";
    }

    private String carJson(Long categoryId) {
        return """
                {
                    "brand": "Skoda",
                    "model": "Octavia",
                    "year": 2021,
                    "mileage": 30000,
                    "fuelType": "Diesel",
                    "price": 45000.50,
                    "available": true,
                    "categoryId": %d
                }
                """.formatted(categoryId);
    }
}
