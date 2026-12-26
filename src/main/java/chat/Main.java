package chat;

import java.io.IOException;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class Main extends Application {

    private static final String DEFAULT_PORT = "1234";

    private static Stage window;
    private static int port;
    private static ChatController openChat;

    @Override
    public void start(Stage stage) throws IOException {
        window = stage;
        port = Integer.parseInt(getParameters().getNamed().getOrDefault("port", DEFAULT_PORT));

        stage.setMinWidth(340);
        stage.setMinHeight(420);

        // The live demo opens both sides of the chat directly. Everybody else starts on the first screen.
        switch (getParameters().getNamed().getOrDefault("open", "")) {
            case "server" -> startChat();
            case "client" -> joinChat("localhost");
            default -> showStart("");
        }

        stage.show();
    }

    @Override
    public void stop() {
        if (openChat != null)
            openChat.close();
    }

    public static void showStart(String problem) throws IOException {
        openChat = null;
        StartController start = show("start.fxml", "Chat");
        start.showProblem(problem);
    }

    // This side waits for the other person.
    public static void startChat() throws IOException {
        openChat = show("chat.fxml", "Chat: server");
        openChat.open(Connection.waitForOther(port, openChat));
    }

    // This side connects to the person who is waiting.
    public static void joinChat(String address) throws IOException {
        openChat = show("chat.fxml", "Chat: client");
        openChat.open(Connection.join(address, port, openChat));
    }

    private static <T> T show(String file, String title) throws IOException {
        FXMLLoader loader = new FXMLLoader(Main.class.getResource(file));

        if (window.getScene() == null)
            window.setScene(new Scene(loader.load(), 440, 600));
        else
            window.getScene().setRoot(loader.load());

        window.setTitle(title);

        return loader.getController();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
