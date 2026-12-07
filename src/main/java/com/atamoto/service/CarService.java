package com.atamoto.service;

import com.atamoto.dto.CarRequest;
import com.atamoto.dto.CarResponse;
import com.atamoto.model.AppUser;
import com.atamoto.model.Car;
import com.atamoto.model.Category;
import com.atamoto.repository.CarRepository;
import com.atamoto.repository.CategoryRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

@Service
public class CarService {

    private final CarRepository carRepository;
    private final CategoryRepository categoryRepository;
    private final CurrentUserService currentUserService;
    private final CarAccessService carAccessService;
    private final CarImportService carImportService;
    private final CarMapper carMapper;

    public CarService(
            CarRepository carRepository,
            CategoryRepository categoryRepository,
            CurrentUserService currentUserService,
            CarAccessService carAccessService,
            CarImportService carImportService,
            CarMapper carMapper
    ) {
        this.carRepository = carRepository;
        this.categoryRepository = categoryRepository;
        this.currentUserService = currentUserService;
        this.carAccessService = carAccessService;
        this.carImportService = carImportService;
        this.carMapper = carMapper;
    }

    @Transactional(readOnly = true)
    public List<CarResponse> getAllCars() {
        return toResponses(carRepository.findAll());
    }

    @Transactional(readOnly = true)
    public CarResponse getCarById(Long id) {
        return carMapper.toResponse(findCarById(id));
    }

    @Transactional
    public CarResponse createCar(CarRequest request) {
        AppUser currentUser = currentUserService.getCurrentUser();

        Car savedCar = carRepository.save(buildCar(request, currentUser));

        return carMapper.toResponse(savedCar);
    }

    @Transactional
    public CarResponse updateCar(Long id, CarRequest request) {
        Car car = findCarById(id);

        carAccessService.checkCanModify(car, currentUserService.getCurrentUser());

        applyRequest(car, request);

        return carMapper.toResponse(carRepository.save(car));
    }

    @Transactional
    public void deleteCar(Long id) {
        Car car = findCarById(id);

        carAccessService.checkCanModify(car, currentUserService.getCurrentUser());

        carRepository.delete(car);
    }

    @Transactional(readOnly = true)
    public List<CarResponse> searchByBrand(String brand) {
        return toResponses(carRepository.findByBrandIgnoreCase(brand));
    }

    @Transactional(readOnly = true)
    public List<CarResponse> searchByModel(String model) {
        return toResponses(carRepository.findByModelContainingIgnoreCase(model));
    }

    @Transactional(readOnly = true)
    public List<CarResponse> getCarsUpToPrice(BigDecimal price) {
        return toResponses(carRepository.findByPriceLessThanEqual(price));
    }

    @Transactional
    public List<CarResponse> importCars(MultipartFile file) {
        List<CarRequest> requests = carImportService.readAndValidate(file);
        AppUser currentUser = currentUserService.getCurrentUser();

        List<Car> cars = requests.stream()
                .map(request -> buildCar(request, currentUser))
                .toList();

        return toResponses(carRepository.saveAll(cars));
    }

    private Car buildCar(CarRequest request, AppUser owner) {
        Car car = new Car();
        applyRequest(car, request);
        car.setOwner(owner);
        return car;
    }

    private void applyRequest(Car car, CarRequest request) {
        car.setBrand(request.brand());
        car.setModel(request.model());
        car.setYear(request.year());
        car.setMileage(request.mileage());
        car.setFuelType(request.fuelType());
        car.setPrice(request.price());
        car.setAvailable(request.available());
        car.setCategory(findCategoryById(request.categoryId()));
    }

    private List<CarResponse> toResponses(List<Car> cars) {
        return cars.stream()
                .map(carMapper::toResponse)
                .toList();
    }

    private Car findCarById(Long id) {
        return carRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Nie znaleziono samochodu o ID: " + id
                ));
    }

    private Category findCategoryById(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Nie znaleziono kategorii o ID: " + id
                ));
    }
}
