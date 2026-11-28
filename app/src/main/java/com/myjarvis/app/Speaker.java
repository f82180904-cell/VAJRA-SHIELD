package com.myjarvis.app;

import android.content.Context;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.speech.tts.Voice;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Assistant ki awaaz: phone ka Hindi Text-to-Speech, thoda oonchi (pyari) pitch ke saath. */
final class Speaker {
    private static TextToSpeech tts;
    private static boolean ready;
    private static boolean failed;
    private static String pending;
    private static Runnable after;
    private static int counter;
    static boolean hindiMissing;

    private Speaker() {
    }

    static void init(Context context) {
        if (tts != null) return;
        Context app = context.getApplicationContext();
        failed = false;
        tts = new TextToSpeech(app, status -> Bus.MAIN.post(() -> {
            if (status != TextToSpeech.SUCCESS) {
                failed = true;
                tts = null;
                finished();
                return;
            }
            ready = true;
            tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                @Override
                public void onStart(String id) {
                }

                @Override
                public void onDone(String id) {
                    Bus.MAIN.post(() -> {
                        if (id.equals("j" + counter)) finished();
                    });
                }

                @Override
                public void onError(String id) {
                    onDone(id);
                }
            });
            apply(app);
            if (pending != null) {
                String text = pending;
                pending = null;
                speakNow(app, text);
            }
        }));
    }

    /** Settings badalne ke baad awaaz dobara lagao. */
    static void apply(Context c) {
        if (!ready) return;
        int result = tts.setLanguage(new Locale("hi", "IN"));
        hindiMissing = result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED;
        if (hindiMissing) tts.setLanguage(new Locale("en", "IN"));
        String wanted = Prefs.text(c, "voice", "");
        if (!wanted.isEmpty()) {
            for (Voice v : voices()) {
                if (v.getName().equals(wanted)) tts.setVoice(v);
            }
        }
        tts.setPitch(Prefs.get(c).getFloat("pitch", 1.15f));
        tts.setSpeechRate(Prefs.get(c).getFloat("rate", 1.0f));
    }

    static List<Voice> voices() {
        List<Voice> list = new ArrayList<>();
        if (!ready) return list;
        try {
            Set<Voice> all = tts.getVoices();
            if (all != null) {
                for (Voice v : all) {
                    Locale l = v.getLocale();
                    if (l.getLanguage().startsWith("hi")) list.add(v);
                }
            }
        } catch (Exception ignored) {
            // kuch TTS engine voice list nahi dete
        }
        Collections.sort(list, (a, b) -> a.getName().compareTo(b.getName()));
        return list;
    }

    /** Bolta hai; khatam hone par done chalta hai (TTS na ho to bhi). */
    static void say(Context context, String text, Runnable done) {
        Bus.MAIN.post(() -> {
            // reminder jaisi beech ki awaaz chalti baatcheet ka agla kadam na mitaye
            if (done != null) after = done;
            if (text == null || text.isEmpty() || !Prefs.flag(context, "speak", true)) {
                finished();
                return;
            }
            Bus.state(Bus.State.SPEAKING, text);
            init(context);
            if (ready) speakNow(context, text);
            else pending = text;
            // TTS atak jaye to bhi baatcheet na ruke
            int mine = counter + (ready ? 0 : 1);
            Bus.MAIN.postDelayed(() -> {
                if (mine == counter) finished();
            }, 4000 + text.length() * 110L);
            if (failed) finished();
        });
    }

    static boolean speaking() {
        return tts != null && ready && tts.isSpeaking();
    }

    private static void speakNow(Context context, String text) {
        String clean = text.replaceAll("[*_#`>]", " ");
        if (clean.length() > 700) clean = clean.substring(0, 700);
        counter++;
        tts.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "j" + counter);
    }

    private static void finished() {
        Runnable r = after;
        after = null;
        if (r != null) r.run();
    }

    static void stop() {
        pending = null;
        after = null;
        if (tts != null && ready) tts.stop();
    }
}
