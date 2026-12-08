package com.lokanda.hotel.gui.controller;

import com.lokanda.hotel.DAO.FeedbackDAO;
import com.lokanda.hotel.console.model.BookingSummary;
import com.lokanda.hotel.console.service.ConsoleBookingRepository;
import com.lokanda.hotel.gui.ErrorMessages;
import com.lokanda.hotel.gui.UserMessageException;
import com.lokanda.hotel.model.feedback.Feedback;
import com.lokanda.hotel.model.feedback.FeedbackRecord;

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
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Controller of FeedbackView.fxml: list, search, add, edit and delete guest
 * feedback.
 *
 * Reuses FeedbackDAO (existing methods + getAllFeedbackRecords) and the
 * Feedback model for validation. The rules are the ones of the console
 * FeedbackScreen: feedback is allowed only for COMPLETED bookings and a
 * booking can have only one feedback.
 */
public class FeedbackController {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final FeedbackDAO feedbackDAO = new FeedbackDAO();
    private final ConsoleBookingRepository bookingRepository =
            new ConsoleBookingRepository();

    private final ObservableList<FeedbackRecord> feedbacks =
            FXCollections.observableArrayList();

    private final ObservableList<BookingSummary> allBookings =
            FXCollections.observableArrayList();

    private final ObservableList<BookingSummary> bookingChoices =
            FXCollections.observableArrayList();

    private FilteredList<FeedbackRecord> filteredFeedbacks;

    @FXML
    private TableView<FeedbackRecord> feedbackTable;

    @FXML
    private TableColumn<FeedbackRecord, Integer> idColumn;

    @FXML
    private TableColumn<FeedbackRecord, Integer> bookingColumn;

    @FXML
    private TableColumn<FeedbackRecord, String> guestColumn;

    @FXML
    private TableColumn<FeedbackRecord, Integer> ratingColumn;

    @FXML
    private TableColumn<FeedbackRecord, String> commentColumn;

    @FXML
    private TableColumn<FeedbackRecord, LocalDateTime> dateColumn;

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
    private Label detailsLabel;

    @FXML
    private ComboBox<BookingSummary> bookingCombo;

    @FXML
    private ComboBox<Integer> ratingCombo;

    @FXML
    private TextArea commentArea;

    @FXML
    private Label formMessageLabel;

    @FXML
    private Button saveButton;

    @FXML
    private Button newButton;

    @FXML
    private Button deleteButton;

    private record LoadResult(List<FeedbackRecord> feedbacks,
                              List<BookingSummary> bookings) {
    }

