package com.empresa.Servicios;

import java.io.IOException;
import java.util.List;

import com.empresa.Entidades.Plan;
import com.empresa.Entidades.ServicioPlan;
import com.fasterxml.jackson.core.type.TypeReference;

public class PlanApiService {

    private final AuthenticatedApiClient apiClient;

    public PlanApiService() {
        this(new AuthenticatedApiClient());
    }

    PlanApiService(AuthenticatedApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public List<Plan> getAll() throws IOException, InterruptedException {
        return apiClient.getList("/api/plan", new TypeReference<List<Plan>>() { });
    }

    public Plan getById(Long id) throws IOException, InterruptedException {
        return apiClient.get(itemPath(id), Plan.class);
    }

    public Plan create(Plan plan) throws IOException, InterruptedException {
        return apiClient.post("/api/plan", plan, Plan.class);
    }

    public List<ServicioPlan> getServiciosDePlan(Long planId)
            throws IOException, InterruptedException {
        return apiClient.getList(itemPath(planId) + "/servicios",
                new TypeReference<List<ServicioPlan>>() { });
    }

    public ServicioPlan agregarServicio(Long planId, Long servicioId)
            throws IOException, InterruptedException {
        return apiClient.post(servicePath(planId, servicioId), null, ServicioPlan.class);
    }

    public void quitarServicio(Long planId, Long servicioId)
            throws IOException, InterruptedException {
        apiClient.delete(servicePath(planId, servicioId));
    }

    public void delete(Long id) throws IOException, InterruptedException {
        apiClient.delete(itemPath(id));
    }

    private String itemPath(Long id) {
        if (id == null || id < 1) {
            throw new IllegalArgumentException("El id del plan debe ser válido.");
        }
        return "/api/plan/" + id;
    }

    private String servicePath(Long planId, Long servicioId) {
        return itemPath(planId) + "/servicios/" + validServiceId(servicioId);
    }

    private Long validServiceId(Long id) {
        if (id == null || id < 1) {
            throw new IllegalArgumentException("El id del servicio debe ser válido.");
        }
        return id;
    }
}
