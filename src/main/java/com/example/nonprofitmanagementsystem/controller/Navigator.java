package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.config.ConfigurationManager;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.function.Consumer;

// Loads FXML views and switches what the window shows
public class Navigator {
    private static final String VIEW_PATH = "/com/example/nonprofitmanagementsystem/view/";
    private static Stage stage;

    public static void init(Stage primaryStage) {
        stage = primaryStage;
    }

    // Replaces the whole window content (login, sign up, main dashboard)
    public static void showScene(String fxml, String title) {
        stage.setScene(new Scene(loadView(fxml), 1100, 660));
        stage.setTitle(ConfigurationManager.getInstance().getOrganizationName() + " - " + title);
    }

    // Opens a form in a small window on top of the main one and waits until it closes.
    // setup runs before the window opens, to pass in what the form is about, e.g.
    //     DecisionDialogController d = Navigator.showDialog("decision-dialog.fxml", "Approve request",
    //             (DecisionDialogController c) -> c.setRequest(selected, true));
    //     if (d.isSaved()) refresh();
    public static <T extends DialogController> T showDialog(String fxml, String title, Consumer<T> setup) {
        FXMLLoader loader = new FXMLLoader(Navigator.class.getResource(VIEW_PATH + fxml));
        Parent root;
        try {
            root = loader.load();
        } catch (IOException e) {
            throw new UncheckedIOException("Could not load view: " + fxml, e);
        }
        T controller = loader.getController();
        if (setup != null) setup.accept(controller);

        Stage dialog = new Stage();
        dialog.initOwner(stage);
        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.setResizable(false);
        dialog.setTitle(title);
        dialog.setScene(new Scene(root));
        dialog.showAndWait();
        return controller;
    }

    // For forms that need nothing passed in, e.g. "New event"
    public static <T extends DialogController> T showDialog(String fxml, String title) {
        return showDialog(fxml, title, null);
    }

    // Closes the dialog that contains the given node
    public static void closeDialog(Node anyNodeInDialog) {
        ((Stage) anyNodeInDialog.getScene().getWindow()).close();
    }

    // Loads a view so it can be placed inside another one (the dashboard pages)
    public static Parent loadView(String fxml) {
        try {
            return FXMLLoader.load(Navigator.class.getResource(VIEW_PATH + fxml));
        } catch (IOException e) {
            throw new UncheckedIOException("Could not load view: " + fxml, e);
        }
    }
}
