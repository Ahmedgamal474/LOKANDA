
package com.lokanda.hotel.service;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.lokanda.hotel.DAO.BookingDAO;
import com.lokanda.hotel.DAO.BookingPackageDAO;
import com.lokanda.hotel.DAO.RoomDAO;

import com.lokanda.hotel.model.booking.Booking;
import com.lokanda.hotel.model.booking.BookingItem;
import com.lokanda.hotel.model.booking.BookingStatus;
import com.lokanda.hotel.model.offer.Offer;
import com.lokanda.hotel.model.room.Room;
import com.lokanda.hotel.model.room.RoomType;

public class ReservationService {

    private final List<Room> rooms;
    private final List<Booking> reservations;

    private final BookingDAO bookingDAO;
    private final RoomDAO roomDAO;
    private final BookingPackageDAO bookingPackageDAO;

    public ReservationService() {
        this.bookingDAO = new BookingDAO();
        this.roomDAO = new RoomDAO();
        this.bookingPackageDAO = new BookingPackageDAO();

        try {
            this.rooms = new ArrayList<>(roomDAO.getAllRooms());
            this.reservations = new ArrayList<>(bookingDAO.getAllBookings());
        } catch (SQLException e) {
            throw new RuntimeException("Failed to load hotel data", e);
        }

        validateRoomIds();
    }

    public ReservationService(List<Room> rooms) {
        if (rooms == null || rooms.contains(null)) {
            throw new IllegalArgumentException("Invalid rooms list");
        }

        this.bookingDAO = new BookingDAO();
        this.roomDAO = new RoomDAO();
        this.bookingPackageDAO = new BookingPackageDAO();

        this.rooms = new ArrayList<>(rooms);

        try {
            this.reservations = new ArrayList<>(bookingDAO.getAllBookings());
        } catch (SQLException e) {
            throw new RuntimeException("Failed to load reservations", e);
        }

        validateRoomIds();
    }

    private void validateRoomIds() {
        for (int i = 0; i < this.rooms.size(); i++) {
            for (int j = i + 1; j < this.rooms.size(); j++) {
                if (this.rooms.get(i).getRoomId()
                        == this.rooms.get(j).getRoomId()) {
                    throw new IllegalArgumentException("Room IDs must be unique");
                }
            }
        }
    }

    private void refreshReservations() {
        try {
            reservations.clear();
            reservations.addAll(bookingDAO.getAllBookings());
        } catch (SQLException e) {
            throw new RuntimeException("Failed to refresh reservations", e);
        }
    }

    private void refreshRooms() {
        try {
            rooms.clear();
            rooms.addAll(roomDAO.getAllRooms());
            validateRoomIds();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to refresh rooms", e);
        }
    }

    /** Returns a fresh snapshot of all persisted bookings, including terminal statuses. */
    public List<Booking> getAllReservations() {
        refreshReservations();
        return new ArrayList<>(reservations);
    }

    public List<Room> getAvailableRooms(LocalDate checkIn,
                                        LocalDate checkOut,
                                        RoomType roomType) {

        if (roomType == null) {
            throw new IllegalArgumentException("Room type cannot be null");
        }

        return getAvailableRooms(checkIn, checkOut).stream()
                .filter(room -> room.getType() == roomType)
                .toList();
    }

    /** Returns all rooms available for the requested stay. */
    public List<Room> getAvailableRooms(LocalDate checkIn, LocalDate checkOut) {
        validateDates(checkIn, checkOut);
        refreshRooms();
        refreshReservations();

        List<Room> availableRooms = new ArrayList<>();
        for (Room room : rooms) {
            if (isRoomAvailable(room, checkIn, checkOut, -1)) {
                availableRooms.add(room);
            }
        }
        return availableRooms;
    }

    public Booking createReservation(Booking booking) {

        if (booking == null) {
            throw new IllegalArgumentException("Booking cannot be null");
        }

        validateDates(booking.getCheckIn(), booking.getCheckOut());
        refreshRooms();
        refreshReservations();

        if (booking.getItems().isEmpty()) {
            throw new IllegalArgumentException(
                    "Booking must contain at least one item");
        }

        if (booking.getStatus() == BookingStatus.CANCELLED
                || booking.getStatus() == BookingStatus.COMPLETED) {
            throw new IllegalArgumentException("Invalid booking status");
        }

        if (booking.getBookingId() > 0) {
            for (Booking existingBooking : reservations) {
                if (existingBooking.getBookingId() == booking.getBookingId()) {
                    throw new IllegalArgumentException("Booking ID already exists");
                }
            }
        }

        List<Integer> selectedRoomIds = new ArrayList<>();

        try {
            for (BookingItem item : booking.getItems()) {

                if (item == null || item.getBookingPackage() == null) {
                    throw new IllegalArgumentException(
                            "Booking item and package cannot be null");
                }

                bookingPackageDAO.getPackageIdByName(
                        item.getBookingPackage().getName());

                Room selectedRoom = findHotelRoom(item.getRoom());

                if (selectedRoom == null) {
                    throw new IllegalArgumentException(
                            "Room does not belong to this hotel");
                }

                if (selectedRoomIds.contains(selectedRoom.getRoomId())) {
                    throw new IllegalArgumentException(
                            "The same room cannot be added more than once");
                }

                selectedRoomIds.add(selectedRoom.getRoomId());

                if (!isRoomAvailable(selectedRoom,
                        booking.getCheckIn(), booking.getCheckOut(), -1)) {
                    throw new IllegalStateException("Room is not available");
                }
            }

            Offer offer = booking.getOffer();

            if (offer != null) {
                if (!offer.isValid(booking.getCheckIn())) {
                    throw new IllegalArgumentException(
                            "Offer is not valid for the booking check-in date");
                }

                booking.setDiscountAmount(
                        offer.calculateDiscount(booking.calculateTotal()));
            } else {
                booking.calculateFinalPrice();
            }

            bookingDAO.addBooking(booking);
            refreshReservations();

            return booking;

        } catch (SQLException e) {
            throw new RuntimeException("Failed to create reservation", e);
        }
    }

