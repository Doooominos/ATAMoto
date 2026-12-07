package com.atamoto.client.dto;

import java.math.BigDecimal;

public record CarRequest(
        String brand,
        String model,
        int year,
        int mileage,
        String fuelType,
        BigDecimal price,
        boolean available,
        Long categoryId
) {
}
