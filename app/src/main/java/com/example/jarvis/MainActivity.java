package com.example.jarvis;

import android.Manifest;
import android.app.Activity;
import android.media.AudioManager;
import android.provider.Settings;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.net.Uri;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int SPEECH_REQUEST = 10;
    private static final int AUDIO_PERMISSION = 11;
    private static final int CAMERA_PERMISSION = 12;
    private static final int NOTIFICATION_PERMISSION = 13;
    private TextView status;
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private boolean torchOn = false;
    private String flashCameraId;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        buildUi();
        tts = new TextToSpeech(this, result -> {
            if (result == TextToSpeech.SUCCESS) {
                int language = tts.setLanguage(new Locale("hi", "IN"));
                ttsReady = language != TextToSpeech.LANG_MISSING_DATA
                        && language != TextToSpeech.LANG_NOT_SUPPORTED;
                if (!ttsReady) show("फोन में हिंदी आवाज़ उपलब्ध नहीं है।");
            } else {
                show("आवाज़ सेवा शुरू नहीं हो सकी।");
            }
        });
        findFlashCamera();
    }

    private void buildUi() {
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

        Button search = new Button(this);
        search.setText("🌐 बोलकर इंटरनेट पर खोजें");
        search.setOnClickListener(v -> listen());
        layout.addView(search);

        Button alwaysReady = new Button(this);
        alwaysReady.setText("हमेशा तैयार: Hey JARVIS चालू करें");
        alwaysReady.setOnClickListener(v -> startWakeListener());
        layout.addView(alwaysReady);

        setContentView(layout);
        if (getIntent().getBooleanExtra("wake_jarvis", false)) {
            getIntent().removeExtra("wake_jarvis");
            status.postDelayed(this::listen, 700);
        }
    }

    private void startWakeListener() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, AUDIO_PERMISSION);
            return;
        }
        if (android.os.Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, NOTIFICATION_PERMISSION);
            return;
        }
        launchWakeService();
    }

    private void controlWakeService(String action) {
        try {
            Intent service = new Intent(this, WakeWordService.class);
            service.setAction(action);
            startService(service);
        } catch (Exception ignored) { }
    }

    private void launchWakeService() {
        try {
            Intent service = new Intent(this, WakeWordService.class);
            if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(service);
            else startService(service);
            say("JARVIS की बैकग्राउंड सेवा चालू करने की कोशिश की गई है। ऊपर नोटिफिकेशन देखें।");
        } catch (Exception e) {
            say("बैकग्राउंड सुनना शुरू नहीं हो पाया। ऐप खुला रखकर फिर कोशिश करें।");
        }
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent.getBooleanExtra("wake_jarvis", false)) {
            intent.removeExtra("wake_jarvis");
            status.postDelayed(this::listen, 700);
        }
    }

    private void listen() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            say("इस फोन में आवाज पहचान सेवा उपलब्ध नहीं है। Google ऐप और Speech Services अपडेट करें।");
            return;
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            show("माइक्रोफोन की अनुमति दें।");
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, AUDIO_PERMISSION);
            return;
        }
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN");
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "hi-IN");
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "JARVIS को हिंदी में आदेश दें");
        intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
        try {
            controlWakeService("PAUSE");
            startActivityForResult(intent, SPEECH_REQUEST);
        } catch (Exception e) {
            say("आवाज़ पहचान शुरू नहीं हुई। Google ऐप या Speech Services अपडेट करें।");
        }
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == AUDIO_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startWakeListener();
            } else {
                say("हमेशा सुनने के लिए माइक्रोफोन की अनुमति जरूरी है।");
            }
        } else if (requestCode == NOTIFICATION_PERMISSION) {
            // Android can run the foreground service even if notification permission is denied,
            // but the persistent notification may be hidden from the notification drawer.
            launchWakeService();
        } else if (requestCode == CAMERA_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                setTorch();
            } else {
                say("टॉर्च के लिए कैमरा अनुमति जरूरी है।");
            }
        }
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == SPEECH_REQUEST) {
            if (result == RESULT_OK && data != null) {
                ArrayList<String> results = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
                if (results != null && !results.isEmpty()) handleCommand(results.get(0).trim());
                else say("आपकी आवाज़ समझ नहीं आई। फिर कोशिश करें।");
            } else if (result != RESULT_CANCELED) {
                say("आवाज़ पहचान में समस्या आई। फिर कोशिश करें।");
            }
            controlWakeService("RESUME");
        }
    }

    private void handleCommand(String raw) {
        String command = raw.toLowerCase(Locale.ROOT);
        status.setText("आपने कहा: " + raw);

        if (command.contains("टॉर्च") || command.contains("flashlight") || command.contains("torch")) {
            toggleTorch();
        } else if (command.contains("व्हाट्सएप") || command.contains("whatsapp")) {
            launch("com.whatsapp", "WhatsApp");
        } else if (command.contains("क्रोम") || command.contains("chrome") || command.contains("ब्राउज़र")) {
            launch("com.android.chrome", "Chrome");
        } else if (command.contains("यूट्यूब") || command.contains("youtube")) {
            launch("com.google.android.youtube", "YouTube");
        } else if (command.contains("समय") || command.contains("टाइम") || command.contains("time")) {
            String time = new SimpleDateFormat("hh:mm a", new Locale("hi", "IN")).format(new Date());
            say("अभी समय है " + time);
        } else if (command.contains("तारीख") || command.contains("दिनांक") || command.contains("date")) {
            String date = new SimpleDateFormat("dd MMMM yyyy, EEEE", new Locale("hi", "IN")).format(new Date());
            say("आज " + date + " है।");
        } else if (command.contains("वाईफाई") || command.contains("wi-fi") || command.contains("wifi")) {
            openIntent(new Intent(Settings.Panel.ACTION_WIFI), "वाई-फाई सेटिंग खोल रहा हूँ।");
        } else if (command.contains("ब्लूटूथ") || command.contains("bluetooth")) {
            openIntent(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS), "ब्लूटूथ सेटिंग खोल रहा हूँ।");
        } else if (command.contains("इंटरनेट") || command.contains("नेटवर्क सेटिंग")) {
            openIntent(new Intent(Settings.ACTION_WIRELESS_SETTINGS), "नेटवर्क सेटिंग खोल रहा हूँ।");
        } else if (command.contains("आवाज़ बढ़ाओ") || command.contains("वॉल्यूम बढ़ाओ") || command.contains("volume up")) {
            adjustVolume(AudioManager.ADJUST_RAISE);
        } else if (command.contains("आवाज़ कम") || command.contains("वॉल्यूम कम") || command.contains("volume down")) {
            adjustVolume(AudioManager.ADJUST_LOWER);
        } else if (command.contains("म्यूट") || command.contains("आवाज़ बंद")) {
            adjustVolume(AudioManager.ADJUST_MUTE);
        } else if (command.contains("कैमरा") || command.contains("camera")) {
            openIntent(new Intent("android.media.action.IMAGE_CAPTURE"), "कैमरा खोल रहा हूँ।");
        } else if (command.contains("मैसेज भेजो") || command.contains("sms") || command.contains("संदेश")) {
            Intent sms = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:"));
            openIntent(sms, "मैसेज लिखने के लिए संदेश ऐप खोल रहा हूँ।");
        } else if (command.contains("ईमेल") || command.contains("email") || command.contains("मेल भेजो")) {
            Intent email = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"));
            openIntent(email, "ईमेल लिखने के लिए ऐप खोल रहा हूँ।");
        } else if (command.contains("फाइल") || command.contains("files") || command.contains("दस्तावेज")) {
            openIntent(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE), "फाइल पिकर खोल रहा हूँ।");
        } else if (command.contains("सेटिंग") || command.contains("settings")) {
            openIntent(new Intent(android.provider.Settings.ACTION_SETTINGS), "फोन की सेटिंग खोल रहा हूँ।");
        } else if (command.contains("कॉल") || command.contains("फोन लगाओ") || command.contains("call")) {
            String number = extractNumber(raw);
            Intent dial = number.isEmpty() ? new Intent(Intent.ACTION_DIAL)
                    : new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + number));
            openIntent(dial, "डायलर खोल रहा हूँ।");
        } else if (command.contains("अलार्म") || command.contains("alarm")) {
            Intent alarm = new Intent(android.provider.AlarmClock.ACTION_SET_ALARM);
            alarm.putExtra(android.provider.AlarmClock.EXTRA_MESSAGE, "JARVIS अलार्म");
            openIntent(alarm, "अलार्म सेट करने के लिए घड़ी खोल रहा हूँ।");
        } else if (command.contains("मैप") || command.contains("नक्शा") || command.contains("maps")) {
            String query = raw.replaceAll("(?i)maps|map|नक्शा|मैप", "").trim();
            String url = "geo:0,0?q=" + Uri.encode(query.isEmpty() ? "nearby places" : query);
            openIntent(new Intent(Intent.ACTION_VIEW, Uri.parse(url)), "मैप खोल रहा हूँ।");
        } else if (command.contains("खोजो") || command.contains("सर्च") || command.contains("search")
                || command.contains("क्या है") || command.contains("कौन है")) {
            String query = raw.replaceAll("(?i)jarvis|search|google|खोजो|सर्च|बताओ", "").trim();
            if (query.isEmpty()) query = raw;
            try {
                String url = "https://www.google.com/search?q=" + URLEncoder.encode(query, "UTF-8");
                openIntent(new Intent(Intent.ACTION_VIEW, Uri.parse(url)), "इंटरनेट पर खोज रहा हूँ।");
            } catch (Exception e) { say("खोज शुरू नहीं हो पाई।"); }
        } else if (command.contains("नमस्ते") || command.contains("hello") || command.contains("हेलो")) {
            say("नमस्ते! मैं आपका जार्विस हूँ। समय, तारीख, टॉर्च, कॉल, अलार्म, मैप या इंटरनेट सर्च बोलिए।");
        } else if (command.startsWith("खोलो ") || command.startsWith("open ")) {
            String appName = raw.replaceFirst("(?i)^(खोलो|open)\\s+", "").trim();
            launchBySpokenName(appName);
        } else {
            say("यह कमांड समझ नहीं आया। ऐप का नाम लेकर खोलो कहें, जैसे खोलो कैलकुलेटर, या वाई-फाई, ब्लूटूथ, कैमरा, मैसेज, ईमेल, वॉल्यूम बोलें।");
        }
    }

    private void adjustVolume(int direction) {
        AudioManager audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        if (audio != null) {
            audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI);
            say(direction == AudioManager.ADJUST_RAISE ? "आवाज़ बढ़ा दी।" :
                 direction == AudioManager.ADJUST_LOWER ? "आवाज़ कम कर दी।" : "मीडिया म्यूट कर दिया।");
        }
    }

    private void launchBySpokenName(String spokenName) {
        String wanted = spokenName.toLowerCase(new Locale("hi", "IN")).trim();
        Intent query = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        for (android.content.pm.ResolveInfo info : getPackageManager().queryIntentActivities(query, 0)) {
            CharSequence label = info.loadLabel(getPackageManager());
            if (label != null && (label.toString().toLowerCase(new Locale("hi", "IN")).contains(wanted)
                    || wanted.contains(label.toString().toLowerCase(new Locale("hi", "IN"))))) {
                Intent launch = getPackageManager().getLaunchIntentForPackage(info.activityInfo.packageName);
                if (launch != null) {
                    try { startActivity(launch); say(label + " खोल रहा हूँ।"); return; }
                    catch (Exception ignored) { }
                }
            }
        }
        say(spokenName + " नाम का ऐप नहीं मिला। ऐप का सही नाम बोलकर फिर कोशिश करें।");
    }

    private String extractNumber(String text) {
        return text.replaceAll("[^0-9+]", "");
    }

    private void launch(String packageName, String appName) {
        Intent launch = getPackageManager().getLaunchIntentForPackage(packageName);
        if (launch != null) {
            try {
                startActivity(launch);
                say(appName + " खोल रहा हूँ।");
            } catch (Exception e) { say(appName + " नहीं खुल पाया।"); }
        } else say(appName + " इस फोन में इंस्टॉल नहीं है।");
    }

    private void openIntent(Intent intent, String message) {
        try {
            if (intent.resolveActivity(getPackageManager()) != null) {
                startActivity(intent);
                say(message);
            } else say("इस काम के लिए कोई ऐप उपलब्ध नहीं है।");
        } catch (Exception e) { say("यह काम अभी नहीं हो पाया।"); }
    }

    private void findFlashCamera() {
        try {
            CameraManager manager = (CameraManager) getSystemService(CAMERA_SERVICE);
            for (String id : manager.getCameraIdList()) {
                CameraCharacteristics c = manager.getCameraCharacteristics(id);
                Boolean flash = c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                Integer facing = c.get(CameraCharacteristics.LENS_FACING);
                if (Boolean.TRUE.equals(flash) && facing != null
                        && facing == CameraCharacteristics.LENS_FACING_BACK) {
                    flashCameraId = id;
                    return;
                }
            }
        } catch (Exception ignored) { }
    }

    private void toggleTorch() {
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, CAMERA_PERMISSION);
            return;
        }
        setTorch();
    }

    private void setTorch() {
        if (flashCameraId == null) {
            say("इस फोन में टॉर्च उपलब्ध नहीं है।");
            return;
        }
        try {
            CameraManager manager = (CameraManager) getSystemService(CAMERA_SERVICE);
            torchOn = !torchOn;
            manager.setTorchMode(flashCameraId, torchOn);
            say(torchOn ? "टॉर्च चालू कर दी।" : "टॉर्च बंद कर दी।");
        } catch (Exception e) {
            torchOn = false;
            say("टॉर्च चालू नहीं हुई। कैमरा किसी दूसरी ऐप में खुला हो सकता है।");
        }
    }

    private void show(String message) {
        status.setText(message);
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private void say(String message) {
        show(message);
        if (tts != null && ttsReady) {
            tts.speak(message, TextToSpeech.QUEUE_FLUSH, null, "jarvis");
        }
    }

    @Override public void onDestroy() {
        if (tts != null) { tts.stop(); tts.shutdown(); }
        super.onDestroy();
    }
}
