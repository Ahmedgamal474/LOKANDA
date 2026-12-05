package com.lokanda.hotel.gui.controller;

import com.lokanda.hotel.auth.ReceptionistAuthService;
import com.lokanda.hotel.gui.Navigator;
import com.lokanda.hotel.gui.Session;
import com.lokanda.hotel.model.person.Receptionist;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.io.IOException;

/** Controller of LoginView.fxml (receptionist login). */
public class LoginController {

    private final ReceptionistAuthService authService = new ReceptionistAuthService();

    @FXML
    private TextField emailField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private Label errorLabel;

    @FXML
    private Button loginButton;

    @FXML
    public void initialize() {
        errorLabel.setText("");
        errorLabel.managedProperty().bind(errorLabel.textProperty().isNotEmpty());
        errorLabel.visibleProperty().bind(errorLabel.textProperty().isNotEmpty());
        emailField.requestFocus();
    }

    @FXML
    private void handleLogin() {
        String email = emailField.getText() == null ? "" : emailField.getText().trim();
        String password = passwordField.getText() == null ? "" : passwordField.getText();

        if (email.isEmpty() || password.isEmpty()) {
            errorLabel.setText("Please enter your email and password.");
            return;
        }

        if (!email.contains("@")) {
            errorLabel.setText("Please enter a valid email address.");
            return;
        }

        errorLabel.setText("");
        loginButton.setDisable(true);

        // Database access runs off the UI thread so the window never freezes.
        Task<Receptionist> task = new Task<>() {
            @Override
            protected Receptionist call() throws Exception {
                return authService.login(email, password);
            }
        };

        task.setOnSucceeded(event -> {
            loginButton.setDisable(false);
            Receptionist receptionist = task.getValue();

            if (receptionist == null) {
                errorLabel.setText("Incorrect email or password.");
                passwordField.clear();
                passwordField.requestFocus();
                return;
            }

            Session.setCurrentReceptionist(receptionist);

            try {
                Navigator.showMain();
            } catch (IOException e) {
                errorLabel.setText("Could not open the main screen.");
            }
        });

        task.setOnFailed(event -> {
            loginButton.setDisable(false);
            errorLabel.setText("Cannot reach the hotel database. "
                    + "Please make sure the database is running and try again.");
        });

        Thread thread = new Thread(task, "receptionist-login");
        thread.setDaemon(true);
        thread.start();
    }
}
