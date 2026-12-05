package com.lokanda.hotel.gui;

import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;

/** Turns exceptions into short, friendly messages for the receptionist (no stack traces). */
public final class ErrorMessages {

    private ErrorMessages() {
    }

    public static String friendly(Throwable error) {
        if (error instanceof UserMessageException) {
            return error.getMessage();
        }

        // Existing DAO delete methods throw this sentence when bookings exist.
        if (error instanceof SQLException sql
                && sql.getMessage() != null
                && sql.getMessage().startsWith("Cannot delete")) {
            return sql.getMessage();
        }

        if (error instanceof SQLIntegrityConstraintViolationException) {
            return "This information conflicts with an existing record (for example a duplicate value).";
        }

        if (error instanceof SQLException) {
            return "The hotel database could not be reached or returned an error. "
                    + "Please make sure the database is running and try again.";
        }

        return "Something went wrong. Please try again.";
    }
}
