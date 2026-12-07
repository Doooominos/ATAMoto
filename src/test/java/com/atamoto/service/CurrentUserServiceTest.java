package com.atamoto.service;

import com.atamoto.model.AppUser;
import com.atamoto.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CurrentUserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CurrentUserService service;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldReturnLoggedInUser() {
        AppUser user = new AppUser();
        user.setEmail("user@test.com");

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("user@test.com", "x", List.of())
        );

        when(userRepository.findByEmail("user@test.com")).thenReturn(Optional.of(user));

        assertSame(user, service.getCurrentUser());
    }

    @Test
    void shouldRejectWhenNobodyIsLoggedIn() {
        SecurityContextHolder.clearContext();

        assertUnauthorized();
        verifyNoInteractions(userRepository);
    }

    @Test
    void shouldRejectAnonymousUser() {
        SecurityContextHolder.getContext().setAuthentication(
                new AnonymousAuthenticationToken(
                        "key",
                        "anonymousUser",
                        List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS"))
                )
        );

        assertUnauthorized();
        verifyNoInteractions(userRepository);
    }

    @Test
    void shouldRejectWhenUserDoesNotExistInDatabase() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("ghost@test.com", "x", List.of())
        );

        when(userRepository.findByEmail("ghost@test.com")).thenReturn(Optional.empty());

        assertUnauthorized();
    }

    private void assertUnauthorized() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.getCurrentUser()
        );

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
    }
}
