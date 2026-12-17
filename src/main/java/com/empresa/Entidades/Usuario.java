package com.empresa.Entidades;

import java.util.HashSet;
import java.util.Set;

public class Usuario {
    private Long id;
    private String nombre;
    private String apellido;
    private String email;
    private String cedula;
    private String username;

    private String password;
    
    private Set<Rol> roles = new HashSet<>();
}
