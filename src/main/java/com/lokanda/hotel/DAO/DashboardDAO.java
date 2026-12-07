package com.lokanda.hotel.DAO;

import com.lokanda.hotel.model.dashboard.DashboardStats;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

public class DashboardDAO {
    public DashboardStats getDashboardStats() throws SQLException {
        String sql = """
                SELECT
                (SELECT COUNT(*)
                 FROM guest) AS total_guests,
                (SELECT COUNT(*)
                 FROM room) AS total_rooms,
                (SELECT COUNT(*)
                 FROM booking) AS total_bookings,
                (SELECT COUNT(*)
                 FROM booking
                 WHERE status = 'PENDING') AS pending_bookings,
                (SELECT COUNT(*)
                 FROM booking
                 WHERE status = 'CONFIRMED'
                 AND check_in <= ?
                 AND check_out > ?) AS current_stays,
                (SELECT COUNT(*)
                 FROM booking
                 WHERE status <> 'CANCELLED'
                 AND check_in = ?) AS check_ins_today,
                (SELECT COUNT(*)
                 FROM booking
                 WHERE status <> 'CANCELLED'
                 AND check_out = ?) AS check_outs_today,
                (SELECT COUNT(*)
                 FROM offer
                 WHERE active = TRUE
                 AND ? BETWEEN start_date AND end_date) AS active_offers
                """;
        LocalDate today = LocalDate.now();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setDate(1, java.sql.Date.valueOf(today));
            statement.setDate(2, java.sql.Date.valueOf(today));
            statement.setDate(3, java.sql.Date.valueOf(today));
            statement.setDate(4, java.sql.Date.valueOf(today));
            statement.setDate(5, java.sql.Date.valueOf(today));
            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {

                    return new DashboardStats(
                            result.getLong("total_guests"),
                            result.getLong("total_rooms"),
                            result.getLong("total_bookings"),
                            result.getLong("pending_bookings"),
                            result.getLong("current_stays"),
                            result.getLong("check_ins_today"),
                            result.getLong("check_outs_today"),
                            result.getLong("active_offers")
                    );
                }
            }
    }
            throw new SQLException("Could not load dashboard statistics.");
    }
}
