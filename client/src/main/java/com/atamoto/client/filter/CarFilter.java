package com.atamoto.client.filter;

import com.atamoto.client.dto.CarResponse;

import java.util.Locale;
import java.util.Objects;
import java.util.function.Predicate;

public record CarFilter(
        String search,
        String category,
        String fuelType,
        AvailabilityFilter availability
) implements Predicate<CarResponse> {

    public static final String ALL_OPTION = "Wszystkie";

    @Override
    public boolean test(CarResponse car) {
        return matchesSearch(car)
                && matchesValue(category, car.categoryName())
                && matchesValue(fuelType, car.fuelType())
                && (availability == null || availability.matches(car));
    }

    private boolean matchesSearch(CarResponse car) {
        if (search == null || search.isBlank()) {
            return true;
        }

        String query = search.trim().toLowerCase(Locale.ROOT);

        return contains(car.brand(), query) || contains(car.model(), query);
    }

    private boolean contains(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }

    private boolean matchesValue(String selected, String actual) {
        return selected == null
                || ALL_OPTION.equals(selected)
                || Objects.equals(selected, actual);
    }
}
