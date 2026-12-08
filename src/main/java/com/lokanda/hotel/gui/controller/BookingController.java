
package com.lokanda.hotel.gui.controller;

import com.lokanda.hotel.DAO.BookingPackageDAO;
import com.lokanda.hotel.DAO.GuestDAO;
import com.lokanda.hotel.gui.Session;
import com.lokanda.hotel.model.booking.Booking;
import com.lokanda.hotel.model.booking.BookingItem;
import com.lokanda.hotel.model.booking.BookingStatus;
import com.lokanda.hotel.model.bookingpackage.BookingPackage;
import com.lokanda.hotel.model.person.Guest;
import com.lokanda.hotel.model.person.Receptionist;
import com.lokanda.hotel.model.room.Room;
import com.lokanda.hotel.service.ReservationService;

import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.util.StringConverter;

import java.time.LocalDate;
import java.util.List;

public class BookingController {

    private ReservationService reservationService = new ReservationService();

    private GuestDAO guestDAO = new GuestDAO();
    private BookingPackageDAO packageDAO = new BookingPackageDAO();

    private ObservableList<Booking> bookings =
            FXCollections.observableArrayList();

    private ObservableList<Guest> guests =
            FXCollections.observableArrayList();

    private ObservableList<Room> rooms =
            FXCollections.observableArrayList();

    private ObservableList<BookingPackage> packages =
            FXCollections.observableArrayList();

    private boolean editingDates = false;

    @FXML private TableView<Booking> bookingTable;
    @FXML private TableColumn<Booking, Integer> idColumn;
    @FXML private TableColumn<Booking, String> guestColumn;
    @FXML private TableColumn<Booking, String> roomColumn;
    @FXML private TableColumn<Booking, LocalDate> checkInColumn;
    @FXML private TableColumn<Booking, LocalDate> checkOutColumn;
    @FXML private TableColumn<Booking, String> statusColumn;
    @FXML private TableColumn<Booking, java.math.BigDecimal> totalColumn;
    @FXML
    private Button newButton;
    @FXML private TextField searchField;
    @FXML private Label countLabel;
    @FXML private Label messageLabel;

    @FXML private Label formTitleLabel;
    @FXML private Label formMessageLabel;

    @FXML private ComboBox<Guest> guestCombo;
    @FXML private ComboBox<Room> roomCombo;
    @FXML private ComboBox<BookingPackage> packageCombo;

    @FXML private DatePicker checkInPicker;
    @FXML private DatePicker checkOutPicker;

    @FXML private Button saveButton;
    @FXML private Button editDatesButton;
    @FXML private Button viewButton;
    @FXML private Button confirmButton;
    @FXML private Button cancelButton;

