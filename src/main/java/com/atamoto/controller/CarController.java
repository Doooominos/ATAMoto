package com.atamoto.controller;
import com.atamoto.model.Car;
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
    public List<Car> getAllCars() {
        return carService.getAllCars();
    }

    @GetMapping("/{id}")
    public Car getCarById(@PathVariable Long id) {
        return carService.getCarById(id);
    }

    @GetMapping("/search")
    public List<Car> searchCarsByBrand(@RequestParam String brand) {
        return carService.searchByBrand(brand);
    }

    @GetMapping("/search/model")
    public List<Car> searchCarsByModel(@RequestParam String model) {
        return carService.searchByModel(model);
    }

    @GetMapping("/search/price")
    public List<Car> searchCarsByPrice(@RequestParam BigDecimal maxPrice) {
        return carService.getCarsUpToPrice(maxPrice);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Car addCar(@Valid @RequestBody Car car) {
        return carService.createCar(car);
    }

    @PutMapping("/{id}")
    public Car updateCar(
            @PathVariable Long id,
            @Valid @RequestBody Car updatedCar
    ) {
        return carService.updateCar(id, updatedCar);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCar(@PathVariable Long id) {
        carService.deleteCar(id);
    }
}
