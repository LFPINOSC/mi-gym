package com.empresa.DTO;

import java.util.Set;

import com.empresa.Entidades.NombreRol;

public class AdminUsuarioRequest {
    private String nombre;

    private String apellido;

    private String email;

    private String cedula;

    private String username;

    private String password;

    private Set<NombreRol> roles;

    public AdminUsuarioRequest() {
    }

    public AdminUsuarioRequest(String nombre, String apellido, String email, String cedula,
                               String username, String password, Set<NombreRol> roles) {
        this.nombre = nombre;
        this.apellido = apellido;
        this.email = email;
        this.cedula = cedula;
        this.username = username;
        this.password = password;
        this.roles = roles;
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

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public Set<NombreRol> getRoles() {
        return roles;
    }

    public void setRoles(Set<NombreRol> roles) {
        this.roles = roles;
    }
}
