package com.atamoto.client.ui;

import javafx.application.Platform;

import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Consumer;

public class FxAsyncTaskRunner implements AsyncTaskRunner {

    @Override
    public <T> void run(
            Callable<T> task,
            Consumer<T> onSuccess,
            Consumer<Throwable> onError
    ) {
        CompletableFuture
                .supplyAsync(() -> {
                    try {
                        return task.call();
                    } catch (Exception e) {
                        throw new CompletionException(e);
                    }
                })
                .whenComplete((result, error) -> Platform.runLater(() -> {
                    if (error != null) {
                        onError.accept(unwrap(error));
                    } else {
                        onSuccess.accept(result);
                    }
                }));
    }

    private Throwable unwrap(Throwable error) {
        return error instanceof CompletionException && error.getCause() != null
                ? error.getCause()
                : error;
    }
}
