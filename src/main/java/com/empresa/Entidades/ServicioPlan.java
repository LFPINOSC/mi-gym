package com.empresa.Entidades;

public class ServicioPlan {

    private Long id;
    private Plan plan;
    private Servicios servicio;

    public ServicioPlan() {
    }

    public ServicioPlan(Long id, Plan plan, Servicios servicio) {
        this.id = id;
        this.plan = plan;
        this.servicio = servicio;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Plan getPlan() {
        return plan;
    }

    public void setPlan(Plan plan) {
        this.plan = plan;
    }

    public Servicios getServicio() {
        return servicio;
    }

    public void setServicio(Servicios servicio) {
        this.servicio = servicio;
    }
}
