package br.com.littlesummit.desktop.util;

import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

import java.net.URL;

/**
 * Carrega uma tela (FXML) dentro da área central do layout principal.
 * Se o FXML ainda não existir (telas do Nicolas), mostra um aviso em vez de quebrar.
 */
public final class ViewNavigator {

    private ViewNavigator() { }

    public static void show(StackPane contentArea, String viewName) {
        URL url = ViewNavigator.class.getResource("/view/" + viewName + ".fxml");
        Node node;
        if (url == null) {
            Label l = new Label("Tela \"" + viewName + "\" ainda não implementada.");
            l.getStyleClass().add("placeholder");
            StackPane p = new StackPane(l);
            StackPane.setAlignment(l, Pos.CENTER);
            node = p;
        } else {
            try {
                node = FXMLLoader.load(url);
            } catch (Exception e) {
                e.printStackTrace();
                AlertUtil.error(e);
                return;
            }
        }
        contentArea.getChildren().setAll(node);
    }
}
