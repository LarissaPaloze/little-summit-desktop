package br.com.littlesummit.desktop.controller;

import br.com.littlesummit.desktop.service.ApiClientService;
import br.com.littlesummit.desktop.util.SceneManager;
import br.com.littlesummit.desktop.util.ViewNavigator;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

import java.util.List;

/**
 * Layout principal: menu lateral fixo + área central. O botão "Usuários" só aparece para ADM.
 */
public class MainController {

    @FXML private StackPane contentArea;
    @FXML private Label userNameLabel;
    @FXML private Label userRoleLabel;
    @FXML private Button btnDashboard, btnMaterials, btnProducts, btnProduction, btnStock, btnHistory, btnAi, btnUsers;

    private List<Button> menuButtons;

    @FXML
    private void initialize() {
        ApiClientService api = ApiClientService.getInstance();
        userNameLabel.setText(api.getName());
        userRoleLabel.setText(api.isAdmin() ? "ADMINISTRADOR" : "OPERADOR");

        // Controle de perfil: USUARIO não vê (nem ocupa espaço de) o menu de Usuários
        boolean admin = api.isAdmin();
        btnUsers.setVisible(admin);
        btnUsers.setManaged(admin);

        menuButtons = List.of(btnDashboard, btnMaterials, btnProducts, btnProduction, btnStock, btnHistory, btnAi, btnUsers);
        openDashboard();
    }

    @FXML private void openDashboard()  { navigate(btnDashboard, "DashboardView"); }
    @FXML private void openMaterials()  { navigate(btnMaterials, "MaterialsView"); }
    @FXML private void openProducts()   { navigate(btnProducts, "ProductsView"); }
    @FXML private void openProduction() { navigate(btnProduction, "ProductionView"); }
    @FXML private void openStock()      { navigate(btnStock, "StockMovementsView"); }
    @FXML private void openHistory()    { navigate(btnHistory, "HistoryView"); }
    @FXML private void openAi()         { navigate(btnAi, "AiView"); }

    @FXML
    private void openUsers() {
        if (!ApiClientService.getInstance().isAdmin()) return; // segurança extra além de esconder o botão
        navigate(btnUsers, "UsersView");
    }

    @FXML
    private void onLogout() {
        ApiClientService.getInstance().logout();
        try {
            SceneManager.showLogin();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void navigate(Button active, String view) {
        menuButtons.forEach(b -> b.getStyleClass().remove("menu-button-active"));
        active.getStyleClass().add("menu-button-active");
        ViewNavigator.show(contentArea, view);
    }
}