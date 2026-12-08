package com.atamoto.service;

import com.atamoto.dto.CarRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class CarImportService {

    private final ObjectMapper objectMapper;
    private final Validator validator;

    public CarImportService(ObjectMapper objectMapper, Validator validator) {
        this.objectMapper = objectMapper;
        this.validator = validator;
    }

    public List<CarRequest> readAndValidate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw badRequest("Plik JSON jest pusty");
        }

        List<CarRequest> requests = parse(file);

        if (requests == null || requests.isEmpty()) {
            throw badRequest("Plik JSON nie zawiera samochodów");
        }

        for (int i = 0; i < requests.size(); i++) {
            validate(requests.get(i), i + 1);
        }

        return requests;
    }

    private List<CarRequest> parse(MultipartFile file) {
        try {
            return objectMapper.readValue(
                    file.getInputStream(),
                    new TypeReference<List<CarRequest>>() {
                    }
            );
        } catch (IOException | JacksonException e) {
            throw badRequest("Nie udało się odczytać pliku JSON");
        }
    }

    private void validate(CarRequest request, int position) {
        if (request == null) {
            throw badRequest("Błąd w samochodzie nr " + position + ": pusty rekord");
        }

        Set<ConstraintViolation<CarRequest>> violations =
                validator.validate(request);

        if (!violations.isEmpty()) {
            String errors = violations.stream()
                    .map(ConstraintViolation::getMessage)
                    .sorted()
                    .collect(Collectors.joining("; "));

            throw badRequest("Błąd w samochodzie nr " + position + ": " + errors);
        }
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
