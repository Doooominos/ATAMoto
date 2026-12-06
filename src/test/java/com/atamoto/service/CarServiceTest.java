package com.atamoto.service;

import com.atamoto.model.AppUser;
import com.atamoto.model.Car;
import com.atamoto.model.Category;
import com.atamoto.model.UserRole;
import com.atamoto.repository.CarRepository;
import com.atamoto.repository.CategoryRepository;
import com.atamoto.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CarServiceTest {

    @Mock
    private CarRepository carRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private CarService carService;

    private AppUser user;
    private Category category;

    @BeforeEach
    void setUp() {
        user = createUser(1L, "user@test.com", UserRole.USER);

        category = new Category(1L, "SUV", "Samochody terenowe");

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        user.getEmail(),
                        "password",
                        List.of()
                )
        );
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getAllCarsShouldReturnAllCars() {
        Car car = createCar(1L, user);

        when(carRepository.findAll()).thenReturn(List.of(car));

        List<?> result = carService.getAllCars();

        assertEquals(1, result.size());
        verify(carRepository).findAll();
    }

    @Test
    void getCarByIdShouldReturnCar() {
        Car car = createCar(1L, user);

        when(carRepository.findById(1L)).thenReturn(Optional.of(car));

        var result = carService.getCarById(1L);

        assertEquals(1L, result.id());
        assertEquals("Toyota", result.brand());
        assertEquals("Corolla", result.model());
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
    void createCarShouldSaveCarWithCurrentUserAsOwner() {
        when(userRepository.findByEmail(user.getEmail()))
                .thenReturn(Optional.of(user));

        when(categoryRepository.findById(1L))
                .thenReturn(Optional.of(category));

        when(carRepository.save(any(Car.class)))
                .thenAnswer(invocation -> {
                    Car savedCar = invocation.getArgument(0);
                    savedCar.setId(1L);
                    return savedCar;
                });

        var result = carService.createCar(
                new com.atamoto.dto.CarRequest(
                        "Toyota",
                        "Corolla",
                        2020,
                        50000,
                        "Benzyna",
                        55000,
                        true,
                        1L
                )
        );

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

        when(userRepository.findByEmail(user.getEmail()))
                .thenReturn(Optional.of(user));

        when(categoryRepository.findById(1L))
                .thenReturn(Optional.of(category));

        when(carRepository.save(any(Car.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var result = carService.updateCar(
                1L,
                new com.atamoto.dto.CarRequest(
                        "Honda",
                        "Civic",
                        2022,
                        20000,
                        "Benzyna",
                        70000,
                        true,
                        1L
                )
        );

        assertEquals("Honda", result.brand());
        assertEquals("Civic", result.model());
        assertEquals(1L, result.categoryId());
        assertEquals("SUV", result.categoryName());

        verify(carRepository).save(car);
    }

    @Test
    void updateCarShouldRejectAnotherUsersCar() {
        AppUser anotherUser = createUser(2L, "another@test.com", UserRole.USER);

        Car car = createCar(1L, anotherUser);

        when(carRepository.findById(1L)).thenReturn(Optional.of(car));

        when(userRepository.findByEmail(user.getEmail()))
                .thenReturn(Optional.of(user));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> carService.updateCar(
                        1L,
                        new com.atamoto.dto.CarRequest(
                                "Honda",
                                "Civic",
                                2022,
                                20000,
                                "Benzyna",
                                70000,
                                true,
                                1L
                        )
                )
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(carRepository, never()).save(any(Car.class));
    }

    @Test
    void deleteCarShouldDeleteOwnCar() {
        Car car = createCar(1L, user);

        when(carRepository.findById(1L)).thenReturn(Optional.of(car));

        when(userRepository.findByEmail(user.getEmail()))
                .thenReturn(Optional.of(user));

        carService.deleteCar(1L);

        verify(carRepository).delete(car);
    }

    private Car createCar(Long id, AppUser owner) {
        Car car = new Car();
        car.setId(id);
        car.setBrand("Toyota");
        car.setModel("Corolla");
        car.setYear(2020);
        car.setMileage(50000);
        car.setFuelType("Benzyna");
        car.setPrice(55000);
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
