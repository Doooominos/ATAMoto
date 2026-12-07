package com.atamoto.service;

import com.atamoto.dto.CarRequest;
import com.atamoto.dto.CarResponse;
import com.atamoto.model.AppUser;
import com.atamoto.model.Car;
import com.atamoto.model.Category;
import com.atamoto.model.UserRole;
import com.atamoto.repository.CarRepository;
import com.atamoto.repository.CategoryRepository;
import com.atamoto.repository.UserRepository;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.core.JacksonException;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Service
public class CarService {

    private final CarRepository carRepository;
    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final ObjectMapper objectMapper;
    private final Validator validator;

    public CarService(
            CarRepository carRepository,
            UserRepository userRepository,
            CategoryRepository categoryRepository,
            ObjectMapper objectMapper,
            Validator validator
    ) {
        this.carRepository = carRepository;
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.objectMapper = objectMapper;
        this.validator = validator;
    }

    @Transactional(readOnly = true)
    public List<CarResponse> getAllCars() {
        return carRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CarResponse getCarById(Long id) {
        return toResponse(findCarById(id));
    }

    @Transactional
    public CarResponse createCar(CarRequest request) {
        AppUser currentUser = getCurrentUser();

        Car car = new Car();
        updateCarFields(car, request);
        car.setOwner(currentUser);

        Car savedCar = carRepository.save(car);

        return toResponse(savedCar);
    }

    @Transactional
    public CarResponse updateCar(Long id, CarRequest request) {
        Car car = findCarById(id);
        AppUser currentUser = getCurrentUser();

        checkOwnerOrAdmin(car, currentUser);

        updateCarFields(car, request);

        Car updatedCar = carRepository.save(car);

        return toResponse(updatedCar);
    }

    @Transactional
    public void deleteCar(Long id) {
        Car car = findCarById(id);
        AppUser currentUser = getCurrentUser();

        checkOwnerOrAdmin(car, currentUser);

        carRepository.delete(car);
    }

    @Transactional(readOnly = true)
    public List<CarResponse> searchByBrand(String brand) {
        return carRepository.findByBrandIgnoreCase(brand)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CarResponse> searchByModel(String model) {
        return carRepository.findByModelContainingIgnoreCase(model)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CarResponse> getCarsUpToPrice(BigDecimal price) {
        return carRepository.findByPriceLessThanEqual(price.doubleValue())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public List<CarResponse> importCars(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Plik JSON jest pusty"
            );
        }

        List<CarRequest> requests;

        try {
            requests = objectMapper.readValue(
                    file.getInputStream(),
                    new TypeReference<List<CarRequest>>() {}
            );
        } catch (IOException | JacksonException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Nie udało się odczytać pliku JSON"
            );
        }

        if (requests == null || requests.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Plik JSON nie zawiera samochodów"
            );
        }

        AppUser currentUser = getCurrentUser();

        List<Car> cars = new ArrayList<>();

        for (int i = 0; i < requests.size(); i++) {

            CarRequest request = requests.get(i);

            Set<ConstraintViolation<CarRequest>> violations =
                    validator.validate(request);

            if (!violations.isEmpty()) {
                String errors = violations.stream()
                        .map(ConstraintViolation::getMessage)
                        .reduce((a, b) -> a + "; " + b)
                        .orElse("Niepoprawne dane");

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Błąd w samochodzie nr " + (i + 1) + ": " + errors
                );
            }

            Car car = new Car();

            updateCarFields(car, request);
            car.setOwner(currentUser);

            cars.add(car);
        }

        return carRepository.saveAll(cars)
                .stream()
                .map(this::toResponse)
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

    private void updateCarFields(Car car, CarRequest request) {
        car.setBrand(request.brand());
        car.setModel(request.model());
        car.setYear(request.year());
        car.setMileage(request.mileage());
        car.setFuelType(request.fuelType());
        car.setPrice(request.price());
        car.setAvailable(request.available());
        car.setCategory(findCategoryById(request.categoryId()));
    }

    private CarResponse toResponse(Car car) {
        Category category = car.getCategory();

        return new CarResponse(
                car.getId(),
                car.getBrand(),
                car.getModel(),
                car.getYear(),
                car.getMileage(),
                car.getFuelType(),
                car.getPrice(),
                car.isAvailable(),
                category != null ? category.getId() : null,
                category != null ? category.getName() : null
        );
    }

    private AppUser getCurrentUser() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Wymagane jest zalogowanie"
            );
        }

        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Nie znaleziono zalogowanego użytkownika"
                ));
    }

    private boolean isAdmin(AppUser user) {
        return user.getRole() == UserRole.ADMIN;
    }

    private void checkOwnerOrAdmin(Car car, AppUser user) {
        boolean isOwner = car.getOwner() != null
                && Objects.equals(car.getOwner().getId(), user.getId());

        if (!isOwner && !isAdmin(user)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Możesz zarządzać wyłącznie własnymi ogłoszeniami"
            );
        }
    }
}
