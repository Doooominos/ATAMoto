package com.atamoto.client.service;

public class AuthTokenManager {

    private volatile String token;

    public void setToken(String token) {
        this.token = token;
    }

    public String getToken() {
        return token;
    }

    public boolean hasToken() {
        String current = token;
        return current != null && !current.isBlank();
    }

    public void clear() {
        token = null;
    }
}
