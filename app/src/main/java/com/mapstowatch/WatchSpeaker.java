package com.mapstowatch;

import android.annotation.TargetApi;
import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Speaks on the watch through its Bluetooth call link, the only sound link it is known to have.
 * Call it on the main thread. It never falls back to the phone speaker.
 */
final class WatchSpeaker {
    private static final String WATCH_NAME = "watch";
    /** The call link needs a moment to open, or the first words are lost. */
    private static final int LINK_OPEN_MILLIS = 1500;
    private static final int GIVE_UP_MILLIS = 20000;

    private final Context context;
    private final AudioManager audio;
    private final Consumer<String> report;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextToSpeech voice;
    private boolean isVoiceReady;
    private boolean isLinkOpen;
    private String pending;
    private int lastId;

    WatchSpeaker(Context context, Consumer<String> report) {
        this.context = context;
        this.report = report;
        audio = context.getSystemService(AudioManager.class);
    }

    void say(String text) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            report.accept("Watch voice needs Android 12 or newer.");
            return;
        }
        if (!isLinkOpen && audio.getMode() != AudioManager.MODE_NORMAL) {
            report.accept("Not spoken: the phone is in a call.");
            return;
        }
        pending = text;
        if (voice == null) {
            voice = new TextToSpeech(context, result -> handler.post(() -> onVoiceStarted(result)));
        } else if (isVoiceReady) {
            openLink();
        }
    }

    void close() {
        closeLink();
        if (voice != null) voice.shutdown();
        voice = null;
        isVoiceReady = false;
    }

    private void onVoiceStarted(int result) {
        if (voice == null) return;
        if (result != TextToSpeech.SUCCESS) {
            close();
            report.accept("The phone has no working text-to-speech voice.");
            return;
        }
        isVoiceReady = true;
        if (voice.setLanguage(new Locale("en", "IN")) < TextToSpeech.LANG_AVAILABLE) voice.setLanguage(Locale.US);
        voice.setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build());
        voice.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override public void onStart(String id) {}

            @Override public void onDone(String id) {
                handler.post(() -> onSpoken(id, "Sent to the watch. Did you hear it there?"));
            }

            @Override public void onError(String id) {
                handler.post(() -> onSpoken(id, "The phone's voice failed."));
            }
        });
        openLink();
    }

    @TargetApi(Build.VERSION_CODES.S)
    private void openLink() {
        if (pending == null) return;
        handler.removeCallbacksAndMessages(null);
        handler.postDelayed(this::closeLink, GIVE_UP_MILLIS);
        if (isLinkOpen) {
            speakPending();
            return;
        }
        AudioDeviceInfo watch = findWatch();
        if (watch == null) return;
        audio.setMode(AudioManager.MODE_IN_COMMUNICATION);
        isLinkOpen = true;
        if (!audio.setCommunicationDevice(watch)) {
            closeLink();
            report.accept("The phone refused to open the call link to the watch.");
            return;
        }
        handler.postDelayed(this::speakPending, LINK_OPEN_MILLIS);
    }

    /** By name, so directions never go to a headset or car by mistake. */
    @TargetApi(Build.VERSION_CODES.S)
    private AudioDeviceInfo findWatch() {
        List<String> others = new ArrayList<>();
        for (AudioDeviceInfo device : audio.getAvailableCommunicationDevices()) {
            if (device.getType() != AudioDeviceInfo.TYPE_BLUETOOTH_SCO) continue;
            String name = String.valueOf(device.getProductName());
            if (name.toLowerCase(Locale.ROOT).contains(WATCH_NAME)) return device;
            others.add(name);
        }
        report.accept("Watch not found for calls. Bluetooth call devices: " + (others.isEmpty() ? "none" : others));
        return null;
    }

    private void speakPending() {
        if (pending == null || voice == null) return;
        lastId++;
        voice.speak(pending, TextToSpeech.QUEUE_FLUSH, null, String.valueOf(lastId));
        pending = null;
    }

    private void onSpoken(String id, String message) {
        if (!id.equals(String.valueOf(lastId)) || pending != null) return;
        closeLink();
        report.accept(message);
    }

    private void closeLink() {
        handler.removeCallbacksAndMessages(null);
        pending = null;
        if (!isLinkOpen) return;
        isLinkOpen = false;
        if (voice != null) voice.stop();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) audio.clearCommunicationDevice();
        audio.setMode(AudioManager.MODE_NORMAL);
    }
}
