package com.atamoto.controller;

import com.atamoto.dto.CarRequest;
import com.atamoto.dto.CarResponse;
import com.atamoto.service.CarService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/cars")
public class CarController {

    private final CarService carService;

    public CarController(CarService carService) {
        this.carService = carService;
    }

    @GetMapping
    public List<CarResponse> getAllCars() {
        return carService.getAllCars();
    }

    @GetMapping("/{id}")
    public CarResponse getCarById(@PathVariable Long id) {
        return carService.getCarById(id);
    }

    @GetMapping("/search")
    public List<CarResponse> searchCarsByBrand(
            @RequestParam String brand
    ) {
        return carService.searchByBrand(brand);
    }

    @GetMapping("/search/model")
    public List<CarResponse> searchCarsByModel(
            @RequestParam String model
    ) {
        return carService.searchByModel(model);
    }

    @GetMapping("/search/price")
    public List<CarResponse> searchCarsByPrice(
            @RequestParam BigDecimal maxPrice
    ) {
        return carService.getCarsUpToPrice(maxPrice);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CarResponse addCar(
            @Valid @RequestBody CarRequest carRequest
    ) {
        return carService.createCar(carRequest);
    }

    @PutMapping("/{id}")
    public CarResponse updateCar(
            @PathVariable Long id,
            @Valid @RequestBody CarRequest carRequest
    ) {
        return carService.updateCar(id, carRequest);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCar(@PathVariable Long id) {
        carService.deleteCar(id);
    }
}
