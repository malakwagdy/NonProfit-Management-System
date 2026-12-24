package com.example.nonprofitmanagementsystem.controller;

import javafx.beans.property.SimpleStringProperty;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.util.StringConverter;
import javafx.scene.Node;
import javafx.stage.FileChooser;
import com.example.nonprofitmanagementsystem.documents.Document;
import com.example.nonprofitmanagementsystem.documents.DonationReceipt;
import com.example.nonprofitmanagementsystem.documents.TaxDocument;
import com.example.nonprofitmanagementsystem.documents.VolunteerCertificate;
import com.example.nonprofitmanagementsystem.facade.NonProfitSystemFacade;
import java.io.File;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

// Small helpers shared by the controllers.
// Forms show messages in a label under the button; table pages use the popups.
public final class Ui {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm");

    private Ui() {
    }

    // ==================== Form messages (labels) ====================

    public static void showSuccess(Label label, String message) {
        label.setStyle("-fx-text-fill: green;");
        label.setText(message);
    }

    public static void showError(Label label, String message) {
        label.setStyle("-fx-text-fill: red;");
        label.setText(messageOf(message));
    }

    public static void clear(Label label) {
        label.setText("");
    }

    // ==================== Table page messages (popups) ====================

    public static void error(String message) {
        popup(Alert.AlertType.ERROR, "Error", messageOf(message));
    }

    public static void info(String message) {
        popup(Alert.AlertType.INFORMATION, "Done", message);
    }

    // Asks before something that cannot easily be taken back (cancel an event, delete a document...)
    public static boolean confirm(String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.YES, ButtonType.NO);
        alert.setHeaderText(null);
        alert.setTitle("Please confirm");
        return alert.showAndWait().orElse(ButtonType.NO) == ButtonType.YES;
    }

    private static void popup(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type, message, ButtonType.OK);
        alert.setHeaderText(null);
        alert.setTitle(title);
        alert.showAndWait();
    }

    // Some exceptions (e.g. NullPointerException) have no message
    private static String messageOf(String message) {
        return message == null || message.isBlank() ? "Something went wrong. Please check the values and try again." : message;
    }

    // ==================== Tables ====================

    // Fills a column from any value of the row, e.g. column(nameColumn, user -> user.getFullName())
    public static <T> void column(TableColumn<T, String> column, Function<T, Object> value) {
        column.setCellValueFactory(cell -> {
            Object v = value.apply(cell.getValue());
            return new SimpleStringProperty(v == null ? "" : text(v));
        });
    }

    private static String text(Object value) {
        if (value instanceof LocalDateTime) return ((LocalDateTime) value).format(DATE_TIME);
        if (value instanceof LocalDate) return ((LocalDate) value).format(DATE);
        if (value instanceof Double) return String.format("%.2f", (Double) value);
        return value.toString();
    }

    public static String format(LocalDate date) {
        return date == null ? "" : date.format(DATE);
    }

    public static String format(LocalDateTime dateTime) {
        return dateTime == null ? "" : dateTime.format(DATE_TIME);
    }

    // ==================== Combo boxes ====================

    // An entry of a filter box: a label and the value it stands for (null value = "All ...")
    public record Choice<T>(String label, T value) {
        @Override
        public String toString() {
            return label;
        }
    }

    // Fills a filter box with "All ..." followed by one entry per item, and selects "All ..."
    public static <T> void fillFilter(ComboBox<Choice<T>> box, String allLabel, java.util.Collection<T> items,
                                      Function<T, String> text) {
        box.getItems().clear();
        box.getItems().add(new Choice<>(allLabel, null));
        for (T item : items) box.getItems().add(new Choice<>(text.apply(item), item));
        box.getSelectionModel().selectFirst();
    }

    // The value of the selected filter entry, or null for "All ..."
    public static <T> T filterValue(ComboBox<Choice<T>> box) {
        Choice<T> choice = box.getValue();
        return choice == null ? null : choice.value();
    }

    // Shows each item as the given text, e.g. displayAs(volunteerBox, Volunteer::getFullName)
    public static <T> void displayAs(ComboBox<T> box, Function<T, String> text) {
        box.setConverter(new StringConverter<T>() {
            @Override
            public String toString(T item) {
                return item == null ? "" : text.apply(item);
            }

            @Override
            public T fromString(String string) {
                return null; // the boxes are not editable
            }
        });
    }

    // ==================== Text fields ====================

    // "Teaching, Driving ," -> [Teaching, Driving]
    public static List<String> splitList(String text) {
        List<String> result = new ArrayList<>();
        if (text == null) return result;
        for (String part : text.split(",")) {
            if (!part.trim().isEmpty()) result.add(part.trim());
        }
        return result;
    }

    // Throws with a readable message instead of NumberFormatException's
    public static int parseInt(String text, String fieldName) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException | NullPointerException e) {
            throw new IllegalArgumentException(fieldName + " must be a whole number");
        }
    }

    public static double parseDouble(String text, String fieldName) {
        try {
            return Double.parseDouble(text.trim());
        } catch (NumberFormatException | NullPointerException e) {
            throw new IllegalArgumentException(fieldName + " must be a number");
        }
    }

    // ==================== Documents ====================

    public static String documentName(Document document) {
        if (document instanceof DonationReceipt) return "Donation receipt";
        if (document instanceof TaxDocument) return "Tax document";
        if (document instanceof VolunteerCertificate) return "Volunteer certificate";
        return document.getDocumentType();
    }

    // Builds the text with the Template Method (generate). If the data is no longer valid,
    // falls back to the content saved when the document was created.
    public static String preview(Document document) {
        if (document == null) return "";
        try {
            return document.generate();
        } catch (RuntimeException e) {
            String saved = document.getContent();
            return saved == null || saved.isBlank() ? "This document can't be shown: " + e.getMessage() : saved;
        }
    }

    // Asks where to save, writes the file and records its path. Returns true if it was saved.
    public static boolean saveToFile(Document document, Node anyNodeOnPage) {
        if (document == null) {
            error("Please select a document first.");
            return false;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save document");
        chooser.setInitialFileName(documentName(document).replace(' ', '-') + "-" + document.getDocumentId() + ".txt");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Text files", "*.txt"));
        File file = chooser.showSaveDialog(anyNodeOnPage.getScene().getWindow());
        if (file == null) return false; // the user closed the dialog
        try {
            if (!NonProfitSystemFacade.getInstance().getDocumentManager()
                    .saveDocumentToFile(document, file.getAbsolutePath())) {
                error("The file could not be written. Please choose another location.");
                return false;
            }
            return true;
        } catch (RuntimeException e) {
            error(e.getMessage());
            return false;
        }
    }
}
