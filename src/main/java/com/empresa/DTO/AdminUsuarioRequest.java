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
}
