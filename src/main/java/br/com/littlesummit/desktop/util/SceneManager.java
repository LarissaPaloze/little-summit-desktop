package br.com.littlesummit.desktop.util;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Controla a janela principal: alterna entre a tela de Login e o layout principal.
 */
public final class SceneManager {

    private static Stage stage;

    private SceneManager() { }

    public static void init(Stage primaryStage) {
        stage = primaryStage;
        stage.setTitle("Little Summit");
    }

    public static void showLogin() throws IOException {
        setScene("/view/LoginView.fxml", 480, 560);
        stage.setResizable(false);
        stage.centerOnScreen();
    }

    public static void showMain() throws IOException {
        stage.setResizable(true);
        setScene("/view/MainLayout.fxml", 1200, 720);
        stage.setMinWidth(1000);
        stage.setMinHeight(620);
        stage.centerOnScreen();
    }

    private static void setScene(String fxml, double w, double h) throws IOException {
        Parent root = FXMLLoader.load(SceneManager.class.getResource(fxml));
        Scene scene = new Scene(root, w, h);
        scene.getStylesheets().add(SceneManager.class.getResource("/css/app.css").toExternalForm());
        stage.setScene(scene);
        stage.show();
    }
}
