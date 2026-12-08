
package com.lokanda.hotel.gui.controller;

import com.lokanda.hotel.DAO.RoomDAO;
import com.lokanda.hotel.gui.ErrorMessages;
import com.lokanda.hotel.gui.UserMessageException;
import com.lokanda.hotel.model.room.Room;
import com.lokanda.hotel.model.room.RoomType;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.util.Callback;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Predicate;

public class RoomsController {

    private final RoomDAO roomDAO = new RoomDAO();

    private final ObservableList<Room> rooms =
            FXCollections.observableArrayList();

    private FilteredList<Room> filteredRooms;

    @FXML
    private TableView<Room> roomTable;

    @FXML
    private TableColumn<Room, Integer> idColumn;

    @FXML
    private TableColumn<Room, String> numberColumn;

    @FXML
    private TableColumn<Room, String> typeColumn;

    @FXML
    private TextField searchField;

    @FXML
    private Label countLabel;

    @FXML
    private Label messageLabel;

    @FXML
    private Button refreshButton;

    @FXML
    private Label formTitleLabel;

    @FXML
    private TextField roomNumberField;

    @FXML
    private ComboBox<RoomType> typeCombo;

    @FXML
    private Label formMessageLabel;

    @FXML
    private Button saveButton;

    @FXML
    private Button newButton;

    @FXML
    private Button deleteButton;


    @FXML
    public void initialize() {

        idColumn.setCellValueFactory(
                new Callback<TableColumn.CellDataFeatures<Room, Integer>,
                        ObservableValue<Integer>>() {

                    @Override
                    public ObservableValue<Integer> call(
                            TableColumn.CellDataFeatures<Room, Integer> c) {

                        return new ReadOnlyObjectWrapper<Integer>(
                                c.getValue().getRoomId());
                    }
                }
        );

        numberColumn.setCellValueFactory(
                new Callback<TableColumn.CellDataFeatures<Room, String>,
                        ObservableValue<String>>() {

                    @Override
                    public ObservableValue<String> call(
                            TableColumn.CellDataFeatures<Room, String> c) {

                        return new ReadOnlyStringWrapper(
                                c.getValue().getRoomNumber());
                    }
                }
        );

        typeColumn.setCellValueFactory(
                new Callback<TableColumn.CellDataFeatures<Room, String>,
                        ObservableValue<String>>() {

                    @Override
                    public ObservableValue<String> call(
                            TableColumn.CellDataFeatures<Room, String> c) {

                        return new ReadOnlyStringWrapper(
                                c.getValue().getType().name());
                    }
                }
        );

        typeCombo.setItems(
                FXCollections.observableArrayList(RoomType.values()));

        filteredRooms = new FilteredList<Room>(
                rooms, new Predicate<Room>() {

            @Override
            public boolean test(Room room) {
                return true;
            }
        });

        SortedList<Room> sortedRooms = new SortedList<Room>(filteredRooms);

        sortedRooms.comparatorProperty().bind(
                roomTable.comparatorProperty());

        roomTable.setItems(sortedRooms);

        roomTable.setPlaceholder(new Label("No rooms to show."));

        bindVisibleWhenNotEmpty(messageLabel);
        bindVisibleWhenNotEmpty(formMessageLabel);

        messageLabel.setText("");
        formMessageLabel.setText("");

        searchField.textProperty().addListener(
                new ChangeListener<String>() {

                    @Override
                    public void changed(ObservableValue<? extends String> obs,
                                        String oldText, String newText) {

                        applyFilter(newText);
                        updateCount();
                    }
                });

        roomTable.getSelectionModel().selectedItemProperty().addListener(
                new ChangeListener<Room>() {

                    @Override
                    public void changed(ObservableValue<? extends Room> obs,
                                        Room oldRoom, Room newRoom) {

                        showRoomInForm(newRoom);
                    }
                });

        showRoomInForm(null);
        loadRooms(null, null);
    }


