package com.empresa.Controller;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import com.empresa.Entidades.Servicios;
import com.empresa.Servicios.ApiRequestException;
import com.empresa.Servicios.ServicioApiService;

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
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Modality;
import javafx.stage.Stage;

public class ServicioController {

    private final ServicioApiService servicioApiService = new ServicioApiService();
    private final ObservableList<Servicios> servicios = FXCollections.observableArrayList();
    private FilteredList<Servicios> filteredServicios;

    @FXML
    private TextField searchField;

    @FXML
    private ComboBox<String> estadoFilter;

    @FXML
    private TableView<Servicios> servicioTable;

    @FXML
    private TableColumn<Servicios, Long> idColumn;

    @FXML
    private TableColumn<Servicios, String> nombreColumn;

    @FXML
    private TableColumn<Servicios, String> descripcionColumn;

    @FXML
    private TableColumn<Servicios, String> estadoColumn;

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
        nombreColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().getNombre()));
        descripcionColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().getDescripcion()));
        estadoColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(value(cell.getValue().getEstado())));

        filteredServicios = new FilteredList<>(servicios, servicio -> true);
        servicioTable.setItems(filteredServicios);
        estadoFilter.setItems(FXCollections.observableArrayList("Todos"));
        estadoFilter.setValue("Todos");
        searchField.textProperty().addListener((observable, oldValue, newValue) -> applyFilters());
        estadoFilter.valueProperty().addListener((observable, oldValue, newValue) -> applyFilters());
        servicioTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldValue, selected) -> updateSelectionActions(selected != null));
        updateSelectionActions(false);
        loadServicios();
    }

    @FXML
    private void handleBack() throws IOException {
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/com/empresa/view/Dashboard.fxml"));
        Scene scene = new Scene(loader.load());
        scene.getStylesheets().add(
                getClass().getResource("/com/empresa/css/styles.css").toExternalForm());
        Stage stage = (Stage) servicioTable.getScene().getWindow();
        stage.setTitle("Dashboard — Club Atlético Norte");
        stage.setScene(scene);
        stage.centerOnScreen();
    }

    @FXML
    private void handleRefresh() {
        loadServicios();
    }

    @FXML
    private void handleCreate() {
        openForm(null);
    }

    @FXML
    private void handleEdit() {
        Servicios selected = servicioTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            openForm(selected);
        }
    }

    @FXML
    private void handleDelete() {
        Servicios selected = servicioTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Eliminar servicio");
        confirmation.setHeaderText("¿Eliminar " + selected.getNombre() + "?");
        confirmation.setContentText("Esta acción no se puede deshacer.");
        confirmation.initOwner(servicioTable.getScene().getWindow());
        if (confirmation.showAndWait().filter(ButtonType.OK::equals).isEmpty()) {
            return;
        }

        setBusy(true);
        runRequest(() -> {
            servicioApiService.delete(selected.getId());
            return null;
        }, ignored -> {
            showMessage("Servicio eliminado.");
            loadServicios();
        });
    }

    private void openForm(Servicios servicio) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/empresa/view/ServicioForm.fxml"));
            Stage dialog = new Stage();
            dialog.initOwner(servicioTable.getScene().getWindow());
            dialog.initModality(Modality.APPLICATION_MODAL);
            dialog.setTitle(servicio == null ? "Nuevo servicio" : "Editar servicio");
            dialog.setScene(new Scene(loader.load()));
            dialog.getScene().getStylesheets().add(
                    getClass().getResource("/com/empresa/css/styles.css").toExternalForm());

            ServicioFormController formController = loader.getController();
            formController.setServicio(servicio);
            formController.setOnSaved(saved -> {
                showMessage(servicio == null ? "Servicio creado." : "Servicio actualizado.");
                loadServicios();
            });
            dialog.showAndWait();
        } catch (IOException exception) {
            showError("No se pudo abrir el formulario.", exception);
        }
    }

    private void loadServicios() {
        setBusy(true);
        runRequest(servicioApiService::getAll, result -> {
            servicios.setAll(result);
            updateEstadoOptions(result);
            applyFilters();
            setBusy(false);
        });
    }

    private void updateEstadoOptions(List<Servicios> result) {
        String selected = estadoFilter.getValue();
        List<String> options = new ArrayList<>();
        options.add("Todos");
        options.addAll(result.stream()
                .map(Servicios::getEstado)
                .filter(estado -> estado != null)
                .map(String::valueOf)
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .collect(Collectors.toList()));
        estadoFilter.setItems(FXCollections.observableArrayList(options));
        estadoFilter.setValue(options.contains(selected) ? selected : "Todos");
    }

    private void applyFilters() {
        if (filteredServicios == null) {
            return;
        }
        String search = value(searchField.getText()).trim();
        String selectedEstado = estadoFilter.getValue();
        Predicate<Servicios> predicate = servicio -> {
            boolean matchesText = search.isEmpty()
                    || value(servicio.getNombre()).contains(search)
                    || value(servicio.getDescripcion()).contains(search);
            String estado = value(servicio.getEstado());
            boolean matchesEstado = selectedEstado == null || selectedEstado.equals("Todos")
                    || selectedEstado.equalsIgnoreCase(estado);
            return matchesText && matchesEstado;
        };
        filteredServicios.setPredicate(predicate);
    }

    private String value(Object value) {
        return value == null ? "" : value.toString().toLowerCase(Locale.ROOT);
    }

    private void updateSelectionActions(boolean selected) {
        editButton.setDisable(!selected);
        deleteButton.setDisable(!selected);
    }

    private void setBusy(boolean busy) {
        refreshButton.setDisable(busy);
        createButton.setDisable(busy);
        editButton.setDisable(busy || servicioTable.getSelectionModel().getSelectedItem() == null);
        deleteButton.setDisable(busy || servicioTable.getSelectionModel().getSelectedItem() == null);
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
        if (servicioTable.getScene() != null) {
            alert.initOwner(servicioTable.getScene().getWindow());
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
