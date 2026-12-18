package com.empresa.Entidades;

public class EstadoCivil {
    private Long id;
    private String estadoCivil;

    public EstadoCivil() {
    }

    public EstadoCivil(Long id, String estadoCivil) {
        this.id = id;
        this.estadoCivil = estadoCivil;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getEstadoCivil() {
        return estadoCivil;
    }

    public void setEstadoCivil(String estadoCivil) {
        this.estadoCivil = estadoCivil;
    }
}
