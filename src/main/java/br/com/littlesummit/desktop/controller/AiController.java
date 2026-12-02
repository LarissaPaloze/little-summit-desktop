package br.com.littlesummit.desktop.controller;

import br.com.littlesummit.desktop.service.ApiClientService;
import br.com.littlesummit.desktop.service.ApiException;
import br.com.littlesummit.desktop.util.AsyncUtil;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/**
 * Tela da Summit AI:
 * - GET  /api/ai/status -> verifica disponibilidade do Ollama no servidor backend
 * - POST /api/ai/chat   -> envia perguntas com contexto real do estoque e produção
 */
public class AiController {

    private static final int MAX_CHARS = 2000;
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    @FXML private Label statusBadge;
    @FXML private Label charCountLabel;
    @FXML private HBox offlineBanner;
    @FXML private HBox typingBox;
    @FXML private ScrollPane chatScrollPane;
    @FXML private VBox chatContainer;
    @FXML private TextArea promptArea;
    @FXML private Button sendButton;

    private boolean sending = false;
    private String currentModel = "qwen2.5:7b";

    @FXML
    private void initialize() {
        promptArea.textProperty().addListener((obs, oldText, newText) -> {
            String text = newText == null ? "" : newText;
            if (text.length() > MAX_CHARS) {
                promptArea.setText(text.substring(0, MAX_CHARS));
                return;
            }
            charCountLabel.setText(text.length() + " / " + MAX_CHARS);
            updateSendButtonState();
        });

        appendWelcomeMessage();
        checkStatus();
    }

    @FXML
    private void checkStatus() {
        setStatusStyle("ai-status-checking");
        statusBadge.setText("● Verificando status...");

        AsyncUtil.run(() -> ApiClientService.getInstance().get("/api/ai/status"), res -> {
            boolean disponivel = res.path("disponivel").asBoolean(false);
            currentModel = res.path("modelo").asText("qwen2.5:7b");

            if (disponivel) {
                setStatusStyle("ai-status-online");
                statusBadge.setText("● Online (" + currentModel + ")");
                setOfflineBannerVisible(false);
            } else {
                setStatusStyle("ai-status-offline");
                statusBadge.setText("● Offline (" + currentModel + ")");
                setOfflineBannerVisible(true);
            }
        }, err -> {
            setStatusStyle("ai-status-offline");
            statusBadge.setText("● Servidor indisponível");
            setOfflineBannerVisible(true);
        });
    }

    @FXML
    private void clearChat() {
        chatContainer.getChildren().clear();
        appendWelcomeMessage();
    }

    @FXML private void onQuickCritical() { sendQuestion("Quais insumos estão em estado crítico ou esgotados no momento?"); }
    @FXML private void onQuickRestock()  { sendQuestion("Quais materiais precisamos repor com prioridade e por quê?"); }
    @FXML private void onQuickCapacity() { sendQuestion("Qual é a capacidade máxima de produção atual de cada produto ativo?"); }
    @FXML private void onQuickSummary()  { sendQuestion("Faça um resumo geral da situação atual do estoque da Little Summit."); }

    @FXML
    private void onPromptKeyPressed(KeyEvent event) {
        if (event.getCode() == KeyCode.ENTER && !event.isShiftDown()) {
            event.consume();
            onSend();
        }
    }

    @FXML
    private void onSend() {
        String question = promptArea.getText() == null ? "" : promptArea.getText().trim();
        if (question.isEmpty() || sending) return;

        promptArea.clear();
        sendQuestion(question);
    }

    private void sendQuestion(String question) {
        if (sending || question.isBlank()) return;

        appendUserMessage(question);
        setLoading(true);

        AsyncUtil.run(
                () -> ApiClientService.getInstance().post("/api/ai/chat", Map.of("pergunta", question)),
                this::handleChatSuccess,
                this::handleChatError
        );
    }

    private void handleChatSuccess(JsonNode res) {
        setLoading(false);
        setStatusStyle("ai-status-online");
        statusBadge.setText("● Online (" + currentModel + ")");
        setOfflineBannerVisible(false);

        String resposta = res.path("resposta").asText("Sem resposta retornada pela IA.");
        String modelo = res.path("modelo").asText(currentModel);
        String time = resolveTimestamp(res.path("dataHora"));

        appendAiMessage(resposta, modelo, time);
    }

