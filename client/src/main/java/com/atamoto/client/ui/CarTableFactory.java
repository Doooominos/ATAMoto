package com.atamoto.client.ui;

import com.atamoto.client.dto.CarResponse;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.util.function.Function;

public class CarTableFactory {

    public TableView<CarResponse> create() {
        TableView<CarResponse> table = new TableView<>();

        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );

        table.getColumns().add(column("Marka", CarResponse::brand));
        table.getColumns().add(column("Model", CarResponse::model));
        table.getColumns().add(column("Rocznik", car -> String.valueOf(car.year())));
        table.getColumns().add(column("Przebieg", car -> car.mileage() + " km"));
        table.getColumns().add(column("Paliwo", CarResponse::fuelType));
        table.getColumns().add(column("Cena", car -> String.format("%.2f zł", car.price())));
        table.getColumns().add(column(
                "Kategoria",
                car -> car.categoryName() == null ? "-" : car.categoryName()
        ));
        table.getColumns().add(column("Dostępny", car -> car.available() ? "Tak" : "Nie"));

        return table;
    }

    private TableColumn<CarResponse, String> column(
            String title,
            Function<CarResponse, String> valueProvider
    ) {
        TableColumn<CarResponse, String> column = new TableColumn<>(title);

        column.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(valueProvider.apply(data.getValue()))
        );

        return column;
    }
}
