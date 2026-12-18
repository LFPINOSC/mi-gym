package com.empresa.Controller;

import java.io.IOException;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

import com.empresa.DTO.UsuarioResponse;
import com.empresa.Entidades.NombreRol;
import com.empresa.Servicios.ApiRequestException;
import com.empresa.Servicios.UsuarioApiService;

import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Modality;
import javafx.stage.Stage;

public class UsuariosController {

    private final UsuarioApiService usuarioApiService = new UsuarioApiService();
    private final ObservableList<UsuarioResponse> usuarios = FXCollections.observableArrayList();
    private FilteredList<UsuarioResponse> filteredUsuarios;

    @FXML
    private TextField searchField;

    @FXML
    private TableView<UsuarioResponse> usuarioTable;

    @FXML
    private TableColumn<UsuarioResponse, Long> idColumn;

    @FXML
    private TableColumn<UsuarioResponse, String> nombreColumn;

    @FXML
    private TableColumn<UsuarioResponse, String> usernameColumn;

    @FXML
    private TableColumn<UsuarioResponse, String> emailColumn;

    @FXML
    private TableColumn<UsuarioResponse, String> cedulaColumn;

    @FXML
    private TableColumn<UsuarioResponse, String> rolesColumn;

    @FXML
    private Button createButton;

    @FXML
    private Button editButton;

    @FXML
    private Button deleteButton;

    @FXML
    private Button refreshButton;

    @FXML
    private Label messageLabel;

    @FXML
    private void initialize() {
        idColumn.setCellValueFactory(cell ->
                new ReadOnlyObjectWrapper<>(cell.getValue().getId()));
        nombreColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                (value(cell.getValue().getNombre()) + " "
                        + value(cell.getValue().getApellido())).trim()));
        usernameColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().getUsername()));
        emailColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().getEmail()));
        cedulaColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().getCedula()));
        rolesColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                cell.getValue().getRoles() == null
                        ? ""
                        : cell.getValue().getRoles().stream()
                                .map(this::roleLabel)
                                .sorted(String.CASE_INSENSITIVE_ORDER)
                                .collect(java.util.stream.Collectors.joining(", "))));

        filteredUsuarios = new FilteredList<>(usuarios, usuario -> true);
        usuarioTable.setItems(filteredUsuarios);
        searchField.textProperty().addListener((observable, oldValue, newValue) -> applyFilter());
        usuarioTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldValue, selected) -> updateSelectionActions(selected != null));
        updateSelectionActions(false);
        loadUsuarios();
    }

    @FXML
    private void handleBack() throws IOException {
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/com/empresa/view/Dashboard.fxml"));
        Scene scene = new Scene(loader.load());
        scene.getStylesheets().add(
                getClass().getResource("/com/empresa/css/styles.css").toExternalForm());
        Stage stage = (Stage) usuarioTable.getScene().getWindow();
        stage.setTitle("Dashboard — Club Atlético Norte");
        stage.setScene(scene);
        stage.centerOnScreen();
    }

    @FXML
    private void handleRefresh() {
        loadUsuarios();
    }

    @FXML
    private void handleCreate() {
        openForm(null);
    }

    @FXML
    private void handleEdit() {
        UsuarioResponse selected = usuarioTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            openForm(selected);
        }
    }

    @FXML
    private void handleDelete() {
        UsuarioResponse selected = usuarioTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Eliminar usuario");
        confirmation.setHeaderText("¿Eliminar " + selected.getUsername() + "?");
        confirmation.setContentText("Esta acción no se puede deshacer.");
        confirmation.initOwner(usuarioTable.getScene().getWindow());
        if (confirmation.showAndWait().filter(ButtonType.OK::equals).isEmpty()) {
            return;
        }

        setBusy(true);
        runRequest(() -> {
            usuarioApiService.delete(selected.getId());
            return null;
        }, ignored -> {
            showMessage("Usuario eliminado.");
            loadUsuarios();
        });
    }

    private void openForm(UsuarioResponse usuario) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/empresa/view/UsuarioForm.fxml"));
            Stage dialog = new Stage();
            dialog.initOwner(usuarioTable.getScene().getWindow());
            dialog.initModality(Modality.APPLICATION_MODAL);
            dialog.setTitle(usuario == null ? "Nuevo usuario" : "Editar usuario");
            dialog.setScene(new Scene(loader.load()));
            dialog.getScene().getStylesheets().add(
                    getClass().getResource("/com/empresa/css/styles.css").toExternalForm());

            UsuarioFormController formController = loader.getController();
            formController.setUsuario(usuario);
            formController.setOnSaved(saved -> {
                showMessage(usuario == null ? "Usuario creado." : "Usuario actualizado.");
                loadUsuarios();
            });
            dialog.showAndWait();
        } catch (IOException exception) {
            showError("No se pudo abrir el formulario.", exception);
        }
    }

    private void loadUsuarios() {
        setBusy(true);
        runRequest(usuarioApiService::getAll, result -> {
            usuarios.setAll(result);
            applyFilter();
            setBusy(false);
        });
    }

    private void applyFilter() {
        if (filteredUsuarios == null) {
            return;
        }
        String query = value(searchField.getText()).trim();
        filteredUsuarios.setPredicate(usuario -> query.isEmpty()
                || value(usuario.getNombre()).contains(query)
                || value(usuario.getApellido()).contains(query)
                || value(usuario.getUsername()).contains(query)
                || value(usuario.getEmail()).contains(query)
                || value(usuario.getCedula()).contains(query)
                || (usuario.getRoles() != null && usuario.getRoles().stream()
                        .anyMatch(role -> value(roleLabel(role)).contains(query))));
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

    private String value(String text) {
        return text == null ? "" : text.toLowerCase(Locale.ROOT);
    }

    private void updateSelectionActions(boolean selected) {
        editButton.setDisable(!selected);
        deleteButton.setDisable(!selected);
    }

    private void setBusy(boolean busy) {
        refreshButton.setDisable(busy);
        createButton.setDisable(busy);
        editButton.setDisable(busy || usuarioTable.getSelectionModel().getSelectedItem() == null);
        deleteButton.setDisable(busy || usuarioTable.getSelectionModel().getSelectedItem() == null);
    }

    private <T> void runRequest(CheckedSupplier<T> request,
                                java.util.function.Consumer<T> onSuccess) {
        CompletableFuture.supplyAsync(() -> {
            try {
                return request.get();
            } catch (IOException | InterruptedException exception) {
                if (exception instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                }
                throw new RequestFailure(exception);
            }
        }).whenComplete((result, error) -> Platform.runLater(() -> {
            if (error != null) {
                setBusy(false);
                showError("No se pudo completar la operación.", error);
            } else {
                onSuccess.accept(result);
            }
        }));
    }

    private void showMessage(String message) {
        messageLabel.setText(message);
        messageLabel.setVisible(true);
        messageLabel.setManaged(true);
    }

    private void showError(String title, Throwable error) {
        Throwable cause = rootCause(error);
        String message = cause instanceof ApiRequestException
                ? cause.getMessage()
                : "No se pudo conectar con el API. Verifica el servidor y vuelve a intentar.";
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(title);
        alert.setContentText(message);
        if (usuarioTable.getScene() != null) {
            alert.initOwner(usuarioTable.getScene().getWindow());
        }
        alert.showAndWait();
    }

    private Throwable rootCause(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        return cause;
    }

    @FunctionalInterface
    private interface CheckedSupplier<T> {
        T get() throws IOException, InterruptedException;
    }

    private static class RequestFailure extends RuntimeException {
        private RequestFailure(Throwable cause) {
            super(cause);
        }
    }
}
