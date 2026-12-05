package com.lokanda.hotel.gui.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;

/** Controller of PlaceholderView.fxml: temporary page for sections built in later phases. */
public class PlaceholderController {

    @FXML
    private Label titleLabel;

    @FXML
    private Label messageLabel;

    @FXML
    public void initialize() {
        messageLabel.setText("This section will be available in an upcoming update.");
    }

    public void setTitle(String title) {
        titleLabel.setText(title);
    }
}
