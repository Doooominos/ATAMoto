package com.atamoto.client.controller;

import com.atamoto.client.dto.AuthResponse;
import com.atamoto.client.dto.CarRequest;
import com.atamoto.client.dto.CarResponse;
import com.atamoto.client.dto.CategoryResponse;
import com.atamoto.client.filter.AvailabilityFilter;
import com.atamoto.client.filter.CarFilter;
import com.atamoto.client.service.AuthService;
import com.atamoto.client.service.CarClientService;
import com.atamoto.client.service.CategoryClientService;
import com.atamoto.client.service.FileClientService;
import com.atamoto.client.ui.AlertService;
import com.atamoto.client.ui.AsyncTaskRunner;
import com.atamoto.client.ui.CarTableFactory;
import com.atamoto.client.ui.ErrorMessageResolver;
import com.atamoto.client.ui.ScreenNavigator;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

public class DashboardController {

    private final CarClientService carService;
    private final CategoryClientService categoryService;
    private final FileClientService fileService;
    private final AuthService authService;
    private final CarDialogController carDialog;
    private final CarTableFactory tableFactory;
    private final AsyncTaskRunner taskRunner;
    private final AlertService alerts;
    private final ErrorMessageResolver errorResolver;
    private final ScreenNavigator navigator;

    private final ObservableList<CarResponse> cars = FXCollections.observableArrayList();
    private final ObservableList<CategoryResponse> categories = FXCollections.observableArrayList();

    private FilteredList<CarResponse> filteredCars;
    private TableView<CarResponse> table;
    private TextField searchField;
    private ComboBox<String> categoryFilter;
    private ComboBox<String> fuelFilter;
    private ComboBox<AvailabilityFilter> availabilityFilter;
    private Label messageLabel;

    public DashboardController(
            CarClientService carService,
            CategoryClientService categoryService,
            FileClientService fileService,
            AuthService authService,
            CarDialogController carDialog,
            CarTableFactory tableFactory,
            AsyncTaskRunner taskRunner,
            AlertService alerts,
            ErrorMessageResolver errorResolver,
            ScreenNavigator navigator
    ) {
        this.carService = carService;
        this.categoryService = categoryService;
        this.fileService = fileService;
        this.authService = authService;
        this.carDialog = carDialog;
        this.tableFactory = tableFactory;
        this.taskRunner = taskRunner;
        this.alerts = alerts;
        this.errorResolver = errorResolver;
        this.navigator = navigator;
    }

    public Parent createView(AuthResponse session) {
        boolean isAdmin = isAdmin(session);

        BorderPane root = new BorderPane();
        root.setTop(createTopBar(session));
        root.setCenter(createCenter(isAdmin));
        root.setStyle("-fx-background-color: #f4f7fb;");

        loadCategories();
        loadCars();

        return root;
    }


    private HBox createTopBar(AuthResponse session) {
        Label title = new Label("ATAMoto");
        title.setStyle(
                "-fx-font-size: 26px;"
                        + "-fx-font-weight: bold;"
                        + "-fx-text-fill: #1e3a5f;"
        );

        Label userLabel = new Label(
                session.email() + " | Rola: " + normalizeRole(session)
        );

        Button refreshButton = new Button("Odśwież");
        refreshButton.setOnAction(event -> refresh());

        Button logoutButton = new Button("Wyloguj się");
        logoutButton.setOnAction(event -> logout());

        HBox topBar = new HBox(20, title, userLabel, refreshButton, logoutButton);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setPadding(new Insets(15));

        return topBar;
    }

    private VBox createCenter(boolean isAdmin) {
        Label tableTitle = new Label("Lista samochodów");
        tableTitle.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        table = tableFactory.create();
        filteredCars = new FilteredList<>(cars, car -> true);
        table.setItems(filteredCars);

        messageLabel = new Label();

        VBox center = new VBox(
                15,
                tableTitle,
                createFilterBar(),
                createActionBar(isAdmin),
                table,
                messageLabel
        );

        center.setPadding(new Insets(20));

        return center;
    }

