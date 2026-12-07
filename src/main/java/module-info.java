//какие библиотеки и какие пакеты//
module com.gravity {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;

    exports com.gravity;
    exports com.gravity.model;
    exports com.gravity.repository;
    exports com.gravity.controller;
    exports com.gravity.util;

    opens com.gravity to javafx.graphics;
    opens com.gravity.model;
    opens com.gravity.controller to javafx.fxml;
}
