package com.lokanda.hotel.gui.controller;

import com.lokanda.hotel.DAO.ReceptionistDAO;
import com.lokanda.hotel.gui.ErrorMessages;
import com.lokanda.hotel.gui.Session;
import com.lokanda.hotel.gui.UserMessageException;
import com.lokanda.hotel.model.person.Receptionist;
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
 * Controller of ReceptionistsView.fxml: list, search, add, edit and delete receptionists.
 * All database work is done by the existing ReceptionistDAO (no new SQL).
 * Field validation is done by the existing Receptionist/Person model classes.
 */
public class ReceptionistsController {

    private final ReceptionistDAO receptionistDAO = new ReceptionistDAO();

    private final ObservableList<Receptionist> receptionists = FXCollections.observableArrayList();
    private FilteredList<Receptionist> filteredReceptionists;

    @FXML
    private TableView<Receptionist> receptionistTable;
    @FXML
    private TableColumn<Receptionist, Integer> idColumn;
    @FXML
    private TableColumn<Receptionist, String> firstNameColumn;
    @FXML
    private TableColumn<Receptionist, String> lastNameColumn;
    @FXML
    private TableColumn<Receptionist, String> emailColumn;
    @FXML
    private TableColumn<Receptionist, String> phoneColumn;
    @FXML
    private TableColumn<Receptionist, String> employeeIdColumn;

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
    private TextField employeeIdField;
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
        employeeIdColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getEmployeeId()));

        filteredReceptionists = new FilteredList<>(receptionists, g -> true);
        SortedList<Receptionist> sortedReceptionists = new SortedList<>(filteredReceptionists);
        sortedReceptionists.comparatorProperty().bind(receptionistTable.comparatorProperty());
        receptionistTable.setItems(sortedReceptionists);
        receptionistTable.setPlaceholder(new Label("No receptionists to show."));

        bindVisibleWhenNotEmpty(messageLabel);
        bindVisibleWhenNotEmpty(formMessageLabel);
        messageLabel.setText("");
        formMessageLabel.setText("");

        searchField.textProperty().addListener((obs, oldText, newText) -> {
            applyFilter(newText);
            updateCount();
        });

        receptionistTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, oldReceptionist, newReceptionist) -> showReceptionistInForm(newReceptionist));

        showReceptionistInForm(null);
        loadReceptionists(null, null);
    }

    // ---------------------------------------------------------------- events

    @FXML
    private void handleRefresh() {
        Receptionist selected = receptionistTable.getSelectionModel().getSelectedItem();
        loadReceptionists(selected == null ? null : selected.getPersonId(), null);
    }

    @FXML
    private void handleNew() {
        receptionistTable.getSelectionModel().clearSelection();
        showReceptionistInForm(null);
        firstNameField.requestFocus();
    }

    @FXML
    private void handleSave() {
        formMessageLabel.setText("");
        messageLabel.setText("");

        Receptionist selected = receptionistTable.getSelectionModel().getSelectedItem();
        boolean editing = selected != null;
        int id = editing ? selected.getPersonId() : 0;

        // The existing model classes validate every field.
        Receptionist receptionist;
        try {
            receptionist = new Receptionist(id,
                    firstNameField.getText(),
                    lastNameField.getText(),
                    emailField.getText(),
                    phoneField.getText(),
                    employeeIdField.getText());
        } catch (IllegalArgumentException e) {
            showFormError(e.getMessage());
            return;
        }

        setBusy(true);

        Task<Receptionist> task = new Task<>() {
            @Override
            protected Receptionist call() throws Exception {
                List<Receptionist> all = receptionistDAO.getAllReceptionists();

                for (Receptionist other : all) {
                    if (other.getPersonId() == receptionist.getPersonId()) {
                        continue;
                    }
                    if (other.getEmail().equalsIgnoreCase(receptionist.getEmail())) {
                        throw new UserMessageException("Another receptionist already uses this email.");
                    }
                    if (other.getEmployeeId().equalsIgnoreCase(receptionist.getEmployeeId())) {
                        throw new UserMessageException("Another receptionist already has this employee ID.");
                    }
                }

                if (editing) {
                    if (receptionistDAO.getReceptionistById(receptionist.getPersonId()) == null) {
                        throw new UserMessageException(
                                "This receptionist no longer exists. Please refresh the list.");
                    }
                    receptionistDAO.updateReceptionist(receptionist);
                } else {
                    receptionistDAO.addReceptionist(receptionist);
                }

                return receptionist;
            }
        };

        task.setOnSucceeded(event -> {
            setBusy(false);
            Receptionist saved = task.getValue();

            // Keep the signed-in receptionist's details current if they edited themselves.
            Receptionist current = Session.getCurrentReceptionist();
            if (editing && current != null && current.getPersonId() == saved.getPersonId()) {
                Session.setCurrentReceptionist(saved);
            }

            searchField.clear();
            loadReceptionists(saved.getPersonId(), editing
                    ? "Receptionist updated." : "Receptionist added.");
        });

        task.setOnFailed(event -> {
            setBusy(false);
            showFormError(ErrorMessages.friendly(task.getException()));
        });

        start(task, "receptionist-save");
    }

    @FXML
    private void handleDelete() {
        Receptionist selected = receptionistTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            return;
        }

        Receptionist current = Session.getCurrentReceptionist();
        if (current != null && current.getPersonId() == selected.getPersonId()) {
            showFormError("You cannot delete the account you are signed in with.");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete receptionist " + selected.getFullName() + "? This cannot be undone.",
                ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText(null);
        confirm.setTitle("Delete receptionist");

        Optional<ButtonType> answer = confirm.showAndWait();

        if (answer.isEmpty() || answer.get() != ButtonType.YES) {
            return;
        }

        setBusy(true);
        formMessageLabel.setText("");

        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
                // Always keep at least one receptionist so somebody can still sign in.
                if (receptionistDAO.getAllReceptionists().size() <= 1) {
                    throw new UserMessageException(
                            "The last receptionist cannot be deleted, otherwise nobody could sign in.");
                }
                receptionistDAO.deleteReceptionist(selected.getPersonId());
                return null;
            }
        };

        task.setOnSucceeded(event -> {
            setBusy(false);
            loadReceptionists(null, "Receptionist deleted.");
        });

        task.setOnFailed(event -> {
            setBusy(false);
            showFormError(ErrorMessages.friendly(task.getException()));
        });

        start(task, "receptionist-delete");
    }

    // --------------------------------------------------------------- helpers

    /** Reloads the table; afterwards selects selectId (if any) and shows successMessage (if any). */
    private void loadReceptionists(Integer selectId, String successMessage) {
        refreshButton.setDisable(true);

        Task<List<Receptionist>> task = new Task<>() {
            @Override
            protected List<Receptionist> call() throws Exception {
                return receptionistDAO.getAllReceptionists();
            }
        };

        task.setOnSucceeded(event -> {
            refreshButton.setDisable(false);
            receptionists.setAll(task.getValue());
            updateCount();

            if (selectId != null) {
                for (Receptionist receptionist : receptionistTable.getItems()) {
                    if (receptionist.getPersonId() == selectId) {
                        receptionistTable.getSelectionModel().select(receptionist);
                        receptionistTable.scrollTo(receptionist);
                        break;
                    }
                }
            } else {
                showReceptionistInForm(null);
            }

            if (successMessage != null) {
                showMessage(successMessage, false);
            }
        });

        task.setOnFailed(event -> {
            refreshButton.setDisable(false);
            showMessage("The receptionist list could not be loaded. "
                    + "Please check the database connection and press Refresh.", true);
        });

        start(task, "receptionist-load");
    }

    private void showReceptionistInForm(Receptionist receptionist) {
        formMessageLabel.setText("");

        if (receptionist == null) {
            formTitleLabel.setText("New receptionist");
            saveButton.setText("Add Receptionist");
            deleteButton.setDisable(true);
            firstNameField.clear();
            lastNameField.clear();
            emailField.clear();
            phoneField.clear();
            employeeIdField.clear();
        } else {
            formTitleLabel.setText("Edit receptionist");
            saveButton.setText("Save Changes");
            deleteButton.setDisable(false);
            firstNameField.setText(receptionist.getFirstName());
            lastNameField.setText(receptionist.getLastName());
            emailField.setText(receptionist.getEmail());
            phoneField.setText(receptionist.getPhone());
            employeeIdField.setText(receptionist.getEmployeeId());
        }
    }

    private void applyFilter(String text) {
        String query = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);

        filteredReceptionists.setPredicate(receptionist -> query.isEmpty()
                || String.valueOf(receptionist.getPersonId()).equals(query)
                || contains(receptionist.getFullName(), query)
                || contains(receptionist.getEmail(), query)
                || contains(receptionist.getPhone(), query)
                || contains(receptionist.getEmployeeId(), query));
    }

    private static boolean contains(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }

    private void updateCount() {
        int shown = filteredReceptionists.size();
        int total = receptionists.size();
        countLabel.setText(shown == total
                ? total + " receptionists"
                : shown + " of " + total + " receptionists");
    }

    private void setBusy(boolean busy) {
        saveButton.setDisable(busy);
        newButton.setDisable(busy);
        deleteButton.setDisable(busy
                || receptionistTable.getSelectionModel().getSelectedItem() == null);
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
