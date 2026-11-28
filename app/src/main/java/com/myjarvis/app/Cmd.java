package com.myjarvis.app;

/** Ek samjha hua command. */
public final class Cmd {
    public enum Type {
        HELLO, HOW_ARE_YOU, WHO, THANKS, JOKE, LOVE, SAD, CRISIS, GOOD_MORNING, GOOD_NIGHT, HELP, STOP,
        TIME, DATE, BATTERY, STORAGE, NETWORK, WEATHER,
        REMEMBER, RECALL, NOTIF_READ, SCREEN_READ,
        OPEN_APP, CLOSE_APP, CALL, SMS, WHATSAPP, EMAIL,
        AI_APP, YOUTUBE, SEARCH, SEARCH_FIRST, TAP_FIRST, APP_SEARCH, OPEN_URL, WEBSITE, NAVIGATE,
        BACK, HOME, RECENTS, NOTIF_PANEL, QUICK_SETTINGS, LOCK, SCREENSHOT, SCROLL_UP, SCROLL_DOWN,
        TYPE, TAP,
        TORCH_ON, TORCH_OFF, VOLUME_UP, VOLUME_DOWN, VOLUME_SET, MUTE, UNMUTE,
        BRIGHTNESS_UP, BRIGHTNESS_DOWN, BRIGHTNESS_SET, SILENT, VIBRATE, NORMAL_SOUND, DND_ON, DND_OFF,
        WIFI_ON, WIFI_OFF, BLUETOOTH_ON, BLUETOOTH_OFF, PANEL,
        ALARM, SHOW_ALARMS, TIMER, REMINDER, SCHEDULE, SHOW_TASKS, CANCEL_TASKS, TRIGGER,
        MEDIA_PLAY, MEDIA_PAUSE, MEDIA_NEXT, MEDIA_PREVIOUS, PLAY_SONG,
        CAMERA, VIDEO_CAMERA,
        UNKNOWN
    }

    public final Type type;
    public String target = "";   // app, contact, query, button, trigger
    public String body = "";     // message, prompt, text, command to schedule
    public int number = -1;      // percent ya seconds
    public When when;            // schedule ke liye
    public final String raw;

    public Cmd(Type type, String raw) {
        this.type = type;
        this.raw = raw;
    }

    public Cmd target(String t) {
        target = t.trim();
        return this;
    }

    public Cmd body(String b) {
        body = b.trim();
        return this;
    }

    @Override
    public String toString() {
        return type + "{target=" + target + ", body=" + body + ", n=" + number + (when == null ? "" : ", " + when) + "}";
    }
}
