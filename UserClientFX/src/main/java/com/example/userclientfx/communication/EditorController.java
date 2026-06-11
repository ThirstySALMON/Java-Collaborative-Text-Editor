package com.example.userclientfx.communication;

import com.example.userclientfx.CRDT;
import com.example.userclientfx.Operation;
import com.example.userclientfx.SecondaryController;
import com.example.userclientfx.treeNode;
import com.example.userclientfx.communication.models.UserSessionInfo;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.*;
import java.net.URL;
import java.time.Instant;
import java.util.*;

/**
 * Controller for the editor screen of the collaborative text editor application.
 * Handles all UI interactions and manages the connection to the collaboration server.
 */
public class EditorController implements Initializable {


    // UI Components

    @FXML private TextField viewercountfield;
    @FXML private TextArea documentTextArea;
    @FXML private TextField editorCodeField;
    @FXML private TextField viewerCodeField;
    @FXML private ListView<String> activeUsersListView;
    @FXML private Label connectionStatusLabel;
    @FXML private Label cursorPositionLabel;
    private String content;
    // CRDT and collaboration management
    private CRDT my_Tree;
    private Stack<Operation> undoStack = new Stack<>();
    private Stack<Operation> redoStack = new Stack<>();
    private boolean isEditor = true;
    private boolean isInitialLoad = true;
    private boolean isRemoteOperation = false;
    private boolean programmaticUpdate = false; // guards the caret listener while we rewrite the text area
    private int userID;
    private String currentUserId; // String representation for UI
    private int caretPosition = 0;
    public void Apply_net_op(Operation op , CRDT my_Tree ){
        // we already applied our own edits locally, so ignore the echo
        if (op.getUserID() == userID) {
            return;
        }

        // apply the remote edit; nudge our caret if it landed before us
        switch (op.getOp()) {
            case 0: { // remote insert
                my_Tree.unpack(op);
                int pos = my_Tree.visibleIndexOf(op.getUserID() + op.getTimestamp());
                if (pos >= 0 && pos < caretPosition) caretPosition++;
                break;
            }
            case 1: { // remote delete
                int pos = my_Tree.visibleIndexOf(op.getParentID()); // before deletion
                my_Tree.unpack(op);
                if (pos >= 0 && pos < caretPosition) caretPosition--;
                break;
            }
            case 3: { // remote undelete (their undo of a delete / redo of an insert)
                my_Tree.unpack(op);
                int pos = my_Tree.visibleIndexOf(op.getParentID());
                if (pos >= 0 && pos < caretPosition) caretPosition++;
                break;
            }
            default: // paste and anything else
                my_Tree.unpack(op);
        }
        refreshTextArea();
    }

    public void importt(String content){
        if (content != null && !content.isEmpty()) {
            for (int i = 0; i < content.length(); i++) {
                char ch = content.charAt(i);
                // keep printable chars plus newlines/tabs, drop other control chars
                if (ch < 32 && ch != '\n' && ch != '\t') continue;
                insertCharLocally(ch);
            }
        }
        refreshTextArea();
    }
    public void apply_net_history(List<Operation> ops, CRDT myTree) {
        for (Operation op : ops) {
            Apply_net_op(op, myTree);
        }
    }

    public void setViewercountfield(int count){
        viewercountfield.setText(String.valueOf(count));
    }
    public void incrementViewercountfield(){
        int count = Integer.parseInt(viewercountfield.getText());
        viewercountfield.setText(String.valueOf(count+1));
    }
    public void decrementViewercountfield(){
        int count = Integer.parseInt(viewercountfield.getText());
        viewercountfield.setText(String.valueOf(count-1));
    }

    /**
     * Initializes the controller.
     */
    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        // userID is baked into every node id, so it has to be unique per client.
        // wide range, and skip 0 (WSSendOperation treats 0 as "not set").
        userID = 1 + new Random().nextInt(Integer.MAX_VALUE - 1);
        currentUserId = String.valueOf(userID);

        // Initialize CRDT with our user ID

        my_Tree = new CRDT(userID);
        SecondaryController.set_Tree(my_Tree);
        // Connect text area with cursor position tracking
        setupTextAreaListeners();

