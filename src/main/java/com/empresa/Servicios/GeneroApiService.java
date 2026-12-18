package com.empresa.Servicios;

import java.io.IOException;
import java.util.List;

import com.empresa.Entidades.Genero;
import com.fasterxml.jackson.core.type.TypeReference;

public class GeneroApiService {

    private final AuthenticatedApiClient apiClient;

    public GeneroApiService() {
        this(new AuthenticatedApiClient());
    }

    GeneroApiService(AuthenticatedApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public List<Genero> getAll() throws IOException, InterruptedException {
        return apiClient.getList("/api/genero", new TypeReference<List<Genero>>() { });
    }

    public Genero getById(Long id) throws IOException, InterruptedException {
        return apiClient.get(itemPath(id), Genero.class);
    }

    public Genero create(Genero genero) throws IOException, InterruptedException {
        return apiClient.post("/api/genero", genero, Genero.class);
    }

    public Genero update(Long id, Genero genero) throws IOException, InterruptedException {
        return apiClient.put(itemPath(id), genero, Genero.class);
    }

    public void delete(Long id) throws IOException, InterruptedException {
        apiClient.delete(itemPath(id));
    }

    private String itemPath(Long id) {
        if (id == null || id < 1) {
            throw new IllegalArgumentException("El id del género debe ser válido.");
        }
        return "/api/genero/" + id;
    }
}
