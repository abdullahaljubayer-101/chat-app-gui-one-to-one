package chat;

import java.io.IOException;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class ChatController implements Connection.Listener {

    private Connection connection;

    @FXML
    private Label status;

    @FXML
    private ScrollPane scrollPane;

    @FXML
    private VBox messages;

    @FXML
    private TextField field;

    @FXML
    private Button sendButton;

    public void open(Connection newConnection) {
        connection = newConnection;

        // Always show the newest message.
        messages.heightProperty().addListener((property, oldHeight, newHeight) -> scrollPane.setVvalue(1));
    }

    public void close() {
        connection.close();
    }

    @FXML
    void leave() throws IOException {
        close();
        Main.showStart("");
    }

    @FXML
    void send() {
        String text = field.getText().strip();

        if (!text.isEmpty() && connection.send(text)) {
            addMessage(text, "mine", Pos.CENTER_RIGHT);
            field.clear();
        }

        field.requestFocus();
    }

    // The connection works in its own thread, but only the JavaFX thread may change the window.

    @Override
    public void onWaiting(String text) {
        Platform.runLater(() -> showStatus(text, false));
    }

    @Override
    public void onConnected() {
        Platform.runLater(() -> {
            showStatus("Connected", true);
            field.requestFocus();
        });
    }

    @Override
    public void onLeft() {
        Platform.runLater(() -> {
            showStatus("The other person left.", false);
            addMessage("The other person left.", "note", Pos.CENTER);
        });
    }

    @Override
    public void onMessage(String text) {
        Platform.runLater(() -> addMessage(text, "theirs", Pos.CENTER_LEFT));
    }

    @Override
    public void onFailed(String problem) {
        Platform.runLater(() -> {
            try {
                Main.showStart(problem);
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        });
    }

    private void showStatus(String text, boolean connected) {
        status.setText(text);
        status.getStyleClass().remove("connected");

        if (connected)
            status.getStyleClass().add("connected");

        field.setDisable(!connected);
        sendButton.setDisable(!connected);
    }

    private void addMessage(String text, String style, Pos side) {
        Label bubble = new Label(text);
        bubble.setWrapText(true);
        bubble.maxWidthProperty().bind(messages.widthProperty().multiply(0.75));
        bubble.getStyleClass().addAll("bubble", style);

        HBox row = new HBox(bubble);
        row.setAlignment(side);
        messages.getChildren().add(row);
    }
}
