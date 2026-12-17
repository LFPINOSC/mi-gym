package com.empresa.DTO;

import java.time.LocalDateTime;
import java.util.List;

public class ErrorResponse {
    private  LocalDateTime timestamp;
    private int status;
    private String error;
    private  String message;
    private String path;
    private List<FieldErrorResponse> errors;
}
