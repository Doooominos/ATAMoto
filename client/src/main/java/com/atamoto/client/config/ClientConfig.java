package com.atamoto.client.config;

public record ClientConfig(String baseUrl) {

    public static final String DEFAULT_BASE_URL = "http://localhost:8080";

    public ClientConfig {
        if (baseUrl == null || baseUrl.isBlank()) {
            throw new IllegalArgumentException("Adres backendu nie może być pusty.");
        }

        baseUrl = baseUrl.trim().replaceAll("/+$", "");
    }

    public static ClientConfig fromEnvironment() {
        String url = System.getProperty("atamoto.api.url");

        if (url == null || url.isBlank()) {
            url = System.getenv("ATAMOTO_API_URL");
        }

        return new ClientConfig(
                url == null || url.isBlank() ? DEFAULT_BASE_URL : url
        );
    }
}
