package com.atamoto.service;

import com.atamoto.model.AppUser;
import com.atamoto.model.Car;
import com.atamoto.model.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

class CarAccessServiceTest {

    private final CarAccessService service = new CarAccessService();

    @Test
    void ownerCanModifyOwnCar() {
        AppUser owner = user(1L, UserRole.USER);

        assertTrue(service.canModify(car(owner), owner));
        assertDoesNotThrow(() -> service.checkCanModify(car(owner), owner));
    }

    @Test
    void adminCanModifyAnotherUsersCar() {
        AppUser admin = user(2L, UserRole.ADMIN);

        assertTrue(service.canModify(car(user(1L, UserRole.USER)), admin));
    }

    @Test
    void userCannotModifyAnotherUsersCar() {
        AppUser stranger = user(2L, UserRole.USER);
        Car car = car(user(1L, UserRole.USER));

        assertFalse(service.canModify(car, stranger));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.checkCanModify(car, stranger)
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
    }

    @Test
    void userCannotModifyCarWithoutOwner() {
        assertFalse(service.canModify(car(null), user(1L, UserRole.USER)));
    }

    @Test
    void adminCanModifyCarWithoutOwner() {
        assertTrue(service.canModify(car(null), user(1L, UserRole.ADMIN)));
    }

    private Car car(AppUser owner) {
        Car car = new Car();
        car.setOwner(owner);
        return car;
    }

    private AppUser user(Long id, UserRole role) {
        AppUser user = new AppUser() {
            @Override
            public Long getId() {
                return id;
            }
        };

        user.setEmail("user" + id + "@test.com");
        user.setRole(role);

        return user;
    }
}
