package com.atamoto.client.dto;

import java.math.BigDecimal;

public record CarResponse(
        Long id,
        String brand,
        String model,
        int year,
        int mileage,
        String fuelType,
        BigDecimal price,
        boolean available,
        Long categoryId,
        String categoryName
) {
}
