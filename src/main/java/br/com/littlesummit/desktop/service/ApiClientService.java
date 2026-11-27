package br.com.littlesummit.desktop.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;

/**
 * REFERÊNCIA / STUB — esta classe é do IGOR. Se o ApiClientService dele já estiver no
 * repositório, NÃO use este arquivo: apenas confira se ele tem os métodos usados pelas
 * minhas telas (getInstance, login, get, post, put, getName, getRole, isAdmin, logout).
 */
public class ApiClientService {

    private static final ApiClientService INSTANCE = new ApiClientService();

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final ObjectMapper mapper = new ObjectMapper();
    private final String baseUrl = System.getProperty("api.url", "http://localhost:8080");

    private String authHeader;
    private String name;
    private String role;

    private ApiClientService() { }

    public static ApiClientService getInstance() {
        return INSTANCE;
    }

    /** Autentica em POST /api/auth/login e guarda o header Basic + perfil na sessão. */
    public void login(String username, String password) throws ApiException {
        authHeader = "Basic " + Base64.getEncoder()
                .encodeToString((username + ":" + password).getBytes(StandardCharsets.UTF_8));
        try {
            JsonNode user = post("/api/auth/login", null);
            this.name = user.path("name").asText(username);
            this.role = user.path("role").asText("USUARIO");
        } catch (ApiException e) {
            logout();
            throw e;
        }
    }

    public void logout() {
        authHeader = null;
        name = null;
        role = null;
    }

    public String getName() { return name; }
    public String getRole() { return role; }
    public boolean isAdmin() { return "ADM".equals(role); }

    public JsonNode get(String path) throws ApiException { return send("GET", path, null); }
    public JsonNode post(String path, Object body) throws ApiException { return send("POST", path, body); }
    public JsonNode put(String path, Object body) throws ApiException { return send("PUT", path, body); }
    public JsonNode patch(String path, Object body) throws ApiException { return send("PATCH", path, body); }

    private JsonNode send(String method, String path, Object body) throws ApiException {
        try {
            HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json");
            if (authHeader != null) b.header("Authorization", authHeader);
            HttpRequest.BodyPublisher pub = body == null
                    ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body));
            HttpResponse<String> res = http.send(b.method(method, pub).build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            String text = res.body() == null ? "" : res.body();
            JsonNode json = text.isBlank() ? mapper.nullNode() : mapper.readTree(text);
            if (res.statusCode() >= 200 && res.statusCode() < 300) return json;

            String msg = json.path("message").asText("");
            throw new ApiException(res.statusCode(), msg.isBlank() ? "Erro HTTP " + res.statusCode() : msg);
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            throw new ApiException(0, "Não foi possível comunicar com o servidor.");
        }
    }
}
