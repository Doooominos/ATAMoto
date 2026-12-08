package com.atamoto.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class OpenApiDocsIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void apiDocsShouldBePubliclyAvailable() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("ATAMoto REST API"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"));
    }

    @Test
    void apiDocsShouldDescribeAllEndpointGroups() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/auth/register'].post").exists())
                .andExpect(jsonPath("$.paths['/api/auth/login'].post").exists())
                .andExpect(jsonPath("$.paths['/api/cars'].get").exists())
                .andExpect(jsonPath("$.paths['/api/cars'].post").exists())
                .andExpect(jsonPath("$.paths['/api/cars/{id}'].put").exists())
                .andExpect(jsonPath("$.paths['/api/cars/{id}'].delete").exists())
                .andExpect(jsonPath("$.paths['/api/cars/search'].get").exists())
                .andExpect(jsonPath("$.paths['/api/cars/search/model'].get").exists())
                .andExpect(jsonPath("$.paths['/api/cars/search/price'].get").exists())
                .andExpect(jsonPath("$.paths['/api/cars/export'].get").exists())
                .andExpect(jsonPath("$.paths['/api/cars/import'].post").exists())
                .andExpect(jsonPath("$.paths['/api/categories'].get").exists())
                .andExpect(jsonPath("$.paths['/api/categories'].post").exists())
                .andExpect(jsonPath("$.paths['/api/categories/{id}'].delete").exists());
    }

    @Test
    void operationsShouldHaveSummaries() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/cars/import'].post.summary").isNotEmpty())
                .andExpect(jsonPath("$.paths['/api/cars'].get.summary").isNotEmpty())
                .andExpect(jsonPath("$.paths['/api/categories'].post.summary").isNotEmpty());
    }
}
