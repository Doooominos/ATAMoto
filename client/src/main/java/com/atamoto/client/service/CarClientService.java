package com.atamoto.client.service;

import com.atamoto.client.api.ApiClient;
import com.atamoto.client.dto.CarRequest;
import com.atamoto.client.dto.CarResponse;

import java.io.IOException;
import java.util.List;

public class CarClientService {

    private static final String CARS_ENDPOINT = "/api/cars";

    private final ApiClient apiClient;

    public CarClientService(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public List<CarResponse> getAll() throws IOException, InterruptedException {
        return apiClient.getList(CARS_ENDPOINT, CarResponse.class);
    }

    public CarResponse create(CarRequest request)
            throws IOException, InterruptedException {
        return apiClient.post(CARS_ENDPOINT, request, CarResponse.class);
    }

    public CarResponse update(Long id, CarRequest request)
            throws IOException, InterruptedException {
        return apiClient.put(CARS_ENDPOINT + "/" + id, request, CarResponse.class);
    }

    public void delete(Long id) throws IOException, InterruptedException {
        apiClient.delete(CARS_ENDPOINT + "/" + id);
    }
}
