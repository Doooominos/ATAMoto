package com.atamoto.service;

import com.atamoto.dto.CarRequest;
import com.atamoto.dto.CarResponse;
import com.atamoto.model.AppUser;
import com.atamoto.model.Car;
import com.atamoto.model.Category;
import com.atamoto.model.UserRole;
import com.atamoto.repository.CarRepository;
import com.atamoto.repository.CategoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CarServiceTest {

    @Mock
    private CarRepository carRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private CurrentUserService currentUserService;

    @Mock
    private CarImportService carImportService;

    private CarService carService;

    private AppUser user;
    private Category category;

    @BeforeEach
    void setUp() {
        user = createUser(1L, "user@test.com", UserRole.USER);
        category = new Category(1L, "SUV", "Samochody terenowe");

        carService = new CarService(
                carRepository,
                categoryRepository,
                currentUserService,
                new CarAccessService(),
                carImportService,
                new CarMapper()
        );
    }

    @Test
    void getAllCarsShouldReturnAllCars() {
        when(carRepository.findAll()).thenReturn(List.of(createCar(1L, user)));

        List<CarResponse> result = carService.getAllCars();

        assertEquals(1, result.size());
        verify(carRepository).findAll();
    }

    @Test
    void getCarByIdShouldReturnCar() {
        when(carRepository.findById(1L)).thenReturn(Optional.of(createCar(1L, user)));

        CarResponse result = carService.getCarById(1L);

        assertEquals(1L, result.id());
        assertEquals("Toyota", result.brand());
        assertEquals("Corolla", result.model());
        assertEquals(0, new BigDecimal("55000.00").compareTo(result.price()));
    }

    @Test
    void getCarByIdShouldThrowExceptionWhenCarDoesNotExist() {
        when(carRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> carService.getCarById(99L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void getCarsUpToPriceShouldQueryRepositoryWithBigDecimal() {
        BigDecimal maxPrice = new BigDecimal("60000.00");

        when(carRepository.findByPriceLessThanEqual(maxPrice))
                .thenReturn(List.of(createCar(1L, user)));

        List<CarResponse> result = carService.getCarsUpToPrice(maxPrice);

        assertEquals(1, result.size());
        verify(carRepository).findByPriceLessThanEqual(maxPrice);
    }

    @Test
    void createCarShouldSaveCarWithCurrentUserAsOwner() {
        when(currentUserService.getCurrentUser()).thenReturn(user);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(carRepository.save(any(Car.class)))
                .thenAnswer(invocation -> {
                    Car savedCar = invocation.getArgument(0);
                    savedCar.setId(1L);
                    return savedCar;
                });

        CarResponse result = carService.createCar(createCarRequest());

        assertEquals(1L, result.id());
        assertEquals("Toyota", result.brand());
        assertEquals(1L, result.categoryId());
        assertEquals("SUV", result.categoryName());

        verify(carRepository).save(argThat(car ->
                car.getOwner() == user
                        && car.getBrand().equals("Toyota")
                        && car.getCategory() == category
        ));
    }

    @Test
    void updateCarShouldUpdateOwnCar() {
        Car car = createCar(1L, user);

        when(carRepository.findById(1L)).thenReturn(Optional.of(car));
        when(currentUserService.getCurrentUser()).thenReturn(user);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(carRepository.save(any(Car.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CarResponse result = carService.updateCar(
                1L,
                new CarRequest(
                        "Honda", "Civic", 2022, 20000, "Benzyna",
                        new BigDecimal("70000.00"), true, 1L
                )
        );

        assertEquals("Honda", result.brand());
        assertEquals("Civic", result.model());
        assertEquals(1L, result.categoryId());
        assertEquals("SUV", result.categoryName());

        verify(carRepository).save(car);
    }

    @Test
    void updateCarShouldAllowAdminToUpdateAnotherUsersCar() {
        AppUser admin = createUser(3L, "admin@test.com", UserRole.ADMIN);
        Car car = createCar(1L, user);

        when(carRepository.findById(1L)).thenReturn(Optional.of(car));
        when(currentUserService.getCurrentUser()).thenReturn(admin);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(carRepository.save(any(Car.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        carService.updateCar(1L, createCarRequest());

        verify(carRepository).save(car);
    }

    @Test
    void updateCarShouldRejectAnotherUsersCar() {
        Car car = createCar(1L, createUser(2L, "another@test.com", UserRole.USER));

        when(carRepository.findById(1L)).thenReturn(Optional.of(car));
        when(currentUserService.getCurrentUser()).thenReturn(user);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> carService.updateCar(1L, createCarRequest())
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(carRepository, never()).save(any(Car.class));
    }

    @Test
    void deleteCarShouldDeleteOwnCar() {
        Car car = createCar(1L, user);

        when(carRepository.findById(1L)).thenReturn(Optional.of(car));
        when(currentUserService.getCurrentUser()).thenReturn(user);

        carService.deleteCar(1L);

        verify(carRepository).delete(car);
    }

    @Test
    void deleteCarShouldAllowAdminToDeleteAnotherUsersCar() {
        AppUser admin = createUser(3L, "admin@test.com", UserRole.ADMIN);
        Car car = createCar(1L, user);

        when(carRepository.findById(1L)).thenReturn(Optional.of(car));
        when(currentUserService.getCurrentUser()).thenReturn(admin);

        carService.deleteCar(1L);

        verify(carRepository).delete(car);
    }

    @Test
    void deleteCarShouldRejectAnotherUsersCar() {
        Car car = createCar(1L, createUser(2L, "another@test.com", UserRole.USER));

        when(carRepository.findById(1L)).thenReturn(Optional.of(car));
        when(currentUserService.getCurrentUser()).thenReturn(user);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> carService.deleteCar(1L)
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(carRepository, never()).delete(any(Car.class));
    }

    @Test
    void importCarsShouldSaveAllCarsWithCurrentUserAsOwner() {
        CarRequest secondRequest = new CarRequest(
                "BMW", "320d", 2019, 80000, "Diesel",
                new BigDecimal("75000.00"), true, 1L
        );

        MockMultipartFile file = jsonFile("[]");

        when(carImportService.readAndValidate(file))
                .thenReturn(List.of(createCarRequest(), secondRequest));
        when(currentUserService.getCurrentUser()).thenReturn(user);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(carRepository.saveAll(any()))
                .thenAnswer(invocation -> {
                    Iterable<Car> savedCars = invocation.getArgument(0);

                    List<Car> cars = new ArrayList<>();
                    savedCars.forEach(cars::add);

                    for (int i = 0; i < cars.size(); i++) {
                        cars.get(i).setId((long) i + 1);
                    }

                    return cars;
                });

        List<CarResponse> result = carService.importCars(file);

        assertEquals(2, result.size());
        assertEquals("Toyota", result.get(0).brand());
        assertEquals("BMW", result.get(1).brand());

        verify(carRepository).saveAll(argThat(savedCars -> {
            List<Car> cars = new ArrayList<>();
            savedCars.forEach(cars::add);

            return cars.size() == 2
                    && cars.get(0).getOwner() == user
                    && cars.get(1).getOwner() == user
                    && cars.get(0).getCategory() == category
                    && cars.get(1).getCategory() == category;
        }));
    }

    @Test
    void importCarsShouldPropagateErrorFromImportService() {
        MockMultipartFile file = jsonFile("niepoprawny json");

        when(carImportService.readAndValidate(file))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "Błąd"));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> carService.importCars(file)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verifyNoInteractions(currentUserService, categoryRepository);
        verify(carRepository, never()).saveAll(any());
    }

    @Test
    void importCarsShouldRejectCarWithMissingCategory() {
        MockMultipartFile file = jsonFile("[]");

        when(carImportService.readAndValidate(file))
                .thenReturn(List.of(createCarRequest()));
        when(currentUserService.getCurrentUser()).thenReturn(user);
        when(categoryRepository.findById(1L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> carService.importCars(file)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(carRepository, never()).saveAll(any());
    }

    private MockMultipartFile jsonFile(String content) {
        return new MockMultipartFile(
                "file", "cars.json", "application/json", content.getBytes()
        );
    }

    private CarRequest createCarRequest() {
        return new CarRequest(
                "Toyota", "Corolla", 2020, 50000, "Benzyna",
                new BigDecimal("55000.00"), true, 1L
        );
    }

    private Car createCar(Long id, AppUser owner) {
        Car car = new Car();
        car.setId(id);
        car.setBrand("Toyota");
        car.setModel("Corolla");
        car.setYear(2020);
        car.setMileage(50000);
        car.setFuelType("Benzyna");
        car.setPrice(new BigDecimal("55000.00"));
        car.setAvailable(true);
        car.setOwner(owner);
        return car;
    }

    private AppUser createUser(Long id, String email, UserRole role) {
        AppUser appUser = new AppUser() {
            @Override
            public Long getId() {
                return id;
            }
        };

        appUser.setEmail(email);
        appUser.setRole(role);

        return appUser;
    }
}
