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
}
