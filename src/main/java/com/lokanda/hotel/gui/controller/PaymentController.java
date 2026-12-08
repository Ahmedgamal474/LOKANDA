package com.lokanda.hotel.gui.controller;

import com.lokanda.hotel.DAO.PaymentDAO;
import com.lokanda.hotel.console.model.BookingSummary;
import com.lokanda.hotel.console.service.ConsoleBookingRepository;
import com.lokanda.hotel.gui.ErrorMessages;
import com.lokanda.hotel.gui.UserMessageException;
import com.lokanda.hotel.model.payment.Payment;
import com.lokanda.hotel.model.payment.PaymentMethod;
import com.lokanda.hotel.model.payment.PaymentRecord;
import com.lokanda.hotel.model.payment.PaymentStatus;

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
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Controller of PaymentsView.fxml: list, search, add, edit, change the status
 * of and delete payments.
 *
 * Reuses PaymentDAO (existing methods + getAllPaymentRecords) and
 * ConsoleBookingRepository.findSummaryById/findAllSummaries for booking totals
 * (BookingDAO.getAllBookings is not used, see HANDOFF.md). The rules are the
 * ones of the console PaymentScreen: no payment for a cancelled booking and a
 * completed payment may not exceed the remaining balance.
 */
public class PaymentController {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final PaymentDAO paymentDAO = new PaymentDAO();
    private final ConsoleBookingRepository bookingRepository =
            new ConsoleBookingRepository();

    private final ObservableList<PaymentRecord> payments =
            FXCollections.observableArrayList();

    /** All bookings (for the balance line and for editing existing payments). */
    private final ObservableList<BookingSummary> allBookings =
            FXCollections.observableArrayList();

    /** The bookings offered in the booking drop-down. */
    private final ObservableList<BookingSummary> bookingChoices =
            FXCollections.observableArrayList();

    private FilteredList<PaymentRecord> filteredPayments;

    @FXML
    private TableView<PaymentRecord> paymentTable;

    @FXML
    private TableColumn<PaymentRecord, Integer> idColumn;

    @FXML
    private TableColumn<PaymentRecord, Integer> bookingColumn;

    @FXML
    private TableColumn<PaymentRecord, String> guestColumn;

    @FXML
    private TableColumn<PaymentRecord, BigDecimal> amountColumn;

    @FXML
    private TableColumn<PaymentRecord, String> methodColumn;

    @FXML
    private TableColumn<PaymentRecord, String> statusColumn;

    @FXML
    private TableColumn<PaymentRecord, LocalDateTime> dateColumn;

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
    private Label balanceLabel;

    @FXML
    private TextField amountField;

    @FXML
    private ComboBox<PaymentMethod> methodCombo;

    @FXML
    private ComboBox<PaymentStatus> statusCombo;

    @FXML
    private Label formMessageLabel;

    @FXML
    private Button saveButton;

    @FXML
    private Button newButton;

    @FXML
    private Button deleteButton;

    private record LoadResult(List<PaymentRecord> payments,
                              List<BookingSummary> bookings) {
    }