    private void handleChatError(Throwable err) {
        setLoading(false);

        String friendlyMessage;
        if (err instanceof ApiException api) {
            friendlyMessage = switch (api.getStatus()) {
                case 503 -> "A Summit AI está temporariamente indisponível porque o Ollama não respondeu no servidor.";
                case 502 -> "Não foi possível obter uma resposta válida do modelo de IA.";
                case 400 -> "A pergunta enviada é inválida ou ultrapassou o limite de 2000 caracteres.";
                case 401 -> "Sessão expirada ou inválida. Faça login novamente.";
                case 0   -> "Tempo limite excedido ou servidor backend inacessível. Verifique se a Máquina 2 e o Ollama estão ativos.";
                default  -> "Erro ao consultar a Summit AI: " + api.getMessage();
            };

            if (api.getStatus() == 503 || api.getStatus() == 0) {
                setStatusStyle("ai-status-offline");
                statusBadge.setText("● Offline (" + currentModel + ")");
                setOfflineBannerVisible(true);
            }
        } else {
            friendlyMessage = "Erro inesperado ao consultar a Summit AI: " + err.getMessage();
        }

        appendErrorMessage(friendlyMessage);
    }

    private void appendWelcomeMessage() {
        String welcome = "Olá! Eu sou a Summit AI, assistente de gestão da Little Summit Studio.\n"
                + "Posso consultar os saldos atuais de insumos, apontar itens críticos ou baixos e calcular "
                + "a capacidade produtiva individual dos produtos cadastrados. Como posso ajudar?";
        appendAiMessage(welcome, currentModel, LocalTime.now().format(TIME_FMT));
    }

    private void appendUserMessage(String text) {
        VBox bubble = buildBubble(
                "Você",
                LocalTime.now().format(TIME_FMT),
                text,
                "ai-bubble-user"
        );
        HBox row = new HBox(bubble);
        row.setAlignment(Pos.CENTER_RIGHT);
        chatContainer.getChildren().add(row);
        scrollToBottom();
    }

    private void appendAiMessage(String text, String model, String time) {
        VBox bubble = buildBubble(
                "Summit AI • " + model,
                time,
                text,
                "ai-bubble-assistant"
        );
        HBox row = new HBox(bubble);
        row.setAlignment(Pos.CENTER_LEFT);
        chatContainer.getChildren().add(row);
        scrollToBottom();
    }

    private void appendErrorMessage(String text) {
        VBox bubble = buildBubble(
                "Aviso do Sistema",
                LocalTime.now().format(TIME_FMT),
                text,
                "ai-bubble-error"
        );
        HBox row = new HBox(bubble);
        row.setAlignment(Pos.CENTER_LEFT);
        chatContainer.getChildren().add(row);
        scrollToBottom();
    }

    private VBox buildBubble(String sender, String time, String bodyText, String bubbleStyleClass) {
        Label senderLabel = new Label(sender);
        senderLabel.getStyleClass().add("ai-bubble-sender");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label timeLabel = new Label(time);
        timeLabel.getStyleClass().add("ai-bubble-time");

        HBox header = new HBox(8, senderLabel, spacer, timeLabel);
        header.setAlignment(Pos.CENTER_LEFT);

        Label body = new Label(bodyText);
        body.setWrapText(true);
        body.getStyleClass().add("ai-bubble-text");

        VBox bubble = new VBox(6, header, body);
        bubble.getStyleClass().addAll("ai-bubble", bubbleStyleClass);
        bubble.setMaxWidth(680);
        return bubble;
    }

    private String resolveTimestamp(JsonNode dateNode) {
        if (dateNode != null && dateNode.isTextual()) {
            try {
                return LocalDateTime.parse(dateNode.asText()).format(TIME_FMT);
            } catch (Exception ignored) {
                // fallback para horário local
            }
        }
        return LocalTime.now().format(TIME_FMT);
    }

    private void setLoading(boolean loading) {
        this.sending = loading;
        typingBox.setVisible(loading);
        typingBox.setManaged(loading);
        updateSendButtonState();
        if (loading) scrollToBottom();
    }

    private void updateSendButtonState() {
        boolean empty = promptArea.getText() == null || promptArea.getText().trim().isEmpty();
        sendButton.setDisable(sending || empty);
    }

    private void setOfflineBannerVisible(boolean visible) {
        offlineBanner.setVisible(visible);
        offlineBanner.setManaged(visible);
    }

    private void setStatusStyle(String activeClass) {
        statusBadge.getStyleClass().removeAll("ai-status-online", "ai-status-offline", "ai-status-checking");
        statusBadge.getStyleClass().add(activeClass);
    }

    private void scrollToBottom() {
        Platform.runLater(() -> {
            chatContainer.layout();
            chatScrollPane.layout();
            chatScrollPane.setVvalue(1.0);
        });
    }
}