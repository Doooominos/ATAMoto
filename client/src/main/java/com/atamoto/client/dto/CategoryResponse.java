package com.atamoto.client.dto;

public record CategoryResponse(
        Long id,
        String name,
        String description
) {
    @Override
    public String toString() {
        return name;
    }
}
