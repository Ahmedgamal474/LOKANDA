package com.lokanda.hotel.gui;

import javafx.application.Application;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * JavaFX entry point of the LOKANDA GUI for hotel receptionists.
 * Screens are defined in FXML (editable in Scene Builder); this class only
 * prepares the window and opens the login screen.
 */
public class MainApp extends Application {

    @Override
    public void start(Stage stage) throws IOException {
        Navigator.init(stage);
        Navigator.showLogin();

        stage.setTitle("LOKANDA - Hotel Reservation Management");
        stage.setMinWidth(950);
        stage.setMinHeight(620);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
