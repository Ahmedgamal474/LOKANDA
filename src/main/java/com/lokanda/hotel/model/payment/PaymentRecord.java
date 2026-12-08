package com.lokanda.hotel.model.payment;

/**
 * Read-only row used by the Payments screen and the dashboard: a Payment
 * together with the booking it belongs to and the guest's name.
 * (The Payment model itself does not know its booking.)
 */
public record PaymentRecord(Payment payment, int bookingId, String guestName) {
}
