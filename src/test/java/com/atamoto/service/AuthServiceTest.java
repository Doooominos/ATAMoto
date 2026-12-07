package com.atamoto.service;

import com.atamoto.dto.AuthResponse;
import com.atamoto.dto.LoginRequest;
import com.atamoto.dto.RegisterRequest;
import com.atamoto.model.AppUser;
import com.atamoto.model.UserRole;
import com.atamoto.repository.UserRepository;
import com.atamoto.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    @Test
    void registerShouldNormalizeEmailAndCreateUser() {
        when(userRepository.existsByEmail("user@test.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("hash");
        when(userRepository.saveAndFlush(any(AppUser.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(jwtService.generateToken(any(AppUser.class))).thenReturn("token");

        AuthResponse response = authService.register(
                new RegisterRequest("  USER@Test.COM ", "password123")
        );

        assertEquals("token", response.token());
        assertEquals("user@test.com", response.email());
        assertEquals("USER", response.role());

        ArgumentCaptor<AppUser> captor = ArgumentCaptor.forClass(AppUser.class);
        verify(userRepository).saveAndFlush(captor.capture());

        assertEquals("hash", captor.getValue().getPassword());
        assertEquals(UserRole.USER, captor.getValue().getRole());
    }

    @Test
    void registerShouldNormalizeEmailIndependentlyOfDefaultLocale() {
        Locale original = Locale.getDefault();

        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));

            when(userRepository.existsByEmail("title@test.com")).thenReturn(false);
            when(passwordEncoder.encode(any())).thenReturn("hash");
            when(userRepository.saveAndFlush(any(AppUser.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));
            when(jwtService.generateToken(any(AppUser.class))).thenReturn("token");

            AuthResponse response = authService.register(
                    new RegisterRequest("TITLE@TEST.COM", "password123")
            );

            assertEquals("title@test.com", response.email());
        } finally {
            Locale.setDefault(original);
        }
    }

    @Test
    void registerShouldReturnConflictWhenEmailAlreadyExists() {
        when(userRepository.existsByEmail("user@test.com")).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.register(new RegisterRequest("user@test.com", "password123"))
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(userRepository, never()).saveAndFlush(any(AppUser.class));
    }

    @Test
    void registerShouldReturnConflictWhenDatabaseRejectsDuplicateEmail() {
        when(userRepository.existsByEmail("user@test.com")).thenReturn(false);
        when(passwordEncoder.encode(any())).thenReturn("hash");
        when(userRepository.saveAndFlush(any(AppUser.class)))
                .thenThrow(new DataIntegrityViolationException("unique email"));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.register(new RegisterRequest("user@test.com", "password123"))
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verifyNoInteractions(jwtService);
    }

    @Test
    void loginShouldReturnTokenForValidCredentials() {
        AppUser user = new AppUser();
        user.setEmail("user@test.com");
        user.setPassword("hash");
        user.setRole(UserRole.USER);

        when(userRepository.findByEmail("user@test.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "hash")).thenReturn(true);
        when(jwtService.generateToken(user)).thenReturn("token");

        AuthResponse response = authService.login(
                new LoginRequest(" User@Test.com ", "password123")
        );

        assertEquals("token", response.token());
        assertEquals("Bearer", response.tokenType());
    }

    @Test
    void loginShouldRejectUnknownUser() {
        when(userRepository.findByEmail("ghost@test.com")).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.login(new LoginRequest("ghost@test.com", "password123"))
        );

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
    }

    @Test
    void loginShouldRejectWrongPassword() {
        AppUser user = new AppUser();
        user.setEmail("user@test.com");
        user.setPassword("hash");

        when(userRepository.findByEmail("user@test.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "hash")).thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.login(new LoginRequest("user@test.com", "wrong"))
        );

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
        verifyNoInteractions(jwtService);
    }
}
