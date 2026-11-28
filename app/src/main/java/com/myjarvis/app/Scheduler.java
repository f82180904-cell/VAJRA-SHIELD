package com.myjarvis.app;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.List;
import java.util.UUID;

/** Scheduled tasks aur triggers. AlarmManager se samay par jagata hai. */
final class Scheduler {
    private static final String CHANNEL = "jarvis_tasks";

    private Scheduler() {
    }

    static JSONObject add(Context c, String type, String command, long at, When.Repeat repeat) {
        JSONObject task = new JSONObject();
        try {
            task.put("id", Store.nextId(c)).put("type", type).put("command", command)
                    .put("at", at).put("repeat", repeat.name()).put("enabled", true);
        } catch (JSONException ignored) {
            // saari values valid hain
        }
        Store.add(c, Store.TASKS, task, 100);
        arm(c, task);
        return task;
    }

    static void addTrigger(Context c, String trigger, int level, String command) {
        JSONObject task = new JSONObject();
        try {
            task.put("id", Store.nextId(c)).put("type", "trigger").put("trigger", trigger)
                    .put("level", level).put("command", command).put("enabled", true).put("armed", true);
        } catch (JSONException ignored) {
            // saari values valid hain
        }
        Store.add(c, Store.TASKS, task, 100);
    }

