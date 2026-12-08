package com.atamoto.controller;

import com.atamoto.dto.CarRequest;
import com.atamoto.dto.CarResponse;
import com.atamoto.service.CarService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/cars")
@Tag(name = "Samochody", description = "Ogłoszenia samochodów. Odczyt publiczny, zapis wymaga logowania.")
public class CarController {

    private final CarService carService;

    public CarController(CarService carService) {
        this.carService = carService;
    }

    @Operation(summary = "Lista samochodów", description = "Zwraca wszystkie samochody. Endpoint publiczny.")
    @ApiResponse(responseCode = "200", description = "Lista samochodów")
    @SecurityRequirements
    @GetMapping
    public List<CarResponse> getAllCars() {
        return carService.getAllCars();
    }

    @Operation(summary = "Szczegóły samochodu", description = "Endpoint publiczny.")
    @ApiResponse(responseCode = "200", description = "Samochód")
    @ApiResponse(responseCode = "404", description = "Nie znaleziono samochodu", content = @Content)
    @SecurityRequirements
    @GetMapping("/{id}")
    public CarResponse getCarById(@PathVariable Long id) {
        return carService.getCarById(id);
    }

    @Operation(summary = "Wyszukiwanie po marce", description = "Dokładna marka, bez rozróżniania wielkości liter (maks. 100 znaków).")
    @ApiResponse(responseCode = "200", description = "Pasujące samochody")
    @ApiResponse(responseCode = "400", description = "Pusty lub zbyt długi parametr", content = @Content)
    @SecurityRequirements
    @GetMapping("/search")
    public List<CarResponse> searchCarsByBrand(
            @RequestParam @NotBlank @Size(max = 100) String brand
    ) {
        return carService.searchByBrand(brand);
    }

    @Operation(summary = "Wyszukiwanie po modelu", description = "Fragment modelu, bez rozróżniania wielkości liter (maks. 100 znaków).")
    @ApiResponse(responseCode = "200", description = "Pasujące samochody")
    @ApiResponse(responseCode = "400", description = "Pusty lub zbyt długi parametr", content = @Content)
    @SecurityRequirements
    @GetMapping("/search/model")
    public List<CarResponse> searchCarsByModel(
            @RequestParam @NotBlank @Size(max = 100) String model
    ) {
        return carService.searchByModel(model);
    }

    @Operation(summary = "Wyszukiwanie po cenie", description = "Samochody o cenie mniejszej lub równej maxPrice (większej od zera).")
    @ApiResponse(responseCode = "200", description = "Pasujące samochody")
    @ApiResponse(responseCode = "400", description = "maxPrice musi być większe od zera", content = @Content)
    @SecurityRequirements
    @GetMapping("/search/price")
    public List<CarResponse> searchCarsByPrice(
            @RequestParam @Positive BigDecimal maxPrice
    ) {
        return carService.getCarsUpToPrice(maxPrice);
    }

    @Operation(summary = "Dodanie samochodu", description = "Dostępne dla ról USER i ADMIN. Zalogowany użytkownik zostaje właścicielem ogłoszenia.")
    @ApiResponse(responseCode = "201", description = "Samochód dodany")
    @ApiResponse(responseCode = "400", description = "Niepoprawne dane", content = @Content)
    @ApiResponse(responseCode = "401", description = "Brak lub nieprawidłowy token", content = @Content)
    @ApiResponse(responseCode = "404", description = "Nie znaleziono kategorii", content = @Content)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CarResponse addCar(
            @Valid @RequestBody CarRequest carRequest
    ) {
        return carService.createCar(carRequest);
    }

    @Operation(summary = "Edycja samochodu", description = "Tylko właściciel ogłoszenia lub ADMIN.")
    @ApiResponse(responseCode = "200", description = "Samochód zaktualizowany")
    @ApiResponse(responseCode = "400", description = "Niepoprawne dane", content = @Content)
    @ApiResponse(responseCode = "401", description = "Brak lub nieprawidłowy token", content = @Content)
    @ApiResponse(responseCode = "403", description = "To nie jest Twoje ogłoszenie", content = @Content)
    @ApiResponse(responseCode = "404", description = "Nie znaleziono samochodu lub kategorii", content = @Content)
    @PutMapping("/{id}")
    public CarResponse updateCar(
            @PathVariable Long id,
            @Valid @RequestBody CarRequest carRequest
    ) {
        return carService.updateCar(id, carRequest);
    }

    @Operation(summary = "Usunięcie samochodu", description = "Tylko właściciel ogłoszenia lub ADMIN.")
    @ApiResponse(responseCode = "204", description = "Samochód usunięty")
    @ApiResponse(responseCode = "401", description = "Brak lub nieprawidłowy token", content = @Content)
    @ApiResponse(responseCode = "403", description = "To nie jest Twoje ogłoszenie", content = @Content)
    @ApiResponse(responseCode = "404", description = "Nie znaleziono samochodu", content = @Content)
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCar(@PathVariable Long id) {
        carService.deleteCar(id);
    }

    @Operation(summary = "Eksport samochodów do JSON", description = "Tylko ADMIN. Zwraca plik cars.json do pobrania.")
    @ApiResponse(responseCode = "200", description = "Plik cars.json")
    @ApiResponse(responseCode = "401", description = "Brak lub nieprawidłowy token", content = @Content)
    @ApiResponse(responseCode = "403", description = "Wymagana rola ADMIN", content = @Content)
    @GetMapping(value = "/export", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<CarResponse>> exportCars() {
        HttpHeaders headers = new HttpHeaders();

        headers.setContentDisposition(
                ContentDisposition
                        .attachment()
                        .filename("cars.json")
                        .build()
        );

        headers.setContentType(MediaType.APPLICATION_JSON);

        return new ResponseEntity<>(
                carService.getAllCars(),
                headers,
                HttpStatus.OK
        );
    }

    @Operation(
            summary = "Import samochodów z pliku JSON",
            description = "Tylko ADMIN. Plik (multipart, pole 'file') zawiera tablicę obiektów w formacie CarRequest. "
                    + "Import jest atomowy: błąd w jednym rekordzie odrzuca cały plik."
    )
    @ApiResponse(responseCode = "201", description = "Zaimportowane samochody")
    @ApiResponse(responseCode = "400", description = "Pusty plik, zły JSON lub niepoprawny rekord (komunikat zawiera numer rekordu)", content = @Content)
    @ApiResponse(responseCode = "401", description = "Brak lub nieprawidłowy token", content = @Content)
    @ApiResponse(responseCode = "403", description = "Wymagana rola ADMIN", content = @Content)
    @ApiResponse(responseCode = "404", description = "Nie znaleziono kategorii wskazanej w pliku", content = @Content)
    @PostMapping(
            value = "/import",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    @ResponseStatus(HttpStatus.CREATED)
    public List<CarResponse> importCars(
            @RequestParam("file") MultipartFile file
    ) {
        return carService.importCars(file);
    }
}
