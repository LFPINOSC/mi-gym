package com.empresa.Servicios;

import java.io.IOException;
import java.util.List;

import com.empresa.Entidades.EstadoCivil;
import com.fasterxml.jackson.core.type.TypeReference;

public class EstadoCivilApiService {

    private final AuthenticatedApiClient apiClient;

    public EstadoCivilApiService() {
        this(new AuthenticatedApiClient());
    }

    EstadoCivilApiService(AuthenticatedApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public List<EstadoCivil> getAll() throws IOException, InterruptedException {
        return apiClient.getList("/api/estado-civil", new TypeReference<List<EstadoCivil>>() { });
    }

    public EstadoCivil getById(Long id) throws IOException, InterruptedException {
        return apiClient.get(itemPath(id), EstadoCivil.class);
    }

    public EstadoCivil create(EstadoCivil estadoCivil) throws IOException, InterruptedException {
        return apiClient.post("/api/estado-civil", estadoCivil, EstadoCivil.class);
    }

    public EstadoCivil update(Long id, EstadoCivil estadoCivil) throws IOException, InterruptedException {
        return apiClient.put(itemPath(id), estadoCivil, EstadoCivil.class);
    }

    public void delete(Long id) throws IOException, InterruptedException {
        apiClient.delete(itemPath(id));
    }

    private String itemPath(Long id) {
        if (id == null || id < 1) {
            throw new IllegalArgumentException("El id del estado civil debe ser válido.");
        }
        return "/api/estado-civil/" + id;
    }
}
