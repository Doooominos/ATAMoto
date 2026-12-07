package com.atamoto.client.ui;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;

public class AlertService {

    public void showError(String title, String message) {
        show(Alert.AlertType.ERROR, title, message == null ? "Nieznany błąd." : message);
    }

    public void showInformation(String title, String message) {
        show(Alert.AlertType.INFORMATION, title, message);
    }

    public boolean confirm(String title, String header, String content) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);

        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(content);

        return alert.showAndWait()
                .filter(button -> button == ButtonType.OK)
                .isPresent();
    }

    private void show(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);

        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.setContentText(message);

        alert.showAndWait();
    }
}
