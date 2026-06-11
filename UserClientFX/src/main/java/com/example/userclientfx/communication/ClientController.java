package com.example.userclientfx.communication;

import com.example.userclientfx.SecondaryController;
import com.example.userclientfx.communication.models.UserSessionInfo;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;

import static com.example.userclientfx.SecondaryController.WSCreateSession;
import static com.example.userclientfx.SecondaryController.WSJoinSession;

/**
 * Controller for the start screen of the collaborative text editor application.
 * Handles initial actions like creating a new document, importing a file, or joining a session.
 */
public class ClientController implements Initializable {

    @FXML private Button newDocumentButton;
    @FXML private Button browseButton;
    @FXML private Button joinSessionButton;
    @FXML private TextField sessionCodeField;
    @FXML private ImageView logoImage;
    @FXML private ImageView featureImage1;
    @FXML private ImageView featureImage2;

    private static final String SERVER_URL = "ws://localhost:8081"; // Default server URL

    /**
     * Initializes the controller.
     */
    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        // Try to load images if available
        try {
            if (logoImage != null && logoImage.getImage() == null) {
                logoImage.setImage(new Image(getClass().getResourceAsStream("../../../images/logo.png")));
            }
            if (featureImage1 != null && featureImage1.getImage() == null) {
                featureImage1.setImage(new Image(getClass().getResourceAsStream("../../../images/feature1.png")));
            }
            if (featureImage2 != null && featureImage2.getImage() == null) {
                featureImage2.setImage(new Image(getClass().getResourceAsStream("../../../images/feature2.png")));
            }
        } catch (Exception e) {
            System.err.println("Error loading images: " + e.getMessage());
        }

        // Register this controller with the SecondaryController
        SecondaryController.setClientController(this);
    }

    /**
     * Handles the "New Document" button action.
     * Creates a new blank document and opens the editor screen.
     */
    @FXML
    public void handleNewDocument() {
        WSCreateSession(null);
    }

    /**
     * Handles the "Browse" button action.
     * Opens a file chooser to import a text file.
     */
    @FXML
    public void handleBrowse() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Import Text File");
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Text Files", "*.txt")
        );

        Stage stage = (Stage) browseButton.getScene().getWindow();
        File file = fileChooser.showOpenDialog(stage);

        if (file != null) {
            try {
                // Load the file content
                String content = readFile(file);

//                // Create the editor screen first
//                FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/userclientfx/EditorScreen.fxml"));
//                Parent root = loader.load();
//
//                // Get the controller and set initial content
//                EditorController editorController = loader.getController();
//                SecondaryController.setEditorController(editorController);
//                editorController.setupAsEditor();
//
//                // Switch to the editor screen
//                Stage currentStage = (Stage) browseButton.getScene().getWindow();
//                Scene scene = new Scene(root, 1000, 700);
//                currentStage.setScene(scene);
//                currentStage.setTitle("Collaborative Text Editor - " + file.getName());
//                currentStage.setMaximized(true);
//                currentStage.show();

                // Now create the session and load the content
                WSCreateSession(content);

//                // Use a small delay to ensure everything is initialized
//                javafx.application.Platform.runLater(() -> {
//                    try {
//                        editorController.importContent(content);
//                    } catch (Exception e) {
//                        showAlert("Import Error", "Failed to load content: " + e.getMessage());
//                    }
//                });

            } catch (IOException e) {
                showAlert("Import Error", "Failed to read the file: " + e.getMessage());
            }
        }
    }

    /**
     * Handles the "Join Session" button action.
     * Validates the session code and connects to an existing session.
     */
    @FXML
    public void handleJoinSession() {
        String sessionCode = sessionCodeField.getText().trim();

        if (sessionCode.isEmpty()) {
            showAlert("Input Error", "Please enter a session code.");
            return;
        }

        // Join the session via WebSocket
        WSJoinSession(sessionCode);
    }

    /**
     * Opens the editor window with the session information received from the server
     */
    public void openWindow(UserSessionInfo info) throws IOException {
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/com/example/userclientfx/EditorScreen.fxml"));
        Parent root = loader.load();

        // Get the editor controller and pass session info
        EditorController editorController = loader.getController();
        SecondaryController.setEditorController(editorController);
        editorController.setSessionInfo(info);

        // Switch to the editor screen
        Stage stage = (Stage) joinSessionButton.getScene().getWindow();
        stage.setScene(new Scene(root, 1000, 700));
        stage.setTitle("Collaborative Text Editor - Session " + info.getSessionId());
        stage.setMaximized(true);
        stage.show();
    }

    /**
     * Reads a file and returns its content.
     */
    private String readFile(File file) throws IOException {
        StringBuilder content = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                content.append(line).append("\n");
            }
        }
        return content.toString();
    }

    /**
     * Shows an alert dialog.
     */
    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setContentText(message);
        alert.showAndWait();
    }
}