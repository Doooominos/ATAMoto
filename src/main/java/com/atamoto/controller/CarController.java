package com.atamoto.controller;

import com.atamoto.dto.CarRequest;
import com.atamoto.dto.CarResponse;
import com.atamoto.service.CarService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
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
            @RequestParam @NotBlank @Size(max = 100) String brand
    ) {
        return carService.searchByBrand(brand);
    }

    @GetMapping("/search/model")
    public List<CarResponse> searchCarsByModel(
            @RequestParam @NotBlank @Size(max = 100) String model
    ) {
        return carService.searchByModel(model);
    }

    @GetMapping("/search/price")
    public List<CarResponse> searchCarsByPrice(
            @RequestParam @Positive BigDecimal maxPrice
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

    @GetMapping(value = "/export", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<CarResponse>> exportCars() {
        HttpHeaders headers = new HttpHeaders();

        headers.setContentDisposition(
                ContentDisposition
                        .attachment()
                        .filename("cars.json")
                        .build()
        );

        headers.setContentType(MediaType.APPLICATION_JSON);

        return new ResponseEntity<>(
                carService.getAllCars(),
                headers,
                HttpStatus.OK
        );
    }

    @PostMapping(
            value = "/import",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    @ResponseStatus(HttpStatus.CREATED)
    public List<CarResponse> importCars(
            @RequestParam("file") MultipartFile file
    ) {
        return carService.importCars(file);
    }
}
