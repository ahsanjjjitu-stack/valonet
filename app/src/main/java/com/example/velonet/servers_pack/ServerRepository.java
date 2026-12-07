package com.example.velonet.servers_pack;

import android.content.Context;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class ServerRepository {
    public static List<SpeedServer> loadServersFromAssets(Context context) {
        try {
            InputStream is = context.getAssets().open("servers.json");
            int size = is.available();
            byte[] buffer = new byte[size];
            int read = is.read(buffer);
            is.close();

            if (read <= 0) {
                return new ArrayList<>();
            }

            String json = new String(buffer, StandardCharsets.UTF_8);
            Type listType = new TypeToken<List<SpeedServer>>() {}.getType();
            List<SpeedServer> servers = new Gson().fromJson(json, listType);
            return servers != null ? servers : new ArrayList<>();
        } catch (IOException e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }
}
