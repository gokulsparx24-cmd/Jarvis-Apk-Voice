package com.milo.app;

import android.app.*;
import android.content.Intent;
import android.os.*;
import android.speech.*;
import android.speech.tts.TextToSpeech;
import java.util.*;
import java.util.regex.*;

public class MiloService extends Service implements RecognitionListener {
    private static final Pattern WAKE = Pattern.compile("\\b(milo|mylo|my lo)\\b[, ]*", Pattern.CASE_INSENSITIVE);
    private final Handler h = new Handler(Looper.getMainLooper());
    private SpeechRecognizer sr;
    private TextToSpeech tts;
    private long awakeUntil, confirmUntil;
    private Command pending;
    private boolean destroyed;
    private final Runnable listen = this::listen;

    @Override public void onCreate() {
        super.onCreate();
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("milo", "Milo", NotificationManager.IMPORTANCE_LOW));
        Notification n = new Notification.Builder(this, "milo")
                .setContentTitle("Milo is listening").setContentText("Tap to open and stop")
                .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                .setContentIntent(PendingIntent.getActivity(this, 0,
                        new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE))
                .build();
        startForeground(1, n);
        tts = new TextToSpeech(this, s -> say("Hello, I am ready"));
        sr = SpeechRecognizer.createSpeechRecognizer(this);
        sr.setRecognitionListener(this);
        again(2500);
    }
    private void listen() {
        if (tts.isSpeaking()) { again(500); return; }
        sr.cancel();
        sr.startListening(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN"));
    }
    private void again(long ms) { h.removeCallbacks(listen); h.postDelayed(listen, ms); }
    private void say(String s) { tts.speak(s, TextToSpeech.QUEUE_FLUSH, null, "m"); }

    @Override public void onResults(Bundle b) {
        ArrayList<String> r = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (r != null && !r.isEmpty()) {
            String text = r.get(0);
            Matcher m = WAKE.matcher(text);
            boolean woke = m.find();
            if (woke) text = text.substring(m.end()).trim();
            if (pending != null && SystemClock.elapsedRealtime() < confirmUntil) {
                if (text.toLowerCase(Locale.US).matches("(yes|yes send|send|send it|ok send)"))
                    new Actions(this).run(pending, this::say);
                else say("Cancelled");
                pending = null;
            } else if (woke && text.isEmpty()) {
                awakeUntil = SystemClock.elapsedRealtime() + 10000;
                say("Yes?");
            } else if (woke || SystemClock.elapsedRealtime() < awakeUntil) {
                awakeUntil = 0;
                Command c = Command.parse(text);
                String key = Brain.prefs(this).getString("key", "");
                if (c.type.equals("unknown") && !key.isEmpty()) ask(key, text);
                else act(c);
            }
        }
        again(800);
    }
    private void act(Command c) {
        if (c.type.equals("send")) {
            pending = c;
            confirmUntil = SystemClock.elapsedRealtime() + 20000;
            say("Send " + c.message + " to " + c.target + "? Say yes");
        } else new Actions(this).run(c, this::say);
    }
    private void ask(String key, String text) {
        new Thread(() -> {
            Command c;
            try { c = Brain.think(key, text); }
            catch (Exception e) { c = new Command("chat", "", "I could not reach the AI"); }
            Command result = c;
            h.post(() -> { if (!destroyed) act(result); });
        }).start();
    }
    @Override public void onError(int e) { again(1500); }
    @Override public void onReadyForSpeech(Bundle b) {}
    @Override public void onBeginningOfSpeech() {}
    @Override public void onRmsChanged(float v) {}
    @Override public void onBufferReceived(byte[] b) {}
    @Override public void onEndOfSpeech() {}
    @Override public void onPartialResults(Bundle b) {}
    @Override public void onEvent(int t, Bundle b) {}
    @Override public IBinder onBind(Intent i) { return null; }
    @Override public void onDestroy() {
        destroyed = true;
        h.removeCallbacks(listen);
        sr.destroy();
        tts.shutdown();
        super.onDestroy();
    }
}
