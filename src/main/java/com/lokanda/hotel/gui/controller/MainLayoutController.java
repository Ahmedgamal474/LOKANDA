
package com.lokanda.hotel.gui.controller;

import com.lokanda.hotel.gui.Navigator;
import com.lokanda.hotel.gui.Session;
import com.lokanda.hotel.model.person.Receptionist;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.util.List;

public class MainLayoutController {

    private static final String ACTIVE_STYLE = "nav-button-active";

    @FXML
    private StackPane contentPane;

    @FXML
    private Label userLabel;

    @FXML
    private Button dashboardButton;

    @FXML
    private Button guestsButton;

    @FXML
    private Button roomsButton;

    @FXML
    private Button bookingsButton;

    @FXML
    private Button paymentsButton;

    @FXML
    private Button offersButton;

    @FXML
    private Button feedbackButton;

    @FXML
    private Button receptionistsButton;

    private List<Button> navButtons;

    @FXML
    public void initialize() {

        navButtons = List.of(
                dashboardButton,
                guestsButton,
                roomsButton,
                bookingsButton,
                paymentsButton,
                offersButton,
                feedbackButton,
                receptionistsButton
        );

        Receptionist receptionist = Session.getCurrentReceptionist();

        userLabel.setText(receptionist == null
                ? "" : "Signed in as " + receptionist.getFullName());

        showDashboard();
    }

    @FXML
    public void showDashboard() {

        try {
            FXMLLoader loader = Navigator.loader("DashboardView.fxml");

            Node view = loader.load();

            DashboardController controller = loader.getController();

            controller.setMainController(this);

            show(view, dashboardButton);

        } catch (IOException e) {
            showLoadError();
        }
    }

    @FXML
    public void showGuests() {
        showView("GuestsView.fxml", guestsButton);
    }

    @FXML
    public void showRooms() {
        showView("RoomsView.fxml", roomsButton);
    }

    @FXML
    public void showBookings() {
        showView("BookingsView.fxml", bookingsButton);
    }

    @FXML
    public void showPayments() {
        showView("PaymentsView.fxml", paymentsButton);
    }

    @FXML
    public void showOffers() {
        showView("OffersView.fxml", offersButton);
    }

    @FXML
    public void showFeedback() {
        showView("FeedbackView.fxml", feedbackButton);
    }

    @FXML
    public void showReceptionists() {
        showView("ReceptionistsView.fxml", receptionistsButton);
    }

    @FXML
    private void handleLogout() {

        Session.clear();

        try {
            Navigator.showLogin();
        } catch (IOException e) {
            showLoadError();
        }
    }

    private void showView(String fxmlName, Button navButton) {

        try {
            show(Navigator.loader(fxmlName).load(), navButton);

        } catch (IOException e) {
            showLoadError();
        }
    }

    private void showPlaceholder(String title, Button navButton) {

        try {
            FXMLLoader loader = Navigator.loader("PlaceholderView.fxml");

            Node view = loader.load();

            PlaceholderController controller = loader.getController();

            controller.setTitle(title);

            show(view, navButton);

        } catch (IOException e) {
            showLoadError();
        }
    }

    private void show(Node view, Button activeButton) {

        contentPane.getChildren().setAll(view);

        for (Button button : navButtons) {
            button.getStyleClass().remove(ACTIVE_STYLE);
        }

        activeButton.getStyleClass().add(ACTIVE_STYLE);
    }

    private void showLoadError() {
        new Alert(
                Alert.AlertType.ERROR,
                "This screen could not be opened."
        ).showAndWait();
    }
}
