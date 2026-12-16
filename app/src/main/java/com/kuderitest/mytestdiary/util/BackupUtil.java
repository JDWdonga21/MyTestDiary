package com.kuderitest.mytestdiary.util;

import android.content.Context;
import android.net.Uri;

import com.kuderitest.mytestdiary.data.db.AppDatabase;
import com.kuderitest.mytestdiary.data.entity.JournalEntry;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.util.List;
import java.util.concurrent.Executors;

public class BackupUtil {

    public interface Callback {
        void onResult(boolean success);
    }

    public static void exportToUri(Context context, Uri uri, Callback callback) {
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                AppDatabase db = AppDatabase.getInstance(context);
                List<JournalEntry> entries = db.journalDao().getAll();

                JSONArray array = new JSONArray();
                for (JournalEntry e : entries) {
                    JSONObject obj = new JSONObject();
                    obj.put("id", e.id);
                    obj.put("recordDate", e.recordDate);
                    obj.put("title", e.title != null ? e.title : "");
                    obj.put("content", e.content != null ? e.content : "");
                    obj.put("weatherType", e.weatherType);
                    obj.put("moodScore", e.moodScore);
                    obj.put("isFavorite", e.isFavorite);
                    obj.put("createdAt", e.createdAt);
                    obj.put("updatedAt", e.updatedAt);
                    array.put(obj);
                }

                JSONObject root = new JSONObject();
                root.put("version", 1);
                root.put("exportedAt", DateUtil.now());
                root.put("journals", array);

                OutputStream os = context.getContentResolver().openOutputStream(uri);
                os.write(root.toString(2).getBytes("UTF-8"));
                os.close();
                callback.onResult(true);
            } catch (Exception e) {
                e.printStackTrace();
                callback.onResult(false);
            }
        });
    }

    public static void importFromUri(Context context, Uri uri, Callback callback) {
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                InputStream is = context.getContentResolver().openInputStream(uri);
                BufferedReader reader = new BufferedReader(new InputStreamReader(is, "UTF-8"));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) sb.append(line);
                is.close();

                JSONObject root = new JSONObject(sb.toString());
                JSONArray array = root.getJSONArray("journals");

                AppDatabase db = AppDatabase.getInstance(context);
                for (int i = 0; i < array.length(); i++) {
                    JSONObject obj = array.getJSONObject(i);
                    JournalEntry e = new JournalEntry();
                    e.recordDate = obj.optString("recordDate", DateUtil.today());
                    e.title = obj.optString("title", "");
                    e.content = obj.optString("content", "");
                    e.weatherType = obj.optInt("weatherType", -1);
                    e.moodScore = obj.optInt("moodScore", 0);
                    e.isFavorite = obj.optInt("isFavorite", 0);
                    e.createdAt = obj.optString("createdAt", DateUtil.now());
                    e.updatedAt = obj.optString("updatedAt", DateUtil.now());
                    db.journalDao().insert(e);
                }
                callback.onResult(true);
            } catch (Exception e) {
                e.printStackTrace();
                callback.onResult(false);
            }
        });
    }
}
