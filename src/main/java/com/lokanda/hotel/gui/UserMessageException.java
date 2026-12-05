package com.lokanda.hotel.gui;

/** A problem the receptionist can fix; its message is shown as-is in the screen. */
public class UserMessageException extends Exception {

    public UserMessageException(String message) {
        super(message);
    }
}
