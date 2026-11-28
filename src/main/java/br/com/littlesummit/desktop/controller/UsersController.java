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

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Tela de Usuários (ADM):
 * - GET /api/users (listagem)
 * - POST /api/users (cadastro de ADM ou USUARIO)
 * - PATCH /api/users/{id}/status (ativar/inativar conta)
 */
public class UsersController {

    @FXML private TextField nameField, usernameField;
    @FXML private PasswordField passwordField;
    @FXML private ComboBox<String> roleCombo;
    @FXML private Button saveButton;
    @FXML private TableView<JsonNode> usersTable;
    @FXML private TableColumn<JsonNode, String> colId, colName, colUsername, colRole, colStatus;
    @FXML private TableColumn<JsonNode, Void> colAction;

    @FXML
    private void initialize() {
        roleCombo.setItems(FXCollections.observableArrayList("USUARIO", "ADM"));
        roleCombo.getSelectionModel().select("USUARIO");

        colId.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().path("id").asText("-")));
        colName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().path("name").asText("-")));
        colUsername.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().path("username").asText("-")));
        colRole.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().path("role").asText("USUARIO")));
        colStatus.setCellValueFactory(c -> new SimpleStringProperty(isActive(c.getValue()) ? "ATIVO" : "INATIVO"));

        colAction.setCellFactory(col -> new TableCell<>() {
            private final Button btn = new Button();

            {
                btn.setOnAction(e -> {
                    JsonNode u = getTableRow() == null ? null : getTableRow().getItem();
                    if (u != null) toggleStatus(u);
                });
            }

            @Override
            protected void updateItem(Void v, boolean empty) {
                super.updateItem(v, empty);
                JsonNode u = getTableRow() == null ? null : getTableRow().getItem();
                if (empty || u == null) {
                    setGraphic(null);
                } else {
                    btn.setText(isActive(u) ? "Inativar" : "Ativar");
                    setGraphic(btn);
                }
            }
        });

        loadUsers();
    }

    @FXML
    private void loadUsers() {
        AsyncUtil.run(
                () -> JsonUtil.toNodes(ApiClientService.getInstance().get("/api/users")),
                list -> usersTable.setItems(FXCollections.observableArrayList(list)),
                AlertUtil::error
        );
    }

    @FXML
    private void onSave() {
        String name = nameField.getText() == null ? "" : nameField.getText().trim();
        String username = usernameField.getText() == null ? "" : usernameField.getText().trim();
        String password = passwordField.getText() == null ? "" : passwordField.getText();
        String role = roleCombo.getValue();

        if (name.isEmpty() || username.isEmpty() || password.isEmpty()) {
            AlertUtil.warn("Preencha nome, usuário e senha.");
            return;
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", name);
        body.put("username", username);
        body.put("password", password);
        body.put("role", role == null ? "USUARIO" : role);
        body.put("active", true);

        saveButton.setDisable(true);
        AsyncUtil.run(
                () -> ApiClientService.getInstance().post("/api/users", body),
                saved -> {
                    saveButton.setDisable(false);
                    AlertUtil.info("Usuário cadastrado com sucesso!");
                    nameField.clear();
                    usernameField.clear();
                    passwordField.clear();
                    roleCombo.getSelectionModel().select("USUARIO");
                    loadUsers();
                },
                err -> {
                    saveButton.setDisable(false);
                    AlertUtil.error(err);
                }
        );
    }

    private void toggleStatus(JsonNode user) {
        long id = user.path("id").asLong();
        boolean nextActive = !isActive(user);
        String actionLabel = nextActive ? "ativar" : "inativar";

        if (!AlertUtil.confirm("Deseja " + actionLabel + " o usuário " + user.path("username").asText() + "?")) {
            return;
        }

        Map<String, Object> body = Map.of("active", nextActive);
        AsyncUtil.run(
                () -> ApiClientService.getInstance().patch("/api/users/" + id + "/status", body),
                res -> {
                    AlertUtil.info("Status atualizado com sucesso!");
                    loadUsers();
                },
                AlertUtil::error
        );
    }

    private boolean isActive(JsonNode u) {
        return u.has("active") ? u.path("active").asBoolean(true)
                : !"INATIVO".equalsIgnoreCase(u.path("status").asText("ATIVO"));
    }
}