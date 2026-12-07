package com.atamoto.client.ui;

import com.atamoto.client.dto.AuthResponse;

public interface ScreenNavigator {

    void showLogin();

    void showDashboard(AuthResponse session);
}
