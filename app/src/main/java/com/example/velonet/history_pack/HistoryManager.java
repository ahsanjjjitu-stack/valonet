package com.example.velonet.history_pack;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class HistoryManager {
    private static final String PREF_NAME = "speedtest_history_prefs";
    private static final String KEY_HISTORY_LIST = "history_list_json";
    private static final int MAX_ITEMS = 100;

    private final SharedPreferences prefs;
    private final Gson gson;

    public HistoryManager(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        this.gson = new Gson();
    }

    public boolean addHistoryItem(TestHistoryItem item) {
        if (item == null) {
            return false;
        }
        List<TestHistoryItem> list = getAllHistory();
        if (list.size() >= MAX_ITEMS) {
            return false;
        }
        list.add(0, item);
        saveList(list);
        return true;
    }

    public List<TestHistoryItem> getAllHistory() {
        String json = prefs.getString(KEY_HISTORY_LIST, null);
        if (json == null || json.isEmpty()) {
            return new ArrayList<>();
        }
        try {
            Type type = new TypeToken<List<TestHistoryItem>>() {}.getType();
            List<TestHistoryItem> list = gson.fromJson(json, type);
            return list != null ? list : new ArrayList<>();
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    public void deleteItemById(long id) {
        List<TestHistoryItem> list = getAllHistory();
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id == id) {
                list.remove(i);
                break;
            }
        }
        saveList(list);
    }

    public void clearAllHistory() {
        prefs.edit().remove(KEY_HISTORY_LIST).apply();
    }

    private void saveList(List<TestHistoryItem> list) {
        String json = gson.toJson(list);
        prefs.edit().putString(KEY_HISTORY_LIST, json).apply();
    }
}
