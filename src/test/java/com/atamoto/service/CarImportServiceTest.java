package com.atamoto.service;

import com.atamoto.dto.CarRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CarImportServiceTest {

    private static Validator validator;

    private final CarImportService service =
            new CarImportService(new ObjectMapper(), validator);

    @BeforeAll
    static void createValidator() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    void shouldReadAndValidateCars() {
        List<CarRequest> result = service.readAndValidate(file("""
                [
                    {"brand": "Toyota", "model": "Corolla", "year": 2020, "mileage": 50000,
                     "fuelType": "Benzyna", "price": 55000.50, "available": true, "categoryId": 1},
                    {"brand": "BMW", "model": "320d", "year": 2019, "mileage": 80000,
                     "fuelType": "Diesel", "price": 75000, "available": false, "categoryId": 2}
                ]
                """));

        assertEquals(2, result.size());
        assertEquals("Toyota", result.get(0).brand());
        assertEquals(0, new BigDecimal("55000.50").compareTo(result.get(0).price()));
        assertEquals("BMW", result.get(1).brand());
    }

    @Test
    void shouldRejectEmptyFile() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.readAndValidate(file(""))
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void shouldRejectNullFile() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.readAndValidate(null)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void shouldRejectInvalidJson() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.readAndValidate(file("niepoprawny json"))
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void shouldRejectEmptyList() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.readAndValidate(file("[]"))
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertTrue(exception.getReason().contains("nie zawiera"));
    }

    @Test
    void shouldReportPositionAndMessageOfInvalidCar() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.readAndValidate(file("""
                        [
                            {"brand": "Toyota", "model": "Corolla", "year": 2020, "mileage": 50000,
                             "fuelType": "Benzyna", "price": 55000, "available": true, "categoryId": 1},
                            {"brand": "", "model": "320d", "year": 2019, "mileage": 80000,
                             "fuelType": "Diesel", "price": 75000, "available": true, "categoryId": 1}
                        ]
                        """))
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertTrue(exception.getReason().contains("nr 2"));
        assertTrue(exception.getReason().contains("Marka jest wymagana"));
    }

    private MockMultipartFile file(String content) {
        return new MockMultipartFile(
                "file",
                "cars.json",
                "application/json",
                content.getBytes(StandardCharsets.UTF_8)
        );
    }
}
