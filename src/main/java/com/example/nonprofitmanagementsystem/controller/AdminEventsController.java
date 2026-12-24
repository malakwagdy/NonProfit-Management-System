package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.event.Event;
import com.example.nonprofitmanagementsystem.event.EventRegistration;
import com.example.nonprofitmanagementsystem.event.EventStatus;
import com.example.nonprofitmanagementsystem.facade.NonProfitSystemFacade;
import com.example.nonprofitmanagementsystem.user.Administrator;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.util.Comparator;
import java.util.List;

// Manage Events: create, edit, complete and cancel events, and record attendance for their registrations.
// Every lifecycle action is decided by the event's current state (State pattern) and notifies its observers.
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

    private final NonProfitSystemFacade facade = NonProfitSystemFacade.getInstance();

    @FXML
    private void initialize() {
        Ui.column(nameColumn, Event::getEventName);
        Ui.column(typeColumn, Event::getEventType);
        Ui.column(dateColumn, Event::getEventDate);
        Ui.column(locationColumn, Event::getLocation);
        Ui.column(registeredColumn, Event::getRegisteredCount);
        Ui.column(capacityColumn, Event::getCapacity);
        Ui.column(statusColumn, Event::getEventStatus);

        Ui.column(participantColumn, r -> r.getParticipant().getFullName());
        Ui.column(participantRoleColumn, r -> r.getParticipant().getRole());
        Ui.column(ticketColumn, EventRegistration::getTicketNumber);
        Ui.column(registeredOnColumn, EventRegistration::getRegistrationDate);
        Ui.column(attendanceColumn, EventRegistration::getAttendanceStatus);

        eventsTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, old, event) -> showRegistrations(event));
        refresh();
    }

    // Reloads the events (soonest first) and keeps the same event selected
    private void refresh() {
        Event selected = eventsTable.getSelectionModel().getSelectedItem();
        List<Event> events = facade.getAllEvents();
        events.sort(Comparator.comparing(Event::getEventDate));
        eventsTable.getItems().setAll(events);
        eventsTable.refresh(); // the same objects may have changed (status, registered count)
        if (selected != null) {
            for (Event event : eventsTable.getItems()) {
                if (event.getEventId() == selected.getEventId()) eventsTable.getSelectionModel().select(event);
            }
        }
        showRegistrations(eventsTable.getSelectionModel().getSelectedItem());
    }

    private void showRegistrations(Event event) {
        if (event == null) {
            registrationsTable.getItems().clear();
            return;
        }
        registrationsTable.getItems().setAll(facade.getEventManager().getEventRegistrations(event.getEventId()));
        registrationsTable.refresh();
    }

    @FXML
    private void onNewEvent() {
        EventDialogController dialog = Navigator.showDialog("event-dialog.fxml", "New event");
        if (dialog.isSaved()) {
            Ui.showSuccess(messageLabel, "Event \"" + dialog.getSavedEvent().getEventName() + "\" was created.");
            refresh();
            eventsTable.getSelectionModel().select(dialog.getSavedEvent());
        }
    }

    @FXML
    private void onEditEvent() {
        Event event = selectedEvent();
        if (event == null) return;
        if (isClosed(event)) {
            Ui.error("A " + event.getEventStatus().name().toLowerCase() + " event can no longer be edited.");
            return;
        }
        EventDialogController dialog = Navigator.showDialog("event-dialog.fxml", "Edit event",
                (EventDialogController c) -> c.setEvent(event));
        if (dialog.isSaved()) {
            Ui.showSuccess(messageLabel, "Event \"" + event.getEventName() + "\" was updated. Registered people were notified.");
            refresh();
        }
    }

    @FXML
    private void onMarkCompleted() {
        Event event = selectedEvent();
        if (event == null) return;
        if (!Ui.confirm("Mark \"" + event.getEventName() + "\" as completed? It cannot be reopened.")) return;
        try {
            facade.closeEvent(event.getEventId(), currentAdmin());
            Ui.showSuccess(messageLabel, "Event \"" + event.getEventName() + "\" was marked completed.");
        } catch (RuntimeException e) {
            Ui.clear(messageLabel);
            Ui.error(e.getMessage());
        }
        refresh();
    }

    @FXML
    private void onCancelEvent() {
        Event event = selectedEvent();
        if (event == null) return;
        if (!Ui.confirm("Cancel \"" + event.getEventName() + "\"? Everyone registered will be notified, "
                + "and it cannot be reopened.")) return;
        try {
            facade.cancelEvent(event.getEventId(), currentAdmin());
            Ui.showSuccess(messageLabel, "Event \"" + event.getEventName() + "\" was cancelled.");
        } catch (RuntimeException e) {
            Ui.clear(messageLabel);
            Ui.error(e.getMessage());
        }
        refresh();
    }

    @FXML
    private void onMarkAttended() {
        recordAttendance(true);
    }

    @FXML
    private void onMarkAbsent() {
        recordAttendance(false);
    }

    private void recordAttendance(boolean attended) {
        Event event = eventsTable.getSelectionModel().getSelectedItem();
        EventRegistration registration = registrationsTable.getSelectionModel().getSelectedItem();
        if (event == null || registration == null) {
            Ui.error("Please select an event and then a registration.");
            return;
        }
        // The state refuses if the event isn't open, hasn't happened yet, or the registration was cancelled
        if (facade.getEventManager().recordAttendance(event.getEventId(), registration.getRegistrationId(), attended)) {
            Ui.showSuccess(messageLabel, registration.getParticipant().getFullName() + " was marked "
                    + (attended ? "attended." : "absent."));
        } else {
            Ui.clear(messageLabel);
            Ui.error("Attendance can't be recorded: the event must not be cancelled or completed, its date must "
                    + "have arrived, and the registration must not be cancelled.");
        }
        refresh();
    }

    private Event selectedEvent() {
        Event event = eventsTable.getSelectionModel().getSelectedItem();
        if (event == null) Ui.error("Please select an event in the table first.");
        return event;
    }

    private boolean isClosed(Event event) {
        return event.getEventStatus() == EventStatus.CANCELLED || event.getEventStatus() == EventStatus.COMPLETED;
    }

    private Administrator currentAdmin() {
        return (Administrator) facade.getCurrentUser();
    }
}
