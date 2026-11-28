package br.com.littlesummit.desktop.controller;

import br.com.littlesummit.desktop.service.ApiClientService;
import br.com.littlesummit.desktop.util.AlertUtil;
import br.com.littlesummit.desktop.util.AsyncUtil;
import br.com.littlesummit.desktop.util.JsonUtil;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.util.StringConverter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tela de Simulação e Ordem de Produção:
 * - POST /api/production/simulate (viabilidade: estoque atual vs necessário)
 * - POST /api/production (confirmação da ordem, tratando HTTP 400 via AlertUtil)
 */
public class ProductionController {

    @FXML private ComboBox<JsonNode> productCombo;
    @FXML private TextField quantityField;
    @FXML private Button simulateButton, produceButton;
    @FXML private Label statusLabel;
    @FXML private TableView<JsonNode> simulationTable;
    @FXML private TableColumn<JsonNode, String> colMaterial, colRequired, colAvailable, colStatus;

    @FXML
    private void initialize() {
        productCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(JsonNode p) {
                return p == null ? "" : p.path("name").asText("Produto #" + p.path("id").asText());
            }

            @Override
            public JsonNode fromString(String s) {
                return null;
            }
        });

        colMaterial.setCellValueFactory(c -> new SimpleStringProperty(resolveMaterialName(c.getValue())));
        colRequired.setCellValueFactory(c -> new SimpleStringProperty(formatNodeNumber(c.getValue(), "requiredQuantity", "required")));
        colAvailable.setCellValueFactory(c -> new SimpleStringProperty(formatNodeNumber(c.getValue(), "availableQuantity", "currentQuantity")));
        colStatus.setCellValueFactory(c -> new SimpleStringProperty(isSufficient(c.getValue()) ? "OK" : "INSUFICIENTE"));

        simulationTable.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(JsonNode item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().remove("low-stock-row");
                if (!empty && item != null && !isSufficient(item)) {
                    getStyleClass().add("low-stock-row");
                }
            }
        });

        loadProducts();
    }

    @FXML
    private void loadProducts() {
        AsyncUtil.run(
                () -> JsonUtil.toNodes(ApiClientService.getInstance().get("/api/products")),
                list -> {
                    List<JsonNode> active = new ArrayList<>();
                    for (JsonNode p : list) {
                        if (p.path("active").asBoolean(true)) active.add(p);
                    }
                    productCombo.setItems(FXCollections.observableArrayList(active));
                },
                AlertUtil::error
        );
    }

    @FXML
    private void onSimulate() {
        Map<String, Object> body = buildRequestBody();
        if (body == null) return;

        setBusy(true);
        AsyncUtil.run(
                () -> ApiClientService.getInstance().post("/api/production/simulate", body),
                res -> {
                    setBusy(false);
                    List<JsonNode> items = extractItems(res);
                    simulationTable.setItems(FXCollections.observableArrayList(items));

                    boolean viable = res.has("viable") ? res.path("viable").asBoolean()
                            : res.has("possible") ? res.path("possible").asBoolean()
                            : items.stream().allMatch(this::isSufficient);

                    statusLabel.setText(viable
                            ? "VIÁVEL — estoque suficiente para produzir."
                            : "INVIÁVEL — faltam insumos em estoque.");
                },
                err -> {
                    setBusy(false);
                    AlertUtil.error(err);
                }
        );
    }

    @FXML
    private void onProduce() {
        Map<String, Object> body = buildRequestBody();
        if (body == null) return;

        JsonNode product = productCombo.getValue();
        String msg = "Confirmar ordem de produção de " + quantityField.getText().trim()
                + "x " + product.path("name").asText() + "?";
        if (!AlertUtil.confirm(msg)) return;

        setBusy(true);
        AsyncUtil.run(
                () -> ApiClientService.getInstance().post("/api/production", body),
                res -> {
                    setBusy(false);
                    AlertUtil.info("Ordem de produção registrada com sucesso!");
                    statusLabel.setText("Produção concluída.");
                    simulationTable.getItems().clear();
                    quantityField.clear();
                },
                err -> {
                    setBusy(false);
                    AlertUtil.error(err);
                }
        );
    }

    private Map<String, Object> buildRequestBody() {
        JsonNode product = productCombo.getValue();
        if (product == null) {
            AlertUtil.warn("Selecione um produto.");
            return null;
        }
        BigDecimal qty;
        try {
            qty = JsonUtil.parseDecimal(quantityField.getText());
        } catch (Exception e) {
            AlertUtil.warn("Informe uma quantidade válida (ex.: 10).");
            return null;
        }
        if (qty.signum() <= 0) {
            AlertUtil.warn("A quantidade deve ser maior que zero.");
            return null;
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("productId", product.path("id").asLong());
        body.put("quantity", qty);
        return body;
    }

    private List<JsonNode> extractItems(JsonNode res) {
        if (res == null) return List.of();
        if (res.isArray()) return JsonUtil.toNodes(res);
        if (res.has("items")) return JsonUtil.toNodes(res.path("items"));
        if (res.has("materials")) return JsonUtil.toNodes(res.path("materials"));
        if (res.has("requirements")) return JsonUtil.toNodes(res.path("requirements"));
        return List.of();
    }

    private String resolveMaterialName(JsonNode n) {
        if (n.has("materialName")) return n.path("materialName").asText();
        if (n.has("name")) return n.path("name").asText();
        return n.path("material").path("name").asText("-");
    }

    private String formatNodeNumber(JsonNode n, String primaryKey, String fallbackKey) {
        JsonNode val = n.has(primaryKey) ? n.path(primaryKey) : n.path(fallbackKey);
        return val.isMissingNode() || val.isNull() ? "-" : JsonUtil.format(val.decimalValue());
    }

    private boolean isSufficient(JsonNode n) {
        if (n.has("sufficient")) return n.path("sufficient").asBoolean();
        if (n.has("enough")) return n.path("enough").asBoolean();
        BigDecimal req = n.has("requiredQuantity") ? n.path("requiredQuantity").decimalValue() : n.path("required").decimalValue();
        BigDecimal avail = n.has("availableQuantity") ? n.path("availableQuantity").decimalValue() : n.path("currentQuantity").decimalValue();
        return avail.compareTo(req) >= 0;
    }

    private void setBusy(boolean busy) {
        simulateButton.setDisable(busy);
        produceButton.setDisable(busy);
    }
}