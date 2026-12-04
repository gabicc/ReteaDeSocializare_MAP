module social_network {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.graphics;
    requires java.sql;
    requires org.postgresql.jdbc;

    exports social_network.console;
    opens social_network.console to javafx.graphics;
    opens social_network.controller to javafx.fxml;
    opens social_network.domain to javafx.base;
}