package com.myjarvis.app;

import android.content.Context;
import android.speech.tts.TextToSpeech;

import java.util.Locale;

/** Jarvis ki awaaz (phone ka apna Text-to-Speech). */
final class Speaker {
    private static TextToSpeech tts;
    private static boolean ready;
    private static String pending;

    private Speaker() {
    }

    static void say(Context context, String text) {
        if (tts == null) {
            pending = text;
            tts = new TextToSpeech(context.getApplicationContext(), status -> {
                if (status != TextToSpeech.SUCCESS) {
                    tts = null;
                    return;
                }
                tts.setLanguage(Locale.forLanguageTag("en-IN"));
                ready = true;
                if (pending != null) speak(pending);
                pending = null;
            });
        } else if (ready) {
            speak(text);
        } else {
            pending = text;
        }
    }

    private static void speak(String text) {
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis");
    }

    static void stop() {
        pending = null;
        if (tts != null && ready) tts.stop();
    }
}
