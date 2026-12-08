
package com.lokanda.hotel.model.booking;

import java.time.LocalDate;

public class DatesValidator {

    // Validate date format and order only
    public static void validateDates(
            LocalDate checkIn, LocalDate checkOut) {

        if (checkIn == null || checkOut == null) {
            throw new IllegalArgumentException(
                    "Dates cannot be null");
        }

        if (!checkIn.isBefore(checkOut)) {
            throw new IllegalArgumentException(
                    "Check-in must be before check-out");
        }
    }

    // Validate dates for new reservations and modifications
    public static void validateNewReservationDates(
            LocalDate checkIn, LocalDate checkOut) {

        validateDates(checkIn, checkOut);

        if (checkIn.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "Check-in date cannot be in the past");
        }
    }
}
