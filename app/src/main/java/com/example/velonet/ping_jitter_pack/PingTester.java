package com.example.velonet.ping_jitter_pack;

import android.os.Handler;
import android.os.Looper;

import com.example.velonet.NetworkClient;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import okhttp3.CacheControl;
import okhttp3.Call;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class PingTester {

    public interface PingCallback {
        void onProgress(int progressPercent, double currentPingMs, double currentJitterMs, double currentLossPercent);
        void onComplete(PingResult result);
        void onCancelled();
        void onError(String message);
    }

    private static final int DEFAULT_ATTEMPTS = 10;
    private static final long DELAY_BETWEEN_PINGS_MS = 60L;

    private final OkHttpClient client;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final AtomicBoolean cancelled = new AtomicBoolean(false);
    private Call activeCall;

    public PingTester() {
        this.client = NetworkClient.getClient();
    }

    public void startPingTest(String pingUrl, PingCallback callback) {
        if (pingUrl == null || pingUrl.trim().isEmpty()) {
            mainHandler.post(() -> callback.onError("Invalid ping URL"));
            return;
        }

        cancelled.set(false);

        executor.execute(() -> {
            List<Double> successfulPings = new ArrayList<>();
            int failedCount = 0;

            for (int i = 1; i <= DEFAULT_ATTEMPTS; i++) {
                if (cancelled.get()) {
                    mainHandler.post(callback::onCancelled);
                    return;
                }

                long singlePing = executeSingleRequest(pingUrl);
                if (singlePing >= 0) {
                    successfulPings.add((double) singlePing);
                } else {
                    failedCount++;
                }

                int progress = (int) Math.round((i * 100.0) / DEFAULT_ATTEMPTS);
                double lossPct = (failedCount * 100.0) / i;
                double minPing = successfulPings.isEmpty() ? -1.0 : calculateMin(successfulPings);
                double jitter = calculateJitter(successfulPings);

                final int progFinal = progress;
                final double pingFinal = minPing;
                final double jitterFinal = jitter;
                final double lossFinal = lossPct;

                mainHandler.post(() -> {
                    if (!cancelled.get()) {
                        callback.onProgress(progFinal, pingFinal, jitterFinal, lossFinal);
                    }
                });

                if (i < DEFAULT_ATTEMPTS && !cancelled.get()) {
                    try {
                        Thread.sleep(DELAY_BETWEEN_PINGS_MS);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        mainHandler.post(callback::onCancelled);
                        return;
                    }
                }
            }

            if (cancelled.get()) {
                mainHandler.post(callback::onCancelled);
                return;
            }

            if (successfulPings.isEmpty()) {
                mainHandler.post(() -> callback.onError("Ping failed for all attempts"));
                return;
            }

            double finalPing = calculateMin(successfulPings);
            double finalJitter = calculateJitter(successfulPings);
            double finalLoss = (failedCount * 100.0) / DEFAULT_ATTEMPTS;

            PingResult result = new PingResult(
                    finalPing,
                    finalJitter,
                    finalLoss,
                    successfulPings.size(),
                    DEFAULT_ATTEMPTS
            );

            mainHandler.post(() -> callback.onComplete(result));
        });
    }

    public void cancel() {
        cancelled.set(true);
        Call call = activeCall;
        if (call != null) {
            call.cancel();
        }
    }

    private long executeSingleRequest(String pingUrl) {
        // Cache bypass করার জন্য unique query parameter দিলে প্রতিবার আসল নেটওয়ার্ক রাউন্ড-ট্রিপ মাপা যায়
        String separator = pingUrl.contains("?") ? "&" : "?";
        String urlWithCacheBust = pingUrl + separator + "r=" + System.nanoTime();

        Request request = new Request.Builder()
                .url(urlWithCacheBust)
                .cacheControl(CacheControl.FORCE_NETWORK)
                .get()
                .build();

        Call call = client.newCall(request);
        activeCall = call;

        long startNs = System.nanoTime();
        try (Response response = call.execute()) {
            long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
            if (response.isSuccessful()) {
                return Math.max(1L, elapsedMs);
            }
            return -1L;
        } catch (IOException e) {
            return -1L;
        } finally {
            if (activeCall == call) {
                activeCall = null;
            }
        }
    }

    private double calculateMin(List<Double> values) {
        double min = Double.MAX_VALUE;
        for (double v : values) {
            if (v < min) {
                min = v;
            }
        }
        return min == Double.MAX_VALUE ? 0.0 : min;
    }

    private double calculateJitter(List<Double> values) {
        if (values.size() < 2) {
            return 0.0;
        }
        double diffSum = 0.0;
        for (int i = 1; i < values.size(); i++) {
            diffSum += Math.abs(values.get(i) - values.get(i - 1));
        }
        return diffSum / (values.size() - 1);
    }
}
