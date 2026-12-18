package com.empresa.Servicios;

import java.net.URI;

final class ApiConfiguration {

    private static final String DEFAULT_API_URL = "http://localhost:8080";

    private ApiConfiguration() {
    }

    static URI endpoint(String path) {
        String baseUrl = System.getenv("GYM_API_BASE_URL");
        if (baseUrl == null || baseUrl.isBlank()) {
            baseUrl = DEFAULT_API_URL;
        }
        return URI.create(baseUrl.replaceAll("/+$", "") + path);
    }
}
