package com.empresa.Controller;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import com.empresa.Entidades.Genero;
import com.empresa.Servicios.ApiRequestException;
import com.empresa.Servicios.GeneroApiService;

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

public class GeneroController {

    private final GeneroApiService generoApiService = new GeneroApiService();
    private final ObservableList<Genero> generos = FXCollections.observableArrayList();
    private FilteredList<Genero> filteredGeneros;

    @FXML
    private TextField searchField;

    @FXML
    private ComboBox<String> estadoFilter;

    @FXML
    private TableView<Genero> generoTable;

    @FXML
    private TableColumn<Genero, Long> idColumn;

    @FXML
    private TableColumn<Genero, String> nombreColumn;

    @FXML
    private TableColumn<Genero, String> descripcionColumn;

    @FXML
    private TableColumn<Genero, String> estadoColumn;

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
                new ReadOnlyStringWrapper(cell.getValue().getEstado()));

        filteredGeneros = new FilteredList<>(generos, genero -> true);
        generoTable.setItems(filteredGeneros);
        estadoFilter.setItems(FXCollections.observableArrayList("Todos"));
        estadoFilter.setValue("Todos");

        searchField.textProperty().addListener((observable, oldValue, newValue) -> applyFilters());
        estadoFilter.valueProperty().addListener((observable, oldValue, newValue) -> applyFilters());
        generoTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldValue, selected) -> updateSelectionActions(selected != null));
        updateSelectionActions(false);
        loadGeneros();
    }

    @FXML
    private void handleBack() throws IOException {
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/com/empresa/view/Dashboard.fxml"));
        Scene scene = new Scene(loader.load());
        scene.getStylesheets().add(
                getClass().getResource("/com/empresa/css/styles.css").toExternalForm());
        Stage stage = (Stage) generoTable.getScene().getWindow();
        stage.setTitle("Dashboard — Club Atlético Norte");
        stage.setScene(scene);
        stage.centerOnScreen();
    }

    @FXML
    private void handleRefresh() {
        loadGeneros();
    }

    @FXML
    private void handleCreate() {
        openForm(null);
    }

    @FXML
    private void handleEdit() {
        Genero selected = generoTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            openForm(selected);
        }
    }

    @FXML
    private void handleDelete() {
        Genero selected = generoTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Eliminar género");
        confirmation.setHeaderText("¿Eliminar " + selected.getNombre() + "?");
        confirmation.setContentText("Esta acción no se puede deshacer.");
        confirmation.initOwner(generoTable.getScene().getWindow());
        if (confirmation.showAndWait().filter(ButtonType.OK::equals).isEmpty()) {
            return;
        }

        setBusy(true);
        runRequest(() -> {
            generoApiService.delete(selected.getId());
            return null;
        }, ignored -> {
            showMessage("Género eliminado.");
            loadGeneros();
        });
    }

    private void openForm(Genero genero) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/empresa/view/GeneroForm.fxml"));
            Stage dialog = new Stage();
            dialog.initOwner(generoTable.getScene().getWindow());
            dialog.initModality(Modality.APPLICATION_MODAL);
            dialog.setTitle(genero == null ? "Nuevo género" : "Editar género");
            dialog.setScene(new Scene(loader.load()));
            dialog.getScene().getStylesheets().add(
                    getClass().getResource("/com/empresa/css/styles.css").toExternalForm());

            GeneroFormController formController = loader.getController();
            formController.setGenero(genero);
            formController.setOnSaved(saved -> {
                showMessage(genero == null ? "Género creado." : "Género actualizado.");
                loadGeneros();
            });
            dialog.showAndWait();
        } catch (IOException exception) {
            showError("No se pudo abrir el formulario.", exception);
        }
    }

    private void loadGeneros() {
        setBusy(true);
        runRequest(generoApiService::getAll, result -> {
            generos.setAll(result);
            updateEstadoOptions(result);
            applyFilters();
            setBusy(false);
        });
    }

    private void updateEstadoOptions(List<Genero> result) {
        String selected = estadoFilter.getValue();
        List<String> options = new ArrayList<>();
        options.add("Todos");
        options.addAll(result.stream()
                .map(Genero::getEstado)
                .filter(estado -> estado != null && !estado.isBlank())
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .collect(Collectors.toList()));
        estadoFilter.setItems(FXCollections.observableArrayList(options));
        estadoFilter.setValue(options.contains(selected) ? selected : "Todos");
    }

    private void applyFilters() {
        if (filteredGeneros == null) {
            return;
        }
        String search = searchField.getText() == null
                ? ""
                : searchField.getText().trim().toLowerCase(Locale.ROOT);
        String estado = estadoFilter.getValue();
        Predicate<Genero> predicate = genero -> {
            boolean matchesText = search.isEmpty()
                    || value(genero.getNombre()).contains(search)
                    || value(genero.getDescripcion()).contains(search)
                    || value(genero.getEstado()).contains(search);
            boolean matchesEstado = estado == null || estado.equals("Todos")
                    || estado.equalsIgnoreCase(genero.getEstado());
            return matchesText && matchesEstado;
        };
        filteredGeneros.setPredicate(predicate);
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
    }

    private <T> void runRequest(CheckedSupplier<T> request, java.util.function.Consumer<T> onSuccess) {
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
        if (generoTable.getScene() != null) {
            alert.initOwner(generoTable.getScene().getWindow());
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
