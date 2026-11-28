package com.myjarvis.app;

import android.os.Handler;
import android.os.Looper;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Assistant ki haalat UI aur floating panel tak pahunchata hai. */
final class Bus {
    enum State { IDLE, STANDBY, LISTENING, THINKING, SPEAKING, EXECUTING, CONFIRM, DONE, ERROR }

    interface Listener {
        default void onState(State state, String caption) {
        }

        default void onMessage(boolean user, String text) {
        }

        default void onLevel(float level) {
        }
    }

    static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final List<Listener> LISTENERS = new CopyOnWriteArrayList<>();
    static State state = State.IDLE;
    static String caption = "";

    private Bus() {
    }

    static void add(Listener l) {
        LISTENERS.add(l);
    }

    static void remove(Listener l) {
        LISTENERS.remove(l);
    }

    static void state(State s, String text) {
        MAIN.post(() -> {
            state = s;
            caption = text == null ? "" : text;
            for (Listener l : LISTENERS) l.onState(s, caption);
        });
    }

    static void message(boolean user, String text) {
        MAIN.post(() -> {
            for (Listener l : LISTENERS) l.onMessage(user, text);
        });
    }

    static void level(float level) {
        for (Listener l : LISTENERS) l.onLevel(level);
    }
}
