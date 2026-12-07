
package com.atamoto.controller;

import com.atamoto.dto.CarRequest;
import com.atamoto.dto.CarResponse;
import com.atamoto.security.JwtConfig;
import com.atamoto.security.JwtRoleConverter;
import com.atamoto.security.SecurityConfig;
import com.atamoto.service.CarService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
        value = CarController.class,
        properties = "atamoto.jwt.secret=01234567890123456789012345678901"
)
@Import({SecurityConfig.class, JwtConfig.class, JwtRoleConverter.class})
class CarControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CarService carService;

    @Test
    void getAllCarsShouldReturnCars() throws Exception {
        CarResponse car = new CarResponse(
                1L,
                "Toyota",
                "Corolla",
                2020,
                50000,
                "Benzyna",
                new BigDecimal("55000.00"),
                true,
                1L,
                "SUV"
        );

        when(carService.getAllCars()).thenReturn(List.of(car));

        mockMvc.perform(get("/api/cars"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].brand").value("Toyota"))
                .andExpect(jsonPath("$[0].model").value("Corolla"))
                .andExpect(jsonPath("$[0].categoryId").value(1))
                .andExpect(jsonPath("$[0].categoryName").value("SUV"));

        verify(carService).getAllCars();
    }

    @Test
    @WithMockUser(roles = "USER")
    void addCarShouldCreateCar() throws Exception {
        CarResponse response = new CarResponse(
                1L,
                "Toyota",
                "Corolla",
                2020,
                50000,
                "Benzyna",
                new BigDecimal("55000.00"),
                true,
                1L,
                "SUV"
        );

        String requestJson = """
                {
                    "brand": "Toyota",
                    "model": "Corolla",
                    "year": 2020,
                    "mileage": 50000,
                    "fuelType": "Benzyna",
                    "price": 55000,
                    "available": true,
                    "categoryId": 1
                }
                """;

        when(carService.createCar(any(CarRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/cars")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.brand").value("Toyota"))
                .andExpect(jsonPath("$.model").value("Corolla"))
                .andExpect(jsonPath("$.categoryId").value(1))
                .andExpect(jsonPath("$.categoryName").value("SUV"));

        verify(carService).createCar(any(CarRequest.class));
    }

    @Test
    @WithMockUser(roles = "USER")
    void addCarShouldReturnBadRequestWhenBrandIsBlank() throws Exception {
        String invalidRequest = """
                {
                    "brand": "",
                    "model": "Corolla",
                    "year": 2020,
                    "mileage": 50000,
                    "fuelType": "Benzyna",
                    "price": 55000,
                    "available": true,
                    "categoryId": 1
                }
                """;

        mockMvc.perform(post("/api/cars")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidRequest))
                .andExpect(status().isBadRequest());

        verify(carService, never()).createCar(any(CarRequest.class));
    }

    @Test
    @WithMockUser(roles = "USER")
    void addCarShouldReturnBadRequestWhenCategoryIdIsMissing() throws Exception {
        String invalidRequest = """
                {
                    "brand": "Toyota",
                    "model": "Corolla",
                    "year": 2020,
                    "mileage": 50000,
                    "fuelType": "Benzyna",
                    "price": 55000,
                    "available": true
                }
                """;

        mockMvc.perform(post("/api/cars")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidRequest))
                .andExpect(status().isBadRequest());

        verify(carService, never()).createCar(any(CarRequest.class));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void importCarsShouldReturnCreatedAndImportedCars() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "cars.json",
                "application/json",
                """
                [
                    {
                        "brand": "Toyota",
                        "model": "Corolla",
                        "year": 2020,
                        "mileage": 50000,
                        "fuelType": "Benzyna",
                        "price": 55000,
                        "available": true,
                        "categoryId": 1
                    }
                ]
                """.getBytes()
        );

        CarResponse response = new CarResponse(
                1L,
                "Toyota",
                "Corolla",
                2020,
                50000,
                "Benzyna",
                new BigDecimal("55000.00"),
                true,
                1L,
                "SUV"
        );

        when(carService.importCars(any(MultipartFile.class)))
                .thenReturn(List.of(response));

        mockMvc.perform(multipart("/api/cars/import")
                        .file(file))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].brand").value("Toyota"))
                .andExpect(jsonPath("$[0].model").value("Corolla"))
                .andExpect(jsonPath("$[0].categoryId").value(1))
                .andExpect(jsonPath("$[0].categoryName").value("SUV"));

        verify(carService).importCars(any(MultipartFile.class));
    }

    @Test
    @WithMockUser(roles = "USER")
    void deleteCarShouldBeAllowedForUser() throws Exception {
        mockMvc.perform(delete("/api/cars/{id}", 1L))
                .andExpect(status().isNoContent());

        verify(carService).deleteCar(1L);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void deleteCarShouldBeAllowedForAdmin() throws Exception {
        mockMvc.perform(delete("/api/cars/{id}", 1L))
                .andExpect(status().isNoContent());

        verify(carService).deleteCar(1L);
    }

    @Test
    void deleteCarShouldReturnUnauthorizedWhenNotLoggedIn() throws Exception {
        mockMvc.perform(delete("/api/cars/{id}", 1L))
                .andExpect(status().isUnauthorized());

        verify(carService, never()).deleteCar(any());
    }

    @Test
    @WithMockUser(roles = "USER")
    void importCarsShouldBeForbiddenForUser() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "cars.json", "application/json", "[]".getBytes()
        );

        mockMvc.perform(multipart("/api/cars/import").file(file))
                .andExpect(status().isForbidden());

        verify(carService, never()).importCars(any(MultipartFile.class));
    }

    @Test
    void searchByBrandShouldReturnBadRequestWhenBrandIsBlank() throws Exception {
        mockMvc.perform(get("/api/cars/search").param("brand", "  "))
                .andExpect(status().isBadRequest());

        verify(carService, never()).searchByBrand(any());
    }

    @Test
    void searchByModelShouldReturnBadRequestWhenModelIsTooLong() throws Exception {
        mockMvc.perform(get("/api/cars/search/model").param("model", "a".repeat(101)))
                .andExpect(status().isBadRequest());

        verify(carService, never()).searchByModel(any());
    }

    @Test
    void searchByPriceShouldReturnBadRequestWhenMaxPriceIsNotPositive() throws Exception {
        mockMvc.perform(get("/api/cars/search/price").param("maxPrice", "0"))
                .andExpect(status().isBadRequest());

        verify(carService, never()).getCarsUpToPrice(any());
    }

    @Test
    void searchByPriceShouldPassBigDecimalToService() throws Exception {
        when(carService.getCarsUpToPrice(new BigDecimal("60000.50")))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/cars/search/price").param("maxPrice", "60000.50"))
                .andExpect(status().isOk());

        verify(carService).getCarsUpToPrice(new BigDecimal("60000.50"));
    }
}
