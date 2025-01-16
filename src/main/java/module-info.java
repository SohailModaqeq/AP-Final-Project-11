module com.example.collabcanvas {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.desktop;


    opens com.example.collabcanvas to javafx.fxml;
    exports com.example.collabcanvas;
}