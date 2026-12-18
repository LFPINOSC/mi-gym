package com.empresa.Servicios;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

import com.empresa.DTO.AuthResponse;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

public class AuthenticatedApiClient {

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final URI baseUri;

    public AuthenticatedApiClient() {
        this(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build(),
                new ObjectMapper(),
                ApiConfiguration.endpoint(""));
    }

    AuthenticatedApiClient(HttpClient httpClient, ObjectMapper objectMapper, URI baseUri) {
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
        this.baseUri = baseUri;
    }

    public <T> T get(String path, Class<T> responseType) throws IOException, InterruptedException {
        return objectMapper.readValue(send(path, "GET", null), responseType);
    }

    public <T> List<T> getList(String path, TypeReference<List<T>> responseType)
            throws IOException, InterruptedException {
        return objectMapper.readValue(send(path, "GET", null), responseType);
    }

    public <T> T post(String path, Object body, Class<T> responseType)
            throws IOException, InterruptedException {
        return objectMapper.readValue(send(path, "POST", body), responseType);
    }

    public <T> T put(String path, Object body, Class<T> responseType)
            throws IOException, InterruptedException {
        return objectMapper.readValue(send(path, "PUT", body), responseType);
    }

    public void delete(String path) throws IOException, InterruptedException {
        send(path, "DELETE", null);
    }

    private String send(String path, String method, Object body)
            throws IOException, InterruptedException {
        AuthResponse session = AuthSession.currentUser();
        if (session == null || session.getAccessToken() == null || session.getAccessToken().isBlank()) {
            throw new ApiRequestException("Inicia sesión antes de realizar esta operación.", 401);
        }

        String tokenType = session.getTokenType();
        if (tokenType == null || tokenType.isBlank()) {
            tokenType = "Bearer";
        }
        HttpRequest.Builder requestBuilder = HttpRequest.newBuilder(resolve(path))
                .timeout(Duration.ofSeconds(20))
                .header("Accept", "application/json")
                .header("Authorization", tokenType + " " + session.getAccessToken());

        if (body == null) {
            requestBuilder.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            requestBuilder.header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(
                            objectMapper.writeValueAsString(body)));
        }

        HttpResponse<String> response = httpClient.send(
                requestBuilder.build(), HttpResponse.BodyHandlers.ofString());
        int status = response.statusCode();
        if (status < 200 || status >= 300) {
            throw new ApiRequestException(errorMessage(response.body(), status), status);
        }
        return response.body();
    }

    private URI resolve(String path) {
        if (path == null || !path.startsWith("/") || path.startsWith("//")) {
            throw new IllegalArgumentException("La ruta del API debe ser relativa al servidor.");
        }
        return URI.create(baseUri.toString().replaceAll("/+$", "") + path);
    }

    private String errorMessage(String responseBody, int status) {
        if (status == 401 || status == 403) {
            return "La sesión expiró o no tiene permiso. Inicia sesión nuevamente.";
        }
        try {
            JsonNode error = objectMapper.readTree(responseBody);
            JsonNode message = error.get("message");
            if (message != null && message.isTextual() && !message.asText().isBlank()) {
                return message.asText();
            }
        } catch (IOException ignored) {
            // Return a status-based message if the API did not return JSON.
        }
        return "El servidor respondió con el estado " + status + ".";
    }
}
