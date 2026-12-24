package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.event.Event;
import com.example.nonprofitmanagementsystem.event.EventType;
import com.example.nonprofitmanagementsystem.facade.NonProfitSystemFacade;
import com.example.nonprofitmanagementsystem.user.Administrator;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

// New event, or edit an existing one. Editing only changes name, description, date/time and location
// (what EventManager.updateEvent supports); type, capacity and required skills are fixed after creation.
public class EventDialogController extends DialogController {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    @FXML private TextField nameField;
    @FXML private ComboBox<EventType> typeBox;
    @FXML private DatePicker datePicker;
    @FXML private TextField timeField;
    @FXML private TextField locationField;
    @FXML private TextField capacityField;
    @FXML private TextField skillsField;
    @FXML private TextArea descriptionArea;
    @FXML private Label messageLabel;

    private final NonProfitSystemFacade facade = NonProfitSystemFacade.getInstance();
    private Event editing;     // null when creating
    private Event savedEvent;

    @FXML
    private void initialize() {
        typeBox.getItems().setAll(EventType.values());
    }

    // Edit mode: fills the form and locks the fields that can't change
    public void setEvent(Event event) {
        editing = event;
        nameField.setText(event.getEventName());
        typeBox.setValue(event.getEventType());
        datePicker.setValue(event.getEventDate().toLocalDate());
        timeField.setText(event.getEventDate().toLocalTime().format(TIME));
        locationField.setText(event.getLocation());
        capacityField.setText(String.valueOf(event.getCapacity()));
        skillsField.setText(String.join(", ", event.getRequiredSkills()));
        descriptionArea.setText(event.getDescription());

        typeBox.setDisable(true);
        capacityField.setDisable(true);
        skillsField.setDisable(true);
        messageLabel.setStyle("");
        messageLabel.setText("Type, capacity and required skills can't be changed after the event is created.");
    }

    public Event getSavedEvent() {
        return savedEvent;
    }

    @FXML
    private void onSave() {
        try {
            String name = required(nameField.getText(), "Name");
            String location = required(locationField.getText(), "Location");
            String description = descriptionArea.getText() == null ? "" : descriptionArea.getText().trim();
            LocalDateTime date = readDateTime();
            Administrator admin = (Administrator) facade.getCurrentUser();

            if (editing == null) {
                if (typeBox.getValue() == null) throw new IllegalArgumentException("Please choose a type");
                int capacity = Ui.parseInt(capacityField.getText(), "Capacity");
                savedEvent = facade.createEvent(name, description, typeBox.getValue(), date, location, capacity,
                        Ui.splitList(skillsField.getText()), admin);
            } else {
                if (!facade.getEventManager().updateEvent(editing.getEventId(), name, description, date, location, admin)) {
                    throw new IllegalArgumentException("The date and time must be in the future, "
                            + "and the event must not be cancelled or completed.");
                }
                savedEvent = editing;
            }
            closeSaved();
        } catch (RuntimeException e) {
            Ui.showError(messageLabel, e.getMessage());
        }
    }

    private LocalDateTime readDateTime() {
        if (datePicker.getValue() == null) throw new IllegalArgumentException("Please choose a date");
        String time = required(timeField.getText(), "Time");
        try {
            return LocalDateTime.of(datePicker.getValue(), LocalTime.parse(time, TIME));
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Time must be HH:mm, e.g. 14:30");
        }
    }

    private static String required(String text, String field) {
        if (text == null || text.isBlank()) throw new IllegalArgumentException(field + " is required");
        return text.trim();
    }
}
