package com.example.velonet.servers_pack;

import android.os.Handler;
import android.os.Looper;

import com.example.velonet.servers_pack.SpeedServer;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import okhttp3.CacheControl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class ServerSelector {

    public interface SelectionCallback {
        void onServerSelected(SpeedServer bestServer, List<SpeedServer> rankedReachableServers);
        void onError(String message);
    }

    private static final ExecutorService executor = Executors.newFixedThreadPool(8);
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());
    private static final long FAST_ENOUGH_MS = 220L;

    private static final OkHttpClient fastPingClient = new OkHttpClient.Builder()
            .connectTimeout(1500, TimeUnit.MILLISECONDS)
            .readTimeout(1500, TimeUnit.MILLISECONDS)
            .writeTimeout(1500, TimeUnit.MILLISECONDS)
            .retryOnConnectionFailure(false)
            .build();

    public static void selectBestServer(List<SpeedServer> servers, SelectionCallback callback) {
        if (servers == null || servers.isEmpty()) {
            postError(callback, "Server list is empty");
            return;
        }

        executor.execute(() -> {
            CountDownLatch latch = new CountDownLatch(servers.size());
            AtomicBoolean earlyDispatched = new AtomicBoolean(false);
            AtomicReference<SpeedServer> bestRef = new AtomicReference<>(null);

            for (SpeedServer server : servers) {
                executor.execute(() -> {
                    try {
                        long pingMs = measureSinglePing(server.pingUrl);
                        server.latencyMs = pingMs;

                        if (pingMs >= 0) {
                            synchronized (bestRef) {
                                SpeedServer currentBest = bestRef.get();
                                if (currentBest == null || pingMs < currentBest.latencyMs) {
                                    bestRef.set(server);
                                }
                            }

                            if (pingMs <= FAST_ENOUGH_MS && earlyDispatched.compareAndSet(false, true)) {
                                SpeedServer chosen = bestRef.get();
                                List<SpeedServer> partialRanked = buildRankedReachable(servers);
                                mainHandler.post(() -> callback.onServerSelected(chosen, partialRanked));
                            }
                        }
                    } finally {
                        latch.countDown();
                    }
                });
            }

            try {
                latch.await(2200, TimeUnit.MILLISECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }

            List<SpeedServer> finalRanked = buildRankedReachable(servers);
            SpeedServer finalBest = finalRanked.isEmpty() ? bestRef.get() : finalRanked.get(0);

            if (!earlyDispatched.getAndSet(true)) {
                mainHandler.post(() -> {
                    if (finalBest != null) {
                        callback.onServerSelected(finalBest, finalRanked);
                    } else {
                        callback.onError("No reachable server found");
                    }
                });
            }
        });
    }

    public static List<SpeedServer> buildRankedReachable(List<SpeedServer> allServers) {
        List<SpeedServer> reachable = new ArrayList<>();
        if (allServers == null) return reachable;

        for (SpeedServer s : allServers) {
            if (s.latencyMs >= 0 && s.latencyMs < Long.MAX_VALUE) {
                reachable.add(s);
            }
        }

        Collections.sort(reachable, Comparator.comparingLong(s -> s.latencyMs));
        return reachable;
    }

    private static long measureSinglePing(String pingUrl) {
        if (pingUrl == null || pingUrl.trim().isEmpty()) {
            return -1;
        }

        String sep = pingUrl.contains("?") ? "&" : "?";
        String url = pingUrl + sep + "r=" + System.nanoTime();

        Request request = new Request.Builder()
                .url(url)
                .cacheControl(CacheControl.FORCE_NETWORK)
                .get()
                .build();

        long startNs = System.nanoTime();
        try (Response response = fastPingClient.newCall(request).execute()) {
            long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
            if (response.isSuccessful()) {
                return Math.max(1L, elapsedMs);
            }
            return -1;
        } catch (IOException e) {
            return -1;
        }
    }

    private static void postError(SelectionCallback callback, String msg) {
        mainHandler.post(() -> callback.onError(msg));
    }
}