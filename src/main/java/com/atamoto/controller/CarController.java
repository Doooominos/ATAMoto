package com.atamoto.controller;
import com.atamoto.model.Car;
import com.atamoto.repository.CarRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/cars")
public class CarController {

    private final CarRepository carRepository;

    public CarController(CarRepository carRepository) {
        this.carRepository = carRepository;
    }

    @GetMapping
    public List<Car> getAllCars() {
        return carRepository.findAll();
    }

    @GetMapping("/{id}")
    public Car getCarById(@PathVariable Long id) {
        return carRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Car not found"));
    }

    @GetMapping("/search")
    public List<Car> searchCars(@RequestParam String brand) {
        return carRepository.findByBrandIgnoreCase(brand);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Car addCar(@Valid @RequestBody Car car) {
        car.setId(null);
        return carRepository.save(car);
    }

    @PutMapping("/{id}")
    public Car updateCar(@PathVariable Long id,
                         @Valid @RequestBody Car updatedCar) {

        Car car = getCarById(id);

        car.setBrand(updatedCar.getBrand());
        car.setModel(updatedCar.getModel());
        car.setYear(updatedCar.getYear());
        car.setMileage(updatedCar.getMileage());
        car.setFuelType(updatedCar.getFuelType());
        car.setPrice(updatedCar.getPrice());
        car.setAvailable(updatedCar.isAvailable());

        return carRepository.save(car);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCar(@PathVariable Long id) {
        Car car = getCarById(id);
        carRepository.delete(car);
    }
}
