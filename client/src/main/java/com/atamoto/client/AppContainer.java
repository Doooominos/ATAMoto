package com.atamoto.client;

import com.atamoto.client.api.ApiClient;
import com.atamoto.client.api.FileApiClient;
import com.atamoto.client.config.ClientConfig;
import com.atamoto.client.controller.CarDialogController;
import com.atamoto.client.controller.DashboardController;
import com.atamoto.client.controller.LoginController;
import com.atamoto.client.service.AuthService;
import com.atamoto.client.service.AuthTokenManager;
import com.atamoto.client.service.CarClientService;
import com.atamoto.client.service.CategoryClientService;
import com.atamoto.client.service.FileClientService;
import com.atamoto.client.ui.AlertService;
import com.atamoto.client.ui.AsyncTaskRunner;
import com.atamoto.client.ui.CarTableFactory;
import com.atamoto.client.ui.ErrorMessageResolver;
import com.atamoto.client.ui.FxAsyncTaskRunner;
import com.atamoto.client.ui.ScreenNavigator;
import com.google.gson.Gson;

import java.net.http.HttpClient;
import java.time.Duration;

public class AppContainer {

    private final AuthTokenManager tokenManager = new AuthTokenManager();
    private final AsyncTaskRunner taskRunner = new FxAsyncTaskRunner();
    private final AlertService alerts = new AlertService();
    private final ErrorMessageResolver errorResolver = new ErrorMessageResolver();
    private final CarTableFactory tableFactory = new CarTableFactory();

    private final AuthService authService;
    private final CarClientService carService;
    private final CategoryClientService categoryService;
    private final FileClientService fileService;

    public AppContainer(ClientConfig config) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();

        Gson gson = new Gson();

        ApiClient apiClient = new ApiClient(config, httpClient, gson, tokenManager);

        this.authService = new AuthService(apiClient, tokenManager);
        this.carService = new CarClientService(apiClient);
        this.categoryService = new CategoryClientService(apiClient);
        this.fileService = new FileClientService(new FileApiClient(apiClient), gson);
    }

    public LoginController createLoginController(ScreenNavigator navigator) {
        return new LoginController(authService, taskRunner, errorResolver, navigator);
    }

    public DashboardController createDashboardController(ScreenNavigator navigator) {
        return new DashboardController(
                carService,
                categoryService,
                fileService,
                authService,
                new CarDialogController(alerts),
                tableFactory,
                taskRunner,
                alerts,
                errorResolver,
                navigator
        );
    }

    public void close() {
        tokenManager.clear();
    }
}
