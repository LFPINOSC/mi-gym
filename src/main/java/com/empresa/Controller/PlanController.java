package com.empresa.Controller;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;

import com.empresa.Entidades.Plan;
import com.empresa.Servicios.ApiRequestException;
import com.empresa.Servicios.PlanApiService;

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

public class PlanController {

    private final PlanApiService planApiService = new PlanApiService();
    private final ObservableList<Plan> planes = FXCollections.observableArrayList();
    private FilteredList<Plan> filteredPlanes;
    private boolean busy;

    @FXML
    private TextField searchField;

    @FXML
    private TableView<Plan> planTable;

    @FXML
    private TableColumn<Plan, Long> idColumn;

    @FXML
    private TableColumn<Plan, String> nombreColumn;

    @FXML
    private TableColumn<Plan, String> descripcionColumn;

    @FXML
    private TableColumn<Plan, String> precioColumn;

    @FXML
    private TableColumn<Plan, String> duracionColumn;

    @FXML
    private TableColumn<Plan, String> estadoColumn;

    @FXML
    private Button createButton;

    @FXML
    private Button deletePlanButton;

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
        precioColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(text(cell.getValue().getPrecio())));
        duracionColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(text(cell.getValue().getDuracion())));
        estadoColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(text(cell.getValue().getEstado())));

        filteredPlanes = new FilteredList<>(planes, plan -> true);
        planTable.setItems(filteredPlanes);
        searchField.textProperty().addListener((observable, oldValue, newValue) -> applyFilter());
        planTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldValue, selected) -> updateActions());
        updateActions();
        loadPlanes();
    }

    @FXML
    private void handleBack() throws IOException {
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/com/empresa/view/Dashboard.fxml"));
        Scene scene = new Scene(loader.load());
        scene.getStylesheets().add(
                getClass().getResource("/com/empresa/css/styles.css").toExternalForm());
        Stage stage = (Stage) planTable.getScene().getWindow();
        stage.setTitle("Dashboard — Club Atlético Norte");
        stage.setScene(scene);
        stage.centerOnScreen();
    }

    @FXML
    private void handleRefresh() {
        loadPlanes();
    }

    @FXML
    private void handleCreate() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/empresa/view/PlanForm.fxml"));
            Stage dialog = new Stage();
            dialog.initOwner(planTable.getScene().getWindow());
            dialog.initModality(Modality.APPLICATION_MODAL);
            dialog.setTitle("Nuevo plan");
            dialog.setScene(new Scene(loader.load()));
            dialog.getScene().getStylesheets().add(
                    getClass().getResource("/com/empresa/css/styles.css").toExternalForm());
            PlanFormController formController = loader.getController();
            formController.setOnSaved(saved -> {
                showMessage("Plan creado. Asignando los servicios seleccionados.");
                loadPlanes();
            });
            dialog.showAndWait();
        } catch (IOException exception) {
            showError("No se pudo abrir el formulario.", exception);
        }
    }

    @FXML
    private void handleDeletePlan() {
        Plan selected = planTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Eliminar plan");
        confirmation.setHeaderText("¿Eliminar " + selected.getNombre() + "?");
        confirmation.setContentText(
                "Si el plan tiene servicios asociados, el servidor puede impedir su eliminación.");
        confirmation.initOwner(planTable.getScene().getWindow());
        if (confirmation.showAndWait().filter(ButtonType.OK::equals).isEmpty()) {
            return;
        }

        setBusy(true);
        runRequest(() -> {
            planApiService.delete(selected.getId());
            return null;
        }, ignored -> {
            showMessage("Plan eliminado.");
            loadPlanes();
        });
    }

    private void loadPlanes() {
        setBusy(true);
        runRequest(planApiService::getAll, result -> {
            planes.setAll(result);
            applyFilter();
            setBusy(false);
        });
    }

    private void applyFilter() {
        if (filteredPlanes == null) {
            return;
        }
        String query = text(searchField.getText()).trim().toLowerCase(Locale.ROOT);
        Predicate<Plan> predicate = plan -> query.isEmpty()
                || text(plan.getNombre()).toLowerCase(Locale.ROOT).contains(query)
                || text(plan.getDescripcion()).toLowerCase(Locale.ROOT).contains(query);
        filteredPlanes.setPredicate(predicate);
    }

    private void updateActions() {
        createButton.setDisable(busy);
        refreshButton.setDisable(busy);
        deletePlanButton.setDisable(
                busy || planTable.getSelectionModel().getSelectedItem() == null);
    }

    private void setBusy(boolean busy) {
        this.busy = busy;
        updateActions();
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
        if (planTable.getScene() != null) {
            alert.initOwner(planTable.getScene().getWindow());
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

    private String text(Object value) {
        return value == null ? "" : value.toString();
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
