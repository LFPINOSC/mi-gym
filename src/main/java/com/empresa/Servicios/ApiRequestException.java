package com.empresa.Servicios;

import java.io.IOException;

public class ApiRequestException extends IOException {

    private final int status;

    public ApiRequestException(String message, int status) {
        super(message);
        this.status = status;
    }

    public int getStatus() {
        return status;
    }
}
