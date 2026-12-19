package com.example.jarvis;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.hardware.camera2.CameraManager;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int SPEECH_REQUEST = 10;
    private static final int AUDIO_PERMISSION = 11;
    private TextView status;
    private TextToSpeech tts;
    private boolean torchOn = false;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(28, 40, 28, 40);
        layout.setBackgroundColor(0xFF071522);

        TextView title = new TextView(this);
        title.setText("J.A.R.V.I.S");
        title.setTextSize(32);
        title.setTextColor(0xFF42D9FF);
        title.setGravity(Gravity.CENTER);
        layout.addView(title);

        status = new TextView(this);
        status.setText("नमस्ते! मैं तैयार हूँ। नीचे बोलें दबाएँ।");
        status.setTextSize(18);
        status.setTextColor(0xFFFFFFFF);
        status.setGravity(Gravity.CENTER);
        status.setPadding(8, 30, 8, 30);
        layout.addView(status);

        Button speak = new Button(this);
        speak.setText("🎙 बोलें");
        speak.setTextSize(20);
        speak.setOnClickListener(v -> listen());
        layout.addView(speak);

        Button torch = new Button(this);
        torch.setText("टॉर्च चालू / बंद");
        torch.setOnClickListener(v -> toggleTorch());
        layout.addView(torch);

        setContentView(layout);
        tts = new TextToSpeech(this, result -> {
            if (result == TextToSpeech.SUCCESS) tts.setLanguage(new Locale("hi", "IN"));
        });
    }

    private void listen() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, AUDIO_PERMISSION);
            return;
        }
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN");
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "JARVIS को आदेश दें");
        try { startActivityForResult(intent, SPEECH_REQUEST); }
        catch (Exception e) { say("इस फोन में आवाज पहचान उपलब्ध नहीं है।"); }
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == SPEECH_REQUEST && result == RESULT_OK && data != null) {
            ArrayList<String> results = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (results != null && !results.isEmpty()) handleCommand(results.get(0).toLowerCase(Locale.ROOT));
        }
    }

    private void handleCommand(String command) {
        status.setText("आपने कहा: " + command);
        if (command.contains("टॉर्च") || command.contains("flashlight")) {
            toggleTorch();
        } else if (command.contains("व्हाट्सएप") || command.contains("whatsapp")) {
            launch("com.whatsapp", "WhatsApp");
        } else if (command.contains("क्रोम") || command.contains("chrome") || command.contains("ब्राउज़र")) {
            launch("com.android.chrome", "Chrome");
        } else if (command.contains("यूट्यूब") || command.contains("youtube")) {
            launch("com.google.android.youtube", "YouTube");
        } else if (command.contains("नमस्ते") || command.contains("hello")) {
            say("नमस्ते! मैं आपका जार्विस हूँ।");
        } else {
            say("यह कमांड अभी उपलब्ध नहीं है। आप टॉर्च, व्हाट्सएप, क्रोम या यूट्यूब बोल सकते हैं।");
        }
    }

    private void launch(String packageName, String appName) {
        Intent launch = getPackageManager().getLaunchIntentForPackage(packageName);
        if (launch != null) {
            startActivity(launch);
            say(appName + " खोल रहा हूँ।");
        } else say(appName + " इस फोन में इंस्टॉल नहीं है।");
    }

    private void toggleTorch() {
        try {
            CameraManager manager = (CameraManager) getSystemService(CAMERA_SERVICE);
            String cameraId = manager.getCameraIdList()[0];
            torchOn = !torchOn;
            manager.setTorchMode(cameraId, torchOn);
            say(torchOn ? "टॉर्च चालू कर दी।" : "टॉर्च बंद कर दी।");
        } catch (Exception e) {
            say("टॉर्च नियंत्रित नहीं हो पाई।");
        }
    }

    private void say(String message) {
        status.setText(message);
        if (tts != null) tts.speak(message, TextToSpeech.QUEUE_FLUSH, null, "jarvis");
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    @Override public void onDestroy() {
        if (tts != null) { tts.stop(); tts.shutdown(); }
        super.onDestroy();
    }
}
