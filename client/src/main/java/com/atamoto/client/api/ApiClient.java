package com.atamoto.client.api;

import com.atamoto.client.config.ClientConfig;
import com.atamoto.client.service.AuthTokenManager;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

public class ApiClient {

    private static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(15);

    private final ClientConfig config;
    private final HttpClient httpClient;
    private final Gson gson;
    private final AuthTokenManager tokenManager;

    public ApiClient(
            ClientConfig config,
            HttpClient httpClient,
            Gson gson,
            AuthTokenManager tokenManager
    ) {
        this.config = config;
        this.httpClient = httpClient;
        this.gson = gson;
        this.tokenManager = tokenManager;
    }

    public <T> T get(String endpoint, Class<T> responseType)
            throws IOException, InterruptedException {

        HttpRequest request = newRequest(endpoint, DEFAULT_TIMEOUT)
                .header("Accept", "application/json")
                .GET()
                .build();

        return parse(sendForString(request), responseType);
    }

    public <T> List<T> getList(String endpoint, Class<T> elementType)
            throws IOException, InterruptedException {

        HttpRequest request = newRequest(endpoint, DEFAULT_TIMEOUT)
                .header("Accept", "application/json")
                .GET()
                .build();

        Type listType = TypeToken.getParameterized(List.class, elementType).getType();
        String body = sendForString(request);

        if (body == null || body.isBlank()) {
            return List.of();
        }

        return gson.fromJson(body, listType);
    }

    public <T> T post(String endpoint, Object requestBody, Class<T> responseType)
            throws IOException, InterruptedException {

        HttpRequest request = jsonRequest(endpoint)
                .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(requestBody)))
                .build();

        return parse(sendForString(request), responseType);
    }

    public <T> T put(String endpoint, Object requestBody, Class<T> responseType)
            throws IOException, InterruptedException {

        HttpRequest request = jsonRequest(endpoint)
                .PUT(HttpRequest.BodyPublishers.ofString(gson.toJson(requestBody)))
                .build();

        return parse(sendForString(request), responseType);
    }

    public void delete(String endpoint) throws IOException, InterruptedException {
        HttpRequest request = newRequest(endpoint, DEFAULT_TIMEOUT)
                .DELETE()
                .build();

        sendForString(request);
    }

    public HttpRequest.Builder newRequest(String endpoint, Duration timeout) {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(config.baseUrl() + endpoint))
                .timeout(timeout);

        if (tokenManager.hasToken()) {
            builder.header("Authorization", "Bearer " + tokenManager.getToken());
        }

        return builder;
    }

    public String sendForString(HttpRequest request)
            throws IOException, InterruptedException {

        HttpResponse<String> response = httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        ensureSuccess(response.statusCode(), response.body());

        return response.body();
    }

    public byte[] sendForBytes(HttpRequest request)
            throws IOException, InterruptedException {

        HttpResponse<byte[]> response = httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofByteArray()
        );

        if (!isSuccess(response.statusCode())) {
            throw new ApiException(
                    response.statusCode(),
                    new String(response.body(), StandardCharsets.UTF_8)
            );
        }

        return response.body();
    }


    private HttpRequest.Builder jsonRequest(String endpoint) {
        return newRequest(endpoint, DEFAULT_TIMEOUT)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json");
    }

    private <T> T parse(String body, Class<T> type) {
        if (body == null || body.isBlank()) {
            return null;
        }

        return gson.fromJson(body, type);
    }

    private void ensureSuccess(int status, String body) throws ApiException {
        if (!isSuccess(status)) {
            throw new ApiException(status, body);
        }
    }

    private boolean isSuccess(int status) {
        return status >= 200 && status < 300;
    }
}
