package com.atamoto.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryRequest(

        @NotBlank(message = "Nazwa kategorii jest wymagana")
        @Size(max = 100, message = "Nazwa może mieć maksymalnie 100 znaków")
        String name,

        @Size(max = 500, message = "Opis może mieć maksymalnie 500 znaków")
        String description

) {
}
