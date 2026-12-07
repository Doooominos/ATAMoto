package com.atamoto.security;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

@Component
public class JwtRoleConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private static final String ROLE_CLAIM = "role";
    private static final String ROLE_PREFIX = "ROLE_";

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        String role = jwt.getClaimAsString(ROLE_CLAIM);

        List<SimpleGrantedAuthority> authorities =
                (role == null || role.isBlank())
                        ? List.of()
                        : List.of(new SimpleGrantedAuthority(toAuthority(role)));

        return new JwtAuthenticationToken(jwt, authorities);
    }

    private String toAuthority(String role) {
        String normalized = role.trim().toUpperCase(Locale.ROOT);

        return normalized.startsWith(ROLE_PREFIX)
                ? normalized
                : ROLE_PREFIX + normalized;
    }
}
