package com.lokanda.hotel.auth;

import com.lokanda.hotel.DAO.ReceptionistDAO;
import com.lokanda.hotel.model.person.Receptionist;

import java.sql.SQLException;

/**
 * Receptionist login for the GUI.
 * The email must belong to a receptionist stored in the database (existing
 * ReceptionistDAO). The database has no password column, so the password is
 * checked against the shared staff password of the existing LoginService.
 */
public class ReceptionistAuthService {

    private final ReceptionistDAO receptionistDAO = new ReceptionistDAO();

    /**
     * @return the matching receptionist, or null if the email or password is wrong
     */
    public Receptionist login(String email, String password) throws SQLException {
        if (email == null || email.isBlank() || !LoginService.isValidPassword(password)) {
            return null;
        }

        String wanted = email.trim();

        for (Receptionist receptionist : receptionistDAO.getAllReceptionists()) {
            if (receptionist.getEmail().equalsIgnoreCase(wanted)) {
                return receptionist;
            }
        }

        return null;
    }
}
