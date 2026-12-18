package com.empresa.DTO;

import java.util.Set;

import com.empresa.Entidades.NombreRol;

public class UsuarioResponse {
    private Long id;
    private String nombre;
    private String apellido;
    private String email;
    private String cedula;
    private String username;
    private Set<NombreRol> roles;

    public UsuarioResponse() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getApellido() {
        return apellido;
    }

    public void setApellido(String apellido) {
        this.apellido = apellido;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getCedula() {
        return cedula;
    }

    public void setCedula(String cedula) {
        this.cedula = cedula;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public Set<NombreRol> getRoles() {
        return roles;
    }

    public void setRoles(Set<NombreRol> roles) {
        this.roles = roles;
    }
}
