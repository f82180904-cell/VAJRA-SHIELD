package com.myjarvis.app;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;

import java.util.ArrayList;

/** Baatcheet ka chakkar: suno, samjho, bolo, aur zaroorat ho to phir suno. */
final class Voice {
    /** Wake word wala mic; baatcheet ke waqt use rokna padta hai. */
    interface MicOwner {
        void pause();

        void resume();
    }

    static MicOwner wake;
    private static Voice instance;
    private final Context c;
    private SpeechRecognizer recognizer;
    private int token;
    private int silent;
    private int busyRetries;
    private String language;
    boolean active;

    private Voice(Context context) {
        c = context.getApplicationContext();
    }

    static Voice get(Context context) {
        if (instance == null) instance = new Voice(context);
        return instance;
    }

    /** Mic button ya wake word se baat shuru. */
    void start() {
        if (c.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            Bus.state(Bus.State.ERROR, "पहले mic की अनुमति दीजिए।");
            if (wake != null) wake.resume();
            return;
        }
        if (!SpeechRecognizer.isRecognitionAvailable(c)) {
            Bus.state(Bus.State.ERROR, "Speech recognition नहीं मिला। Google app install या update कीजिए।");
            if (wake != null) wake.resume();
            return;
        }
        Speaker.stop();
        Speaker.init(c);
        if (wake != null) wake.pause();
        active = true;
        silent = 0;
        busyRetries = 0;
        language = Prefs.language(c);
        Hud.show(c);
        // wake word wala recorder mic chhod de, tab sunna shuru karo
        Bus.state(Bus.State.LISTENING, "सुन रही हूँ…");
        int mine = ++token;
        destroy();
        Bus.MAIN.postDelayed(() -> {
            if (mine == token) listen();
        }, 350);
    }

    private void destroy() {
        if (recognizer != null) {
            try {
                recognizer.destroy();
            } catch (Exception ignored) {
                // pehle hi band ho chuka
            }
            recognizer = null;
        }
    }

    private void listen() {
        if (!active) return;
        destroy();
        final int mine = ++token;
        recognizer = SpeechRecognizer.createSpeechRecognizer(c);
        recognizer.setRecognitionListener(new RecognitionListener() {
            @Override
            public void onResults(Bundle results) {
                if (mine != token) return;
                ArrayList<String> heard = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (heard == null || heard.isEmpty() || heard.get(0).trim().isEmpty()) nothingHeard();
                else got(heard.get(0));
            }

            @Override
            public void onPartialResults(Bundle partial) {
                if (mine != token) return;
                ArrayList<String> heard = partial.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (heard != null && !heard.isEmpty() && !heard.get(0).isEmpty()) {
                    Bus.state(Bus.State.LISTENING, heard.get(0));
                }
            }

            @Override
            public void onError(int error) {
                if (mine != token) return;
                failed(error);
            }

            @Override
            public void onRmsChanged(float rms) {
                if (mine == token) Bus.level(Math.max(0, Math.min(1, (rms + 2) / 12f)));
            }

            @Override
            public void onReadyForSpeech(Bundle params) {
            }

            @Override
            public void onBeginningOfSpeech() {
            }

            @Override
            public void onBufferReceived(byte[] buffer) {
            }

            @Override
            public void onEndOfSpeech() {
                if (mine == token) Bus.state(Bus.State.THINKING, "…");
            }

            @Override
            public void onEvent(int type, Bundle params) {
            }
        });
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language)
                .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                .putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, c.getPackageName());
        Bus.state(Assistant.get(c).waiting() ? Bus.State.CONFIRM : Bus.State.LISTENING,
                Assistant.get(c).waiting() ? Bus.caption : "सुन रही हूँ…");
        recognizer.startListening(intent);
    }

    private void got(String text) {
        token++;
        destroy();
        silent = 0;
        Assistant.get(c).handle(text, this::deliver);
    }

    /** Screen par button se diya gaya "haan"/"nahi" ya type kiya hua text. */
    void answer(String text) {
        token++;
        destroy();
        Speaker.stop();
        if (wake != null) wake.pause();
        Assistant.get(c).handle(text, this::deliver);
    }

    /** Jawab bolo; sawal ho to phir suno. */
    void deliver(Result r) {
        Bus.State state = r.confirm != null ? Bus.State.CONFIRM : r.ok ? Bus.State.SPEAKING : Bus.State.ERROR;
        Bus.state(state, r.say);
        if (r.waiting()) {
            Hud.show(c);
            if (wake != null) wake.pause();
            active = true;
        }
        int mine = ++token;
        destroy();
        Speaker.say(c, r.say, () -> {
            if (mine != token) return;
            if (r.waiting() && c.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                silent = 0;
                if (language == null) language = Prefs.language(c);
                Bus.MAIN.postDelayed(() -> {
                    if (mine == token) listen();
                }, 250);
            } else {
                end(r.ok ? Bus.State.DONE : Bus.State.ERROR, r.say);
            }
        });
    }

    private void nothingHeard() {
        token++;
        destroy();
        silent++;
        if (silent == 1) {
            // "Jarvis" bolkar chup: poochho kya chahiye
            String ask = Assistant.get(c).waiting() ? "बताइए, हाँ या ना?" : "जी, आपको क्या चाहिए?";
            Store.chat(c, false, ask);
            Bus.message(false, ask);
            Bus.state(Bus.State.SPEAKING, ask);
            int mine = token;
            Speaker.say(c, ask, () -> {
                if (mine == token) listen();
            });
        } else {
            Assistant.get(c).dropPending();
            end(Bus.State.IDLE, "ठीक है, जब चाहें बुला लीजिए।");
        }
    }

    private void failed(int error) {
        if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
            nothingHeard();
        } else if ((error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY || error == SpeechRecognizer.ERROR_CLIENT
                || error == SpeechRecognizer.ERROR_AUDIO) && busyRetries++ < 2) {
            int mine = ++token;
            destroy();
            Bus.MAIN.postDelayed(() -> {
                if (mine == token) listen();
            }, 700);
        } else if ((error == 12 || error == 13) && !"en-IN".equals(language)) {
            language = "en-IN";
            listen();
        } else {
            String why = error == SpeechRecognizer.ERROR_NETWORK || error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT
                    || error == SpeechRecognizer.ERROR_SERVER
                    ? "इंटरनेट की दिक्कत है। Google app में Hindi offline भाषा download करने से भी चलेगा।"
                    : error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS
                    ? "Mic की अनुमति नहीं है। Google app को भी mic की अनुमति दीजिए।"
                    : "Mic में error " + error + " आया।";
            Assistant.get(c).dropPending();
            Speaker.say(c, why, null);
            end(Bus.State.ERROR, why);
        }
    }

    private void end(Bus.State state, String caption) {
        token++;
        destroy();
        active = false;
        Bus.state(state, caption);
        if (wake != null) wake.resume();
        Hud.hideLater(3000);
    }

    void cancel() {
        Assistant.get(c).stopAll();
        end(Bus.State.IDLE, "रोक दिया।");
    }
}
