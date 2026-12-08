package com.atamoto.client.controller;

import com.atamoto.client.service.AuthService;
import com.atamoto.client.ui.AsyncTaskRunner;
import com.atamoto.client.ui.ErrorMessageResolver;
import com.atamoto.client.ui.ScreenNavigator;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

public class LoginController {

    private static final int MIN_PASSWORD_LENGTH = 8;

    private final AuthService authService;
    private final AsyncTaskRunner taskRunner;
    private final ErrorMessageResolver errorResolver;
    private final ScreenNavigator navigator;

    private TextField emailField;
    private PasswordField passwordField;
    private Button loginButton;
    private Button registerButton;
    private Label message;

    public LoginController(
            AuthService authService,
            AsyncTaskRunner taskRunner,
            ErrorMessageResolver errorResolver,
            ScreenNavigator navigator
    ) {
        this.authService = authService;
        this.taskRunner = taskRunner;
        this.errorResolver = errorResolver;
        this.navigator = navigator;
    }

    public Parent createView() {
        Label title = new Label("ATAMoto");
        title.setStyle(
                "-fx-font-size: 32px;"
                        + "-fx-font-weight: bold;"
                        + "-fx-text-fill: #1e3a5f;"
        );

        Label subtitle = new Label("System zarządzania sprzedażą samochodów");

        emailField = new TextField();
        emailField.setPromptText("Adres e-mail");
        emailField.setMaxWidth(300);

        passwordField = new PasswordField();
        passwordField.setPromptText("Hasło");
        passwordField.setMaxWidth(300);

        loginButton = new Button("Zaloguj się");
        loginButton.setMaxWidth(300);
        loginButton.setOnAction(event -> submit(false));

        registerButton = new Button("Zarejestruj się");
        registerButton.setMaxWidth(300);
        registerButton.setOnAction(event -> submit(true));

        message = new Label();
        message.setWrapText(true);
        message.setMaxWidth(350);

        VBox root = new VBox(
                15,
                title,
                subtitle,
                emailField,
                passwordField,
                loginButton,
                registerButton,
                message
        );

        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(30));
        root.setStyle("-fx-background-color: #f4f7fb;");

        return root;
    }

    private void submit(boolean register) {
        String email = emailField.getText().trim();
        String password = passwordField.getText();

        String validationError = validate(email, password, register);

        if (validationError != null) {
            message.setText(validationError);
            return;
        }

        setBusy(true);
        message.setText("Łączenie z serwerem...");

        taskRunner.run(
                () -> register
                        ? authService.register(email, password)
                        : authService.login(email, password),
                session -> {
                    setBusy(false);
                    navigator.showDashboard(session);
                },
                error -> {
                    setBusy(false);
                    message.setText("Błąd: " + errorResolver.resolve(error));
                }
        );
    }

    private String validate(String email, String password, boolean register) {
        if (email.isBlank() || password.isBlank()) {
            return "Uzupełnij e-mail i hasło.";
        }

        if (!email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
            return "Podaj poprawny adres e-mail.";
        }

        if (register && password.length() < MIN_PASSWORD_LENGTH) {
            return "Hasło musi mieć co najmniej "
                    + MIN_PASSWORD_LENGTH + " znaków.";
        }

        if (register && password.length() > 72) {
            return "Hasło nie może mieć więcej niż 72 znaki.";
        }

        return null;
    }

    private void setBusy(boolean busy) {
        loginButton.setDisable(busy);
        registerButton.setDisable(busy);
    }
}
