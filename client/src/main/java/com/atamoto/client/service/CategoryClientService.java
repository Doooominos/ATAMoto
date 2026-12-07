package com.atamoto.client.service;

import com.atamoto.client.api.ApiClient;
import com.atamoto.client.dto.CategoryResponse;

import java.io.IOException;
import java.util.List;

public class CategoryClientService {

    private final ApiClient apiClient;

    public CategoryClientService(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public List<CategoryResponse> getAll() throws IOException, InterruptedException {
        return apiClient.getList("/api/categories", CategoryResponse.class);
    }
}
