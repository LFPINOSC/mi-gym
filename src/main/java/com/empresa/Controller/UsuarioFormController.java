package com.empresa.Controller;

import java.io.IOException;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import com.empresa.DTO.AdminUsuarioRequest;
import com.empresa.DTO.UsuarioResponse;
import com.empresa.Entidades.NombreRol;
import com.empresa.Servicios.ApiRequestException;
import com.empresa.Servicios.UsuarioApiService;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class UsuarioFormController {

    private final UsuarioApiService usuarioApiService = new UsuarioApiService();
    private final EnumMap<NombreRol, CheckBox> roleCheckBoxes =
            new EnumMap<>(NombreRol.class);
    private Long usuarioId;
    private Consumer<UsuarioResponse> onSaved = usuario -> { };

    @FXML
    private TextField nombreField;

    @FXML
    private TextField apellidoField;

    @FXML
    private TextField emailField;

    @FXML
    private TextField cedulaField;

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private VBox rolesBox;

    @FXML
    private Label messageLabel;

    @FXML
    private Button saveButton;

    @FXML
    private void initialize() {
        for (NombreRol role : NombreRol.values()) {
            CheckBox checkBox = new CheckBox(roleLabel(role));
            checkBox.setUserData(role);
            roleCheckBoxes.put(role, checkBox);
            rolesBox.getChildren().add(checkBox);
        }
    }

    public void setUsuario(UsuarioResponse usuario) {
        if (usuario == null) {
            return;
        }
        usuarioId = usuario.getId();
        nombreField.setText(usuario.getNombre());
        apellidoField.setText(usuario.getApellido());
        emailField.setText(usuario.getEmail());
        cedulaField.setText(usuario.getCedula());
        usernameField.setText(usuario.getUsername());
        passwordField.setPromptText("Vacío para conservar la contraseña actual");
        if (usuario.getRoles() != null) {
            usuario.getRoles().forEach(role -> {
                CheckBox checkBox = roleCheckBoxes.get(role);
                if (checkBox != null) {
                    checkBox.setSelected(true);
                }
            });
        }
    }

    public void setOnSaved(Consumer<UsuarioResponse> onSaved) {
        this.onSaved = onSaved;
    }

    @FXML
    private void handleSave() {
        String nombre = trim(nombreField.getText());
        String apellido = trim(apellidoField.getText());
        String email = trim(emailField.getText());
        String cedula = trim(cedulaField.getText());
        String username = trim(usernameField.getText());
        String password = passwordField.getText();
        if (nombre.isEmpty() || apellido.isEmpty() || email.isEmpty()
                || cedula.isEmpty() || username.isEmpty()) {
            showMessage("Nombre, apellido, correo, cédula y usuario son obligatorios.");
            return;
        }
        if (usuarioId == null && (password == null || password.isBlank())) {
            showMessage("La contraseña es obligatoria para crear un usuario.");
            return;
        }

        Set<NombreRol> roles = roleCheckBoxes.entrySet().stream()
                .filter(entry -> entry.getValue().isSelected())
                .map(java.util.Map.Entry::getKey)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(NombreRol.class)));
        if (roles.isEmpty()) {
            showMessage("Selecciona al menos un rol.");
            return;
        }

        AdminUsuarioRequest request = new AdminUsuarioRequest(
                nombre,
                apellido,
                email,
                cedula,
                username,
                password == null || password.isBlank() ? null : password,
                roles);
        saveButton.setDisable(true);
        showMessage("Guardando...");

        java.util.concurrent.CompletableFuture.supplyAsync(() -> {
            try {
                return usuarioId == null
                        ? usuarioApiService.create(request)
                        : usuarioApiService.update(usuarioId, request);
            } catch (IOException | InterruptedException exception) {
                if (exception instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                }
                throw new FormRequestFailure(exception);
            }
        }).whenComplete((saved, error) -> Platform.runLater(() -> {
            saveButton.setDisable(false);
            if (error != null) {
                Throwable cause = rootCause(error);
                showMessage(cause instanceof ApiRequestException
                        ? cause.getMessage()
                        : "No se pudo guardar. Verifica la conexión con el API.");
                return;
            }
            onSaved.accept(saved);
            ((Stage) saveButton.getScene().getWindow()).close();
        }));
    }

    @FXML
    private void handleCancel() {
        ((Stage) saveButton.getScene().getWindow()).close();
    }

    private String roleLabel(NombreRol role) {
        if (role == NombreRol.ROL_ADMIN) {
            return "Administrador";
        }
        if (role == NombreRol.ROL_USER) {
            return "Usuario";
        }
        return role.name();
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private void showMessage(String message) {
        messageLabel.setText(message);
        messageLabel.setVisible(true);
        messageLabel.setManaged(true);
    }

    private Throwable rootCause(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        return cause;
    }

    private static class FormRequestFailure extends RuntimeException {
        private FormRequestFailure(Throwable cause) {
            super(cause);
        }
    }
}
