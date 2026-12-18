package com.empresa.Servicios;

import com.empresa.DTO.AuthResponse;

public final class AuthSession {

    private static AuthResponse currentUser;

    private AuthSession() {
    }

    public static synchronized void start(AuthResponse authResponse) {
        currentUser = authResponse;
    }

    public static synchronized AuthResponse currentUser() {
        return currentUser;
    }

    public static synchronized void clear() {
        currentUser = null;
    }
}
