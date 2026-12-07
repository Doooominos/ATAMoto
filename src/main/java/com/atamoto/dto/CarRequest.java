package com.atamoto.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.NotNull;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CarRequest(

        @NotBlank(message = "Marka jest wymagana")
        String brand,

        @NotBlank(message = "Model jest wymagany")
        String model,

        @Min(value = 1900, message = "Rok produkcji musi wynosić co najmniej 1900")
        int year,

        @PositiveOrZero(message = "Przebieg nie może być ujemny")
        int mileage,

        @NotBlank(message = "Rodzaj paliwa jest wymagany")
        String fuelType,

        @Positive(message = "Cena musi być większa od zera")
        double price,

        boolean available,

        @NotNull(message = "Kategoria jest wymagana")
        Long categoryId

) {
}