    private HBox createFilterBar() {
        searchField = new TextField();
        searchField.setPromptText("Szukaj marki lub modelu...");
        searchField.setPrefWidth(230);
        searchField.textProperty().addListener(
                (observable, oldValue, newValue) -> applyFilters()
        );

        categoryFilter = new ComboBox<>();
        categoryFilter.setPromptText("Kategoria");
        categoryFilter.setPrefWidth(160);
        categoryFilter.setValue(CarFilter.ALL_OPTION);
        categoryFilter.setOnAction(event -> applyFilters());

        fuelFilter = new ComboBox<>();
        fuelFilter.setPromptText("Paliwo");
        fuelFilter.setPrefWidth(150);
        fuelFilter.setValue(CarFilter.ALL_OPTION);
        fuelFilter.setOnAction(event -> applyFilters());

        availabilityFilter = new ComboBox<>(
                FXCollections.observableArrayList(AvailabilityFilter.values())
        );
        availabilityFilter.setValue(AvailabilityFilter.ALL);
        availabilityFilter.setPrefWidth(150);
        availabilityFilter.setOnAction(event -> applyFilters());

        Button clearButton = new Button("Wyczyść filtry");
        clearButton.setOnAction(event -> clearFilters());

        HBox filterBar = new HBox(
                10,
                searchField,
                categoryFilter,
                fuelFilter,
                availabilityFilter,
                clearButton
        );

        filterBar.setAlignment(Pos.CENTER_LEFT);

        return filterBar;
    }

    private HBox createActionBar(boolean isAdmin) {
        Button addButton = new Button("Dodaj samochód");
        addButton.setOnAction(event -> addCar());

        Button editButton = new Button("Edytuj samochód");
        editButton.setOnAction(event -> editCar());

        Button deleteButton = new Button("Usuń samochód");
        deleteButton.setOnAction(event -> deleteCar());

        HBox actionBar = new HBox(10, addButton, editButton, deleteButton);

        if (isAdmin) {
            Button exportButton = new Button("Eksport JSON");
            exportButton.setOnAction(event -> exportCars());

            Button importButton = new Button("Import JSON");
            importButton.setOnAction(event -> importCars());

            actionBar.getChildren().addAll(exportButton, importButton);
        }

        actionBar.setAlignment(Pos.CENTER_LEFT);

        return actionBar;
    }

    private void applyFilters() {
        filteredCars.setPredicate(new CarFilter(
                searchField.getText(),
                categoryFilter.getValue(),
                fuelFilter.getValue(),
                availabilityFilter.getValue()
        ));

        messageLabel.setText(
                "Wyświetlono samochodów: " + filteredCars.size() + " / " + cars.size()
        );
    }

    private void clearFilters() {
        searchField.clear();
        categoryFilter.setValue(CarFilter.ALL_OPTION);
        fuelFilter.setValue(CarFilter.ALL_OPTION);
        availabilityFilter.setValue(AvailabilityFilter.ALL);

        applyFilters();
    }

    private void updateFilterOptions() {
        refreshOptions(
                categoryFilter,
                categories.stream().map(CategoryResponse::name)
        );

        refreshOptions(
                fuelFilter,
                cars.stream().map(CarResponse::fuelType)
        );
    }

    private void refreshOptions(ComboBox<String> box, Stream<String> values) {
        String selected = box.getValue();

        box.getItems().clear();
        box.getItems().add(CarFilter.ALL_OPTION);

        values.filter(Objects::nonNull)
                .distinct()
                .sorted()
                .forEach(box.getItems()::add);

        box.setValue(
                selected != null && box.getItems().contains(selected)
                        ? selected
                        : CarFilter.ALL_OPTION
        );
    }

    private void refresh() {
        loadCars();
        loadCategories();
    }

    private void loadCars() {
        messageLabel.setText("Pobieranie samochodów...");

        taskRunner.run(
                carService::getAll,
                result -> {
                    cars.setAll(result);
                    updateFilterOptions();
                    messageLabel.setText("Liczba samochodów: " + result.size());
                },
                error -> messageLabel.setText(
                        "Nie udało się pobrać samochodów: " + errorResolver.resolve(error)
                )
        );
    }

    private void loadCategories() {
        taskRunner.run(
                categoryService::getAll,
                result -> {
                    categories.setAll(result);
                    updateFilterOptions();
                },
                error -> messageLabel.setText(
                        "Nie udało się pobrać kategorii: " + errorResolver.resolve(error)
                )
        );
    }

    private void addCar() {
        if (categories.isEmpty()) {
            alerts.showError(
                    "Brak kategorii",
                    "Nie można dodać samochodu. Najpierw dodaj kategorię."
            );
            return;
        }

        Optional<CarRequest> request = carDialog.showAndWait(null, categories);

        if (request.isEmpty()) {
            return;
        }

        messageLabel.setText("Dodawanie samochodu...");

        taskRunner.run(
                () -> carService.create(request.get()),
                created -> {
                    messageLabel.setText("Samochód został dodany.");
                    loadCars();
                },
                error -> alerts.showError(
                        "Błąd dodawania samochodu",
                        errorResolver.resolve(error)
                )
        );
    }

