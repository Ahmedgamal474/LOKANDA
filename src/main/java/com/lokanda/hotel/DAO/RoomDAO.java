package com.lokanda.hotel.DAO;

import com.lokanda.hotel.model.room.Room;
import com.lokanda.hotel.model.room.RoomType;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class RoomDAO {

    // =====================================
    // ADD ROOM
    // =====================================

    public boolean addRoom(Room room) throws SQLException {

        String sql = "INSERT INTO room (room_number, room_type) VALUES (?, ?)";


        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, room.getRoomNumber());
            statement.setString(2, room.getType().name());

            int affectedRows = statement.executeUpdate();

            if (affectedRows > 0) {

                try (ResultSet keys = statement.getGeneratedKeys()) {

                    if (keys.next()) {
                        room.setRoomId(keys.getInt(1));
                    }
                }

                return true;
            }
        }

        return false;
    }


    // =====================================
    // GET ROOM BY ID
    // =====================================

    public Room getRoomById(int roomId) throws SQLException {

        String sql = """
                SELECT *
                FROM room
                WHERE room_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, roomId);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {
                    return mapRoom(result);
                }
            }
        }

        return null;
    }


    // =====================================
    // GET ALL ROOMS
    // =====================================

    public List<Room> getAllRooms() throws SQLException {

        List<Room> rooms = new ArrayList<>();

        String sql = "SELECT * FROM room";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                rooms.add(mapRoom(result));
            }
        }

        return rooms;
    }


    // =====================================
    // UPDATE ROOM
    // =====================================

    public boolean updateRoom(Room room) throws SQLException {

        String sql = """
                UPDATE room
                SET room_number = ?, room_type = ?
                WHERE room_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, room.getRoomNumber());
            statement.setString(2, room.getType().name());
            statement.setInt(3, room.getRoomId());

            return statement.executeUpdate() > 0;
        }
    }


    // =====================================
    // DELETE ROOM
    // =====================================

    public boolean deleteRoom(int roomId) throws SQLException {

        String checkBookingSQL = """
            SELECT 1
            FROM booking_item
            WHERE room_id = ?
            LIMIT 1
            """;

        String deleteSQL = """
            DELETE FROM room
            WHERE room_id = ?
            """;

        try (Connection connection = DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {

                // Check if room has any bookings
                try (PreparedStatement statement =
                             connection.prepareStatement(checkBookingSQL)) {

                    statement.setInt(1, roomId);

                    try (ResultSet result = statement.executeQuery()) {

                        if (result.next()) {
                            throw new SQLException(
                                    "Cannot delete this room because it is associated with existing bookings."
                            );
                        }
                    }
                }

                // Delete room
                try (PreparedStatement statement =
                             connection.prepareStatement(deleteSQL)) {

                    statement.setInt(1, roomId);

                    int rows = statement.executeUpdate();

                    connection.commit();

                    return rows > 0;
                }

            } catch (SQLException | RuntimeException e) {

                connection.rollback();
                throw e;

            } finally {

                connection.setAutoCommit(true);
            }
        }
    }


    // =====================================
    // MAP RESULT TO ROOM OBJECT
    // =====================================

    private Room mapRoom(ResultSet result) throws SQLException {

        int roomId = result.getInt("room_id");
        String roomNumber = result.getString("room_number");

        RoomType roomType = RoomType.valueOf(
                result.getString("room_type")
        );

        return new Room(roomId, roomNumber, roomType);
    }
}
