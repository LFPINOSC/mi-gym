package com.empresa.Controller;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import com.empresa.Entidades.Cliente;
import com.empresa.Servicios.ApiRequestException;
import com.empresa.Servicios.ClienteApiService;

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

public class ClienteController {

    private final ClienteApiService clienteApiService = new ClienteApiService();
    private final ObservableList<Cliente> clientes = FXCollections.observableArrayList();
    private FilteredList<Cliente> filteredClientes;

    @FXML
    private TextField searchField;

    @FXML
    private ComboBox<String> generoFilter;

    @FXML
    private ComboBox<String> estadoCivilFilter;

    @FXML
    private TableView<Cliente> clienteTable;

    @FXML
    private TableColumn<Cliente, Long> idColumn;

    @FXML
    private TableColumn<Cliente, String> cedulaColumn;

    @FXML
    private TableColumn<Cliente, String> nombreColumn;

    @FXML
    private TableColumn<Cliente, String> correoColumn;

    @FXML
    private TableColumn<Cliente, String> generoColumn;

    @FXML
    private TableColumn<Cliente, String> estadoCivilColumn;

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
        cedulaColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().getCedula()));
        nombreColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                (value(cell.getValue().getNombre()) + " " + value(cell.getValue().getApellido())).trim()));
        correoColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().getCorreo()));
        generoColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                cell.getValue().getGenero() == null ? "" : cell.getValue().getGenero().getNombre()));
        estadoCivilColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                cell.getValue().getEstadoCivil() == null
                        ? ""
                        : cell.getValue().getEstadoCivil().getEstadoCivil()));

        filteredClientes = new FilteredList<>(clientes, cliente -> true);
        clienteTable.setItems(filteredClientes);
        generoFilter.setItems(FXCollections.observableArrayList("Todos"));
        generoFilter.setValue("Todos");
        estadoCivilFilter.setItems(FXCollections.observableArrayList("Todos"));
        estadoCivilFilter.setValue("Todos");

        searchField.textProperty().addListener((observable, oldValue, newValue) -> applyFilters());
        generoFilter.valueProperty().addListener((observable, oldValue, newValue) -> applyFilters());
        estadoCivilFilter.valueProperty().addListener(
                (observable, oldValue, newValue) -> applyFilters());
        clienteTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldValue, selected) -> deleteButton.setDisable(selected == null));
        deleteButton.setDisable(true);
        loadClientes();
    }

    @FXML
    private void handleBack() throws IOException {
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/com/empresa/view/Dashboard.fxml"));
        Scene scene = new Scene(loader.load());
        scene.getStylesheets().add(
                getClass().getResource("/com/empresa/css/styles.css").toExternalForm());
        Stage stage = (Stage) clienteTable.getScene().getWindow();
        stage.setTitle("Dashboard — Club Atlético Norte");
        stage.setScene(scene);
        stage.centerOnScreen();
    }

    @FXML
    private void handleRefresh() {
        loadClientes();
    }

    @FXML
    private void handleCreate() {
        openForm();
    }

    @FXML
    private void handleDelete() {
        Cliente selected = clienteTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Eliminar cliente");
        confirmation.setHeaderText("¿Eliminar " + selected.getNombre() + " "
                + value(selected.getApellido()) + "?");
        confirmation.setContentText("Esta acción no se puede deshacer.");
        confirmation.initOwner(clienteTable.getScene().getWindow());
        if (confirmation.showAndWait().filter(ButtonType.OK::equals).isEmpty()) {
            return;
        }

        setBusy(true);
        runRequest(() -> {
            clienteApiService.delete(selected.getId());
            return null;
        }, ignored -> {
            showMessage("Cliente eliminado.");
            loadClientes();
        });
    }

    private void openForm() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/empresa/view/ClienteForm.fxml"));
            Stage dialog = new Stage();
            dialog.initOwner(clienteTable.getScene().getWindow());
            dialog.initModality(Modality.APPLICATION_MODAL);
            dialog.setTitle("Registrar cliente");
            dialog.setScene(new Scene(loader.load()));
            dialog.getScene().getStylesheets().add(
                    getClass().getResource("/com/empresa/css/styles.css").toExternalForm());

            ClienteFormController formController = loader.getController();
            formController.setOnSaved(saved -> {
                showMessage("Cliente registrado.");
                loadClientes();
            });
            dialog.showAndWait();
        } catch (IOException exception) {
            showError("No se pudo abrir el formulario.", exception);
        }
    }

    private void loadClientes() {
        setBusy(true);
        runRequest(clienteApiService::getAll, result -> {
            clientes.setAll(result);
            updateFilterOptions(result);
            applyFilters();
            setBusy(false);
        });
    }

    private void updateFilterOptions(List<Cliente> result) {
        updateFilter(generoFilter, result.stream()
                .filter(cliente -> cliente.getGenero() != null)
                .map(cliente -> cliente.getGenero().getNombre()));
        updateFilter(estadoCivilFilter, result.stream()
                .filter(cliente -> cliente.getEstadoCivil() != null)
                .map(cliente -> cliente.getEstadoCivil().getEstadoCivil()));
    }

    private void updateFilter(ComboBox<String> filter,
                              java.util.stream.Stream<String> values) {
        String selected = filter.getValue();
        List<String> options = new ArrayList<>();
        options.add("Todos");
        options.addAll(values
                .filter(value -> value != null && !value.isBlank())
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .collect(Collectors.toList()));
        filter.setItems(FXCollections.observableArrayList(options));
        filter.setValue(options.contains(selected) ? selected : "Todos");
    }

    private void applyFilters() {
        if (filteredClientes == null) {
            return;
        }
        String query = searchField.getText() == null
                ? ""
                : searchField.getText().trim().toLowerCase(Locale.ROOT);
        String selectedGenero = generoFilter.getValue();
        String selectedEstadoCivil = estadoCivilFilter.getValue();
        Predicate<Cliente> predicate = cliente -> {
            String genero = cliente.getGenero() == null ? "" : value(cliente.getGenero().getNombre());
            String estadoCivil = cliente.getEstadoCivil() == null
                    ? ""
                    : value(cliente.getEstadoCivil().getEstadoCivil());
            String nombreCompleto = (value(cliente.getNombre()) + " " + value(cliente.getApellido())).trim();
            boolean matchesQuery = query.isEmpty()
                    || value(cliente.getCedula()).contains(query)
                    || nombreCompleto.contains(query)
                    || value(cliente.getCorreo()).contains(query)
                    || value(cliente.getTelefono()).contains(query);
            boolean matchesGenero = selectedGenero == null || selectedGenero.equals("Todos")
                    || selectedGenero.equalsIgnoreCase(genero);
            boolean matchesEstadoCivil = selectedEstadoCivil == null
                    || selectedEstadoCivil.equals("Todos")
                    || selectedEstadoCivil.equalsIgnoreCase(estadoCivil);
            return matchesQuery && matchesGenero && matchesEstadoCivil;
        };
        filteredClientes.setPredicate(predicate);
    }

    private String value(String text) {
        return text == null ? "" : text.toLowerCase(Locale.ROOT);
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
        if (clienteTable.getScene() != null) {
            alert.initOwner(clienteTable.getScene().getWindow());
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
