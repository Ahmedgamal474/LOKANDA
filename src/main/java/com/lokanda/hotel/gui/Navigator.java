package com.lokanda.hotel.gui;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;

/** Switches the whole window between the login screen and the main layout. */
public final class Navigator {

    private static final String FXML_FOLDER = "/com/lokanda/hotel/gui/fxml/";

    private static Stage stage;

    private Navigator() {
    }

    public static void init(Stage primaryStage) {
        stage = primaryStage;
    }

    /** Creates an FXMLLoader for a file in the fxml folder (not yet loaded). */
    public static FXMLLoader loader(String fxmlName) throws IOException {
        URL location = Navigator.class.getResource(FXML_FOLDER + fxmlName);

        if (location == null) {
            throw new IOException("FXML file not found: " + fxmlName);
        }

        return new FXMLLoader(location);
    }

    public static void showLogin() throws IOException {
        setRoot(loader("LoginView.fxml").load());
    }

    public static void showMain() throws IOException {
        setRoot(loader("MainLayout.fxml").load());
    }

    private static void setRoot(Parent root) {
        if (stage.getScene() == null) {
            stage.setScene(new Scene(root, 1150, 720));
        } else {
            stage.getScene().setRoot(root);
        }
    }
}
