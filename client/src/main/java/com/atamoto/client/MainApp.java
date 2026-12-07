package com.atamoto.client;

import com.atamoto.client.config.ClientConfig;
import com.atamoto.client.dto.AuthResponse;
import com.atamoto.client.ui.ScreenNavigator;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class MainApp extends Application implements ScreenNavigator {

    private AppContainer container;
    private Stage stage;

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        this.container = new AppContainer(ClientConfig.fromEnvironment());

        showLogin();

        stage.setTitle("ATAMoto - System sprzedaży samochodów");
        stage.setMinWidth(1000);
        stage.setMinHeight(650);
        stage.show();
    }

    @Override
    public void showLogin() {
        stage.setScene(new Scene(
                container.createLoginController(this).createView(),
                700,
                500
        ));
    }

    @Override
    public void showDashboard(AuthResponse session) {
        stage.setScene(new Scene(
                container.createDashboardController(this).createView(session),
                1250,
                750
        ));
    }

    @Override
    public void stop() {
        container.close();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