    @FXML
    public void initialize() {
        idColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().feedback().getFeedbackId()));
        bookingColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().bookingId()));
        guestColumn.setCellValueFactory(c ->
                new ReadOnlyStringWrapper(c.getValue().guestName()));
        ratingColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().feedback().getRating()));
        commentColumn.setCellValueFactory(c ->
                new ReadOnlyStringWrapper(c.getValue().feedback().getComment()));
        dateColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().feedback().getCreatedAt()));

        ratingColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(Integer item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item + " / 5");
            }
        });
        dateColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(LocalDateTime item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.format(DATE_FORMAT));
            }
        });

        ratingCombo.setItems(FXCollections.observableArrayList(1, 2, 3, 4, 5));

        bookingCombo.setItems(bookingChoices);
        bookingCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(BookingSummary booking) {
                return booking == null ? ""
                        : "#" + booking.bookingId() + " - " + booking.guestName()
                        + " (" + booking.checkIn() + " to " + booking.checkOut() + ")";
            }

            @Override
            public BookingSummary fromString(String text) {
                return null;
            }
        });

        commentArea.setWrapText(true);

        filteredFeedbacks = new FilteredList<>(feedbacks, f -> true);
        SortedList<FeedbackRecord> sortedFeedbacks = new SortedList<>(filteredFeedbacks);
        sortedFeedbacks.comparatorProperty().bind(feedbackTable.comparatorProperty());
        feedbackTable.setItems(sortedFeedbacks);
        feedbackTable.setPlaceholder(new Label("No feedback to show."));

        bindVisibleWhenNotEmpty(messageLabel);
        bindVisibleWhenNotEmpty(formMessageLabel);
        bindVisibleWhenNotEmpty(detailsLabel);
        messageLabel.setText("");
        formMessageLabel.setText("");

        searchField.textProperty().addListener((obs, oldText, newText) -> {
            applyFilter(newText);
            updateCount();
        });

        feedbackTable.getSelectionModel().selectedItemProperty().addListener(
                (obs, oldRecord, newRecord) -> showFeedbackInForm(newRecord));

        showFeedbackInForm(null);
        loadFeedback(null, null);
    }

    // ------------------------------------------------------------- handlers

    @FXML
    private void handleRefresh() {
        FeedbackRecord selected = feedbackTable.getSelectionModel().getSelectedItem();
        loadFeedback(selected == null ? null : selected.feedback().getFeedbackId(), null);
    }

    @FXML
    private void handleNew() {
        feedbackTable.getSelectionModel().clearSelection();
        showFeedbackInForm(null);
    }

    @FXML
    private void handleSave() {
        formMessageLabel.setText("");

        FeedbackRecord selected = feedbackTable.getSelectionModel().getSelectedItem();
        boolean editing = selected != null;

        BookingSummary chosenBooking = bookingCombo.getValue();
        if (!editing && chosenBooking == null) {
            showFormError("Please choose a completed booking.");
            return;
        }

        Integer rating = ratingCombo.getValue();
        if (rating == null) {
            showFormError("Please choose a rating from 1 to 5.");
            return;
        }

        // Validation of rating and comment comes from the Feedback model.
        Feedback feedback;
        try {
            feedback = new Feedback(rating, commentArea.getText());
            if (editing) {
                feedback.setFeedbackId(selected.feedback().getFeedbackId());
                feedback.setCreatedAt(selected.feedback().getCreatedAt());
            }
        } catch (IllegalArgumentException e) {
            showFormError(e.getMessage());
            return;
        }

        final Feedback toSave = feedback;
        final int bookingId = editing ? selected.bookingId() : chosenBooking.bookingId();

        setBusy(true);

        Task<Integer> task = new Task<>() {
            @Override
            protected Integer call() throws Exception {
                if (editing) {
                    if (!feedbackDAO.updateFeedback(toSave)) {
                        throw new UserMessageException(
                                "This feedback no longer exists. Please refresh the list.");
                    }
                    return toSave.getFeedbackId();
                }

                // Fresh data: another receptionist may have changed it.
                BookingSummary booking = bookingRepository.findSummaryById(bookingId);
                if (booking == null) {
                    throw new UserMessageException(
                            "This booking no longer exists. Please refresh the list.");
                }
                if (!"COMPLETED".equals(booking.status())) {
                    throw new UserMessageException(
                            "Feedback is allowed only for completed bookings.");
                }
                if (feedbackDAO.getFeedbackByBookingId(bookingId) != null) {
                    throw new UserMessageException(
                            "This booking already has feedback.");
                }
                if (!feedbackDAO.addFeedback(bookingId, toSave)) {
                    throw new UserMessageException("The feedback could not be added.");
                }
                return toSave.getFeedbackId();
            }
        };

        task.setOnSucceeded(event -> {
            setBusy(false);
            searchField.clear();
            loadFeedback(task.getValue(),
                    editing ? "Feedback updated." : "Feedback added.");
        });

        task.setOnFailed(event -> {
            setBusy(false);
            showFormError(ErrorMessages.friendly(task.getException()));
        });

        start(task, "feedback-save");
    }

    @FXML
    private void handleDelete() {
        FeedbackRecord selected = feedbackTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete the feedback of " + selected.guestName() + " for booking #"
                        + selected.bookingId() + "? This cannot be undone.",
                ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText(null);
        confirm.setTitle("Delete feedback");

        Optional<ButtonType> answer = confirm.showAndWait();

        if (answer.isEmpty() || answer.get() != ButtonType.YES) {
            return;
        }

        setBusy(true);
        formMessageLabel.setText("");

        int feedbackId = selected.feedback().getFeedbackId();

        Task<Boolean> task = new Task<>() {
            @Override
            protected Boolean call() throws Exception {
                return feedbackDAO.deleteFeedback(feedbackId);
            }
        };

        task.setOnSucceeded(event -> {
            setBusy(false);
            loadFeedback(null, Boolean.TRUE.equals(task.getValue())
                    ? "Feedback deleted." : "This feedback no longer exists.");
        });

        task.setOnFailed(event -> {
            setBusy(false);
            showFormError(ErrorMessages.friendly(task.getException()));
        });

        start(task, "feedback-delete");
    }

    // -------------------------------------------------------------- helpers

    /** Reloads the table; afterwards selects selectId (if any) and shows successMessage. */
    private void loadFeedback(Integer selectId, String successMessage) {
        refreshButton.setDisable(true);

        Task<LoadResult> task = new Task<>() {
            @Override
            protected LoadResult call() throws Exception {
                return new LoadResult(feedbackDAO.getAllFeedbackRecords(),
                        bookingRepository.findAllSummaries());
            }
        };

        task.setOnSucceeded(event -> {
            refreshButton.setDisable(false);

            LoadResult result = task.getValue();
            allBookings.setAll(result.bookings());
            feedbacks.setAll(result.feedbacks());
            updateCount();

            boolean found = false;

            if (selectId != null) {
                for (FeedbackRecord record : feedbackTable.getItems()) {
                    if (record.feedback().getFeedbackId() == selectId) {
                        feedbackTable.getSelectionModel().select(record);
                        feedbackTable.scrollTo(record);
                        found = true;
                        break;
                    }
                }
            }

            if (!found) {
                showFeedbackInForm(null);
            }

            if (successMessage != null) {
                showMessage(successMessage, false);
            }
        });

        task.setOnFailed(event -> {
            refreshButton.setDisable(false);
            showMessage("The feedback list could not be loaded. "
                    + "Please check the database connection and press Refresh.", true);
        });

        start(task, "feedback-load");
    }

    private void showFeedbackInForm(FeedbackRecord record) {
        formMessageLabel.setText("");

        if (record == null) {
            formTitleLabel.setText("New feedback");
            saveButton.setText("Add Feedback");
            deleteButton.setDisable(true);

            // Only completed bookings without feedback can receive feedback.
            Set<Integer> withFeedback = new HashSet<>();
            for (FeedbackRecord existing : feedbacks) {
                withFeedback.add(existing.bookingId());
            }
            bookingChoices.setAll(allBookings.stream()
                    .filter(b -> "COMPLETED".equals(b.status())
                            && !withFeedback.contains(b.bookingId()))
                    .toList());
            bookingCombo.setValue(null);
            bookingCombo.setDisable(false);

            detailsLabel.setText("");
            ratingCombo.setValue(null);
            commentArea.clear();
        } else {
            Feedback feedback = record.feedback();

            formTitleLabel.setText("Edit feedback");
            saveButton.setText("Save Changes");
            deleteButton.setDisable(false);

            // The booking of an existing feedback cannot be changed (the DAO has
            // no such operation), so it is shown but locked.
            bookingChoices.setAll(allBookings);
            bookingCombo.setValue(findBooking(record.bookingId()));
            bookingCombo.setDisable(true);

            detailsLabel.setText("Feedback #" + feedback.getFeedbackId()
                    + " - " + record.guestName()
                    + " - written " + feedback.getCreatedAt().format(DATE_FORMAT));
            ratingCombo.setValue(feedback.getRating());
            commentArea.setText(feedback.getComment());
        }
    }

    private BookingSummary findBooking(int bookingId) {
        for (BookingSummary booking : allBookings) {
            if (booking.bookingId() == bookingId) {
                return booking;
            }
        }
        return null;
    }

    private void applyFilter(String text) {
        String query = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);

        filteredFeedbacks.setPredicate(record -> {
            Feedback feedback = record.feedback();

            return query.isEmpty()
                    || String.valueOf(feedback.getFeedbackId()).equals(query)
                    || String.valueOf(record.bookingId()).equals(query)
                    || String.valueOf(feedback.getRating()).equals(query)
                    || contains(record.guestName(), query)
                    || contains(feedback.getComment(), query)
                    || contains(feedback.getCreatedAt().format(DATE_FORMAT), query);
        });
    }

    private static boolean contains(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }

    private void updateCount() {
        int shown = filteredFeedbacks.size();
        int total = feedbacks.size();
        countLabel.setText(shown == total
                ? total + " feedback entries"
                : shown + " of " + total + " feedback entries");
    }

    private void setBusy(boolean busy) {
        saveButton.setDisable(busy);
        newButton.setDisable(busy);
        deleteButton.setDisable(busy
                || feedbackTable.getSelectionModel().getSelectedItem() == null);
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
