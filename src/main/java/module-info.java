module chat {
    requires javafx.controls;
    requires javafx.fxml;

    exports chat;
    opens chat to javafx.fxml;
}
