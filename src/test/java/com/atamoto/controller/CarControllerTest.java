package com.atamoto.controller;
import com.atamoto.dto.CarRequest;
import com.atamoto.dto.CarResponse;
import com.atamoto.service.CarService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import java.util.List;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
        value = CarController.class,
        properties = "atamoto.jwt.secret=01234567890123456789012345678901"
)
@org.springframework.context.annotation.Import(
        com.atamoto.security.SecurityConfig.class
)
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
                55000,
                true
        );

        when(carService.getAllCars()).thenReturn(List.of(car));

        mockMvc.perform(get("/api/cars"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].brand").value("Toyota"))
                .andExpect(jsonPath("$[0].model").value("Corolla"));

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
                55000,
                true
        );

        String requestJson = """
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

        when(carService.createCar(any(CarRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/cars")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.brand").value("Toyota"))
                .andExpect(jsonPath("$.model").value("Corolla"));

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
                    "available": true
                }
                """;

        mockMvc.perform(post("/api/cars")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidRequest))
                .andExpect(status().isBadRequest());

        verify(carService, never()).createCar(any(CarRequest.class));
    }
}
