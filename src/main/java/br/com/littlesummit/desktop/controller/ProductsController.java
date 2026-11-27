package br.com.littlesummit.desktop.controller;

import br.com.littlesummit.desktop.model.Material;
import br.com.littlesummit.desktop.model.RecipeItem;
import br.com.littlesummit.desktop.service.ApiClientService;
import br.com.littlesummit.desktop.util.AlertUtil;
import br.com.littlesummit.desktop.util.AsyncUtil;
import br.com.littlesummit.desktop.util.JsonUtil;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tela de Produtos: cadastra o produto final e monta dinamicamente a receita
 * (insumos + quantidade por unidade) enviada em POST/PUT /api/products.
 *
 * ATENÇÃO: os nomes dos campos da receita (materialId / quantityPerUnit) seguem o
 * ProductMaterialItemDTO do Mateus. Se ele usar outros nomes, ajuste SÓ em buildBody() e fillForm().
 */
public class ProductsController {

    @FXML private TableView<JsonNode> productsTable;
    @FXML private TableColumn<JsonNode, String> colName, colDescription, colItems, colActive;
    @FXML private TextField nameField, descriptionField, quantityField;
    @FXML private CheckBox activeCheck;
    @FXML private ComboBox<Material> materialCombo;
    @FXML private Label formTitle;
    @FXML private TableView<RecipeItem> recipeTable;
    @FXML private TableColumn<RecipeItem, String> colRecipeMaterial, colRecipeQty, colRecipeUnit;
    @FXML private TableColumn<RecipeItem, Void> colRecipeRemove;

    private final ObservableList<RecipeItem> recipe = FXCollections.observableArrayList();
    private List<Material> materials = new ArrayList<>();
    private Long editingId;

    @FXML
    private void initialize() {
        colName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().path("name").asText()));
        colDescription.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().path("description").asText("")));
        colItems.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().path("materials").size())));
        colActive.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().path("active").asBoolean(true) ? "Sim" : "Não"));

        colRecipeMaterial.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getMaterialName()));
        colRecipeQty.setCellValueFactory(c -> new SimpleStringProperty(JsonUtil.format(c.getValue().getQuantityPerUnit())));
        colRecipeUnit.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getUnit()));
        colRecipeRemove.setCellFactory(col -> new TableCell<>() {
            private final Button btn = new Button("Remover");
            {
                btn.setOnAction(e -> {
                    RecipeItem item = getTableRow() == null ? null : getTableRow().getItem();
                    if (item != null) recipe.remove(item);
                });
            }
            @Override
            protected void updateItem(Void v, boolean empty) {
                super.updateItem(v, empty);
                setGraphic(empty ? null : btn);
            }
        });
        recipeTable.setItems(recipe);

        productsTable.getSelectionModel().selectedItemProperty().addListener((obs, old, p) -> {
            if (p != null) fillForm(p);
        });

        loadAll();
    }

    private void loadAll() {
        AsyncUtil.run(() -> {
            ApiClientService api = ApiClientService.getInstance();
            List<Material> mats = JsonUtil.toList(api.get("/api/materials"), Material.class);
            List<JsonNode> prods = JsonUtil.toNodes(api.get("/api/products"));
            return Map.entry(mats, prods);
        }, result -> {
            materials = result.getKey();
            materialCombo.setItems(FXCollections.observableArrayList(materials));
            productsTable.setItems(FXCollections.observableArrayList(result.getValue()));
        }, AlertUtil::error);
    }

    private void fillForm(JsonNode p) {
        editingId = p.path("id").asLong();
        formTitle.setText("Editar produto #" + editingId);
        nameField.setText(p.path("name").asText());
        descriptionField.setText(p.path("description").asText(""));
        activeCheck.setSelected(p.path("active").asBoolean(true));

        recipe.clear();
        for (JsonNode it : p.path("materials")) {
            long matId = it.has("materialId") ? it.path("materialId").asLong() : it.path("material").path("id").asLong();
            Material m = materials.stream().filter(x -> x.getId() == matId).findFirst().orElse(null);
            String name = m != null ? m.getName() : it.path("materialName").asText("Insumo #" + matId);
            String unit = m != null ? m.getUnit() : it.path("unit").asText("");
            recipe.add(new RecipeItem(matId, name, unit, it.path("quantityPerUnit").decimalValue()));
        }
    }

    @FXML
    private void onAddItem() {
        Material m = materialCombo.getValue();
        if (m == null) {
            AlertUtil.warn("Selecione um insumo.");
            return;
        }
        BigDecimal qty;
        try {
            qty = JsonUtil.parseDecimal(quantityField.getText());
        } catch (Exception e) {
            AlertUtil.warn("Informe uma quantidade válida (ex.: 0,5).");
            return;
        }
        if (qty.signum() <= 0) {
            AlertUtil.warn("A quantidade por unidade deve ser maior que zero.");
            return;
        }
        if (recipe.stream().anyMatch(r -> r.getMaterialId().equals(m.getId()))) {
            AlertUtil.warn("Este insumo já está na receita. Remova-o para adicionar novamente.");
            return;
        }
        recipe.add(new RecipeItem(m.getId(), m.getName(), m.getUnit(), qty));
        materialCombo.getSelectionModel().clearSelection();
        quantityField.clear();
    }

    @FXML
    private void onNew() {
        editingId = null;
        productsTable.getSelectionModel().clearSelection();
        formTitle.setText("Novo produto");
        nameField.clear();
        descriptionField.clear();
        activeCheck.setSelected(true);
        quantityField.clear();
        materialCombo.getSelectionModel().clearSelection();
        recipe.clear();
    }

    private Map<String, Object> buildBody(String name) {
        List<Map<String, Object>> items = new ArrayList<>();
        for (RecipeItem r : recipe) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("materialId", r.getMaterialId());
            item.put("quantityPerUnit", r.getQuantityPerUnit());
            items.add(item);
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", name);
        body.put("description", descriptionField.getText().trim());
        body.put("active", activeCheck.isSelected());
        body.put("materials", items);
        return body;
    }

    @FXML
    private void onSave() {
        String name = nameField.getText().trim();
        if (name.isEmpty()) {
            AlertUtil.warn("Informe o nome do produto.");
            return;
        }
        if (recipe.isEmpty()) {
            AlertUtil.warn("Adicione pelo menos um insumo à receita.");
            return;
        }

        Map<String, Object> body = buildBody(name);
        Long id = editingId;
        AsyncUtil.run(() -> id == null
                        ? ApiClientService.getInstance().post("/api/products", body)
                        : ApiClientService.getInstance().put("/api/products/" + id, body),
                saved -> {
                    AlertUtil.info(id == null ? "Produto cadastrado com sucesso!" : "Produto atualizado com sucesso!");
                    onNew();
                    loadAll();
                }, AlertUtil::error);
    }
}
