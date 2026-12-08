package com.atamoto.client.filter;

import com.atamoto.client.dto.CarResponse;

import java.util.function.Predicate;

public enum AvailabilityFilter {

    ALL("Wszystkie", car -> true),
    AVAILABLE("Dostępne", CarResponse::available),
    UNAVAILABLE("Niedostępne", car -> !car.available());

    private final String label;
    private final Predicate<CarResponse> predicate;

    AvailabilityFilter(String label, Predicate<CarResponse> predicate) {
        this.label = label;
        this.predicate = predicate;
    }

    public boolean matches(CarResponse car) {
        return predicate.test(car);
    }

    @Override
    public String toString() {
        return label;
    }
}
