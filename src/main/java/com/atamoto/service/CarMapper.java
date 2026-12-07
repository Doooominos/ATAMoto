package com.atamoto.service;

import com.atamoto.dto.CarResponse;
import com.atamoto.model.Car;
import com.atamoto.model.Category;
import org.springframework.stereotype.Component;

@Component
public class CarMapper {

    public CarResponse toResponse(Car car) {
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
}
