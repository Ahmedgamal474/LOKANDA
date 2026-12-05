package com.lokanda.hotel.gui.controller;

import com.lokanda.hotel.DAO.GuestDAO;
import com.lokanda.hotel.gui.ErrorMessages;
import com.lokanda.hotel.gui.UserMessageException;
import com.lokanda.hotel.model.person.Guest;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Controller of GuestsView.fxml: list, search, add, edit and delete guests.
 * All database work is done by the existing GuestDAO (no new SQL).
 * Field validation is done by the existing Guest/Person model classes.
 */
public class GuestsController {

    private final GuestDAO guestDAO = new GuestDAO();

    private final ObservableList<Guest> guests = FXCollections.observableArrayList();
    private FilteredList<Guest> filteredGuests;

    @FXML
    private TableView<Guest> guestTable;
    @FXML
    private TableColumn<Guest, Integer> idColumn;
    @FXML
    private TableColumn<Guest, String> firstNameColumn;
    @FXML
    private TableColumn<Guest, String> lastNameColumn;
    @FXML
    private TableColumn<Guest, String> emailColumn;
    @FXML
    private TableColumn<Guest, String> phoneColumn;
    @FXML
    private TableColumn<Guest, String> nationalIdColumn;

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
    private TextField firstNameField;
    @FXML
    private TextField lastNameField;
    @FXML
    private TextField emailField;
    @FXML
    private TextField phoneField;
    @FXML
    private TextField nationalIdField;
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
        idColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getPersonId()));
        firstNameColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getFirstName()));
        lastNameColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getLastName()));
        emailColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getEmail()));
        phoneColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getPhone()));
        nationalIdColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getNationalId()));

        filteredGuests = new FilteredList<>(guests, g -> true);
        SortedList<Guest> sortedGuests = new SortedList<>(filteredGuests);
        sortedGuests.comparatorProperty().bind(guestTable.comparatorProperty());
        guestTable.setItems(sortedGuests);
        guestTable.setPlaceholder(new Label("No guests to show."));

        bindVisibleWhenNotEmpty(messageLabel);
        bindVisibleWhenNotEmpty(formMessageLabel);
        messageLabel.setText("");
        formMessageLabel.setText("");

        searchField.textProperty().addListener((obs, oldText, newText) -> {
            applyFilter(newText);
            updateCount();
        });

        guestTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, oldGuest, newGuest) -> showGuestInForm(newGuest));

        showGuestInForm(null);
        loadGuests(null, null);
    }

    // ---------------------------------------------------------------- events

    @FXML
    private void handleRefresh() {
        Guest selected = guestTable.getSelectionModel().getSelectedItem();
        loadGuests(selected == null ? null : selected.getPersonId(), null);
    }

    @FXML
    private void handleNew() {
        guestTable.getSelectionModel().clearSelection();
        showGuestInForm(null);
        firstNameField.requestFocus();
    }

    @FXML
    private void handleSave() {
        formMessageLabel.setText("");
        messageLabel.setText("");

        Guest selected = guestTable.getSelectionModel().getSelectedItem();
        boolean editing = selected != null;
        int id = editing ? selected.getPersonId() : 0;

        // The existing model classes validate every field.
        Guest guest;
        try {
            guest = new Guest(id,
                    firstNameField.getText(),
                    lastNameField.getText(),
                    emailField.getText(),
                    phoneField.getText(),
                    nationalIdField.getText());
        } catch (IllegalArgumentException e) {
            showFormError(e.getMessage());
            return;
        }

        setBusy(true);

        Task<Guest> task = new Task<>() {
            @Override
            protected Guest call() throws Exception {
                List<Guest> all = guestDAO.getAllGuests();

                for (Guest other : all) {
                    if (other.getPersonId() == guest.getPersonId()) {
                        continue;
                    }
                    if (other.getEmail().equalsIgnoreCase(guest.getEmail())) {
                        throw new UserMessageException("Another guest already uses this email.");
                    }
                    if (other.getNationalId().equals(guest.getNationalId())) {
                        throw new UserMessageException("Another guest already has this national ID.");
                    }
                }

                if (editing) {
                    if (!guestDAO.updateGuest(guest)) {
                        throw new UserMessageException(
                                "This guest no longer exists. Please refresh the list.");
                    }
                } else {
                    guestDAO.addGuest(guest);
                }

                return guest;
            }
        };

        task.setOnSucceeded(event -> {
            setBusy(false);
            Guest saved = task.getValue();
            searchField.clear();
            loadGuests(saved.getPersonId(), editing
                    ? "Guest updated." : "Guest added.");
        });

        task.setOnFailed(event -> {
            setBusy(false);
            showFormError(ErrorMessages.friendly(task.getException()));
        });

        start(task, "guest-save");
    }

    @FXML
    private void handleDelete() {
        Guest selected = guestTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete guest " + selected.getFullName() + "? This cannot be undone.",
                ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText(null);
        confirm.setTitle("Delete guest");

        Optional<ButtonType> answer = confirm.showAndWait();

        if (answer.isEmpty() || answer.get() != ButtonType.YES) {
            return;
        }

        setBusy(true);
        formMessageLabel.setText("");

        Task<Boolean> task = new Task<>() {
            @Override
            protected Boolean call() throws Exception {
                return guestDAO.deleteGuest(selected.getPersonId());
            }
        };

        task.setOnSucceeded(event -> {
            setBusy(false);
            loadGuests(null, Boolean.TRUE.equals(task.getValue())
                    ? "Guest deleted." : "This guest no longer exists.");
        });

        task.setOnFailed(event -> {
            setBusy(false);
            showFormError(ErrorMessages.friendly(task.getException()));
        });

        start(task, "guest-delete");
    }

    // --------------------------------------------------------------- helpers

    /** Reloads the table; afterwards selects selectId (if any) and shows successMessage (if any). */
    private void loadGuests(Integer selectId, String successMessage) {
        refreshButton.setDisable(true);

        Task<List<Guest>> task = new Task<>() {
            @Override
            protected List<Guest> call() throws Exception {
                return guestDAO.getAllGuests();
            }
        };

        task.setOnSucceeded(event -> {
            refreshButton.setDisable(false);
            guests.setAll(task.getValue());
            updateCount();

            if (selectId != null) {
                for (Guest guest : guestTable.getItems()) {
                    if (guest.getPersonId() == selectId) {
                        guestTable.getSelectionModel().select(guest);
                        guestTable.scrollTo(guest);
                        break;
                    }
                }
            } else {
                showGuestInForm(null);
            }

            if (successMessage != null) {
                showMessage(successMessage, false);
            }
        });

        task.setOnFailed(event -> {
            refreshButton.setDisable(false);
            showMessage("The guest list could not be loaded. "
                    + "Please check the database connection and press Refresh.", true);
        });

        start(task, "guest-load");
    }

    private void showGuestInForm(Guest guest) {
        formMessageLabel.setText("");

        if (guest == null) {
            formTitleLabel.setText("New guest");
            saveButton.setText("Add Guest");
            deleteButton.setDisable(true);
            firstNameField.clear();
            lastNameField.clear();
            emailField.clear();
            phoneField.clear();
            nationalIdField.clear();
        } else {
            formTitleLabel.setText("Edit guest");
            saveButton.setText("Save Changes");
            deleteButton.setDisable(false);
            firstNameField.setText(guest.getFirstName());
            lastNameField.setText(guest.getLastName());
            emailField.setText(guest.getEmail());
            phoneField.setText(guest.getPhone());
            nationalIdField.setText(guest.getNationalId());
        }
    }

    private void applyFilter(String text) {
        String query = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);

        filteredGuests.setPredicate(guest -> query.isEmpty()
                || String.valueOf(guest.getPersonId()).equals(query)
                || contains(guest.getFullName(), query)
                || contains(guest.getEmail(), query)
                || contains(guest.getPhone(), query)
                || contains(guest.getNationalId(), query));
    }

    private static boolean contains(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }

    private void updateCount() {
        int shown = filteredGuests.size();
        int total = guests.size();
        countLabel.setText(shown == total
                ? total + " guests"
                : shown + " of " + total + " guests");
    }

    private void setBusy(boolean busy) {
        saveButton.setDisable(busy);
        newButton.setDisable(busy);
        deleteButton.setDisable(busy
                || guestTable.getSelectionModel().getSelectedItem() == null);
    }

    private void showFormError(String text) {
        formMessageLabel.setText(text);
    }

    private void showMessage(String text, boolean error) {
        messageLabel.getStyleClass().removeAll("error-label", "success-label");
        messageLabel.getStyleClass().add(error ? "error-label" : "success-label");
        messageLabel.setText(text);
    }

    private static void bindVisibleWhenNotEmpty(Label label) {
        label.managedProperty().bind(label.textProperty().isNotEmpty());
        label.visibleProperty().bind(label.textProperty().isNotEmpty());
    }

    private static void start(Task<?> task, String name) {
        Thread thread = new Thread(task, name);
        thread.setDaemon(true);
        thread.start();
    }
}
