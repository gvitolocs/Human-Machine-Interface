package com.tirocinio1.tirocinio1;

import java.util.Objects;

public final class ApplicationServices {
    private static volatile AppRuntime runtime;

    private ApplicationServices() {
    }

    public static void initialize(AppRuntime appRuntime) {
        runtime = Objects.requireNonNull(appRuntime, "appRuntime");
    }

    public static AppRuntime requireRuntime() {
        AppRuntime current = runtime;
        if (current == null) {
            throw new IllegalStateException("Application services have not been initialized");
        }
        return current;
    }

    public static void shutdown() {
        AppRuntime current = runtime;
        runtime = null;
        if (current != null) {
            current.close();
        }
    }
}
