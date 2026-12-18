package com.empresa.Servicios;

import java.io.IOException;
import java.util.List;

import com.empresa.Entidades.Servicios;
import com.fasterxml.jackson.core.type.TypeReference;

public class ServicioApiService {

    private final AuthenticatedApiClient apiClient;

    public ServicioApiService() {
        this(new AuthenticatedApiClient());
    }

    ServicioApiService(AuthenticatedApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public List<Servicios> getAll() throws IOException, InterruptedException {
        return apiClient.getList("/api/servicio", new TypeReference<List<Servicios>>() { });
    }

    public Servicios getById(Long id) throws IOException, InterruptedException {
        return apiClient.get(itemPath(id), Servicios.class);
    }

    public Servicios create(Servicios servicio) throws IOException, InterruptedException {
        return apiClient.post("/api/servicio", servicio, Servicios.class);
    }

    public Servicios update(Long id, Servicios servicio) throws IOException, InterruptedException {
        return apiClient.put(itemPath(id), servicio, Servicios.class);
    }

    public void delete(Long id) throws IOException, InterruptedException {
        apiClient.delete(itemPath(id));
    }

    private String itemPath(Long id) {
        if (id == null || id < 1) {
            throw new IllegalArgumentException("El id del servicio debe ser válido.");
        }
        return "/api/servicio/" + id;
    }
}
