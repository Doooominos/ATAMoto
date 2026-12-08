package com.atamoto.controller;

import com.atamoto.dto.AuthResponse;
import com.atamoto.dto.LoginRequest;
import com.atamoto.dto.RegisterRequest;
import com.atamoto.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Uwierzytelnianie", description = "Rejestracja i logowanie. Endpointy publiczne.")
@SecurityRequirements
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @Operation(
            summary = "Rejestracja użytkownika",
            description = "Tworzy konto z rolą USER i zwraca token JWT. "
                    + "Adres e-mail jest normalizowany (trim, małe litery) i musi być unikalny."
    )
    @ApiResponse(responseCode = "201", description = "Konto utworzone, zwrócono token")
    @ApiResponse(responseCode = "400", description = "Niepoprawne dane (e-mail, hasło 8-72 znaki)", content = @Content)
    @ApiResponse(responseCode = "409", description = "Użytkownik o takim e-mailu już istnieje", content = @Content)
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @Operation(
            summary = "Logowanie",
            description = "Zwraca token JWT ważny 1 godzinę. "
                    + "Token należy przesyłać w nagłówku Authorization: Bearer <token>."
    )
    @ApiResponse(responseCode = "200", description = "Zalogowano, zwrócono token")
    @ApiResponse(responseCode = "400", description = "Niepoprawne dane", content = @Content)
    @ApiResponse(responseCode = "401", description = "Nieprawidłowy e-mail lub hasło", content = @Content)
    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }
}
