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
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import jakarta.validation.Validator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CarServiceTest {

    @Mock
    private CarRepository carRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private Validator validator;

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

        List<CarResponse> result = carService.getAllCars();

        assertEquals(1, result.size());
        verify(carRepository).findAll();
    }

    @Test
    void getCarByIdShouldReturnCar() {
        Car car = createCar(1L, user);

        when(carRepository.findById(1L)).thenReturn(Optional.of(car));

        CarResponse result = carService.getCarById(1L);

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

        when(userRepository.findByEmail(user.getEmail()))
                .thenReturn(Optional.of(user));

        when(categoryRepository.findById(1L))
                .thenReturn(Optional.of(category));

        when(carRepository.save(any(Car.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CarResponse result = carService.updateCar(
                1L,
                new CarRequest(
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
        AppUser anotherUser = createUser(
                2L,
                "another@test.com",
                UserRole.USER
        );

        Car car = createCar(1L, anotherUser);

        when(carRepository.findById(1L)).thenReturn(Optional.of(car));

        when(userRepository.findByEmail(user.getEmail()))
                .thenReturn(Optional.of(user));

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

        when(userRepository.findByEmail(user.getEmail()))
                .thenReturn(Optional.of(user));

        carService.deleteCar(1L);

        verify(carRepository).delete(car);
    }

    @Test
    void importCarsShouldSaveAllCarsWithCurrentUserAsOwner() throws IOException {
        CarRequest firstRequest = createCarRequest();

        CarRequest secondRequest = new CarRequest(
                "BMW",
                "320d",
                2019,
                80000,
                "Diesel",
                75000,
                true,
                1L
        );

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "cars.json",
                "application/json",
                "[]".getBytes()
        );

        when(objectMapper.readValue(
                any(InputStream.class),
                any(TypeReference.class)
        )).thenReturn(List.of(firstRequest, secondRequest));

        doReturn(Set.of()).when(validator).validate(any(CarRequest.class));

        when(userRepository.findByEmail(user.getEmail()))
                .thenReturn(Optional.of(user));

        when(categoryRepository.findById(1L))
                .thenReturn(Optional.of(category));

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
    void importCarsShouldRejectEmptyFile() {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "cars.json",
                "application/json",
                new byte[0]
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> carService.importCars(file)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verifyNoInteractions(objectMapper);
        verify(carRepository, never()).saveAll(any());
    }

    @Test
    void importCarsShouldRejectInvalidJson() {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "cars.json",
                "application/json",
                "niepoprawny json".getBytes()
        );

        ObjectMapper realObjectMapper = new ObjectMapper();

        CarService service = new CarService(
                carRepository,
                userRepository,
                categoryRepository,
                realObjectMapper,
                validator
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.importCars(file)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verifyNoInteractions(userRepository);
        verifyNoInteractions(categoryRepository);
        verify(carRepository, never()).saveAll(any());
    }

    @Test
    void importCarsShouldRejectCarWithMissingCategory() throws IOException {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "cars.json",
                "application/json",
                "[]".getBytes()
        );

        when(objectMapper.readValue(
                any(InputStream.class),
                any(TypeReference.class)
        )).thenReturn(List.of(createCarRequest()));

        doReturn(Set.of()).when(validator).validate(any(CarRequest.class));

        when(userRepository.findByEmail(user.getEmail()))
                .thenReturn(Optional.of(user));

        when(categoryRepository.findById(1L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> carService.importCars(file)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(carRepository, never()).saveAll(any());
    }

    private CarRequest createCarRequest() {
        return new CarRequest(
                "Toyota",
                "Corolla",
                2020,
                50000,
                "Benzyna",
                55000,
                true,
                1L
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
