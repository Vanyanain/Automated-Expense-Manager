package com.smartwallet.util;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

import javax.inject.Inject;
import javax.inject.Singleton;

/**
 * Shared executors so we don't spawn ad-hoc threads. {@code disk} for DB work,
 * {@code main} to post results back to the UI thread.
 */
@Singleton
public class AppExecutors {

    private final Executor disk;
    private final Executor main;

    @Inject
    public AppExecutors() {
        this.disk = Executors.newFixedThreadPool(3);
        this.main = new MainThreadExecutor();
    }

    public Executor disk() { return disk; }
    public Executor main() { return main; }

    private static class MainThreadExecutor implements Executor {
        private final Handler handler = new Handler(Looper.getMainLooper());
        @Override public void execute(Runnable command) { handler.post(command); }
    }
}
