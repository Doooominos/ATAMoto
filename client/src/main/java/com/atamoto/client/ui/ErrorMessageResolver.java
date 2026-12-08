
package com.atamoto.client.ui;

import com.atamoto.client.api.ApiException;

import java.net.ConnectException;
import java.net.http.HttpConnectTimeoutException;

public class ErrorMessageResolver {

    public String resolve(Throwable error) {

        if (error == null) {
            return "Wystąpił nieoczekiwany błąd. Spróbuj ponownie.";
        }

        if (isConnectionProblem(error)) {
            return "Nie można połączyć się z serwerem. "
                    + "Sprawdź, czy backend jest uruchomiony.";
        }

        ApiException apiException = findApiException(error);

        if (apiException != null) {
            return resolveHttpError(apiException.getStatusCode());
        }

        return "Wystąpił nieoczekiwany błąd. Spróbuj ponownie.";
    }

    private String resolveHttpError(int statusCode) {

        return switch (statusCode) {
            case 400 ->
                    "Nieprawidłowe dane. Sprawdź wprowadzone informacje.";

            case 401 ->
                    "Sesja wygasła lub dane logowania są nieprawidłowe. "
                            + "Zaloguj się ponownie.";

            case 403 ->
                    "Nie masz uprawnień do wykonania tej operacji. ";

            case 404 ->
                    "Nie znaleziono wybranego samochodu.";

            case 409 ->
                    "Wystąpił konflikt danych. Spróbuj ponownie.";

            case 500 ->
                    "Wystąpił błąd serwera. Spróbuj ponownie później.";

            default ->
                    "Wystąpił błąd komunikacji z serwerem (HTTP "
                            + statusCode + ").";
        };
    }

    private ApiException findApiException(Throwable error) {

        for (Throwable current = error;
             current != null;
             current = current.getCause()) {

            if (current instanceof ApiException apiException) {
                return apiException;
            }
        }

        return null;
    }

    private boolean isConnectionProblem(Throwable error) {

        for (Throwable current = error;
             current != null;
             current = current.getCause()) {

            if (current instanceof ConnectException
                    || current instanceof HttpConnectTimeoutException) {
                return true;
            }
        }

        return false;
    }
}
