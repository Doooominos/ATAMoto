
package com.atamoto.service;

import com.atamoto.model.Car;
import com.atamoto.repository.CarRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import com.atamoto.model.AppUser;
import com.atamoto.model.UserRole;
import com.atamoto.repository.UserRepository;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.List;
import java.math.BigDecimal;

@Service
public class CarService {

    private final CarRepository carRepository;
    private final UserRepository userRepository;
    public CarService(
            CarRepository carRepository,
            UserRepository userRepository
    ) {
        this.carRepository = carRepository;
        this.userRepository = userRepository;
    }

    public List<Car> getAllCars() {
        return carRepository.findAll();
    }

    public Car getCarById(Long id) {
        return carRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Nie znaleziono samochodu o ID: " + id));
    }

    public Car createCar(Car car) {
        AppUser currentUser = getCurrentUser();

        car.setId(null);
        car.setOwner(currentUser);

        return carRepository.save(car);
    }

    @Transactional
    public Car updateCar(Long id, Car updatedCar) {
        Car car = getCarById(id);
        AppUser currentUser = getCurrentUser();

        checkOwnerOrAdmin(car, currentUser);

        car.setBrand(updatedCar.getBrand());
        car.setModel(updatedCar.getModel());
        car.setYear(updatedCar.getYear());
        car.setMileage(updatedCar.getMileage());
        car.setFuelType(updatedCar.getFuelType());
        car.setPrice(updatedCar.getPrice());
        car.setAvailable(updatedCar.isAvailable());

        // Nie zmieniamy owner — autor pozostaje ten sam.
        return carRepository.save(car);
    }

    @Transactional
    public void deleteCar(Long id) {
        Car car = getCarById(id);
        AppUser currentUser = getCurrentUser();

        checkOwnerOrAdmin(car, currentUser);

        carRepository.delete(car);
    }

    public List<Car> searchByBrand(String brand) {
        return carRepository.findByBrandIgnoreCase(brand);
    }

    public List<Car> searchByModel(String model) {
        return carRepository.findByModelContainingIgnoreCase(model);
    }

    public List<Car> getCarsUpToPrice(BigDecimal price) {
        return carRepository.findByPriceLessThanEqual(price);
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
