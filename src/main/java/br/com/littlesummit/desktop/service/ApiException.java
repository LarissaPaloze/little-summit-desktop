package br.com.littlesummit.desktop.service;

/**
 * Erro devolvido pela API (HTTP != 2xx) ou falha de comunicação (status 0).
 */
public class ApiException extends Exception {
    private final int status;

    public ApiException(int status, String message) {
        super(message);
        this.status = status;
    }

    public int getStatus() {
        return status;
    }
}
