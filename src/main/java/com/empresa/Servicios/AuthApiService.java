package com.empresa.Servicios;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import com.empresa.DTO.AuthResponse;
import com.empresa.DTO.LoginRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

public class AuthApiService {

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final URI loginUri;

    public AuthApiService() {
        this(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build(),
                new ObjectMapper(),
                ApiConfiguration.endpoint("/api/auth/login"));
    }

    AuthApiService(HttpClient httpClient, ObjectMapper objectMapper, URI loginUri) {
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
        this.loginUri = loginUri;
    }

    public AuthResponse login(String identifier, String password)
            throws IOException, InterruptedException, AuthenticationException {
        String requestBody = objectMapper.writeValueAsString(new LoginRequest(identifier, password));
        HttpRequest request = HttpRequest.newBuilder(loginUri)
                .timeout(Duration.ofSeconds(20))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 401) {
            throw new AuthenticationException("Usuario o contraseña incorrectos.");
        }
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new AuthenticationException(apiErrorMessage(response.body(), response.statusCode()));
        }

        AuthResponse authResponse = objectMapper.readValue(response.body(), AuthResponse.class);
        if (authResponse.getAccessToken() == null || authResponse.getAccessToken().isBlank()) {
            throw new IOException("La respuesta del API no contiene un token de acceso.");
        }
        return authResponse;
    }

    private String apiErrorMessage(String responseBody, int statusCode) {
        try {
            JsonNode error = objectMapper.readTree(responseBody);
            JsonNode message = error.get("message");
            if (message != null && message.isTextual() && !message.asText().isBlank()) {
                return message.asText();
            }
        } catch (IOException ignored) {
            // Use the status-based message below when the API response is not JSON.
        }
        return "El servidor respondió con el estado " + statusCode + ".";
    }

    public static class AuthenticationException extends Exception {
        public AuthenticationException(String message) {
            super(message);
        }
    }
}
