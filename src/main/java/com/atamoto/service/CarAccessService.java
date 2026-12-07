package com.atamoto.service;

import com.atamoto.model.AppUser;
import com.atamoto.model.Car;
import com.atamoto.model.UserRole;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Objects;

@Service
public class CarAccessService {

    public void checkCanModify(Car car, AppUser user) {
        if (!canModify(car, user)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Możesz zarządzać wyłącznie własnymi ogłoszeniami"
            );
        }
    }

    public boolean canModify(Car car, AppUser user) {
        return isAdmin(user) || isOwner(car, user);
    }

    private boolean isAdmin(AppUser user) {
        return user.getRole() == UserRole.ADMIN;
    }

    private boolean isOwner(Car car, AppUser user) {
        return car.getOwner() != null
                && Objects.equals(car.getOwner().getId(), user.getId());
    }
}
