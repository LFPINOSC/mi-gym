module com.empresa {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.net.http;
    requires com.fasterxml.jackson.databind;

    exports com.empresa;
    opens com.empresa.Controller to javafx.fxml;
    opens com.empresa.DTO to com.fasterxml.jackson.databind;
    opens com.empresa.Entidades to com.fasterxml.jackson.databind;
}
