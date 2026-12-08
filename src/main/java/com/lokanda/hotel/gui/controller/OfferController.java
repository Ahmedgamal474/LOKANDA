
package com.lokanda.hotel.gui.controller;

import com.lokanda.hotel.DAO.OfferDAO;
import com.lokanda.hotel.gui.ErrorMessages;
import com.lokanda.hotel.gui.UserMessageException;
import com.lokanda.hotel.model.offer.Offer;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.util.Callback;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Predicate;

public class OfferController {

    private final OfferDAO offerDAO = new OfferDAO();

    private final ObservableList<Offer> offers =
            FXCollections.observableArrayList();

    private FilteredList<Offer> filteredOffers;

    @FXML
    private TableView<Offer> offerTable;

    @FXML
    private TableColumn<Offer, Integer> idColumn;

    @FXML
    private TableColumn<Offer, String> nameColumn;

    @FXML
    private TableColumn<Offer, String> discountColumn;

    @FXML
    private TableColumn<Offer, String> startColumn;

    @FXML
    private TableColumn<Offer, String> endColumn;

    @FXML
    private TableColumn<Offer, String> statusColumn;

    @FXML
    private TextField searchField;

    @FXML
    private Label countLabel;

    @FXML
    private Label messageLabel;

    @FXML
    private Button refreshButton;

    @FXML
    private Label formTitleLabel;

    @FXML
    private TextField nameField;

    @FXML
    private TextArea descriptionArea;

    @FXML
    private TextField discountField;

    @FXML
    private DatePicker startDatePicker;

    @FXML
    private DatePicker endDatePicker;

    @FXML
    private CheckBox activeCheck;

    @FXML
    private Label formMessageLabel;

    @FXML
    private Button saveButton;

    @FXML
    private Button newButton;

    @FXML
    private Button deleteButton;


    @FXML
    public void initialize() {

        idColumn.setCellValueFactory(
                new Callback<TableColumn.CellDataFeatures<Offer, Integer>,
                        ObservableValue<Integer>>() {

                    @Override
                    public ObservableValue<Integer> call(
                            TableColumn.CellDataFeatures<Offer, Integer> c) {

                        return new ReadOnlyObjectWrapper<Integer>(
                                c.getValue().getOfferId());
                    }
                }
        );

        nameColumn.setCellValueFactory(
                new Callback<TableColumn.CellDataFeatures<Offer, String>,
                        ObservableValue<String>>() {

                    @Override
                    public ObservableValue<String> call(
                            TableColumn.CellDataFeatures<Offer, String> c) {

                        return new ReadOnlyStringWrapper(
                                c.getValue().getName());
                    }
                }
        );

        discountColumn.setCellValueFactory(
                new Callback<TableColumn.CellDataFeatures<Offer, String>,
                        ObservableValue<String>>() {

                    @Override
                    public ObservableValue<String> call(
                            TableColumn.CellDataFeatures<Offer, String> c) {

                        return new ReadOnlyStringWrapper(
                                formatDiscount(
                                        c.getValue().getDiscountPercentage()) + "%");
                    }
                }
        );

        startColumn.setCellValueFactory(
                new Callback<TableColumn.CellDataFeatures<Offer, String>,
                        ObservableValue<String>>() {

                    @Override
                    public ObservableValue<String> call(
                            TableColumn.CellDataFeatures<Offer, String> c) {

                        return new ReadOnlyStringWrapper(
                                c.getValue().getStartDate().toString());
                    }
                }
        );

        endColumn.setCellValueFactory(
                new Callback<TableColumn.CellDataFeatures<Offer, String>,
                        ObservableValue<String>>() {

                    @Override
                    public ObservableValue<String> call(
                            TableColumn.CellDataFeatures<Offer, String> c) {

                        return new ReadOnlyStringWrapper(
                                c.getValue().getEndDate().toString());
                    }
                }
        );

        statusColumn.setCellValueFactory(
                new Callback<TableColumn.CellDataFeatures<Offer, String>,
                        ObservableValue<String>>() {

                    @Override
                    public ObservableValue<String> call(
                            TableColumn.CellDataFeatures<Offer, String> c) {

                        return new ReadOnlyStringWrapper(
                                statusOf(c.getValue()));
                    }
                }
        );


        filteredOffers = new FilteredList<Offer>(
                offers, new Predicate<Offer>() {

            @Override
            public boolean test(Offer offer) {
                return true;
            }
        });

        SortedList<Offer> sortedOffers =
                new SortedList<Offer>(filteredOffers);

        sortedOffers.comparatorProperty().bind(
                offerTable.comparatorProperty());

        offerTable.setItems(sortedOffers);

        offerTable.setPlaceholder(new Label("No offers to show."));


        bindVisibleWhenNotEmpty(messageLabel);
        bindVisibleWhenNotEmpty(formMessageLabel);

        messageLabel.setText("");
        formMessageLabel.setText("");


        searchField.textProperty().addListener(
                new ChangeListener<String>() {

                    @Override
                    public void changed(ObservableValue<? extends String> obs,
                                        String oldText, String newText) {

                        applyFilter(newText);
                        updateCount();
                    }
                });


        offerTable.getSelectionModel().selectedItemProperty().addListener(
                new ChangeListener<Offer>() {

                    @Override
                    public void changed(ObservableValue<? extends Offer> obs,
                                        Offer oldOffer, Offer newOffer) {

                        showOfferInForm(newOffer);
                    }
                });


        showOfferInForm(null);
        loadOffers(null, null);
    }


