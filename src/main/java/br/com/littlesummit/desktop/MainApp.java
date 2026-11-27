package br.com.littlesummit.desktop;

import br.com.littlesummit.desktop.util.SceneManager;
import javafx.application.Application;
import javafx.stage.Stage;

/**
 * REFERÊNCIA — a classe de entrada é do IGOR. Se ele já criou uma, apenas faça o start()
 * chamar SceneManager.init(stage) e SceneManager.showLogin().
 */
public class MainApp extends Application {

    @Override
    public void start(Stage stage) throws Exception {
        SceneManager.init(stage);
        SceneManager.showLogin();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