    private static PendingIntent alarm(Context c, int id) {
        Intent intent = new Intent(c, TaskReceiver.class).putExtra("id", id);
        return PendingIntent.getBroadcast(c, id, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void arm(Context c, JSONObject task) {
        if (!task.optBoolean("enabled") || task.optString("type").equals("trigger")) return;
        AlarmManager manager = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        long at = task.optLong("at");
        PendingIntent intent = alarm(c, task.optInt("id"));
        try {
            if (Build.VERSION.SDK_INT >= 31 && !manager.canScheduleExactAlarms()) {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent);
            } else {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent);
            }
        } catch (SecurityException e) {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent);
        }
    }

    private static void disarm(Context c, int id) {
        ((AlarmManager) c.getSystemService(Context.ALARM_SERVICE)).cancel(alarm(c, id));
    }

    static void delete(Context c, int id) {
        disarm(c, id);
        Store.removeTask(c, id);
    }

    static void cancelAll(Context c) {
        JSONArray tasks = Store.list(c, Store.TASKS);
        for (int i = 0; i < tasks.length(); i++) disarm(c, tasks.optJSONObject(i).optInt("id"));
        Store.clear(c, Store.TASKS);
    }

    /** Pause ya dobara chalu. */
    static void setEnabled(Context c, int id, boolean enabled) {
        JSONObject task = Store.task(c, id);
        if (task == null) return;
        try {
            task.put("enabled", enabled);
            if (enabled && !task.optString("type").equals("trigger")) {
                long at = task.optLong("at");
                long now = System.currentTimeMillis();
                if (at <= now) {
                    When.Repeat repeat = When.Repeat.valueOf(task.optString("repeat", "NONE"));
                    task.put("at", repeat == When.Repeat.NONE ? nextDay(at, now) : When.following(at, repeat, now));
                }
            }
        } catch (JSONException ignored) {
            // saari values valid hain
        }
        Store.changed(c);
        if (enabled) arm(c, task);
        else disarm(c, id);
    }

    private static long nextDay(long at, long now) {
        return When.following(at, When.Repeat.DAILY, now);
    }

    static void rearmAll(Context c) {
        JSONArray tasks = Store.list(c, Store.TASKS);
        long now = System.currentTimeMillis();
        for (int i = 0; i < tasks.length(); i++) {
            JSONObject task = tasks.optJSONObject(i);
            if (!task.optBoolean("enabled") || task.optString("type").equals("trigger")) continue;
            if (task.optLong("at") < now - 60_000) {
                // phone band tha: chhoota hua kaam apne aap mat chalao, batao
                notify(c, task.optInt("id"), "एक task छूट गया", task.optString("command"), task.optString("command"));
                advance(c, task);
            } else {
                arm(c, task);
            }
        }
    }

    private static void advance(Context c, JSONObject task) {
        try {
            When.Repeat repeat = When.Repeat.valueOf(task.optString("repeat", "NONE"));
            if (repeat == When.Repeat.NONE) {
                task.put("enabled", false).put("done", true);
            } else {
                task.put("at", When.following(task.optLong("at"), repeat, System.currentTimeMillis()));
                arm(c, task);
            }
        } catch (JSONException ignored) {
            // saari values valid hain
        }
        Store.changed(c);
    }

    static void fire(Context c, int id) {
        JSONObject task = Store.task(c, id);
        if (task == null || !task.optBoolean("enabled")) return;
        String command = task.optString("command");
        if (task.optString("type").equals("reminder")) {
            notify(c, id, "याद दिलाना", command, null);
            Speaker.say(c, "याद दिला रही हूँ: " + command, null);
            Store.log(c, "reminder", command);
        } else {
            execute(c, id, command);
        }
        advance(c, task);
    }

    private static boolean needsApp(String command, String name) {
        List<Cmd> cmds = Parser.parse(command, name);
        for (Cmd cmd : cmds) {
            switch (cmd.type) {
                case TORCH_ON: case TORCH_OFF: case VOLUME_UP: case VOLUME_DOWN: case VOLUME_SET: case MUTE: case UNMUTE:
                case SILENT: case VIBRATE: case NORMAL_SOUND: case DND_ON: case DND_OFF: case BATTERY: case TIME:
                case MEDIA_PLAY: case MEDIA_PAUSE: case MEDIA_NEXT: case MEDIA_PREVIOUS: case BRIGHTNESS_UP:
                case BRIGHTNESS_DOWN: case BRIGHTNESS_SET: case JOKE: case DATE:
                    break;
                default:
                    return true;
            }
        }
        return false;
    }

    private static void execute(Context c, int id, String command) {
        if (command.equals("batao") || command.equals("बताओ")) {
            notify(c, id, "Trigger", "आपका trigger पूरा हुआ। बैटरी " + Actions.battery(c) + "%", null);
            Speaker.say(c, "बैटरी " + Actions.battery(c) + " प्रतिशत है।", null);
        } else if (needsApp(command, Prefs.name(c)) && (Actions.locked(c) || !Actions.canLaunch(c))) {
            notify(c, id, "Task का समय हो गया", "चलाने के लिए यहाँ tap करें: " + command, command);
            Speaker.say(c, "आपके task का समय हो गया है। Phone unlock करके notification दबाइए।", null);
        } else {
            notify(c, id, "Task चला रही हूँ", command, null);
            Assistant.get(c).runScheduled(command);
        }
    }

    /** Battery, headphone, charger wale triggers (background service chalu ho tab). */
    static void event(Context c, String type, int level) {
        JSONArray tasks = Store.list(c, Store.TASKS);
        for (int i = 0; i < tasks.length(); i++) {
            JSONObject t = tasks.optJSONObject(i);
            if (!t.optString("type").equals("trigger") || !t.optBoolean("enabled")
                    || !t.optString("trigger").equals(type)) continue;
            boolean run = true;
            if (type.equals("battery")) {
                boolean low = level <= t.optInt("level");
                run = low && t.optBoolean("armed", true);
                boolean armed = !low || (!run && t.optBoolean("armed", true));
                if (armed != t.optBoolean("armed", true)) {
                    try {
                        t.put("armed", armed);
                    } catch (JSONException ignored) {
                        // boolean valid hai
                    }
                    Store.changed(c);
                }
            }
            if (run) execute(c, t.optInt("id"), t.optString("command"));
        }
    }

    static String describe(Context c) {
        JSONArray tasks = Store.list(c, Store.TASKS);
        StringBuilder text = new StringBuilder();
        int count = 0;
        for (int i = 0; i < tasks.length(); i++) {
            JSONObject t = tasks.optJSONObject(i);
            if (!t.optBoolean("enabled")) continue;
            count++;
            if (count <= 4) {
                text.append(t.optString("type").equals("trigger") ? "जब " + t.optString("trigger")
                        : Actions.spokenTime(t.optLong("at"))).append(": ").append(t.optString("command")).append("। ");
            }
        }
        return count == 0 ? "अभी कोई task तय नहीं है।" : count + " task तय हैं। " + text;
    }

    static NotificationManager channels(Context c) {
        NotificationManager manager = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        manager.createNotificationChannel(new NotificationChannel(CHANNEL, "Tasks और reminders",
                NotificationManager.IMPORTANCE_HIGH));
        return manager;
    }

    static Notification.Builder builder(Context c) {
        channels(c);
        return new Notification.Builder(c, CHANNEL).setSmallIcon(R.drawable.ic_stat);
    }

    static void notify(Context c, int id, String title, String text, String runCommand) {
        Intent open = new Intent(c, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        if (runCommand != null) {
            // doosra app command nahi bhej sakta: intent mein sirf ek gupt token jata hai
            String token = UUID.randomUUID().toString();
            Prefs.set(c, "run:" + token, runCommand);
            open.putExtra("run", token);
        }
        PendingIntent tap = PendingIntent.getActivity(c, 10_000 + id, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        channels(c).notify(1000 + id, builder(c).setContentTitle(title).setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setContentIntent(tap).setAutoCancel(true).build());
    }
}
