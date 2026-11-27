package br.com.littlesummit.desktop.controller;

import br.com.littlesummit.desktop.model.Material;
import br.com.littlesummit.desktop.service.ApiClientService;
import br.com.littlesummit.desktop.util.AlertUtil;
import br.com.littlesummit.desktop.util.AsyncUtil;
import br.com.littlesummit.desktop.util.JsonUtil;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Tela de Insumos: listagem (GET), cadastro (POST) e edição (PUT).
 */
public class MaterialsController {

    @FXML private TextField searchField, nameField, unitField, currentField, minimumField;
    @FXML private Label formTitle, currentHint;
    @FXML private TableView<Material> materialsTable;
    @FXML private TableColumn<Material, String> colName, colUnit, colCurrent, colMinimum, colStatus;

    private final ObservableList<Material> data = FXCollections.observableArrayList();
    private Long editingId;

    @FXML
    private void initialize() {
        colName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));
        colUnit.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getUnit()));
        colCurrent.setCellValueFactory(c -> new SimpleStringProperty(JsonUtil.format(c.getValue().getCurrentQuantity())));
        colMinimum.setCellValueFactory(c -> new SimpleStringProperty(JsonUtil.format(c.getValue().getMinimumQuantity())));
        colStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().isLowStock() ? "CRÍTICO" : "OK"));

        materialsTable.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(Material m, boolean empty) {
                super.updateItem(m, empty);
                getStyleClass().remove("low-stock-row");
                if (!empty && m != null && m.isLowStock()) getStyleClass().add("low-stock-row");
            }
        });

        FilteredList<Material> filtered = new FilteredList<>(data, m -> true);
        searchField.textProperty().addListener((obs, o, text) -> {
            String q = text == null ? "" : text.trim().toLowerCase();
            filtered.setPredicate(m -> q.isEmpty() || m.getName().toLowerCase().contains(q));
        });
        materialsTable.setItems(filtered);

        materialsTable.getSelectionModel().selectedItemProperty().addListener((obs, old, m) -> {
            if (m != null) fillForm(m);
        });
        loadMaterials();
    }

    private void loadMaterials() {
        AsyncUtil.run(
                () -> JsonUtil.toList(ApiClientService.getInstance().get("/api/materials"), Material.class),
                list -> data.setAll(list),
                AlertUtil::error);
    }

    private void fillForm(Material m) {
        editingId = m.getId();
        formTitle.setText("Editar insumo #" + m.getId());
        nameField.setText(m.getName());
        unitField.setText(m.getUnit());
        currentField.setText(JsonUtil.format(m.getCurrentQuantity()));
        minimumField.setText(JsonUtil.format(m.getMinimumQuantity()));
        // O saldo só deve mudar via Movimentações de Estoque (gera histórico)
        currentField.setDisable(true);
        currentHint.setVisible(true);
        currentHint.setManaged(true);
    }

    @FXML
    private void onNew() {
        editingId = null;
        materialsTable.getSelectionModel().clearSelection();
        formTitle.setText("Novo insumo");
        nameField.clear();
        unitField.clear();
        currentField.setText("0");
        minimumField.setText("0");
        currentField.setDisable(false);
        currentHint.setVisible(false);
        currentHint.setManaged(false);
    }

    @FXML
    private void onSave() {
        String name = nameField.getText().trim();
        String unit = unitField.getText().trim();
        if (name.isEmpty() || unit.isEmpty()) {
            AlertUtil.warn("Informe o nome e a unidade do insumo.");
            return;
        }

        BigDecimal current, minimum;
        try {
            current = JsonUtil.parseDecimal(currentField.getText());
            minimum = JsonUtil.parseDecimal(minimumField.getText());
        } catch (NumberFormatException e) {
            AlertUtil.warn("Quantidades devem ser números válidos (ex.: 10 ou 2,5).");
            return;
        }
        if (current.signum() < 0 || minimum.signum() < 0) {
            AlertUtil.warn("As quantidades não podem ser negativas.");
            return;
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", name);
        body.put("unit", unit);
        body.put("currentQuantity", current);
        body.put("minimumQuantity", minimum);

        Long id = editingId;
        AsyncUtil.run(() -> id == null
                        ? ApiClientService.getInstance().post("/api/materials", body)
                        : ApiClientService.getInstance().put("/api/materials/" + id, body),
                saved -> {
                    AlertUtil.info(id == null ? "Insumo cadastrado com sucesso!" : "Insumo atualizado com sucesso!");
                    onNew();
                    loadMaterials();
                }, AlertUtil::error);
    }
}
