package com.atamoto.client.ui;

import java.net.ConnectException;
import java.net.http.HttpConnectTimeoutException;

public class ErrorMessageResolver {

    public String resolve(Throwable error) {
        if (isConnectionProblem(error)) {
            return "Nie można połączyć się z serwerem. "
                    + "Sprawdź, czy backend jest uruchomiony.";
        }

        String message = error == null ? null : error.getMessage();

        if (message == null || message.isBlank()) {
            return "Wystąpił nieoczekiwany błąd. Spróbuj ponownie.";
        }

        return message;
    }

    private boolean isConnectionProblem(Throwable error) {
        for (Throwable current = error; current != null; current = current.getCause()) {
            if (current instanceof ConnectException
                    || current instanceof HttpConnectTimeoutException) {
                return true;
            }
        }
        return false;
    }
}