    private void editCar() {
        CarResponse selected = table.getSelectionModel().getSelectedItem();

        if (selected == null) {
            alerts.showError(
                    "Nie wybrano samochodu",
                    "Zaznacz samochód w tabeli, który chcesz edytować."
            );
            return;
        }

        if (categories.isEmpty()) {
            alerts.showError("Brak kategorii", "Nie udało się pobrać kategorii.");
            return;
        }

        Optional<CarRequest> request = carDialog.showAndWait(selected, categories);

        if (request.isEmpty()) {
            return;
        }

        messageLabel.setText("Zapisywanie zmian...");

        taskRunner.run(
                () -> carService.update(selected.id(), request.get()),
                updated -> {
                    messageLabel.setText("Samochód został zaktualizowany.");
                    loadCars();
                },
                error -> alerts.showError(
                        "Błąd edycji samochodu",
                        errorResolver.resolve(error)
                )
        );
    }

    private void deleteCar() {
        CarResponse selected = table.getSelectionModel().getSelectedItem();

        if (selected == null) {
            alerts.showError(
                    "Nie wybrano samochodu",
                    "Zaznacz samochód, który chcesz usunąć."
            );
            return;
        }

        boolean confirmed = alerts.confirm(
                "Usuwanie samochodu",
                "Czy na pewno chcesz usunąć ten samochód?",
                selected.brand() + " " + selected.model() + " (" + selected.year() + ")"
        );

        if (!confirmed) {
            return;
        }

        messageLabel.setText("Usuwanie samochodu...");

        taskRunner.runVoid(
                () -> carService.delete(selected.id()),
                () -> {
                    messageLabel.setText("Samochód został usunięty.");
                    loadCars();
                },
                error -> alerts.showError(
                        "Błąd usuwania samochodu",
                        errorResolver.resolve(error)
                )
        );
    }

    private void exportCars() {
        FileChooser chooser = jsonFileChooser("Eksport samochodów do JSON");
        chooser.setInitialFileName("cars.json");

        File file = chooser.showSaveDialog(ownerWindow());

        if (file == null) {
            return;
        }

        messageLabel.setText("Eksportowanie samochodów...");

        taskRunner.runVoid(
                () -> fileService.exportCars(file.toPath()),
                () -> {
                    messageLabel.setText(
                            "Eksport zakończony. Zapisano plik: " + file.getName()
                    );
                    alerts.showInformation(
                            "Eksport zakończony",
                            "Samochody zostały zapisane w pliku:\n" + file.getAbsolutePath()
                    );
                },
                error -> alerts.showError("Błąd eksportu", errorResolver.resolve(error))
        );
    }

    private void importCars() {
        FileChooser chooser = jsonFileChooser("Import samochodów z JSON");

        File file = chooser.showOpenDialog(ownerWindow());

        if (file == null) {
            return;
        }

        boolean confirmed = alerts.confirm(
                "Import samochodów",
                "Czy chcesz zaimportować samochody z wybranego pliku?",
                file.getAbsolutePath()
        );

        if (!confirmed) {
            return;
        }

        messageLabel.setText("Importowanie samochodów...");

        taskRunner.run(
                () -> fileService.importCars(file.toPath()),
                resultMessage -> {
                    messageLabel.setText("Import zakończony.");
                    alerts.showInformation("Import zakończony", resultMessage);
                    loadCars();
                },
                error -> alerts.showError("Błąd importu", errorResolver.resolve(error))
        );
    }

    private FileChooser jsonFileChooser(String title) {
        FileChooser chooser = new FileChooser();

        chooser.setTitle(title);
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Pliki JSON", "*.json")
        );

        return chooser;
    }

    private Window ownerWindow() {
        return table.getScene() == null ? null : table.getScene().getWindow();
    }

    private void logout() {
        authService.logout();
        cars.clear();
        categories.clear();
        navigator.showLogin();
    }

    private boolean isAdmin(AuthResponse session) {
        return "ADMIN".equals(normalizeRole(session));
    }

    private String normalizeRole(AuthResponse session) {
        String role = session.role() == null
                ? ""
                : session.role().toUpperCase(Locale.ROOT);

        return role.replace("ROLE_", "");
    }
}
