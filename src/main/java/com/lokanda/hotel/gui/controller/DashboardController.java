package com.lokanda.hotel.gui.controller;

import com.lokanda.hotel.DAO.FeedbackDAO;
import com.lokanda.hotel.DAO.GuestDAO;
import com.lokanda.hotel.DAO.OfferDAO;
import com.lokanda.hotel.DAO.PaymentDAO;
import com.lokanda.hotel.DAO.RoomDAO;
import com.lokanda.hotel.console.model.BookingSummary;
import com.lokanda.hotel.console.service.ConsoleBookingRepository;
import com.lokanda.hotel.model.feedback.FeedbackRecord;
import com.lokanda.hotel.model.payment.PaymentRecord;
import com.lokanda.hotel.model.payment.PaymentStatus;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Controller of DashboardView.fxml: hotel overview numbers and quick access
 * buttons. Numbers are read with the existing DAOs; no new SQL is added.
 * Booking numbers use ConsoleBookingRepository.findAllSummaries(), because
 * BookingDAO.getAllBookings() throws for cancelled/completed bookings
 * (see HANDOFF.md, known backend issues).
 * Payment and rating numbers use PaymentDAO.getAllPaymentRecords() and
 * FeedbackDAO.getAllFeedbackRecords(), each called once per refresh.
 */
public class DashboardController {

    private final GuestDAO guestDAO = new GuestDAO();
    private final RoomDAO roomDAO = new RoomDAO();
    private final OfferDAO offerDAO = new OfferDAO();
    private final PaymentDAO paymentDAO = new PaymentDAO();
    private final FeedbackDAO feedbackDAO = new FeedbackDAO();
    private final ConsoleBookingRepository bookingRepository = new ConsoleBookingRepository();

    private MainLayoutController mainController;

    @FXML
    private Label dateLabel;

    @FXML
    private Label errorLabel;

    @FXML
    private Button refreshButton;

    @FXML
    private Label guestsValueLabel;

    @FXML
    private Label roomsValueLabel;

    @FXML
    private Label bookingsValueLabel;

    @FXML
    private Label pendingValueLabel;

    @FXML
    private Label currentStaysValueLabel;

    @FXML
    private Label checkInsValueLabel;

    @FXML
    private Label checkOutsValueLabel;

    @FXML
    private Label offersValueLabel;

    @FXML
    private Label revenueValueLabel;

    @FXML
    private Label pendingPaymentsValueLabel;

    @FXML
    private Label paymentsCountValueLabel;

    @FXML
    private Label ratingValueLabel;

    @FXML
    private Label ratingCaptionLabel;

    private record Stats(int guests, int rooms, int bookings, long pending,
                         long currentStays, long checkInsToday,
                         long checkOutsToday, int activeOffers,
                         BigDecimal revenueCollected, BigDecimal pendingPayments,
                         int paymentsCount, int feedbackCount,
                         double averageRating) {
    }

