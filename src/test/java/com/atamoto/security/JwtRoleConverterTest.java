package com.atamoto.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JwtRoleConverterTest {

    private final JwtRoleConverter converter = new JwtRoleConverter();

    @Test
    void shouldPrefixAndUpperCaseRole() {
        assertEquals(List.of("ROLE_ADMIN"), authorities(jwtWithRole("admin")));
    }

    @Test
    void shouldNotDuplicateRolePrefix() {
        assertEquals(List.of("ROLE_USER"), authorities(jwtWithRole("ROLE_USER")));
    }

    @Test
    void shouldReturnNoAuthoritiesWhenRoleIsMissing() {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "HS256")
                .subject("user@test.com")
                .build();

        assertTrue(authorities(jwt).isEmpty());
    }

    @Test
    void shouldReturnNoAuthoritiesWhenRoleIsBlank() {
        assertTrue(authorities(jwtWithRole("  ")).isEmpty());
    }

    private List<String> authorities(Jwt jwt) {
        AbstractAuthenticationToken token = converter.convert(jwt);

        return token.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();
    }

    private Jwt jwtWithRole(String role) {
        return Jwt.withTokenValue("token")
                .header("alg", "HS256")
                .subject("user@test.com")
                .claim("role", role)
                .build();
    }
}