    @FXML
    public void initialize() {

        configureTable();
        configureComboBoxes();
        configureDatePickers();

        bookingTable.setItems(bookings);

        searchField.textProperty().addListener((obs, oldValue, newValue) -> {
            searchBookings(newValue);
        });

        bookingTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, oldValue, newValue) -> {
                    showBooking(newValue);
                    updateButtons(newValue);
                });

        checkInPicker.valueProperty().addListener((obs, oldValue, newValue) -> {
            if (!editingDates) {
                loadAvailableRooms();
            }
        });

        checkOutPicker.valueProperty().addListener((obs, oldValue, newValue) -> {
            if (!editingDates) {
                loadAvailableRooms();
            }
        });

        loadData();
        handleNew();
    }

    private void configureTable() {

        idColumn.setCellValueFactory(cell ->
                new SimpleObjectProperty<>(cell.getValue().getBookingId()));

        guestColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(
                        cell.getValue().getGuest().getFullName()));

        roomColumn.setCellValueFactory(cell -> {
            String roomNumbers = "";

            for (BookingItem item : cell.getValue().getItems()) {
                roomNumbers += item.getRoom().getRoomNumber() + " ";
            }

            return new SimpleStringProperty(roomNumbers);
        });

        checkInColumn.setCellValueFactory(cell ->
                new SimpleObjectProperty<>(cell.getValue().getCheckIn()));

        checkOutColumn.setCellValueFactory(cell ->
                new SimpleObjectProperty<>(cell.getValue().getCheckOut()));

        statusColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(
                        cell.getValue().getStatus().toString()));

        totalColumn.setCellValueFactory(cell ->
                new SimpleObjectProperty<>(
                        cell.getValue().calculateFinalPrice()));
    }

    private void configureComboBoxes() {

        guestCombo.setItems(guests);
        guestCombo.setConverter(new StringConverter<Guest>() {
            @Override
            public String toString(Guest guest) {
                return guest == null ? "" : guest.getFullName();
            }

            @Override
            public Guest fromString(String text) {
                return null;
            }
        });

        roomCombo.setItems(rooms);
        roomCombo.setConverter(new StringConverter<Room>() {
            @Override
            public String toString(Room room) {
                return room == null ? "" :
                        room.getRoomNumber() + " - " + room.getType();
            }

            @Override
            public Room fromString(String text) {
                return null;
            }
        });

        packageCombo.setItems(packages);
        packageCombo.setConverter(new StringConverter<BookingPackage>() {
            @Override
            public String toString(BookingPackage value) {
                return value == null ? "" : value.getName();
            }

            @Override
            public BookingPackage fromString(String text) {
                return null;
            }
        });
    }

    private void loadData() {
        try {
            bookings.setAll(reservationService.getAllReservations());
            bookingTable.setItems(bookings);

            guests.setAll(guestDAO.getAllGuests());
            packages.setAll(packageDAO.getAllPackages());

            countLabel.setText(bookings.size() + " bookings");

        } catch (Exception e) {
            showMessage(e.getMessage());
        }
    }

    private void loadAvailableRooms() {

        LocalDate checkIn = checkInPicker.getValue();
        LocalDate checkOut = checkOutPicker.getValue();

        if (checkIn == null || checkOut == null
                || !checkIn.isBefore(checkOut)) {
            rooms.clear();
            return;
        }

        try {
            rooms.setAll(
                    reservationService.getAvailableRooms(checkIn, checkOut)
            );
        } catch (Exception e) {
            showFormMessage(e.getMessage());
        }
    }

    @FXML
    private void handleNew() {

        editingDates = false;

        bookingTable.getSelectionModel().clearSelection();

        formTitleLabel.setText("Create Booking");
        saveButton.setText("Create Booking");

        guestCombo.setDisable(false);
        roomCombo.setDisable(false);
        packageCombo.setDisable(false);

        guestCombo.setValue(null);
        roomCombo.setValue(null);
        packageCombo.setValue(null);

        checkInPicker.setValue(LocalDate.now());
        checkOutPicker.setValue(LocalDate.now().plusDays(1));

        formMessageLabel.setText("");
        saveButton.setDisable(false);
        loadAvailableRooms();
        newButton.setText("New Booking");
    }

    @FXML
    private void handleSave() {

        LocalDate checkIn = checkInPicker.getValue();
        LocalDate checkOut = checkOutPicker.getValue();

        if (checkIn == null || checkOut == null) {
            showFormMessage("Please select both dates.");
            return;
        }

        if (checkIn.isBefore(LocalDate.now())) {
            showFormMessage("Check-in date cannot be in the past.");
            return;
        }

        if (!checkIn.isBefore(checkOut)) {
            showFormMessage("Check-out must be after check-in.");
            return;
        }

        try {

            if (editingDates) {

                Booking selected =
                        bookingTable.getSelectionModel().getSelectedItem();

                if (selected == null) {
                    return;
                }

                reservationService.modifyReservation(
                        selected.getBookingId(), checkIn, checkOut
                );

                editingDates = false;
                loadData();
                showMessage("Booking dates updated.");
                handleNew();
                return;
            }

            Guest guest = guestCombo.getValue();
            Room room = roomCombo.getValue();
            BookingPackage bookingPackage = packageCombo.getValue();

            Receptionist receptionist =
                    Session.getCurrentReceptionist();

            if (guest == null || room == null || bookingPackage == null) {
                showFormMessage("Please select guest, room and package.");
                return;
            }

            if (receptionist == null) {
                showFormMessage("Please login again.");
                return;
            }

            Booking booking = new Booking(
                    guest, checkIn, checkOut, receptionist
            );

            BookingItem item = new BookingItem(
                    room, bookingPackage, checkIn, checkOut
            );

            booking.addItem(item);

            reservationService.createReservation(booking);

            loadData();
            showMessage("Booking created successfully.");
            handleNew();

        } catch (Exception e) {
            showFormMessage(e.getMessage());
        }
    }

    @FXML
    private void handleEditDates() {

        Booking selected =
                bookingTable.getSelectionModel().getSelectedItem();

        if (selected == null ||
                selected.getStatus() == BookingStatus.CANCELLED ||
                selected.getStatus() == BookingStatus.COMPLETED) {
            return;
        }

        editingDates = true;

        formTitleLabel.setText("Edit Booking Dates");
        saveButton.setText("Save Dates");

        guestCombo.setValue(selected.getGuest());

        if (!selected.getItems().isEmpty()) {
            roomCombo.setValue(selected.getItems().get(0).getRoom());
            packageCombo.setValue(
                    selected.getItems().get(0).getBookingPackage()
            );
        }

        guestCombo.setDisable(true);
        roomCombo.setDisable(true);
        packageCombo.setDisable(true);

        checkInPicker.setValue(selected.getCheckIn());
        checkOutPicker.setValue(selected.getCheckOut());
        saveButton.setDisable(false);
        formMessageLabel.setText("Only dates can be changed.");
        newButton.setText("Cancel Editing");
    }

    @FXML
    private void handleConfirm() {

        Booking selected =
                bookingTable.getSelectionModel().getSelectedItem();

        if (selected == null ||
                selected.getStatus() != BookingStatus.PENDING) {
            return;
        }

        try {
            reservationService.confirmReservation(
                    selected.getBookingId()
            );

            loadData();
            showMessage("Booking confirmed.");

        } catch (Exception e) {
            showMessage(e.getMessage());
        }
    }

    @FXML
    private void handleCancel() {

        Booking selected =
                bookingTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Cancel Booking");
        alert.setContentText("Are you sure you want to cancel this booking?");

        alert.getButtonTypes().setAll(ButtonType.YES, ButtonType.NO);

        if (alert.showAndWait().orElse(ButtonType.NO) == ButtonType.YES) {

            try {
                reservationService.cancelReservation(
                        selected.getBookingId()
                );

                loadData();
                showMessage("Booking cancelled.");

            } catch (Exception e) {
                showMessage(e.getMessage());
            }
        }
    }

    @FXML
    private void handleViewDetails() {
        Booking booking = bookingTable.getSelectionModel().getSelectedItem();

        if (booking == null) {
            showMessage("Please select a booking first.");
            return;
        }

        StringBuilder details = new StringBuilder();

        details.append("Booking ID: ").append(booking.getBookingId()).append("\n");
        details.append("Guest: ").append(booking.getGuest().getFullName()).append("\n");
        details.append("Check-in: ").append(booking.getCheckIn()).append("\n");
        details.append("Check-out: ").append(booking.getCheckOut()).append("\n");
        details.append("Status: ").append(booking.getStatus()).append("\n\n");

        details.append("Rooms and Packages:\n");

        for (BookingItem item : booking.getItems()) {
            details.append("- Room: ")
                    .append(item.getRoom().getRoomNumber())
                    .append(" | Package: ")
                    .append(item.getBookingPackage().getClass().getSimpleName())
                    .append(" | Price: ")
                    .append(item.getPriceSnapshot())
                    .append("\n");
        }

        details.append("\nTotal Price: ").append(booking.calculateTotal());
        details.append("\nDiscount: ").append(booking.getDiscountAmount());
        details.append("\nFinal Price: ").append(booking.calculateFinalPrice());
        details.append("\nTotal Paid: ").append(booking.getTotalPaid());
        details.append("\nRemaining Balance: ").append(booking.getRemainingBalance());

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Booking Details");
        alert.setHeaderText("Booking #" + booking.getBookingId());
        alert.setContentText(details.toString());
        alert.getDialogPane().setPrefWidth(450);
        alert.showAndWait();
    }

    @FXML
    private void handleRefresh() {
        bookingTable.setItems(bookings);
        loadData();
    }


    private void searchBookings(String text) {

        if (text == null || text.isEmpty()) {
            bookingTable.setItems(bookings);
            countLabel.setText(bookings.size() + " bookings");
            return;
        }

        ObservableList<Booking> result =
                FXCollections.observableArrayList();

        String searchText = text.toLowerCase().trim();

        for (Booking booking : bookings) {

            String id = String.valueOf(booking.getBookingId());
            String guest = booking.getGuest().getFullName().toLowerCase();

            if (id.contains(searchText) ||
                    guest.contains(searchText)) {
                result.add(booking);
            }
        }

        bookingTable.setItems(result);
        countLabel.setText(result.size() + " bookings");
    }


    private void showBooking(Booking booking) {

        if (booking == null || editingDates) {
            return;
        }

        formTitleLabel.setText("Selected Booking");

        guestCombo.setValue(booking.getGuest());

        if (!booking.getItems().isEmpty()) {
            roomCombo.setValue(booking.getItems().get(0).getRoom());
            packageCombo.setValue(
                    booking.getItems().get(0).getBookingPackage()
            );
        }

        checkInPicker.setValue(booking.getCheckIn());
        checkOutPicker.setValue(booking.getCheckOut());

        guestCombo.setDisable(true);
        roomCombo.setDisable(true);
        packageCombo.setDisable(true);

        saveButton.setDisable(true);
    }

    private void updateButtons(Booking booking) {

        boolean selected = booking != null;

        viewButton.setDisable(!selected);

        editDatesButton.setDisable(!selected
                || booking.getStatus() == BookingStatus.CANCELLED
                || booking.getStatus() == BookingStatus.COMPLETED);

        confirmButton.setDisable(!selected
                || booking.getStatus() != BookingStatus.PENDING);

        cancelButton.setDisable(!selected
                || booking.getStatus() == BookingStatus.CANCELLED
                || booking.getStatus() == BookingStatus.COMPLETED);
        completeButton.setDisable(!selected
                || booking.getStatus() != BookingStatus.CONFIRMED);
    }

    private void showMessage(String message) {
        messageLabel.setText(message);
    }

    private void showFormMessage(String message) {
        formMessageLabel.setText(message);
    }
    @FXML
    private Button completeButton;


    @FXML
    private void handleComplete() {

        Booking selected =
                bookingTable.getSelectionModel().getSelectedItem();

        if (selected == null ||
                selected.getStatus() != BookingStatus.CONFIRMED) {
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Complete Booking");
        alert.setContentText(
                "Are you sure you want to complete this booking?"
        );

        alert.getButtonTypes().setAll(ButtonType.YES, ButtonType.NO);

        if (alert.showAndWait().orElse(ButtonType.NO) == ButtonType.YES) {

            try {
                reservationService.completeReservation(
                        selected.getBookingId()
                );

                loadData();
                showMessage("Booking completed.");

            } catch (Exception e) {
                showMessage(e.getMessage());
            }
        }
    }

    private void configureDatePickers() {

        checkInPicker.setDayCellFactory(picker ->
                new DateCell() {
                    @Override
                    public void updateItem(LocalDate date, boolean empty) {
                        super.updateItem(date, empty);

                        setDisable(empty || date == null ||
                                date.isBefore(LocalDate.now()));
                    }
                }
        );

        checkOutPicker.setDayCellFactory(picker ->
                new DateCell() {
                    @Override
                    public void updateItem(LocalDate date, boolean empty) {
                        super.updateItem(date, empty);

                        LocalDate checkIn = checkInPicker.getValue();

                        setDisable(empty || date == null ||
                                date.isBefore(LocalDate.now()) ||
                                (checkIn != null && !date.isAfter(checkIn)));
                    }
                }
        );
    }


}
