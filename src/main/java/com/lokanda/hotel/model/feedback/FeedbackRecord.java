package com.lokanda.hotel.model.feedback;

/**
 * Read-only row used by the Feedback screen and the dashboard: a Feedback
 * together with the booking it belongs to and the guest's name.
 * (The Feedback model itself does not know its booking.)
 */
public record FeedbackRecord(Feedback feedback, int bookingId, String guestName) {
}
