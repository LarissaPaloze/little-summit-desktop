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
import javafx.scene.control.*;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tela de Movimentações de Estoque:
 * - GET /api/stock-movements (tabela com tipo IN/OUT/ADJUSTMENT, insumo, quantidade, responsável e data)
 * - POST /api/stock-movements (formulário de entrada/ajuste manual)
 */
public class StockMovementsController {

    @FXML private ComboBox<Material> materialCombo;
    @FXML private ComboBox<String> typeCombo;
    @FXML private TextField quantityField, reasonField;
    @FXML private Button saveButton;
    @FXML private TableView<JsonNode> movementsTable;
    @FXML private TableColumn<JsonNode, String> colDate, colType, colMaterial, colQuantity, colUser, colReason;

    @FXML
    private void initialize() {
        typeCombo.setItems(FXCollections.observableArrayList("IN", "OUT", "ADJUSTMENT"));
        typeCombo.getSelectionModel().select("IN");

        colDate.setCellValueFactory(c -> new SimpleStringProperty(resolveText(c.getValue(), "createdAt", "timestamp", "date")));
        colType.setCellValueFactory(c -> new SimpleStringProperty(translateType(c.getValue().path("type").asText("-"))));
        colMaterial.setCellValueFactory(c -> new SimpleStringProperty(resolveMaterialName(c.getValue())));
        colQuantity.setCellValueFactory(c -> {
            JsonNode q = c.getValue().path("quantity");
            return new SimpleStringProperty(q.isMissingNode() || q.isNull() ? "-" : JsonUtil.format(q.decimalValue()));
        });
        colUser.setCellValueFactory(c -> new SimpleStringProperty(resolveUserName(c.getValue())));
        colReason.setCellValueFactory(c -> new SimpleStringProperty(resolveText(c.getValue(), "reason", "description", "notes")));

        loadAll();
    }

    @FXML
    private void loadAll() {
        AsyncUtil.run(() -> {
            ApiClientService api = ApiClientService.getInstance();
            List<Material> mats = JsonUtil.toList(api.get("/api/materials"), Material.class);
            List<JsonNode> movs = JsonUtil.toNodes(api.get("/api/stock-movements"));
            return Map.entry(mats, movs);
        }, result -> {
            materialCombo.setItems(FXCollections.observableArrayList(result.getKey()));
            movementsTable.setItems(FXCollections.observableArrayList(result.getValue()));
        }, AlertUtil::error);
    }

    @FXML
    private void onSave() {
        Material m = materialCombo.getValue();
        if (m == null) {
            AlertUtil.warn("Selecione um insumo.");
            return;
        }
        String type = typeCombo.getValue();
        if (type == null || type.isBlank()) {
            AlertUtil.warn("Selecione o tipo de movimentação.");
            return;
        }

        BigDecimal qty;
        try {
            qty = JsonUtil.parseDecimal(quantityField.getText());
        } catch (Exception e) {
            AlertUtil.warn("Informe uma quantidade válida (ex.: 25 ou 2,5).");
            return;
        }
        if (qty.signum() <= 0) {
            AlertUtil.warn("A quantidade deve ser maior que zero.");
            return;
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("materialId", m.getId());
        body.put("type", type);
        body.put("quantity", qty);
        String reason = reasonField.getText() == null ? "" : reasonField.getText().trim();
        if (!reason.isEmpty()) {
            body.put("reason", reason);
            body.put("notes", reason);
        }

        saveButton.setDisable(true);
        AsyncUtil.run(
                () -> ApiClientService.getInstance().post("/api/stock-movements", body),
                saved -> {
                    saveButton.setDisable(false);
                    AlertUtil.info("Movimentação registrada com sucesso!");
                    materialCombo.getSelectionModel().clearSelection();
                    typeCombo.getSelectionModel().select("IN");
                    quantityField.clear();
                    reasonField.clear();
                    loadAll();
                },
                err -> {
                    saveButton.setDisable(false);
                    AlertUtil.error(err);
                }
        );
    }

    private String translateType(String type) {
        return switch (type) {
            case "IN" -> "ENTRADA (IN)";
            case "OUT" -> "SAÍDA (OUT)";
            case "ADJUSTMENT" -> "AJUSTE";
            default -> type;
        };
    }

    private String resolveMaterialName(JsonNode n) {
        if (n.has("materialName")) return n.path("materialName").asText();
        return n.path("material").path("name").asText("-");
    }

    private String resolveUserName(JsonNode n) {
        if (n.has("userName")) return n.path("userName").asText();
        if (n.has("responsible")) return n.path("responsible").asText();
        JsonNode u = n.path("user");
        if (u.isTextual()) return u.asText();
        return u.path("name").asText(u.path("username").asText("-"));
    }

    private String resolveText(JsonNode n, String... keys) {
        for (String k : keys) {
            if (n.has(k) && !n.path(k).isNull()) {
                String val = n.path(k).asText("");
                if (!val.isBlank()) return val.replace("T", " ");
            }
        }
        return "-";
    }
}