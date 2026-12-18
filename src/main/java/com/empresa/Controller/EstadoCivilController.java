package com.empresa.Controller;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import com.empresa.Entidades.EstadoCivil;
import com.empresa.Servicios.ApiRequestException;
import com.empresa.Servicios.EstadoCivilApiService;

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

public class EstadoCivilController {

    private final EstadoCivilApiService estadoCivilApiService = new EstadoCivilApiService();
    private final ObservableList<EstadoCivil> estadosCiviles = FXCollections.observableArrayList();
    private FilteredList<EstadoCivil> filteredEstadosCiviles;

    @FXML
    private TextField searchField;

    @FXML
    private ComboBox<String> estadoCivilFilter;

    @FXML
    private TableView<EstadoCivil> estadoCivilTable;

    @FXML
    private TableColumn<EstadoCivil, Long> idColumn;

    @FXML
    private TableColumn<EstadoCivil, String> estadoCivilColumn;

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
        estadoCivilColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().getEstadoCivil()));

        filteredEstadosCiviles = new FilteredList<>(estadosCiviles, estadoCivil -> true);
        estadoCivilTable.setItems(filteredEstadosCiviles);
        estadoCivilFilter.setItems(FXCollections.observableArrayList("Todos"));
        estadoCivilFilter.setValue("Todos");

        searchField.textProperty().addListener((observable, oldValue, newValue) -> applyFilters());
        estadoCivilFilter.valueProperty().addListener(
                (observable, oldValue, newValue) -> applyFilters());
        estadoCivilTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldValue, selected) -> updateSelectionActions(selected != null));
        updateSelectionActions(false);
        loadEstadosCiviles();
    }

    @FXML
    private void handleBack() throws IOException {
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/com/empresa/view/Dashboard.fxml"));
        Scene scene = new Scene(loader.load());
        scene.getStylesheets().add(
                getClass().getResource("/com/empresa/css/styles.css").toExternalForm());
        Stage stage = (Stage) estadoCivilTable.getScene().getWindow();
        stage.setTitle("Dashboard — Club Atlético Norte");
        stage.setScene(scene);
        stage.centerOnScreen();
    }

    @FXML
    private void handleRefresh() {
        loadEstadosCiviles();
    }

    @FXML
    private void handleCreate() {
        openForm(null);
    }

    @FXML
    private void handleEdit() {
        EstadoCivil selected = estadoCivilTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            openForm(selected);
        }
    }

    @FXML
    private void handleDelete() {
        EstadoCivil selected = estadoCivilTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Eliminar estado civil");
        confirmation.setHeaderText("¿Eliminar " + selected.getEstadoCivil() + "?");
        confirmation.setContentText("Esta acción no se puede deshacer.");
        confirmation.initOwner(estadoCivilTable.getScene().getWindow());
        if (confirmation.showAndWait().filter(ButtonType.OK::equals).isEmpty()) {
            return;
        }

        setBusy(true);
        runRequest(() -> {
            estadoCivilApiService.delete(selected.getId());
            return null;
        }, ignored -> {
            showMessage("Estado civil eliminado.");
            loadEstadosCiviles();
        });
    }

    private void openForm(EstadoCivil estadoCivil) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/empresa/view/EstadoCivilForm.fxml"));
            Stage dialog = new Stage();
            dialog.initOwner(estadoCivilTable.getScene().getWindow());
            dialog.initModality(Modality.APPLICATION_MODAL);
            dialog.setTitle(estadoCivil == null ? "Nuevo estado civil" : "Editar estado civil");
            dialog.setScene(new Scene(loader.load()));
            dialog.getScene().getStylesheets().add(
                    getClass().getResource("/com/empresa/css/styles.css").toExternalForm());

            EstadoCivilFormController formController = loader.getController();
            formController.setEstadoCivil(estadoCivil);
            formController.setOnSaved(saved -> {
                showMessage(estadoCivil == null
                        ? "Estado civil creado."
                        : "Estado civil actualizado.");
                loadEstadosCiviles();
            });
            dialog.showAndWait();
        } catch (IOException exception) {
            showError("No se pudo abrir el formulario.", exception);
        }
    }

    private void loadEstadosCiviles() {
        setBusy(true);
        runRequest(estadoCivilApiService::getAll, result -> {
            estadosCiviles.setAll(result);
            updateFilterOptions(result);
            applyFilters();
            setBusy(false);
        });
    }

    private void updateFilterOptions(List<EstadoCivil> result) {
        String selected = estadoCivilFilter.getValue();
        List<String> options = new ArrayList<>();
        options.add("Todos");
        options.addAll(result.stream()
                .map(EstadoCivil::getEstadoCivil)
                .filter(value -> value != null && !value.isBlank())
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .collect(Collectors.toList()));
        estadoCivilFilter.setItems(FXCollections.observableArrayList(options));
        estadoCivilFilter.setValue(options.contains(selected) ? selected : "Todos");
    }

    private void applyFilters() {
        if (filteredEstadosCiviles == null) {
            return;
        }
        String search = searchField.getText() == null
                ? ""
                : searchField.getText().trim().toLowerCase(Locale.ROOT);
        String selectedEstado = estadoCivilFilter.getValue();
        Predicate<EstadoCivil> predicate = estadoCivil -> {
            String value = estadoCivil.getEstadoCivil() == null
                    ? ""
                    : estadoCivil.getEstadoCivil().toLowerCase(Locale.ROOT);
            boolean matchesText = search.isEmpty() || value.contains(search);
            boolean matchesFilter = selectedEstado == null
                    || selectedEstado.equals("Todos")
                    || selectedEstado.equalsIgnoreCase(estadoCivil.getEstadoCivil());
            return matchesText && matchesFilter;
        };
        filteredEstadosCiviles.setPredicate(predicate);
    }

    private void updateSelectionActions(boolean selected) {
        editButton.setDisable(!selected);
        deleteButton.setDisable(!selected);
    }

    private void setBusy(boolean busy) {
        refreshButton.setDisable(busy);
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
        if (estadoCivilTable.getScene() != null) {
            alert.initOwner(estadoCivilTable.getScene().getWindow());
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
