package com.atamoto.client.api;

import java.io.IOException;
import java.net.http.HttpRequest;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.UUID;

public class FileApiClient {

    private static final Duration DOWNLOAD_TIMEOUT = Duration.ofSeconds(30);
    private static final Duration UPLOAD_TIMEOUT = Duration.ofSeconds(60);

    private final ApiClient apiClient;

    public FileApiClient(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public void downloadFile(String endpoint, Path destination)
            throws IOException, InterruptedException {

        HttpRequest request = apiClient.newRequest(endpoint, DOWNLOAD_TIMEOUT)
                .header("Accept", "application/json")
                .GET()
                .build();

        Files.write(destination, apiClient.sendForBytes(request));
    }

    public String uploadFile(String endpoint, Path file, String fieldName)
            throws IOException, InterruptedException {

        if (!Files.isRegularFile(file)) {
            throw new IOException("Wybrany plik nie istnieje.");
        }

        String boundary = "----ATAMotoBoundary" + UUID.randomUUID();
        String filename = sanitize(file.getFileName().toString());

        byte[] head = (
                "--" + boundary + "\r\n"
                        + "Content-Disposition: form-data; name=\"" + fieldName
                        + "\"; filename=\"" + filename + "\"\r\n"
                        + "Content-Type: application/json\r\n\r\n"
        ).getBytes(StandardCharsets.UTF_8);

        byte[] tail = ("\r\n--" + boundary + "--\r\n")
                .getBytes(StandardCharsets.UTF_8);

        HttpRequest.BodyPublisher body = HttpRequest.BodyPublishers.concat(
                HttpRequest.BodyPublishers.ofByteArray(head),
                HttpRequest.BodyPublishers.ofFile(file),
                HttpRequest.BodyPublishers.ofByteArray(tail)
        );

        HttpRequest request = apiClient.newRequest(endpoint, UPLOAD_TIMEOUT)
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .header("Accept", "application/json")
                .POST(body)
                .build();

        return apiClient.sendForString(request);
    }

    private String sanitize(String filename) {
        return filename
                .replace("\"", "")
                .replace("\r", "")
                .replace("\n", "");
    }
}
