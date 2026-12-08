package com.atamoto.client.controller;

import com.atamoto.client.dto.CarRequest;
import com.atamoto.client.dto.CarResponse;
import com.atamoto.client.dto.CategoryResponse;
import com.atamoto.client.ui.AlertService;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

public class CarDialogController {

    private static final List<String> FUEL_TYPES = List.of(
            "Benzyna", "Diesel", "Hybryda", "Elektryczny", "LPG", "Benzyna + LPG"
    );

    private final AlertService alerts;

    public CarDialogController(AlertService alerts) {
        this.alerts = alerts;
    }

    public Optional<CarRequest> showAndWait(
            CarResponse existing,
            List<CategoryResponse> categories
    ) {
        Dialog<CarRequest> dialog = new Dialog<>();

        dialog.setTitle(existing == null ? "Dodawanie samochodu" : "Edycja samochodu");
        dialog.setHeaderText(
                existing == null
                        ? "Wprowadź dane nowego samochodu"
                        : "Zmień dane samochodu"
        );

        ButtonType saveButtonType = new ButtonType("Zapisz", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        Form form = new Form(categories);

        if (existing != null) {
            form.fill(existing, categories);
        }

        dialog.getDialogPane().setContent(form.layout());

        AtomicReference<CarRequest> result = new AtomicReference<>();

        Button saveButton = (Button) dialog.getDialogPane().lookupButton(saveButtonType);

        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                result.set(form.toRequest());
            } catch (NumberFormatException e) {
                event.consume();
                alerts.showError(
                        "Nieprawidłowe dane",
                        "Rok, przebieg i cena muszą być liczbami."
                );
            } catch (IllegalArgumentException e) {
                event.consume();
                alerts.showError("Nieprawidłowe dane", e.getMessage());
            }
        });

        dialog.setResultConverter(button ->
                button == saveButtonType ? result.get() : null
        );

        return dialog.showAndWait();
    }

    private static class Form {

        private final TextField brandField = new TextField();
        private final TextField modelField = new TextField();
        private final TextField yearField = new TextField();
        private final TextField mileageField = new TextField();
        private final ComboBox<String> fuelField =
                new ComboBox<>(FXCollections.observableArrayList(FUEL_TYPES));
        private final TextField priceField = new TextField();
        private final CheckBox availableField = new CheckBox("Samochód jest dostępny");
        private final ComboBox<CategoryResponse> categoryField;

        Form(List<CategoryResponse> categories) {
            categoryField = new ComboBox<>(FXCollections.observableArrayList(categories));

            brandField.setPromptText("Np. Toyota");
            modelField.setPromptText("Np. Corolla");
            yearField.setPromptText("Np. 2022");
            mileageField.setPromptText("Np. 45000");
            priceField.setPromptText("Np. 85000.00");

            fuelField.setPromptText("Wybierz paliwo");
            fuelField.setMaxWidth(Double.MAX_VALUE);

            categoryField.setPromptText("Wybierz kategorię");
            categoryField.setMaxWidth(Double.MAX_VALUE);

            availableField.setSelected(true);
        }

        void fill(CarResponse car, List<CategoryResponse> categories) {
            brandField.setText(car.brand());
            modelField.setText(car.model());
            yearField.setText(String.valueOf(car.year()));
            mileageField.setText(String.valueOf(car.mileage()));
            fuelField.setValue(car.fuelType());
            priceField.setText(car.price().toPlainString());
            availableField.setSelected(car.available());

            categories.stream()
                    .filter(category -> Objects.equals(category.id(), car.categoryId()))
                    .findFirst()
                    .ifPresent(categoryField::setValue);
        }

        GridPane layout() {
            GridPane grid = new GridPane();

            grid.setHgap(12);
            grid.setVgap(12);
            grid.setPadding(new Insets(20));

            addRow(grid, 0, "Marka:", brandField);
            addRow(grid, 1, "Model:", modelField);
            addRow(grid, 2, "Rok produkcji:", yearField);
            addRow(grid, 3, "Przebieg (km):", mileageField);
            addRow(grid, 4, "Rodzaj paliwa:", fuelField);
            addRow(grid, 5, "Cena (zł):", priceField);
            addRow(grid, 6, "Kategoria:", categoryField);

            grid.add(availableField, 1, 7);

            return grid;
        }

        private void addRow(GridPane grid, int row, String label, javafx.scene.Node field) {
            grid.add(new Label(label), 0, row);
            grid.add(field, 1, row);
        }


        CarRequest toRequest() {
            String brand = brandField.getText().trim();
            String model = modelField.getText().trim();

            if (brand.isBlank() || model.isBlank()) {
                throw new IllegalArgumentException("Marka i model są wymagane.");
            }

            if (yearField.getText().isBlank()
                    || mileageField.getText().isBlank()
                    || priceField.getText().isBlank()) {
                throw new IllegalArgumentException("Uzupełnij rok, przebieg i cenę.");
            }

            int year = Integer.parseInt(yearField.getText().trim());
            int mileage = Integer.parseInt(mileageField.getText().trim());
            BigDecimal price = new BigDecimal(
                    priceField.getText().trim().replace(',', '.')
            );

            if (year < 1900) {
                throw new IllegalArgumentException(
                        "Rok produkcji musi wynosić co najmniej 1900."
                );
            }

            if (mileage < 0) {
                throw new IllegalArgumentException("Przebieg nie może być ujemny.");
            }

            if (price.signum() <= 0) {
                throw new IllegalArgumentException("Cena musi być większa od zera.");
            }

            if (price.stripTrailingZeros().scale() > 2) {
                throw new IllegalArgumentException(
                        "Cena może mieć maksymalnie 2 miejsca po przecinku."
                );
            }

            if (fuelField.getValue() == null) {
                throw new IllegalArgumentException("Wybierz rodzaj paliwa.");
            }

            if (categoryField.getValue() == null) {
                throw new IllegalArgumentException("Wybierz kategorię.");
            }

            return new CarRequest(
                    brand,
                    model,
                    year,
                    mileage,
                    fuelField.getValue(),
                    price,
                    availableField.isSelected(),
                    categoryField.getValue().id()
            );
        }
    }
}
