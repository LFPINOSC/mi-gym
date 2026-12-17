module com.empresa {
    requires javafx.controls;
    requires javafx.fxml;

    exports com.empresa;
    opens com.empresa.controller to javafx.fxml;
}
