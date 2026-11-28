package br.com.littlesummit.desktop.controller;

import br.com.littlesummit.desktop.service.ApiClientService;
import br.com.littlesummit.desktop.util.AlertUtil;
import br.com.littlesummit.desktop.util.AsyncUtil;
import br.com.littlesummit.desktop.util.JsonUtil;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

/**
 * Tela de Histórico de Auditoria:
 * - GET /api/history
 */
public class HistoryController {

    @FXML private TextField searchField;
    @FXML private TableView<JsonNode> historyTable;
    @FXML private TableColumn<JsonNode, String> colDate, colUser, colAction, colDetails;

    private final ObservableList<JsonNode> data = FXCollections.observableArrayList();

    @FXML
    private void initialize() {
        colDate.setCellValueFactory(c -> new SimpleStringProperty(resolveDate(c.getValue())));
        colUser.setCellValueFactory(c -> new SimpleStringProperty(resolveUser(c.getValue())));
        colAction.setCellValueFactory(c -> new SimpleStringProperty(resolveAction(c.getValue())));
        colDetails.setCellValueFactory(c -> new SimpleStringProperty(resolveDetails(c.getValue())));

        FilteredList<JsonNode> filtered = new FilteredList<>(data, n -> true);
        searchField.textProperty().addListener((obs, o, text) -> {
            String q = text == null ? "" : text.trim().toLowerCase();
            filtered.setPredicate(n -> q.isEmpty()
                    || resolveUser(n).toLowerCase().contains(q)
                    || resolveAction(n).toLowerCase().contains(q)
                    || resolveDetails(n).toLowerCase().contains(q));
        });
        historyTable.setItems(filtered);

        loadHistory();
    }

    @FXML
    private void loadHistory() {
        AsyncUtil.run(
                () -> JsonUtil.toNodes(ApiClientService.getInstance().get("/api/history")),
                data::setAll,
                AlertUtil::error
        );
    }

    private String resolveDate(JsonNode n) {
        for (String k : new String[]{"createdAt", "timestamp", "date", "occurredAt"}) {
            if (n.has(k) && !n.path(k).isNull()) {
                String v = n.path(k).asText("");
                if (!v.isBlank()) return v.replace("T", " ");
            }
        }
        return "-";
    }

    private String resolveUser(JsonNode n) {
        if (n.has("userName")) return n.path("userName").asText();
        if (n.has("username")) return n.path("username").asText();
        JsonNode u = n.path("user");
        if (u.isTextual()) return u.asText();
        return u.path("name").asText(u.path("username").asText("-"));
    }

    private String resolveAction(JsonNode n) {
        for (String k : new String[]{"action", "eventType", "type", "operation"}) {
            if (n.has(k) && !n.path(k).isNull()) {
                String v = n.path(k).asText("");
                if (!v.isBlank()) return v;
            }
        }
        return "-";
    }

    private String resolveDetails(JsonNode n) {
        for (String k : new String[]{"details", "description", "message", "summary"}) {
            if (n.has(k) && !n.path(k).isNull()) {
                String v = n.path(k).asText("");
                if (!v.isBlank()) return v;
            }
        }
        return "-";
    }
}