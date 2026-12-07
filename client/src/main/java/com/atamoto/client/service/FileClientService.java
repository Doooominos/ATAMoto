package com.atamoto.client.service;

import com.atamoto.client.api.FileApiClient;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

public class FileClientService {

    private static final String EXPORT_ENDPOINT = "/api/cars/export";
    private static final String IMPORT_ENDPOINT = "/api/cars/import";

    private final FileApiClient fileApiClient;
    private final Gson gson;

    public FileClientService(FileApiClient fileApiClient, Gson gson) {
        this.fileApiClient = fileApiClient;
        this.gson = gson;
    }

    public void exportCars(Path destination)
            throws IOException, InterruptedException {

        fileApiClient.downloadFile(EXPORT_ENDPOINT, destination);
    }

    public String importCars(Path file) throws IOException, InterruptedException {
        if (!Files.isRegularFile(file)) {
            throw new IOException("Wybrany plik nie istnieje.");
        }

        if (!file.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".json")) {
            throw new IOException("Importować można tylko pliki z rozszerzeniem .json.");
        }

        String response = fileApiClient.uploadFile(IMPORT_ENDPOINT, file, "file");

        return describeImport(response);
    }

    private String describeImport(String response) {
        if (response == null || response.isBlank()) {
            return "Plik został przesłany do serwera.";
        }

        try {
            JsonArray imported = gson.fromJson(response, JsonArray.class);
            return "Zaimportowano samochodów: " + imported.size();
        } catch (JsonParseException | IllegalStateException e) {
            return "Plik został przesłany do serwera.";
        }
    }
}
