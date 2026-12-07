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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@WithMockUser(username = "integration@test.com", roles = "USER")
class CarControllerIntegrationTest {

    private static final String USER_EMAIL = "integration@test.com";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CarRepository carRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private UserRepository userRepository;

    private AppUser testUser;
    private Category testCategory;
    private Car testCar;

    @BeforeEach
    void setUp() {
        testUser = new AppUser();
        testUser.setEmail(USER_EMAIL);
        testUser.setPassword("test-password");
        testUser.setRole(UserRole.USER);
        testUser = userRepository.save(testUser);

        testCategory = new Category();
        testCategory.setName("Samochody osobowe");
        testCategory.setDescription("Kategoria testowa");
        testCategory = categoryRepository.save(testCategory);

        testCar = new Car();
        testCar.setBrand("Toyota");
        testCar.setModel("Corolla");
        testCar.setYear(2022);
        testCar.setMileage(25000);
        testCar.setFuelType("Benzyna");
        testCar.setPrice(new BigDecimal("75000.00"));
        testCar.setAvailable(true);
        testCar.setOwner(testUser);
        testCar.setCategory(testCategory);
        testCar = carRepository.save(testCar);

        AppUser admin = new AppUser();
        admin.setEmail("admin@test.com");
        admin.setPassword("test-password");
        admin.setRole(UserRole.ADMIN);
        userRepository.save(admin);

        AppUser other = new AppUser();
        other.setEmail("other@test.com");
        other.setPassword("test-password");
        other.setRole(UserRole.USER);
        userRepository.save(other);
    }

    @Test
    void shouldGetAllCars() throws Exception {
        mockMvc.perform(get("/api/cars"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].brand").value("Toyota"))
                .andExpect(jsonPath("$[0].model").value("Corolla"));
    }

    @Test
    void shouldGetCarById() throws Exception {
        mockMvc.perform(get("/api/cars/{id}", testCar.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.brand").value("Toyota"))
                .andExpect(jsonPath("$.model").value("Corolla"))
                .andExpect(jsonPath("$.categoryName").value("Samochody osobowe"));
    }

    @Test
    void shouldSearchCars() throws Exception {
        mockMvc.perform(get("/api/cars/search")
                        .param("brand", "Toyota"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].brand").value("Toyota"));

        mockMvc.perform(get("/api/cars/search/model")
                        .param("model", "Corolla"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].model").value("Corolla"));

        mockMvc.perform(get("/api/cars/search/price")
                        .param("maxPrice", "80000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].brand").value("Toyota"));
    }

    @Test
    void shouldCreateCar() throws Exception {
        String requestBody = """
                {
                    "brand": "BMW",
                    "model": "320d",
                    "year": 2021,
                    "mileage": 40000,
                    "fuelType": "Diesel",
                    "price": 95000,
                    "available": true,
                    "categoryId": %d
                }
                """.formatted(testCategory.getId());

        mockMvc.perform(post("/api/cars")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.brand").value("BMW"))
                .andExpect(jsonPath("$.model").value("320d"))
                .andExpect(jsonPath("$.categoryName").value("Samochody osobowe"));
    }

    @Test
    void shouldUpdateCar() throws Exception {
        String requestBody = """
                {
                    "brand": "Toyota",
                    "model": "Camry",
                    "year": 2023,
                    "mileage": 10000,
                    "fuelType": "Hybryda",
                    "price": 120000,
                    "available": true,
                    "categoryId": %d
                }
                """.formatted(testCategory.getId());

        mockMvc.perform(put("/api/cars/{id}", testCar.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.model").value("Camry"))
                .andExpect(jsonPath("$.year").value(2023));
    }

    @Test
    @WithMockUser(username = "admin@test.com", roles = "ADMIN")
    void shouldDeleteCar() throws Exception {
        Long carId = testCar.getId();

        mockMvc.perform(delete("/api/cars/{id}", carId))
                .andExpect(status().isNoContent());

        org.junit.jupiter.api.Assertions.assertFalse(
                carRepository.existsById(carId)
        );
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void shouldExportCarsAsJson() throws Exception {
        mockMvc.perform(get("/api/cars/export"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(header().string(
                        "Content-Disposition",
                        containsString("cars.json")
                ))
                .andExpect(jsonPath("$[0].brand").value("Toyota"));
    }

    @Test
    @WithMockUser(username = "admin@test.com", roles = "ADMIN")
    void shouldImportCarsFromJson() throws Exception {
        String json = """
                [
                    {
                        "brand": "Audi",
                        "model": "A4",
                        "year": 2022,
                        "mileage": 15000,
                        "fuelType": "Benzyna",
                        "price": 110000,
                        "available": true,
                        "categoryId": %d
                    }
                ]
                """.formatted(testCategory.getId());

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "cars.json",
                MediaType.APPLICATION_JSON_VALUE,
                json.getBytes(java.nio.charset.StandardCharsets.UTF_8)
        );

        mockMvc.perform(multipart("/api/cars/import")
                        .file(file))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].brand").value("Audi"))
                .andExpect(jsonPath("$[0].model").value("A4"));
    }

    @Test
    void shouldDeleteOwnCarAsUser() throws Exception {
        Long carId = testCar.getId();

        mockMvc.perform(delete("/api/cars/{id}", carId))
                .andExpect(status().isNoContent());

        org.junit.jupiter.api.Assertions.assertFalse(
                carRepository.existsById(carId)
        );
    }

    @Test
    @WithMockUser(username = "other@test.com", roles = "USER")
    void shouldNotDeleteAnotherUsersCar() throws Exception {
        Long carId = testCar.getId();

        mockMvc.perform(delete("/api/cars/{id}", carId))
                .andExpect(status().isForbidden());

        org.junit.jupiter.api.Assertions.assertTrue(
                carRepository.existsById(carId)
        );
    }

    @Test
    @WithMockUser(username = "other@test.com", roles = "USER")
    void shouldNotUpdateAnotherUsersCar() throws Exception {
        String requestBody = """
                {
                    "brand": "Toyota",
                    "model": "Camry",
                    "year": 2023,
                    "mileage": 10000,
                    "fuelType": "Hybryda",
                    "price": 120000,
                    "available": true,
                    "categoryId": %d
                }
                """.formatted(testCategory.getId());

        mockMvc.perform(put("/api/cars/{id}", testCar.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldRejectPriceWithMoreThanTwoDecimalPlaces() throws Exception {
        String requestBody = """
                {
                    "brand": "BMW",
                    "model": "320d",
                    "year": 2021,
                    "mileage": 40000,
                    "fuelType": "Diesel",
                    "price": 95000.123,
                    "available": true,
                    "categoryId": %d
                }
                """.formatted(testCategory.getId());

        mockMvc.perform(post("/api/cars")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest());
    }
}
