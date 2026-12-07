package com.example.velonet;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;

public class NetworkClient {
    private static volatile OkHttpClient instance;

    public static OkHttpClient getClient() {
        if (instance == null) {
            synchronized (NetworkClient.class) {
                if (instance == null) {
                    instance = new OkHttpClient.Builder()
                            .connectTimeout(4, TimeUnit.SECONDS)
                            .readTimeout(4, TimeUnit.SECONDS)
                            .writeTimeout(4, TimeUnit.SECONDS)
                            .retryOnConnectionFailure(true)
                            .build();
                }
            }
        }
        return instance;
    }
}
