package br.com.littlesummit.desktop.controller;

import br.com.littlesummit.desktop.model.Material;
import br.com.littlesummit.desktop.service.ApiClientService;
import br.com.littlesummit.desktop.util.AlertUtil;
import br.com.littlesummit.desktop.util.AsyncUtil;
import br.com.littlesummit.desktop.util.JsonUtil;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * Dashboard: cards de resumo e tabela com os insumos em estoque crítico (em vermelho).
 */
public class DashboardController {

    @FXML private Label totalMaterialsLabel, lowStockLabel, productsLabel;
    @FXML private VBox lowStockCard;
    @FXML private TableView<Material> lowStockTable;
    @FXML private TableColumn<Material, String> colName, colUnit, colCurrent, colMinimum;

    private record Snapshot(int totalMaterials, List<Material> lowStock, int activeProducts) { }

    @FXML
    private void initialize() {
        colName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));
        colUnit.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getUnit()));
        colCurrent.setCellValueFactory(c -> new SimpleStringProperty(JsonUtil.format(c.getValue().getCurrentQuantity())));
        colMinimum.setCellValueFactory(c -> new SimpleStringProperty(JsonUtil.format(c.getValue().getMinimumQuantity())));

        lowStockTable.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(Material m, boolean empty) {
                super.updateItem(m, empty);
                getStyleClass().remove("low-stock-row");
                if (!empty && m != null) getStyleClass().add("low-stock-row");
            }
        });
        loadData();
    }

    @FXML
    private void loadData() {
        AsyncUtil.run(() -> {
            ApiClientService api = ApiClientService.getInstance();
            int total = api.get("/api/materials").size();
            List<Material> low = JsonUtil.toList(api.get("/api/materials/low-stock"), Material.class);
            int active = 0;
            for (JsonNode p : JsonUtil.toNodes(api.get("/api/products"))) {
                if (p.path("active").asBoolean(true)) active++;
            }
            return new Snapshot(total, low, active);
        }, s -> {
            totalMaterialsLabel.setText(String.valueOf(s.totalMaterials()));
            lowStockLabel.setText(String.valueOf(s.lowStock().size()));
            productsLabel.setText(String.valueOf(s.activeProducts()));
            lowStockTable.setItems(FXCollections.observableArrayList(s.lowStock()));

            lowStockCard.getStyleClass().remove("card-danger");
            if (!s.lowStock().isEmpty()) lowStockCard.getStyleClass().add("card-danger");
        }, AlertUtil::error);
    }
}
