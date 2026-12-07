package com.example.velonet.download_upload_pack;

import android.os.Handler;
import android.os.Looper;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.velonet.NetworkClient;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import okhttp3.CacheControl;
import okhttp3.Call;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okio.BufferedSink;

public class UploadTester {

    public interface UploadCallback {
        void onProgress(int progressPercent, double currentMbps);
        void onComplete(double finalMbps);
        void onCancelled();
        void onError(String message);
    }

    private static final int THREAD_COUNT = 3;
    private static final long TEST_DURATION_MS = 8000L;
    private static final long UPDATE_INTERVAL_MS = 150L;
    private static final int PAYLOAD_SIZE_BYTES = 1024 * 1024; // 1 MB per POST
    private static final int CHUNK_SIZE = 8192;

    private final OkHttpClient client;
    private final byte[] randomPayload;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final AtomicBoolean cancelled = new AtomicBoolean(false);
    private final List<Call> activeCalls = Collections.synchronizedList(new ArrayList<>());
    private ExecutorService workerPool;
    private ExecutorService monitorPool;

    public UploadTester() {
        this.client = NetworkClient.getClient().newBuilder()
                .writeTimeout(10, TimeUnit.SECONDS)
                .readTimeout(10, TimeUnit.SECONDS)
                .build();
        this.randomPayload = new byte[PAYLOAD_SIZE_BYTES];
        new Random().nextBytes(this.randomPayload);
    }

    public void startUploadTest(String ulUrl, UploadCallback callback) {
        if (ulUrl == null || ulUrl.trim().isEmpty()) {
            mainHandler.post(() -> callback.onError("Invalid upload URL"));
            return;
        }

        cancel();
        cancelled.set(false);
        activeCalls.clear();

        AtomicLong totalUploadedBytes = new AtomicLong(0L);
        AtomicBoolean anySuccess = new AtomicBoolean(false);
        AtomicBoolean anyFailure = new AtomicBoolean(false);

        long startNs = System.nanoTime();
        long deadlineNs = startNs + TimeUnit.MILLISECONDS.toNanos(TEST_DURATION_MS);

        workerPool = Executors.newFixedThreadPool(THREAD_COUNT);
        monitorPool = Executors.newSingleThreadExecutor();

        for (int i = 0; i < THREAD_COUNT; i++) {
            workerPool.execute(() -> {
                while (!cancelled.get() && System.nanoTime() < deadlineNs) {
                    String sep = ulUrl.contains("?") ? "&" : "?";
                    String url = ulUrl + sep + "r=" + System.nanoTime();

                    RequestBody body = new RequestBody() {
                        @Nullable
                        @Override
                        public MediaType contentType() {
                            return MediaType.parse("application/octet-stream");
                        }

                        @Override
                        public long contentLength() {
                            return randomPayload.length;
                        }

                        @Override
                        public void writeTo(@NonNull BufferedSink sink) throws IOException {
                            int offset = 0;
                            while (offset < randomPayload.length
                                    && !cancelled.get()
                                    && System.nanoTime() < deadlineNs) {
                                int len = Math.min(CHUNK_SIZE, randomPayload.length - offset);
                                sink.write(randomPayload, offset, len);
                                sink.flush();
                                offset += len;
                                totalUploadedBytes.addAndGet(len);
                            }
                        }
                    };

                    Request request = new Request.Builder()
                            .url(url)
                            .cacheControl(CacheControl.FORCE_NETWORK)
                            .post(body)
                            .build();

                    Call call = client.newCall(request);
                    activeCalls.add(call);

                    try (Response response = call.execute()) {
                        if (response.isSuccessful()) {
                            anySuccess.set(true);
                        } else {
                            anyFailure.set(true);
                        }
                    } catch (IOException e) {
                        if (!cancelled.get()) {
                            anyFailure.set(true);
                        }
                    } finally {
                        activeCalls.remove(call);
                    }
                }
            });
        }

        monitorPool.execute(() -> {
            while (!cancelled.get() && System.nanoTime() < deadlineNs) {
                long nowNs = System.nanoTime();
                long elapsedMs = Math.max(1L, (nowNs - startNs) / 1_000_000L);
                int progress = (int) Math.min(99L, (elapsedMs * 100L) / TEST_DURATION_MS);

                double elapsedSec = elapsedMs / 1000.0;
                double liveMbps = ((totalUploadedBytes.get() * 8.0) / elapsedSec) / 1_000_000.0;

                mainHandler.post(() -> {
                    if (!cancelled.get()) {
                        callback.onProgress(progress, Math.max(0.0, liveMbps));
                    }
                });

                try {
                    Thread.sleep(UPDATE_INTERVAL_MS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }

            shutdownPools();

            if (cancelled.get()) {
                mainHandler.post(callback::onCancelled);
                return;
            }

            long totalElapsedMs = Math.max(1L, (System.nanoTime() - startNs) / 1_000_000L);
            double totalSec = totalElapsedMs / 1000.0;
            double finalMbps = ((totalUploadedBytes.get() * 8.0) / totalSec) / 1_000_000.0;

            if (!anySuccess.get() && totalUploadedBytes.get() == 0L && anyFailure.get()) {
                mainHandler.post(() -> callback.onError("Upload test failed"));
                return;
            }

            double resultMbps = Math.max(0.0, finalMbps);
            mainHandler.post(() -> {
                callback.onProgress(100, resultMbps);
                callback.onComplete(resultMbps);
            });
        });
    }

    public void cancel() {
        cancelled.set(true);
        synchronized (activeCalls) {
            for (Call call : activeCalls) {
                call.cancel();
            }
            activeCalls.clear();
        }
        shutdownPools();
    }

    private void shutdownPools() {
        if (workerPool != null) {
            workerPool.shutdownNow();
            workerPool = null;
        }
        if (monitorPool != null) {
            monitorPool.shutdownNow();
            monitorPool = null;
        }
    }
}
