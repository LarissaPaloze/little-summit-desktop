package br.com.littlesummit.desktop.controller;

import br.com.littlesummit.desktop.service.ApiClientService;
import br.com.littlesummit.desktop.service.ApiException;
import br.com.littlesummit.desktop.util.AsyncUtil;
import br.com.littlesummit.desktop.util.SceneManager;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;

/**
 * Tela de login: chama ApiClientService.login(...) e abre o layout principal em caso de sucesso.
 */
public class LoginController {

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;
    @FXML private Button loginButton;
    @FXML private ProgressIndicator progress;

    @FXML
    private void onLogin() {
        String user = usernameField.getText() == null ? "" : usernameField.getText().trim();
        String pass = passwordField.getText() == null ? "" : passwordField.getText();

        if (user.isEmpty() || pass.isEmpty()) {
            showError("Informe usuário e senha.");
            return;
        }

        setLoading(true);
        AsyncUtil.run(() -> {
            ApiClientService.getInstance().login(user, pass);
            return true;
        }, ok -> {
            try {
                SceneManager.showMain();
            } catch (Exception e) {
                setLoading(false);
                showError("Erro ao abrir a tela principal: " + e.getMessage());
            }
        }, err -> {
            setLoading(false);
            if (err instanceof ApiException api) {
                if (api.getStatus() == 401) showError("Usuário ou senha inválidos.");
                else if (api.getStatus() == 0) showError("Servidor indisponível. Verifique a rede e o IP da Máquina 2.");
                else showError(api.getMessage());
            } else {
                showError("Erro inesperado: " + err.getMessage());
            }
        });
    }

    private void showError(String msg) {
        errorLabel.setText(msg);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void setLoading(boolean loading) {
        loginButton.setDisable(loading);
        progress.setVisible(loading);
        progress.setManaged(loading);
        if (loading) {
            errorLabel.setVisible(false);
            errorLabel.setManaged(false);
        }
    }
}
