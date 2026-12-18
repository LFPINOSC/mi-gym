package com.empresa.Servicios;

import java.io.IOException;
import java.util.List;

import com.empresa.DTO.AdminUsuarioRequest;
import com.empresa.DTO.UsuarioResponse;
import com.fasterxml.jackson.core.type.TypeReference;

public class UsuarioApiService {

    private final AuthenticatedApiClient apiClient;

    public UsuarioApiService() {
        this(new AuthenticatedApiClient());
    }

    UsuarioApiService(AuthenticatedApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public List<UsuarioResponse> getAll() throws IOException, InterruptedException {
        return apiClient.getList("/api/usuarios", new TypeReference<List<UsuarioResponse>>() { });
    }

    public UsuarioResponse getById(Long id) throws IOException, InterruptedException {
        return apiClient.get(itemPath(id), UsuarioResponse.class);
    }

    public UsuarioResponse create(AdminUsuarioRequest request)
            throws IOException, InterruptedException {
        return apiClient.post("/api/usuarios", request, UsuarioResponse.class);
    }

    public UsuarioResponse update(Long id, AdminUsuarioRequest request)
            throws IOException, InterruptedException {
        return apiClient.put(itemPath(id), request, UsuarioResponse.class);
    }

    public void delete(Long id) throws IOException, InterruptedException {
        apiClient.delete(itemPath(id));
    }

    private String itemPath(Long id) {
        if (id == null || id < 1) {
            throw new IllegalArgumentException("El id del usuario debe ser válido.");
        }
        return "/api/usuarios/" + id;
    }
}
