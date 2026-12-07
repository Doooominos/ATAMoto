package com.atamoto.client.api;

import java.io.IOException;

public class ApiException extends IOException {

    private final int statusCode;
    private final String responseBody;

    public ApiException(int statusCode, String responseBody) {
        super("Błąd serwera (" + statusCode + "): "
                + (responseBody == null || responseBody.isBlank()
                ? "Brak szczegółów"
                : responseBody));
        this.statusCode = statusCode;
        this.responseBody = responseBody;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public String getResponseBody() {
        return responseBody;
    }
}
