module com.example.userclientfx {
    requires javafx.controls;
    requires javafx.fxml;
    requires spring.core;
    requires spring.messaging;
    requires spring.websocket;
    requires com.fasterxml.jackson.module.paramnames;
    requires com.fasterxml.jackson.datatype.jsr310;
    requires com.fasterxml.jackson.datatype.jdk8;
    requires com.fasterxml.jackson.databind;
    requires static lombok;


    opens com.example.userclientfx to javafx.fxml;
    exports com.example.userclientfx;
    opens com.example.userclientfx.communication.models to com.fasterxml.jackson.databind;
    exports com.example.userclientfx.communication;
    opens com.example.userclientfx.communication to javafx.fxml;


}