    @FXML
    public void initialize() {
        dateLabel.setText(LocalDate.now().format(
                DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy")));

        errorLabel.managedProperty().bind(errorLabel.textProperty().isNotEmpty());
        errorLabel.visibleProperty().bind(errorLabel.textProperty().isNotEmpty());
        errorLabel.setText("");

        loadStatistics();
    }

    public void setMainController(MainLayoutController mainController) {
        this.mainController = mainController;
    }

    @FXML
    private void handleRefresh() {
        loadStatistics();
    }

    @FXML
    private void handleOpenGuests() {
        mainController.showGuests();
    }

    @FXML
    private void handleOpenRooms() {
        mainController.showRooms();
    }

    @FXML
    private void handleOpenBookings() {
        mainController.showBookings();
    }

    @FXML
    private void handleOpenPayments() {
        mainController.showPayments();
    }

    @FXML
    private void handleOpenOffers() {
        mainController.showOffers();
    }

    @FXML
    private void handleOpenFeedback() {
        mainController.showFeedback();
    }

    private static String money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private void loadStatistics() {
        refreshButton.setDisable(true);
        errorLabel.setText("");

        Task<Stats> task = new Task<>() {
            @Override
            protected Stats call() throws Exception {
                LocalDate today = LocalDate.now();
                List<BookingSummary> bookings = bookingRepository.findAllSummaries();

                long pending = bookings.stream()
                        .filter(b -> "PENDING".equals(b.status())).count();
                long currentStays = bookings.stream()
                        .filter(b -> "CONFIRMED".equals(b.status())
                                && !b.checkIn().isAfter(today)
                                && b.checkOut().isAfter(today)).count();
                long checkIns = bookings.stream()
                        .filter(b -> !"CANCELLED".equals(b.status())
                                && b.checkIn().equals(today)).count();
                long checkOuts = bookings.stream()
                        .filter(b -> !"CANCELLED".equals(b.status())
                                && b.checkOut().equals(today)).count();

                // Revenue = sum of COMPLETED payments; pending = sum of PENDING
                // payments. FAILED payments are not money and are not counted.
                List<PaymentRecord> payments = paymentDAO.getAllPaymentRecords();
                BigDecimal revenue = BigDecimal.ZERO;
                BigDecimal pendingAmount = BigDecimal.ZERO;
                for (PaymentRecord record : payments) {
                    PaymentStatus paymentStatus = record.payment().getStatus();
                    if (paymentStatus == PaymentStatus.COMPLETED) {
                        revenue = revenue.add(record.payment().getAmount());
                    } else if (paymentStatus == PaymentStatus.PENDING) {
                        pendingAmount = pendingAmount.add(record.payment().getAmount());
                    }
                }

                List<FeedbackRecord> feedback = feedbackDAO.getAllFeedbackRecords();
                double averageRating = feedback.stream()
                        .mapToInt(f -> f.feedback().getRating())
                        .average().orElse(0);

                return new Stats(
                        guestDAO.getAllGuests().size(),
                        roomDAO.getAllRooms().size(),
                        bookings.size(),
                        pending,
                        currentStays,
                        checkIns,
                        checkOuts,
                        offerDAO.getActiveOffers().size(),
                        revenue,
                        pendingAmount,
                        payments.size(),
                        feedback.size(),
                        averageRating);
            }
        };

        task.setOnSucceeded(event -> {
            Stats stats = task.getValue();
            guestsValueLabel.setText(String.valueOf(stats.guests()));
            roomsValueLabel.setText(String.valueOf(stats.rooms()));
            bookingsValueLabel.setText(String.valueOf(stats.bookings()));
            pendingValueLabel.setText(String.valueOf(stats.pending()));
            currentStaysValueLabel.setText(String.valueOf(stats.currentStays()));
            checkInsValueLabel.setText(String.valueOf(stats.checkInsToday()));
            checkOutsValueLabel.setText(String.valueOf(stats.checkOutsToday()));
            offersValueLabel.setText(String.valueOf(stats.activeOffers()));
            revenueValueLabel.setText(money(stats.revenueCollected()));
            pendingPaymentsValueLabel.setText(money(stats.pendingPayments()));
            paymentsCountValueLabel.setText(String.valueOf(stats.paymentsCount()));
            if (stats.feedbackCount() == 0) {
                ratingValueLabel.setText("-");
                ratingCaptionLabel.setText("Average guest rating (no feedback yet)");
            } else {
                ratingValueLabel.setText(String.format(java.util.Locale.ROOT,
                        "%.1f / 5", stats.averageRating()));
                ratingCaptionLabel.setText("Average guest rating ("
                        + stats.feedbackCount()
                        + (stats.feedbackCount() == 1 ? " review)" : " reviews)"));
            }
            refreshButton.setDisable(false);
        });

        task.setOnFailed(event -> {
            errorLabel.setText("Statistics could not be loaded. "
                    + "Please check the database connection and press Refresh.");
            refreshButton.setDisable(false);
        });

        Thread thread = new Thread(task, "dashboard-statistics");
        thread.setDaemon(true);
        thread.start();
    }
}
