package com.atamoto.dto;

public record CarResponse(
        Long id,
        String brand,
        String model,
        int year,
        int mileage,
        String fuelType,
        double price,
        boolean available,
        Long categoryId,
        String categoryName
) {
}
