package com.myjarvis.app;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Tasks, yaadein, chat aur activity log: sab phone ke andar ek JSON file mein. */
final class Store {
    static final String TASKS = "tasks";
    static final String MEMORIES = "memories";
    static final String LOG = "log";
    static final String CHAT = "chat";

    private static JSONObject data;

    private Store() {
    }

    private static File file(Context c) {
        return new File(c.getFilesDir(), "store.json");
    }

    private static JSONObject data(Context c) {
        if (data != null) return data;
        try (FileInputStream in = new FileInputStream(file(c))) {
            byte[] bytes = new byte[(int) file(c).length()];
            int read = 0;
            while (read < bytes.length) {
                int n = in.read(bytes, read, bytes.length - read);
                if (n < 0) break;
                read += n;
            }
            data = new JSONObject(new String(bytes, 0, read, StandardCharsets.UTF_8));
        } catch (IOException | JSONException e) {
            data = new JSONObject();
        }
        return data;
    }

    private static void save(Context c) {
        File temp = new File(c.getFilesDir(), "store.tmp");
        try (FileOutputStream out = new FileOutputStream(temp)) {
            out.write(data(c).toString().getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            return;
        }
        if (!temp.renameTo(file(c))) temp.delete();
    }

    static synchronized JSONArray list(Context c, String name) {
        JSONArray array = data(c).optJSONArray(name);
        if (array == null) {
            array = new JSONArray();
            try {
                data(c).put(name, array);
            } catch (JSONException ignored) {
                // naam null nahi hota
            }
        }
        return array;
    }

    static synchronized void add(Context c, String name, JSONObject item, int cap) {
        JSONArray array = list(c, name);
        array.put(item);
        while (array.length() > cap) array.remove(0);
        save(c);
    }

    static synchronized int nextId(Context c) {
        int id = data(c).optInt("nextId", 1);
        try {
            data(c).put("nextId", id + 1);
        } catch (JSONException ignored) {
            // number hamesha valid hai
        }
        save(c);
        return id;
    }

    static synchronized JSONObject task(Context c, int id) {
        JSONArray tasks = list(c, TASKS);
        for (int i = 0; i < tasks.length(); i++) {
            JSONObject t = tasks.optJSONObject(i);
            if (t != null && t.optInt("id") == id) return t;
        }
        return null;
    }

    static synchronized void changed(Context c) {
        save(c);
    }

    static synchronized void removeAt(Context c, String name, int index) {
        list(c, name).remove(index);
        save(c);
    }

    static synchronized void removeTask(Context c, int id) {
        JSONArray tasks = list(c, TASKS);
        for (int i = tasks.length() - 1; i >= 0; i--) {
            if (tasks.optJSONObject(i).optInt("id") == id) tasks.remove(i);
        }
        save(c);
    }

    static synchronized void clear(Context c, String name) {
        data(c).remove(name);
        save(c);
    }

    static synchronized void wipe(Context c) {
        data = new JSONObject();
        file(c).delete();
    }

    static synchronized String export(Context c) {
        try {
            return data(c).toString(2);
        } catch (JSONException e) {
            return "{}";
        }
    }

    static JSONObject entry(String key, String value) {
        JSONObject o = new JSONObject();
        try {
            o.put(key, value);
            o.put("time", System.currentTimeMillis());
        } catch (JSONException ignored) {
            // string value hamesha valid hai
        }
        return o;
    }

    static void log(Context c, String what, String result) {
        JSONObject o = entry("what", what);
        try {
            o.put("result", result);
        } catch (JSONException ignored) {
            // string value hamesha valid hai
        }
        add(c, LOG, o, 200);
    }

    static void chat(Context c, boolean user, String text) {
        chat(c, user, text, false);
    }

    /** hidden = chat mein dikhe, par AI ko history mein na bheja jaye. */
    static void chat(Context c, boolean user, String text, boolean hidden) {
        JSONObject o = entry("text", text);
        try {
            o.put("user", user).put("hidden", hidden);
        } catch (JSONException ignored) {
            // boolean hamesha valid hai
        }
        add(c, CHAT, o, 100);
    }
}
