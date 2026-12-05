package com.lokanda.hotel.gui;

import com.lokanda.hotel.model.person.Receptionist;

/** Holds the receptionist who is currently logged in. */
public final class Session {

    private static Receptionist currentReceptionist;

    private Session() {
    }

    public static Receptionist getCurrentReceptionist() {
        return currentReceptionist;
    }

    public static void setCurrentReceptionist(Receptionist receptionist) {
        currentReceptionist = receptionist;
    }

    public static void clear() {
        currentReceptionist = null;
    }
}
