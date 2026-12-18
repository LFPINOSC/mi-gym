package com.empresa.Servicios;

import java.io.IOException;
import java.util.List;

import com.empresa.DTO.ClienteRequest;
import com.empresa.Entidades.Cliente;
import com.fasterxml.jackson.core.type.TypeReference;

public class ClienteApiService {

    private final AuthenticatedApiClient apiClient;

    public ClienteApiService() {
        this(new AuthenticatedApiClient());
    }

    ClienteApiService(AuthenticatedApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public List<Cliente> getAll() throws IOException, InterruptedException {
        return apiClient.getList("/api/cliente", new TypeReference<List<Cliente>>() { });
    }

    public Cliente getById(Long id) throws IOException, InterruptedException {
        return apiClient.get(itemPath(id), Cliente.class);
    }

    public Cliente create(ClienteRequest request) throws IOException, InterruptedException {
        return apiClient.post("/api/cliente", request, Cliente.class);
    }

    public void delete(Long id) throws IOException, InterruptedException {
        apiClient.delete(itemPath(id));
    }

    private String itemPath(Long id) {
        if (id == null || id < 1) {
            throw new IllegalArgumentException("El id del cliente debe ser válido.");
        }
        return "/api/cliente/" + id;
    }
}
