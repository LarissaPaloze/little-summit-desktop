package br.com.littlesummit.desktop.util;

import br.com.littlesummit.desktop.service.ApiException;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;

/**
 * Janelas de alerta padronizadas para todas as telas.
 */
public final class AlertUtil {

    private AlertUtil() { }

    public static void info(String message) {
        show(Alert.AlertType.INFORMATION, "Little Summit", message);
    }

    public static void warn(String message) {
        show(Alert.AlertType.WARNING, "Atenção", message);
    }

    /** Traduz o erro da API (400, 403, 409...) em mensagem amigável. */
    public static void error(Throwable t) {
        String msg;
        if (t instanceof ApiException api) {
            msg = switch (api.getStatus()) {
                case 0 -> "Não foi possível comunicar com o servidor. Verifique a rede e o IP configurado.";
                case 401 -> "Sessão inválida. Faça login novamente.";
                case 403 -> "Você não tem permissão para esta operação.";
                default -> api.getMessage();
            };
        } else {
            msg = "Erro inesperado: " + t.getMessage();
        }
        show(Alert.AlertType.ERROR, "Erro", msg);
    }

    public static boolean confirm(String message) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.YES, ButtonType.NO);
        a.setHeaderText(null);
        return a.showAndWait().filter(b -> b == ButtonType.YES).isPresent();
    }

    private static void show(Alert.AlertType type, String title, String message) {
        Alert a = new Alert(type, message);
        a.setTitle(title);
        a.setHeaderText(null);
        a.showAndWait();
    }
}