    @FXML
    private void handleRefresh() {

        Room selected = roomTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            loadRooms(null, null);
        } else {
            loadRooms(selected.getRoomId(), null);
        }
    }


    @FXML
    private void handleNew() {

        roomTable.getSelectionModel().clearSelection();

        showRoomInForm(null);

        roomNumberField.requestFocus();
    }


    @FXML
    private void handleSave() {

        formMessageLabel.setText("");
        messageLabel.setText("");

        Room selected = roomTable.getSelectionModel().getSelectedItem();

        boolean editing = selected != null;

        int id = 0;

        if (editing) {
            id = selected.getRoomId();
        }

        Room room;

        try {

            room = new Room(
                    id,
                    roomNumberField.getText(),
                    typeCombo.getValue()
            );

        } catch (IllegalArgumentException e) {

            showFormError(e.getMessage());
            return;
        }

        setBusy(true);

        try {

            List<Room> allRooms = roomDAO.getAllRooms();

            for (Room other : allRooms) {

                if (other.getRoomId() != room.getRoomId()
                        && other.getRoomNumber().equalsIgnoreCase(
                        room.getRoomNumber())) {

                    throw new UserMessageException(
                            "Another room already has this number.");
                }
            }

            if (editing) {

                if (!roomDAO.updateRoom(room)) {

                    throw new UserMessageException(
                            "This room no longer exists. Please refresh the list.");
                }

            } else {

                if (!roomDAO.addRoom(room)) {

                    throw new UserMessageException(
                            "The room could not be added.");
                }
            }

            searchField.clear();

            if (editing) {
                loadRooms(room.getRoomId(), "Room updated.");
            } else {
                loadRooms(room.getRoomId(), "Room added.");
            }

        } catch (Exception e) {

            showFormError(ErrorMessages.friendly(e));

        } finally {

            setBusy(false);
        }
    }


    @FXML
    private void handleDelete() {

        Room selected = roomTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            return;
        }

        Alert confirm = new Alert(
                Alert.AlertType.CONFIRMATION,
                "Delete room " + selected.getRoomNumber()
                        + "? This cannot be undone.",
                ButtonType.YES,
                ButtonType.NO
        );

        confirm.setHeaderText(null);
        confirm.setTitle("Delete room");

        Optional<ButtonType> answer = confirm.showAndWait();

        if (answer.isEmpty() || answer.get() != ButtonType.YES) {
            return;
        }

        setBusy(true);
        formMessageLabel.setText("");

        try {

            boolean deleted = roomDAO.deleteRoom(selected.getRoomId());

            if (deleted) {
                loadRooms(null, "Room deleted.");
            } else {
                loadRooms(null, "This room no longer exists.");
            }

        } catch (Exception e) {

            showFormError(ErrorMessages.friendly(e));

        } finally {

            setBusy(false);
        }
    }


    private void loadRooms(Integer selectId, String successMessage) {

        refreshButton.setDisable(true);

        try {

            rooms.setAll(roomDAO.getAllRooms());

            updateCount();

            if (selectId != null) {

                for (Room room : roomTable.getItems()) {

                    if (room.getRoomId() == selectId) {

                        roomTable.getSelectionModel().select(room);
                        roomTable.scrollTo(room);

                        break;
                    }
                }

            } else {

                showRoomInForm(null);
            }

            if (successMessage != null) {
                showMessage(successMessage, false);
            }

        } catch (Exception e) {

            showMessage(
                    "The room list could not be loaded. "
                            + "Please check the database connection and press Refresh.",
                    true
            );

        } finally {

            refreshButton.setDisable(false);
        }
    }


    private void showRoomInForm(Room room) {

        formMessageLabel.setText("");

        if (room == null) {

            formTitleLabel.setText("New room");
            saveButton.setText("Add Room");

            deleteButton.setDisable(true);

            roomNumberField.clear();
            typeCombo.setValue(null);

        } else {

            formTitleLabel.setText("Edit room");
            saveButton.setText("Save Changes");

            deleteButton.setDisable(false);

            roomNumberField.setText(room.getRoomNumber());
            typeCombo.setValue(room.getType());
        }
    }


    private void applyFilter(final String text) {

        filteredRooms.setPredicate(new Predicate<Room>() {

            @Override
            public boolean test(Room room) {

                String query = "";

                if (text != null) {
                    query = text.trim().toLowerCase(Locale.ROOT);
                }

                return query.isEmpty()
                        || String.valueOf(room.getRoomId()).equals(query)
                        || room.getRoomNumber().toLowerCase(Locale.ROOT)
                        .contains(query)
                        || room.getType().name().toLowerCase(Locale.ROOT)
                        .contains(query);
            }
        });
    }


    private void updateCount() {

        int shown = filteredRooms.size();
        int total = rooms.size();

        if (shown == total) {

            countLabel.setText(total + " rooms");

        } else {

            countLabel.setText(shown + " of " + total + " rooms");
        }
    }


    private void setBusy(boolean busy) {

        saveButton.setDisable(busy);
        newButton.setDisable(busy);

        deleteButton.setDisable(
                busy || roomTable.getSelectionModel().getSelectedItem() == null
        );
    }


    private void showFormError(String text) {

        formMessageLabel.setText(text);
    }


    private void showMessage(String text, boolean error) {

        messageLabel.getStyleClass().removeAll(
                "error-label",
                "success-label"
        );

        if (error) {
            messageLabel.getStyleClass().add("error-label");
        } else {
            messageLabel.getStyleClass().add("success-label");
        }

        messageLabel.setText(text);
    }


    private static void bindVisibleWhenNotEmpty(Label label) {

        label.managedProperty().bind(
                label.textProperty().isNotEmpty());

        label.visibleProperty().bind(
                label.textProperty().isNotEmpty());
    }
}
