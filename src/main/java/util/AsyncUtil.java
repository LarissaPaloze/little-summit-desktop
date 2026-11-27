package br.com.littlesummit.desktop.util;

import javafx.concurrent.Task;

import java.util.concurrent.Callable;
import java.util.function.Consumer;

/**
 * Executa chamadas HTTP fora da thread da interface (evita travar a janela).
 * Os callbacks onSuccess/onError rodam na thread JavaFX.
 */
public final class AsyncUtil {

    private AsyncUtil() { }

    public static <T> void run(Callable<T> work, Consumer<T> onSuccess, Consumer<Throwable> onError) {
        Task<T> task = new Task<>() {
            @Override
            protected T call() throws Exception {
                return work.call();
            }
        };
        task.setOnSucceeded(e -> onSuccess.accept(task.getValue()));
        task.setOnFailed(e -> onError.accept(task.getException()));
        Thread t = new Thread(task, "api-call");
        t.setDaemon(true);
        t.start();
    }
}
