package com.atamoto.client.service;

import com.atamoto.client.api.ApiClient;
import com.atamoto.client.api.ApiException;
import com.atamoto.client.dto.AuthResponse;

import java.io.IOException;

public class AuthService {

    private final ApiClient apiClient;
    private final AuthTokenManager tokenManager;

    public AuthService(ApiClient apiClient, AuthTokenManager tokenManager) {
        this.apiClient = apiClient;
        this.tokenManager = tokenManager;
    }

    public AuthResponse login(String email, String password)
            throws IOException, InterruptedException {

        try {
            return authenticate(
                    "/api/auth/login",
                    new Credentials(email, password)
            );
        } catch (ApiException e) {
            if (e.getStatusCode() == 401) {
                throw new IOException("Nieprawidłowy adres e-mail lub hasło.", e);
            }
            throw e;
        }
    }

    public AuthResponse register(String email, String password)
            throws IOException, InterruptedException {

        return authenticate(
                "/api/auth/register",
                new Credentials(email, password)
        );
    }

    public void logout() {
        tokenManager.clear();
    }

    private AuthResponse authenticate(String endpoint, Credentials credentials)
            throws IOException, InterruptedException {

        AuthResponse response = apiClient.post(endpoint, credentials, AuthResponse.class);

        if (response == null || response.token() == null) {
            throw new IOException("Serwer nie zwrócił tokenu.");
        }

        tokenManager.setToken(response.token());

        return response;
    }

    private record Credentials(String email, String password) {
    }
}
