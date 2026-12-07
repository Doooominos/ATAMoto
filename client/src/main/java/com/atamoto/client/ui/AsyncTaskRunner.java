package com.atamoto.client.ui;

import java.util.concurrent.Callable;
import java.util.function.Consumer;

public interface AsyncTaskRunner {

    <T> void run(Callable<T> task, Consumer<T> onSuccess, Consumer<Throwable> onError);

    default void runVoid(
            ThrowingRunnable task,
            Runnable onSuccess,
            Consumer<Throwable> onError
    ) {
        run(
                () -> {
                    task.run();
                    return null;
                },
                ignored -> onSuccess.run(),
                onError
        );
    }

    @FunctionalInterface
    interface ThrowingRunnable {
        void run() throws Exception;
    }
}
