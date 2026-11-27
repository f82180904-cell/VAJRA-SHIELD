package com.myjarvis.app;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;

/** Neeche chhota panel: sunta hai, command chalata hai, band ho jata hai. */
public class ListenActivity extends Activity {

    static long lastClosedAt;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private SpeechRecognizer recognizer;
    private TextView panel;
    private boolean canRetry;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Pehle mic permission dijiye", Toast.LENGTH_LONG).show();
            startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            finish();
            return;
        }

        float density = getResources().getDisplayMetrics().density;
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.parseColor("#55000000"));
        root.setOnClickListener(v -> finish());

        panel = new TextView(this);
        panel.setTextColor(Color.WHITE);
        panel.setTextSize(18);
        panel.setGravity(Gravity.CENTER);
        int pad = (int) (24 * density);
        panel.setPadding(pad, pad, pad, pad);
        panel.setMinHeight((int) (150 * density));
        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.parseColor("#0B1622"));
        background.setCornerRadius(20 * density);
        panel.setBackground(background);
        panel.setOnClickListener(v -> {
            if (canRetry) listen();
        });

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        int margin = (int) (12 * density);
        params.setMargins(margin, margin, margin, margin * 3);
        root.addView(panel, params);
        setContentView(root);

        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            panel.setText("Is phone mein speech recognition nahi mila. Google app install/update karein.");
            return;
        }
        Speaker.stop();
        listen();
    }

    private void listen() {
        canRetry = false;
        panel.setText("🎤 Boliye…");
        if (recognizer != null) recognizer.destroy();
        recognizer = SpeechRecognizer.createSpeechRecognizer(this);
        recognizer.setRecognitionListener(new RecognitionListener() {
            @Override
            public void onResults(Bundle results) {
                ArrayList<String> heard = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (heard == null || heard.isEmpty()) retry("Kuch sunai nahi diya.");
                else handle(heard.get(0));
            }

            @Override
            public void onPartialResults(Bundle partial) {
                ArrayList<String> heard = partial.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (heard != null && !heard.isEmpty() && !heard.get(0).isEmpty()) panel.setText(heard.get(0));
            }

            @Override
            public void onError(int error) {
                if (error == SpeechRecognizer.ERROR_NETWORK || error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT) {
                    retry("Internet check kijiye.");
                } else if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                    retry("Samajh nahi aaya.");
                } else {
                    retry("Mic error " + error + ".");
                }
            }

            @Override
            public void onReadyForSpeech(Bundle params) {
            }

            @Override
            public void onBeginningOfSpeech() {
            }

            @Override
            public void onRmsChanged(float rms) {
            }

            @Override
            public void onBufferReceived(byte[] buffer) {
            }

            @Override
            public void onEndOfSpeech() {
            }

            @Override
            public void onEvent(int type, Bundle params) {
            }
        });

        String language = getSharedPreferences("jarvis", MODE_PRIVATE).getBoolean("hindi", false) ? "hi-IN" : "en-IN";
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
                .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                .putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, getPackageName());
        recognizer.startListening(intent);
    }

    private void retry(String why) {
        canRetry = true;
        panel.setText(why + "\nDobara bolne ke liye yahan tap karein.");
    }

    private void handle(String text) {
        CommandParser.Command command = CommandParser.parse(text);
        String reply = Actions.run(this, command);
        if (!reply.isEmpty()) Speaker.say(this, reply);
        if (Actions.needsScreen(command.type) && reply.isEmpty()) {
            finish();
            return;
        }
        panel.setText("\"" + text + "\"\n\n" + reply);
        handler.postDelayed(this::finish, 1800);
    }

    @Override
    protected void onPause() {
        super.onPause();
        lastClosedAt = SystemClock.elapsedRealtime();
    }

    @Override
    protected void onStop() {
        super.onStop();
        finish();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (recognizer != null) recognizer.destroy();
        super.onDestroy();
    }
}