        SecondaryController.setEditorController(this);
    }


    private void setupTextAreaListeners() {

        // 1. Printable characters
        documentTextArea.addEventFilter(KeyEvent.KEY_TYPED, evt -> {
            if (!isEditor) return;                             // viewers cannot type
            String txt = evt.getCharacter();
            if (txt.isEmpty() || txt.charAt(0) < 32) return;   // control chars → skip
            evt.consume();
            insertCharLocally(txt.charAt(0));
        });

        // 2. BACK_SPACE / ENTER / UNDO / REDO
        documentTextArea.addEventFilter(KeyEvent.KEY_PRESSED, evt -> {
            int idx = documentTextArea.getCaretPosition();

            switch (evt.getCode()) {

                case ENTER:
                    if (!isEditor) return;
                    evt.consume();
                    insertCharLocally('\n');
                    return;

                case BACK_SPACE:
                    if (!isEditor) return;
                    evt.consume();
                    deleteCharLocally();
                    return;

                case DELETE:
                    System.out.printf("Key pressed: DELETE at index: %d%n", idx);
                    evt.consume();
                    return;

                case Z:  // Ctrl+Z  (UNDO)  or  Ctrl+Shift+Z (REDO)
                    if (evt.isControlDown() && !evt.isShiftDown()) {
                        System.out.printf("Key pressed: UNDO (Ctrl+Z) at index: %d%n", idx);
                        handleUndo();
                        evt.consume();
                    } else if (evt.isControlDown() && evt.isShiftDown()) {
                        System.out.printf("Key pressed: REDO (Ctrl+Shift+Z) at index: %d%n", idx);
                        handleRedo();
                        evt.consume();
                    }
                    return;

                case Y:  // Ctrl+Y  (REDO)
                    if (evt.isControlDown()) {
                        System.out.printf("Key pressed: REDO (Ctrl+Y) at index: %d%n", idx);
                        handleRedo();
                        evt.consume();
                    }
                    return;

                case V:
                    if (evt.isControlDown()) {
                        evt.consume();
                        if (!isEditor) return;
                        String clip = Clipboard.getSystemClipboard().getString();
                        if (clip != null && !clip.isEmpty()) {
                            pasteLocally(clip);
                        }
                    }
                    return;

                case A:
                    if (evt.isControlDown()) {
                        evt.consume();
                    }
                    return;

                default:
                    //else
            }
        });
        
        // follow the caret when the user moves it (click / arrows), but not when
        // we move it ourselves during a redraw
        documentTextArea.caretPositionProperty().addListener((obs, o, n) -> {
            if (programmaticUpdate) return;
            caretPosition = n.intValue();
            updateCursorLabel(caretPosition);
        });

    }

    // insert at the caret: apply to the tree first so the next key sees it, then
    // send it out. doing it locally (instead of waiting for the server echo) is
    // what stops fast typing from coming out scrambled.
    private void insertCharLocally(char ch) {
        int idx = caretPosition;
        treeNode parent = my_Tree.findIndex(idx);
        String parentID = parent == null ? "0" : parent.getID();
        Operation op = my_Tree.pack(0, parentID, userID, my_Tree.nextTimestamp(), null, ch);
        my_Tree.unpack(op);          // apply locally first
        caretPosition = idx + 1;
        refreshTextArea();
        recordForUndo(op);
        SecondaryController.WSSendOperation(op);
    }

    // backspace: remove the char left of the caret
    private void deleteCharLocally() {
        int idx = caretPosition;
        if (idx <= 0) return;
        treeNode target = my_Tree.findIndex(idx);
        if (target == null) return;
        Operation op = my_Tree.pack(1, target.getID(), userID, my_Tree.nextTimestamp(), null, ' ');
        my_Tree.unpack(op);          // apply locally first
        caretPosition = idx - 1;
        refreshTextArea();
        recordForUndo(op);
        SecondaryController.WSSendOperation(op);
    }

    // paste = just insert each char in order
    private void pasteLocally(String text) {
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch < 32 && ch != '\n' && ch != '\t') continue; // skip control chars
            insertCharLocally(ch);
        }
    }

    // redraw the text area from the tree and put the caret back
    private void refreshTextArea() {
        programmaticUpdate = true;
        try {
            String text = my_Tree.getText();
            documentTextArea.setText(text);
            if (caretPosition < 0) caretPosition = 0;
            if (caretPosition > text.length()) caretPosition = text.length();
            documentTextArea.positionCaret(caretPosition);
        } finally {
            programmaticUpdate = false;
        }
        updateCursorLabel(caretPosition);
    }



    //     Checks if a character is printable
    private boolean isPrintableChar(char c) {
        Character.UnicodeBlock block = Character.UnicodeBlock.of(c);

        return (!Character.isISOControl(c))          // not a control char
                && c != '\uFFFF'                      // not CHAR_UNDEFINED
                && block != null                      // belongs to a block
                && block != Character.UnicodeBlock.SPECIALS;  // not “Specials”
    }


    /**
     * Updates the text area content from the CRDT
     */
    private void updateTextAreaFromCRDT() {

         String text = my_Tree.getText();
        documentTextArea.setText(text);
        // Try to restore caret position
        if (caretPosition < 0) caretPosition = 0;
        if (caretPosition > text.length()) caretPosition = text.length();
        documentTextArea.positionCaret(caretPosition);

    }


    /**
     * Updates the cursor position label
     */
    public void set_Tree(CRDT tree){
        my_Tree = tree;
        System.out.println("Tree set for editor");
    }
    private void updateCursorLabel(int position) {
        try {
            String text = documentTextArea.getText();
            if (text == null || text.isEmpty() || position < 0) {
                cursorPositionLabel.setText("Line 1, Column 1");
                return;
            }

            String beforeCursor = position <= text.length() ? text.substring(0, position) : text;
            int line = 1;
            int lastNewLine = -1;

            for (int i = 0; i < beforeCursor.length(); i++) {
                if (beforeCursor.charAt(i) == '\n') {
                    line++;
                    lastNewLine = i;
                }
            }

            int column = position - lastNewLine;
            cursorPositionLabel.setText("Line " + line + ", Column " + column);
        } catch (Exception e) {
            System.err.println("Error updating cursor position: " + e.getMessage());
            cursorPositionLabel.setText("Line -, Column -");
        }
    }

    /**
     * Sets the session information after joining or creating a session
     */
    public void setSessionInfo(UserSessionInfo info) {
        // fill sharing codes
        editorCodeField.setText(info.getEditorCode());
        viewerCodeField.setText(info.getViewerCode());

        // editor / viewer mode
        if ("editor".equalsIgnoreCase(info.getCodeType())) {
            setupAsEditor();
        } else {
            setupAsViewer();
        }

        // Convert string user ID to integer for CRDT
        try {


        } catch (NumberFormatException e) {
            System.err.println("Error parsing user ID: " + e.getMessage());
        }

        List<String> users = new ArrayList<>(info.getCurrentEditorIds());
        if (!users.contains(currentUserId)) {
            users.add(currentUserId);
        }

        updateActiveUsers(info.getCurrentEditorIds());

        // Update viewer count
        //updateViewerCount(info.getNumViewers());

        // finally connect to server (won't overwrite codes now)
        connectToServer("ws://localhost:8081/ws");
    }



    //Updates the session codes in the UI
    public void updateSessionCodes(String editorCode, String viewerCode) {
        if (editorCode != null && !editorCode.isEmpty()) {
            editorCodeField.setText(isEditor ? editorCode : "********");
        }

        if (viewerCode != null && !viewerCode.isEmpty()) {
            viewerCodeField.setText(viewerCode);
        }
    }



    /**
     * Connects to the collaboration server
     */
    public void connectToServer(String serverUrl) {
        try {
            // Set connection status
            connectionStatusLabel.setText("Connected");
            connectionStatusLabel.setStyle("-fx-text-fill: green;");
        } catch (Exception e) {
            connectionStatusLabel.setText("Disconnected");
            connectionStatusLabel.setStyle("-fx-text-fill: red;");
            showAlert("Connection Error", "Failed to connect to the server: " + e.getMessage());
        }
    }

    /**
     * Handles copying the editor code to clipboard
     */
    @FXML
    public void handleCopyEditorCode() {
        copyToClipboard(editorCodeField.getText());
        showToast("Editor code copied to clipboard");
    }

    /**
     * Handles copying the viewer code to clipboard
     */
    @FXML
    public void handleCopyViewerCode() {
        copyToClipboard(viewerCodeField.getText());
        showToast("Viewer code copied to clipboard");
    }

    /**
     * Copies text to clipboard
     */
    private void copyToClipboard(String text) {
        final Clipboard clipboard = Clipboard.getSystemClipboard();
        final ClipboardContent content = new ClipboardContent();
        content.putString(text);
        clipboard.setContent(content);
    }

    /**
     * Shows a toast-like notification
     */
    private void showToast(String message) {
        System.out.println(message);

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Notification");
        alert.setHeaderText(null);
        alert.setContentText(message);

        // Auto-close after 2 seconds
        new Thread(() -> {
            try {
                Thread.sleep(2000);
                Platform.runLater(() -> alert.close());
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }).start();

        alert.show();
    }

    private static final int MAX_HISTORY = 100;

    private void recordForUndo(Operation op) {
        undoStack.push(op);
        redoStack.clear(); // new edit kills the redo branch
        while (undoStack.size() > MAX_HISTORY) {
            undoStack.remove(0);
        }
    }

    // add == true -> bring the char back (undelete), false -> hide it (delete).
    // either way we broadcast so everyone else applies the same change.
    private void applyEffect(boolean add, String nodeID) {
        Operation op;
        if (add) {
            my_Tree.unDeleteByNode(nodeID);
            int pos = my_Tree.visibleIndexOf(nodeID);
            if (pos >= 0) caretPosition = pos + 1;
            op = new Operation(3, nodeID, userID, Instant.now().toString(), null, ' ');
        } else {
            int pos = my_Tree.visibleIndexOf(nodeID);
            my_Tree.deleteByNode(nodeID);
            if (pos >= 0) caretPosition = pos;
            op = new Operation(1, nodeID, userID, Instant.now().toString(), null, ' ');
        }
        refreshTextArea();
        SecondaryController.WSSendOperation(op);
    }

    // node an insert created, or the node a delete hit
    private String nodeIdOf(Operation op) {
        return (op.getOp() == 0) ? (op.getUserID() + op.getTimestamp()) : op.getParentID();
    }

    @FXML
    public void handleUndo() {
        if (!isEditor || undoStack.isEmpty()) return;
        Operation o = undoStack.pop();
        // undo an insert -> remove the char; undo a delete -> bring it back
        applyEffect(o.getOp() == 1, nodeIdOf(o));
        redoStack.push(o);
    }

    @FXML
    public void handleRedo() {
        if (!isEditor || redoStack.isEmpty()) return;
        Operation o = redoStack.pop();
        // redo of an insert -> bring the char back; redo of a delete -> remove it
        applyEffect(o.getOp() == 0, nodeIdOf(o));
        undoStack.push(o);
    }

    /**
     * Imports content into the editor
     * Used when opening a file from the start screen
     */
    public void importContent(String content) {
        if (!isEditor) {
            showAlert("Permission Denied", "Only editors can import content.");
            return;
        }

        // Clear the current CRDT

        // Set flag to prevent triggering change events
        isInitialLoad = true;

        // Find a parent node for the paste operation
        String parentID = "-1"; // Root node

        // Create a paste operation
        Operation pasteOp = new Operation(
                2, // 2 = Paste
                parentID,
                userID,
                Instant.now().toString(),
                content,
                '\0'
        );

        // Apply to CRDT

        // Update text in UI
        updateTextAreaFromCRDT();

        // Reset undo/redo stacks
        undoStack.clear();
        undoStack.push(pasteOp);
        redoStack.clear();

        // Send to server after a short delay
        Platform.runLater(() -> {
            SecondaryController.WSSendOperation(pasteOp);
            isInitialLoad = false;
        });
    }

    /**
     * Handles exporting a document
     */
    @FXML
    public void handleExport() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Export Text File");
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Text Files", "*.txt")
        );

        Stage stage = (Stage) documentTextArea.getScene().getWindow();
        File file = fileChooser.showSaveDialog(stage);

        if (file != null) {
            try {
                writeFile(file, my_Tree.getText());
                showToast("Document exported successfully");
            } catch (IOException e) {
                showAlert("Export Error", "Failed to save the file: " + e.getMessage());
            }
        }
    }

    /**
     * Handles creating a new document
     */
    @FXML
    public void handleNewDocument() {
        if (!isEditor) {
            showAlert("Permission Denied", "Only editors can create new documents.");
            return;
        }

        // Check if the current document has content
        if (!documentTextArea.getText().isEmpty()) {
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
            alert.setTitle("Create New Document");
            alert.setHeaderText("Unsaved Changes");
            alert.setContentText("Creating a new document will discard any unsaved changes. Continue?");

            Optional<ButtonType> result = alert.showAndWait();
            if (result.isPresent() && result.get() != ButtonType.OK) {
                return;
            }
        }

        // Clear the document by creating a new CRDT
        isInitialLoad = true;

        documentTextArea.clear();
        isInitialLoad = false;

        // Reset undo/redo stacks
        undoStack.clear();
        redoStack.clear();

        // Create a clear document operation (empty paste)
        Operation clearOp = new Operation(
                2, // 2 = Paste
                "-1", // Root
                userID,
                Instant.now().toString(),
                "", // Empty content
                '\0'
        );

        // Send to server
        SecondaryController.WSSendOperation(clearOp);
    }

    /**
     * Handles the exit action
     */
    @FXML
    public void handleExit() {
        // Check if there are unsaved changes
        if (!documentTextArea.getText().isEmpty()) {
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
            alert.setTitle("Exit Application");
            alert.setHeaderText("Unsaved Changes");
            alert.setContentText("Exiting will discard any unsaved changes. Continue?");

            Optional<ButtonType> result = alert.showAndWait();
            if (result.isPresent() && result.get() != ButtonType.OK) {
                return;
            }
        }

        // Close the window
        Stage stage = (Stage) documentTextArea.getScene().getWindow();
        stage.close();
    }

    /**
     * Handles the about action
     */
    @FXML
    public void handleAbout() {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("About");
        alert.setHeaderText("Collaborative Text Editor");
        alert.setContentText("CMPS211 Advanced Programming Techniques\nA collaborative plain text editor using CRDTs");
        alert.showAndWait();
    }

    /**
     * Shows an alert dialog
     */
    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setContentText(message);
        alert.showAndWait();
    }

    /**
     * Reads a file and returns its content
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
     * Writes content to a file
     */
    private void writeFile(File file, String content) throws IOException {
        try (FileWriter writer = new FileWriter(file)) {
            writer.write(content);
        }
    }

    /**
     * Sets up this controller for editor role
     */
    public void setupAsEditor() {
        isEditor = true;
        documentTextArea.setEditable(true);
    }

    /**
     * Sets up this controller for viewer role
     */
    public void setupAsViewer() {
        isEditor = false;
        documentTextArea.setEditable(false);
        // Hide editor code for viewers
        editorCodeField.setText("********");
    }

    /**
     * Updates the active users list
     */
    public void updateActiveUsers(List<String> users) {
        Platform.runLater(() -> {
            if (activeUsersListView != null) {
                activeUsersListView.getItems().clear();
                for (String user : users) {
                    if (user.equals(currentUserId)) {
                        activeUsersListView.getItems().add(user + " (You)");
                    } else {
                        activeUsersListView.getItems().add(user);
                    }
                }
            }
        });
    }

    /**
     * Adds a user to the active users list
     */
    public void addActiveUser(String user) {
        Platform.runLater(() -> {
            if (activeUsersListView != null) {
                // Check if user is already in the list
                boolean userExists = false;
                String userId = user;

                // Remove (You) suffix if present for comparison
                if (user.endsWith(" (You)")) {
                    userId = user.substring(0, user.length() - 6);
                }

                for (String existingUser : activeUsersListView.getItems()) {
                    String existingId = existingUser;
                    if (existingUser.endsWith(" (You)")) {
                        existingId = existingUser.substring(0, existingUser.length() - 6);
                    }

                    if (existingId.equals(userId)) {
                        userExists = true;
                        break;
                    }
                }

                if (!userExists) {
                    activeUsersListView.getItems().add(user);
                }
            }
        });
    }

    /**
     * Removes a user from the active users list
     */
    public void removeActiveUser(String user) {
        Platform.runLater(() -> {
            if (activeUsersListView != null) {
                // Find and remove the user (handle case with " (You)" suffix)
                String userToRemove = null;
                for (String existingUser : activeUsersListView.getItems()) {
                    if (existingUser.equals(user) || existingUser.equals(user + " (You)")) {
                        userToRemove = existingUser;
                        break;
                    }
                }

                if (userToRemove != null) {
                    activeUsersListView.getItems().remove(userToRemove);
                }
            }
        });
    }

    //handle paste
    @FXML
    public void handlePaste() {
    }
}