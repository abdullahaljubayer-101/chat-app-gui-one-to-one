package chat;

import java.io.IOException;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

public class StartController {

    @FXML
    private TextField address;

    @FXML
    private Label problem;

    public void showProblem(String text) {
        problem.setText(text);
    }

    @FXML
    void start() throws IOException {
        Main.startChat();
    }

    @FXML
    void join() throws IOException {
        String text = address.getText().strip();

        // An empty address means the same computer.
        Main.joinChat(text.isEmpty() ? "localhost" : text);
    }
}