    @FXML
    public void initialize() {
        idColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().payment().getPaymentId()));
        bookingColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().bookingId()));
        guestColumn.setCellValueFactory(c ->
                new ReadOnlyStringWrapper(c.getValue().guestName()));
        amountColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().payment().getAmount()));
        methodColumn.setCellValueFactory(c ->
                new ReadOnlyStringWrapper(label(c.getValue().payment().getMethod())));
        statusColumn.setCellValueFactory(c ->
                new ReadOnlyStringWrapper(label(c.getValue().payment().getStatus())));
        dateColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().payment().getPaymentDate()));

        // Sortable numeric / date columns, formatted for display.
        amountColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : money(item));
            }
        });
        dateColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(LocalDateTime item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.format(DATE_FORMAT));
            }
        });

        methodCombo.setItems(FXCollections.observableArrayList(PaymentMethod.values()));
        methodCombo.setConverter(enumConverter());
        statusCombo.setItems(FXCollections.observableArrayList(PaymentStatus.values()));
        statusCombo.setConverter(enumConverter());

        bookingCombo.setItems(bookingChoices);
        bookingCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(BookingSummary booking) {
                return booking == null ? ""
                        : "#" + booking.bookingId() + " - " + booking.guestName()
                        + " (" + booking.status() + ")";
            }

            @Override
            public BookingSummary fromString(String text) {
                return null;
            }
        });
        bookingCombo.valueProperty().addListener(
                (obs, oldBooking, newBooking) -> updateBalanceLabel(newBooking));

        filteredPayments = new FilteredList<>(payments, p -> true);
        SortedList<PaymentRecord> sortedPayments = new SortedList<>(filteredPayments);
        sortedPayments.comparatorProperty().bind(paymentTable.comparatorProperty());
        paymentTable.setItems(sortedPayments);
        paymentTable.setPlaceholder(new Label("No payments to show."));

        bindVisibleWhenNotEmpty(messageLabel);
        bindVisibleWhenNotEmpty(formMessageLabel);
        bindVisibleWhenNotEmpty(balanceLabel);
        bindVisibleWhenNotEmpty(detailsLabel);
        messageLabel.setText("");
        formMessageLabel.setText("");

        searchField.textProperty().addListener((obs, oldText, newText) -> {
            applyFilter(newText);
            updateCount();
        });

        paymentTable.getSelectionModel().selectedItemProperty().addListener(
                (obs, oldRecord, newRecord) -> showPaymentInForm(newRecord));

        showPaymentInForm(null);
        loadPayments(null, null);
    }

    // ------------------------------------------------------------- handlers

    @FXML
    private void handleRefresh() {
        PaymentRecord selected = paymentTable.getSelectionModel().getSelectedItem();
        loadPayments(selected == null ? null : selected.payment().getPaymentId(), null);
    }

    @FXML
    private void handleNew() {
        paymentTable.getSelectionModel().clearSelection();
        showPaymentInForm(null);
    }

    @FXML
    private void handleSave() {
        formMessageLabel.setText("");

        PaymentRecord selected = paymentTable.getSelectionModel().getSelectedItem();
        boolean editing = selected != null;

        BookingSummary chosenBooking = bookingCombo.getValue();
        if (!editing && chosenBooking == null) {
            showFormError("Please choose a booking.");
            return;
        }

        BigDecimal amount;
        try {
            amount = new BigDecimal(amountField.getText() == null
                    ? "" : amountField.getText().trim());
        } catch (NumberFormatException e) {
            showFormError("Enter a valid amount, for example 250.00.");
            return;
        }
        if (amount.stripTrailingZeros().scale() > 2) {
            showFormError("The amount can have at most 2 decimal places.");
            return;
        }
        if (amount.compareTo(new BigDecimal("9999999999.99")) > 0) {
            showFormError("The amount is too large.");
            return;
        }

        PaymentMethod method = methodCombo.getValue();
        PaymentStatus status = statusCombo.getValue();
        if (method == null) {
            showFormError("Please choose a payment method.");
            return;
        }
        if (status == null) {
            showFormError("Please choose a payment status.");
            return;
        }

        // Validation of amount / method / status comes from the Payment model.
        Payment payment;
        try {
            payment = new Payment(amount.setScale(2, RoundingMode.HALF_UP), method);
            payment.setStatus(status);
            if (editing) {
                payment.setPaymentId(selected.payment().getPaymentId());
                payment.setPaymentDate(selected.payment().getPaymentDate());
            }
        } catch (IllegalArgumentException e) {
            showFormError(e.getMessage());
            return;
        }

        final Payment toSave = payment;
        final Payment original = editing ? selected.payment() : null;
        final int bookingId = editing ? selected.bookingId() : chosenBooking.bookingId();

        setBusy(true);

        Task<Integer> task = new Task<>() {
            @Override
            protected Integer call() throws Exception {
                // Fresh data: another receptionist may have changed it.
                BookingSummary booking = bookingRepository.findSummaryById(bookingId);
                if (booking == null) {
                    throw new UserMessageException(
                            "This booking no longer exists. Please refresh the list.");
                }
                if (!editing && "CANCELLED".equals(booking.status())) {
                    throw new UserMessageException(
                            "Cannot record a payment for a cancelled booking.");
                }

                // Same rule as the console: completed payments cannot exceed
                // the remaining balance of the booking.
                if (toSave.getStatus() == PaymentStatus.COMPLETED) {
                    BigDecimal paid = BigDecimal.ZERO;
                    for (Payment other : paymentDAO.getPaymentsByBookingId(bookingId)) {
                        boolean isThisOne = editing
                                && other.getPaymentId() == toSave.getPaymentId();
                        if (other.getStatus() == PaymentStatus.COMPLETED && !isThisOne) {
                            paid = paid.add(other.getAmount());
                        }
                    }
                    BigDecimal remaining = booking.finalTotal().subtract(paid);

                    if (remaining.signum() <= 0) {
                        throw new UserMessageException(
                                "This booking is already fully paid.");
                    }
                    if (toSave.getAmount().compareTo(remaining) > 0) {
                        throw new UserMessageException(
                                "The amount exceeds the remaining balance ("
                                        + money(remaining) + ").");
                    }
                }

                if (editing) {
                    boolean onlyStatusChanged =
                            toSave.getAmount().compareTo(original.getAmount()) == 0
                                    && toSave.getMethod() == original.getMethod();

                    boolean updated = onlyStatusChanged
                            ? paymentDAO.updatePaymentStatus(
                            toSave.getPaymentId(), toSave.getStatus())
                            : paymentDAO.updatePayment(toSave);

                    if (!updated) {
                        throw new UserMessageException(
                                "This payment no longer exists. Please refresh the list.");
                    }
                    return toSave.getPaymentId();
                }

                if (!paymentDAO.addPayment(bookingId, toSave)) {
                    throw new UserMessageException("The payment could not be added.");
                }
                return toSave.getPaymentId();
            }
        };

        task.setOnSucceeded(event -> {
            setBusy(false);
            searchField.clear();
            loadPayments(task.getValue(),
                    editing ? "Payment updated." : "Payment added.");
        });

        task.setOnFailed(event -> {
            setBusy(false);
            showFormError(ErrorMessages.friendly(task.getException()));
        });

        start(task, "payment-save");
    }

    @FXML
    private void handleDelete() {
        PaymentRecord selected = paymentTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            return;
        }

        Payment payment = selected.payment();

        String text = "Delete payment #" + payment.getPaymentId() + " ("
                + money(payment.getAmount()) + ", " + label(payment.getMethod())
                + ") of booking #" + selected.bookingId() + "? This cannot be undone.";
        if (payment.getStatus() == PaymentStatus.COMPLETED) {
            text += "\n\nThis payment counts as collected money; deleting it "
                    + "increases the remaining balance of the booking.";
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, text,
                ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText(null);
        confirm.setTitle("Delete payment");

        Optional<ButtonType> answer = confirm.showAndWait();

        if (answer.isEmpty() || answer.get() != ButtonType.YES) {
            return;
        }

        setBusy(true);
        formMessageLabel.setText("");

        Task<Boolean> task = new Task<>() {
            @Override
            protected Boolean call() throws Exception {
                return paymentDAO.deletePayment(payment.getPaymentId());
            }
        };

        task.setOnSucceeded(event -> {
            setBusy(false);
            loadPayments(null, Boolean.TRUE.equals(task.getValue())
                    ? "Payment deleted." : "This payment no longer exists.");
        });

        task.setOnFailed(event -> {
            setBusy(false);
            showFormError(ErrorMessages.friendly(task.getException()));
        });

        start(task, "payment-delete");
    }

    // -------------------------------------------------------------- helpers

    /** Reloads the table; afterwards selects selectId (if any) and shows successMessage. */
    private void loadPayments(Integer selectId, String successMessage) {
        refreshButton.setDisable(true);

        Task<LoadResult> task = new Task<>() {
            @Override
            protected LoadResult call() throws Exception {
                return new LoadResult(paymentDAO.getAllPaymentRecords(),
                        bookingRepository.findAllSummaries());
            }
        };

        task.setOnSucceeded(event -> {
            refreshButton.setDisable(false);

            LoadResult result = task.getValue();
            allBookings.setAll(result.bookings());
            payments.setAll(result.payments());
            updateCount();

            boolean found = false;

            if (selectId != null) {
                for (PaymentRecord record : paymentTable.getItems()) {
                    if (record.payment().getPaymentId() == selectId) {
                        paymentTable.getSelectionModel().select(record);
                        paymentTable.scrollTo(record);
                        found = true;
                        break;
                    }
                }
            }

            if (!found) {
                showPaymentInForm(null);
            }

            if (successMessage != null) {
                showMessage(successMessage, false);
            }
        });

        task.setOnFailed(event -> {
            refreshButton.setDisable(false);
            showMessage("The payment list could not be loaded. "
                    + "Please check the database connection and press Refresh.", true);
        });

        start(task, "payment-load");
    }

    private void showPaymentInForm(PaymentRecord record) {
        formMessageLabel.setText("");

        if (record == null) {
            formTitleLabel.setText("New payment");
            saveButton.setText("Add Payment");
            deleteButton.setDisable(true);

            // New payments: cancelled bookings cannot receive payments.
            bookingChoices.setAll(allBookings.stream()
                    .filter(b -> !"CANCELLED".equals(b.status())).toList());
            bookingCombo.setValue(null);
            bookingCombo.setDisable(false);

            detailsLabel.setText("");
            amountField.clear();
            methodCombo.setValue(null);
            statusCombo.setValue(PaymentStatus.COMPLETED);
            updateBalanceLabel(null);
        } else {
            Payment payment = record.payment();

            formTitleLabel.setText("Edit payment");
            saveButton.setText("Save Changes");
            deleteButton.setDisable(false);

            // Existing payment: the booking cannot be changed (the DAO has no
            // such operation), so it is shown but locked.
            bookingChoices.setAll(allBookings);
            BookingSummary booking = findBooking(record.bookingId());
            bookingCombo.setValue(booking);
            bookingCombo.setDisable(true);

            detailsLabel.setText("Payment #" + payment.getPaymentId()
                    + " - " + record.guestName()
                    + " - recorded " + payment.getPaymentDate().format(DATE_FORMAT));
            amountField.setText(payment.getAmount().toPlainString());
            methodCombo.setValue(payment.getMethod());
            statusCombo.setValue(payment.getStatus());
            updateBalanceLabel(booking);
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

    /** Total / paid / remaining of the chosen booking, from the loaded data. */
    private void updateBalanceLabel(BookingSummary booking) {
        if (booking == null) {
            balanceLabel.setText("");
            return;
        }

        BigDecimal paid = BigDecimal.ZERO;
        for (PaymentRecord record : payments) {
            if (record.bookingId() == booking.bookingId()
                    && record.payment().getStatus() == PaymentStatus.COMPLETED) {
                paid = paid.add(record.payment().getAmount());
            }
        }
        BigDecimal remaining = booking.finalTotal().subtract(paid).max(BigDecimal.ZERO);

        balanceLabel.setText("Booking total " + money(booking.finalTotal())
                + "  |  Paid " + money(paid)
                + "  |  Remaining " + money(remaining));
    }

    private void applyFilter(String text) {
        String query = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);

        filteredPayments.setPredicate(record -> {
            Payment payment = record.payment();

            return query.isEmpty()
                    || String.valueOf(payment.getPaymentId()).equals(query)
                    || String.valueOf(record.bookingId()).equals(query)
                    || contains(record.guestName(), query)
                    || contains(label(payment.getMethod()), query)
                    || contains(label(payment.getStatus()), query)
                    || contains(payment.getAmount().toPlainString(), query)
                    || contains(payment.getPaymentDate().format(DATE_FORMAT), query);
        });
    }

    private static boolean contains(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }

    private void updateCount() {
        int shown = filteredPayments.size();
        int total = payments.size();
        countLabel.setText(shown == total
                ? total + " payments"
                : shown + " of " + total + " payments");
    }

    private void setBusy(boolean busy) {
        saveButton.setDisable(busy);
        newButton.setDisable(busy);
        deleteButton.setDisable(busy
                || paymentTable.getSelectionModel().getSelectedItem() == null);
    }

    private void showFormError(String text) {
        formMessageLabel.setText(text);
    }

    private void showMessage(String text, boolean error) {
        messageLabel.getStyleClass().removeAll("error-label", "success-label");
        messageLabel.getStyleClass().add(error ? "error-label" : "success-label");
        messageLabel.setText(text);
    }

    private static String money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    /** CREDIT_CARD -> "Credit card". */
    private static String label(Enum<?> value) {
        String text = value.name().replace('_', ' ').toLowerCase(Locale.ROOT);
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    private static <E extends Enum<E>> StringConverter<E> enumConverter() {
        return new StringConverter<>() {
            @Override
            public String toString(E value) {
                return value == null ? "" : label(value);
            }

            @Override
            public E fromString(String text) {
                return null;
            }
        };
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
