package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.event.Event;
import com.example.nonprofitmanagementsystem.event.EventRegistration;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

// UI only for now: the page is laid out in admin-events.fxml, the logic is still to be written
public class AdminEventsController {
    @FXML private TableView<Event> eventsTable;
    @FXML private TableColumn<Event, String> nameColumn;
    @FXML private TableColumn<Event, String> typeColumn;
    @FXML private TableColumn<Event, String> dateColumn;
    @FXML private TableColumn<Event, String> locationColumn;
    @FXML private TableColumn<Event, String> registeredColumn;
    @FXML private TableColumn<Event, String> capacityColumn;
    @FXML private TableColumn<Event, String> statusColumn;
    @FXML private Label messageLabel;
    @FXML private TableView<EventRegistration> registrationsTable;
    @FXML private TableColumn<EventRegistration, String> participantColumn;
    @FXML private TableColumn<EventRegistration, String> participantRoleColumn;
    @FXML private TableColumn<EventRegistration, String> ticketColumn;
    @FXML private TableColumn<EventRegistration, String> registeredOnColumn;
    @FXML private TableColumn<EventRegistration, String> attendanceColumn;

    @FXML
    private void initialize() {
        // TODO
    }

    @FXML
    private void onNewEvent() {
        Navigator.showDialog("event-dialog.fxml", "New event");
    }

    @FXML
    private void onEditEvent() {
        Navigator.showDialog("event-dialog.fxml", "Edit event");
    }

    @FXML
    private void onMarkCompleted() {
        // TODO
    }

    @FXML
    private void onCancelEvent() {
        // TODO
    }

    @FXML
    private void onMarkAttended() {
        // TODO
    }

    @FXML
    private void onMarkAbsent() {
        // TODO
    }
}
