package com.example.jarvis;

import android.app.*;
import android.content.*;
import android.os.*;
import android.speech.*;
import java.util.*;

public class WakeWordService extends Service {
    private SpeechRecognizer recognizer;
    private boolean stopping = false;
    private boolean listeningPaused = false;
    private static final String CHANNEL = "jarvis_listener";

    @Override public void onCreate() {
        super.onCreate();
        createChannel();
        Notification notification = new Notification.Builder(this, CHANNEL)
                .setContentTitle("JARVIS सक्रिय है")
                .setContentText("“Hey JARVIS” बोलकर जगाएँ")
                .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                .setOngoing(true).build();
        startForeground(41, notification);
        startRecognition();
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel c = new NotificationChannel(CHANNEL, "JARVIS voice listener",
                    NotificationManager.IMPORTANCE_LOW);
            getSystemService(NotificationManager.class).createNotificationChannel(c);
        }
    }

    private void startRecognition() {
        if (stopping || listeningPaused || !SpeechRecognizer.isRecognitionAvailable(this)) return;
        if (recognizer != null) { recognizer.destroy(); recognizer = null; }
        recognizer = SpeechRecognizer.createSpeechRecognizer(this);
        recognizer.setRecognitionListener(new RecognitionListener() {
            public void onReadyForSpeech(Bundle p) {}
            public void onBeginningOfSpeech() {}
            public void onRmsChanged(float r) {}
            public void onBufferReceived(byte[] b) {}
            public void onEndOfSpeech() {}
            public void onError(int e) { restart(); }
            public void onResults(Bundle b) { check(b); restart(); }
            public void onPartialResults(Bundle b) { check(b); }
            public void onEvent(int t, Bundle p) {}
        });
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN");
        i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3);
        try { recognizer.startListening(i); } catch (Exception e) { restart(); }
    }

    private void check(Bundle b) {
        if (b == null || stopping) return;
        ArrayList<String> heard = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (heard == null) return;
        for (String phrase : heard) {
            String s = phrase.toLowerCase(Locale.ROOT);
            if (s.contains("hey jarvis") || s.contains("हे जार्विस") ||
                s.contains("हाय जार्विस") || s.contains("ए जार्विस")) {
                listeningPaused = true;
                if (recognizer != null) { recognizer.cancel(); recognizer.destroy(); recognizer = null; }
                Intent open = new Intent(this, MainActivity.class);
                open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                open.putExtra("wake_jarvis", true);
                try { startActivity(open); } catch (Exception ignored) {}
                return;
            }
        }
    }

    private void restart() {
        if (!stopping && !listeningPaused && Build.VERSION.SDK_INT >= 23) {
            new Handler(Looper.getMainLooper()).postDelayed(this::startRecognition, 900);
        }
    }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        if (i != null && "STOP".equals(i.getAction())) { stopping = true; stopSelf(); }
        else if (i != null && "PAUSE".equals(i.getAction())) {
            listeningPaused = true;
            if (recognizer != null) { recognizer.cancel(); recognizer.destroy(); recognizer = null; }
        } else if (i != null && "RESUME".equals(i.getAction())) {
            listeningPaused = false;
            startRecognition();
        }
        return START_STICKY;
    }

    @Override public void onDestroy() {
        stopping = true;
        if (recognizer != null) { recognizer.cancel(); recognizer.destroy(); }
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent i) { return null; }
}