    public Booking findReservation(int bookingId) {

        if (bookingId < 0) {
            throw new IllegalArgumentException("Invalid booking ID");
        }

        try {
            Booking booking = bookingDAO.getBookingById(bookingId);

            if (booking == null) {
                throw new IllegalArgumentException("Reservation not found");
            }

            for (int i = 0; i < reservations.size(); i++) {
                if (reservations.get(i).getBookingId() == bookingId) {
                    reservations.set(i, booking);
                    return booking;
                }
            }

            reservations.add(booking);
            return booking;

        } catch (SQLException e) {
            throw new RuntimeException("Failed to find reservation", e);
        }
    }

    public void modifyReservation(int bookingId,
                                  LocalDate newCheckIn,
                                  LocalDate newCheckOut) {


        validateDates(newCheckIn, newCheckOut);
        refreshRooms();
        refreshReservations();
        Booking booking = findReservation(bookingId);

        if (booking.getOffer() != null
                && !booking.getOffer().isValid(newCheckIn)) {
            throw new IllegalArgumentException(
                    "Offer is not valid for the new check-in date");
        }

        for (BookingItem item : booking.getItems()) {
            Room hotelRoom = findHotelRoom(item.getRoom());

            if (hotelRoom == null || !isRoomAvailable(
                    hotelRoom, newCheckIn, newCheckOut, bookingId)) {
                throw new IllegalStateException(
                        "Room is not available for these dates");
            }
        }

        booking.modify(newCheckIn, newCheckOut);

        try {
            if (!bookingDAO.updateBooking(booking)) {
                throw new IllegalStateException("Booking no longer exists");
            }
            refreshReservations();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to modify reservation", e);
        }
    }

    public void confirmReservation(int bookingId) {

        refreshRooms();
        refreshReservations();
        Booking booking = findReservation(bookingId);

        for (BookingItem item : booking.getItems()) {
            Room hotelRoom = findHotelRoom(item.getRoom());
            if (hotelRoom == null || !isRoomAvailable(
                    hotelRoom, booking.getCheckIn(), booking.getCheckOut(), bookingId)) {
                throw new IllegalStateException(
                        "A room in this booking is no longer available");
            }
        }

        booking.confirm();

        try {
            if (!bookingDAO.updateBookingStatus(bookingId, booking.getStatus().name())) {
                throw new IllegalStateException("Booking no longer exists");
            }
            refreshReservations();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to confirm reservation", e);
        }
    }

    public void completeReservation(int bookingId) {
        refreshReservations();
        Booking booking = findReservation(bookingId);

        if (!booking.isFullyPaid()) {
            throw new IllegalStateException(
                    "Cannot check out. Remaining balance: "
                            + booking.getRemainingBalance()
            );
        }

        booking.complete();

        try {
            if (!bookingDAO.updateBookingStatus(
                    bookingId, booking.getStatus().name())) {
                throw new IllegalStateException("Booking no longer exists");
            }

            refreshReservations();

        } catch (SQLException e) {
            throw new RuntimeException("Failed to complete reservation", e);
        }
    }

    public void cancelReservation(int bookingId) {
        refreshReservations();
        Booking booking = findReservation(bookingId);
        booking.cancel();

        try {
            if (!bookingDAO.updateBookingStatus(
                    bookingId, booking.getStatus().name())) {
                throw new IllegalStateException("Booking no longer exists");
            }

            refreshReservations();

        } catch (SQLException e) {
            throw new RuntimeException("Failed to cancel reservation", e);
        }
    }

    private Room findHotelRoom(Room room) {
        if (room == null) {
            return null;
        }

        for (Room hotelRoom : rooms) {
            if (hotelRoom.getRoomId() == room.getRoomId()
                    && hotelRoom.getRoomNumber().equals(room.getRoomNumber())
                    && hotelRoom.getType() == room.getType()) {
                return hotelRoom;
            }
        }

        return null;
    }

    private boolean isRoomAvailable(Room room,
                                    LocalDate checkIn,
                                    LocalDate checkOut,
                                    int excludedBookingId) {

        for (Booking booking : reservations) {

            if (booking.getBookingId() == excludedBookingId
                    || booking.getStatus() == BookingStatus.CANCELLED) {
                continue;
            }

            boolean datesOverlap =
                    checkIn.isBefore(booking.getCheckOut())
                            && checkOut.isAfter(booking.getCheckIn());

            if (datesOverlap) {
                for (BookingItem item : booking.getItems()) {
                    if (item.getRoom().getRoomId() == room.getRoomId()) {
                        return false;
                    }
                }
            }
        }

        return true;
    }

    private void validateDates(LocalDate checkIn, LocalDate checkOut) {

        if (checkIn == null || checkOut == null) {
            throw new IllegalArgumentException("Dates cannot be null");
        }

        if (!checkIn.isBefore(checkOut)) {
            throw new IllegalArgumentException(
                    "Check-in must be before check-out");
        }
    }
}