    @FXML
    private void handleRefresh() {

        Offer selected = offerTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            loadOffers(null, null);
        } else {
            loadOffers(selected.getOfferId(), null);
        }
    }


    @FXML
    private void handleNew() {

        offerTable.getSelectionModel().clearSelection();

        showOfferInForm(null);

        nameField.requestFocus();
    }


    @FXML
    private void handleSave() {

        formMessageLabel.setText("");
        messageLabel.setText("");

        Offer selected = offerTable.getSelectionModel().getSelectedItem();

        boolean editing = selected != null;

        int id = 0;

        if (editing) {
            id = selected.getOfferId();
        }


        double discount;

        try {

            String text = discountField.getText();

            if (text == null) {
                text = "";
            }

            text = text.trim().replace(',', '.');

            if (text.endsWith("%")) {
                text = text.substring(0, text.length() - 1).trim();
            }

            discount = Double.parseDouble(text);

        } catch (NumberFormatException e) {

            showFormError(
                    "Discount must be a number between 0 and 100.");

            return;
        }


        Offer offer;

        try {

            offer = new Offer(
                    id,
                    nameField.getText(),
                    descriptionArea.getText(),
                    discount,
                    startDatePicker.getValue(),
                    endDatePicker.getValue(),
                    activeCheck.isSelected()
            );

        } catch (IllegalArgumentException e) {

            showFormError(e.getMessage());

            return;
        }


        setBusy(true);

        try {

            List<Offer> allOffers = offerDAO.getAllOffers();

            for (Offer other : allOffers) {

                if (other.getOfferId() != offer.getOfferId()
                        && other.getName().equalsIgnoreCase(offer.getName())) {

                    throw new UserMessageException(
                            "Another offer already uses this name.");
                }
            }


            if (editing) {

                offerDAO.updateOffer(offer);

            } else {

                offerDAO.addOffer(offer);
            }


            searchField.clear();

            if (editing) {
                loadOffers(offer.getOfferId(), "Offer updated.");
            } else {
                loadOffers(offer.getOfferId(), "Offer added.");
            }

        } catch (Exception e) {

            showFormError(ErrorMessages.friendly(e));

        } finally {

            setBusy(false);
        }
    }


    @FXML
    private void handleDelete() {

        Offer selected = offerTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            return;
        }


        Alert confirm = new Alert(
                Alert.AlertType.CONFIRMATION,

                "Delete offer \"" + selected.getName()
                        + "\"? This cannot be undone.\n\n"
                        + "Bookings that used this offer keep their discount amount "
                        + "but will no longer be linked to the offer.",

                ButtonType.YES,
                ButtonType.NO
        );

        confirm.setHeaderText(null);
        confirm.setTitle("Delete offer");


        Optional<ButtonType> answer = confirm.showAndWait();

        if (answer.isEmpty() || answer.get() != ButtonType.YES) {
            return;
        }


        setBusy(true);
        formMessageLabel.setText("");

        try {

            offerDAO.deleteOffer(selected.getOfferId());

            loadOffers(null, "Offer deleted.");

        } catch (Exception e) {

            showFormError(ErrorMessages.friendly(e));

        } finally {

            setBusy(false);
        }
    }


    private void loadOffers(Integer selectId, String successMessage) {

        refreshButton.setDisable(true);

        try {

            offers.setAll(offerDAO.getAllOffers());

            updateCount();


            if (selectId != null) {

                for (Offer offer : offerTable.getItems()) {

                    if (offer.getOfferId() == selectId) {

                        offerTable.getSelectionModel().select(offer);

                        offerTable.scrollTo(offer);

                        break;
                    }
                }

            } else {

                showOfferInForm(null);
            }


            if (successMessage != null) {
                showMessage(successMessage, false);
            }

        } catch (Exception e) {

            showMessage(
                    "The offer list could not be loaded. "
                            + "Please check the database connection and press Refresh.",
                    true
            );

        } finally {

            refreshButton.setDisable(false);
        }
    }


    private void showOfferInForm(Offer offer) {

        formMessageLabel.setText("");

        if (offer == null) {

            formTitleLabel.setText("New offer");

            saveButton.setText("Add Offer");

            deleteButton.setDisable(true);

            nameField.clear();

            descriptionArea.clear();

            discountField.clear();

            startDatePicker.setValue(null);

            endDatePicker.setValue(null);

            activeCheck.setSelected(true);

        } else {

            formTitleLabel.setText("Edit offer");

            saveButton.setText("Save Changes");

            deleteButton.setDisable(false);

            nameField.setText(offer.getName());

            descriptionArea.setText(offer.getDescription());

            discountField.setText(
                    formatDiscount(offer.getDiscountPercentage()));

            startDatePicker.setValue(offer.getStartDate());

            endDatePicker.setValue(offer.getEndDate());

            activeCheck.setSelected(offer.isActive());
        }
    }


    private static String statusOf(Offer offer) {

        LocalDate today = LocalDate.now();

        if (!offer.isActive()) {
            return "Disabled";
        }

        if (today.isBefore(offer.getStartDate())) {
            return "Scheduled";
        }

        if (today.isAfter(offer.getEndDate())) {
            return "Expired";
        }

        return "Active now";
    }


    private static String formatDiscount(double value) {

        if (value == Math.rint(value)) {
            return String.valueOf((long) value);
        } else {
            return String.valueOf(value);
        }
    }


    private void applyFilter(final String text) {

        filteredOffers.setPredicate(new Predicate<Offer>() {

            @Override
            public boolean test(Offer offer) {

                String query = "";

                if (text != null) {
                    query = text.trim().toLowerCase(Locale.ROOT);
                }

                return query.isEmpty()
                        || String.valueOf(offer.getOfferId()).equals(query)
                        || offer.getName().toLowerCase(Locale.ROOT)
                        .contains(query)
                        || offer.getDescription().toLowerCase(Locale.ROOT)
                        .contains(query)
                        || statusOf(offer).toLowerCase(Locale.ROOT)
                        .contains(query);
            }
        });
    }


    private void updateCount() {

        int shown = filteredOffers.size();

        int total = offers.size();

        if (shown == total) {

            countLabel.setText(total + " offers");

        } else {

            countLabel.setText(shown + " of " + total + " offers");
        }
    }


    private void setBusy(boolean busy) {

        saveButton.setDisable(busy);

        newButton.setDisable(busy);

        deleteButton.setDisable(
                busy || offerTable.getSelectionModel().getSelectedItem() == null
        );
    }


    private void showFormError(String text) {

        formMessageLabel.setText(text);
    }


    private void showMessage(String text, boolean error) {

        messageLabel.getStyleClass().removeAll(
                "error-label",
                "success-label"
        );

        if (error) {

            messageLabel.getStyleClass().add("error-label");

        } else {

            messageLabel.getStyleClass().add("success-label");
        }

        messageLabel.setText(text);
    }


    private static void bindVisibleWhenNotEmpty(Label label) {

        label.managedProperty().bind(
                label.textProperty().isNotEmpty());

        label.visibleProperty().bind(
                label.textProperty().isNotEmpty());
    }
}
