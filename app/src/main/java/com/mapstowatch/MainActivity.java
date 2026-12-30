package com.mapstowatch;

import android.Manifest;
import android.app.Activity;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

public final class MainActivity extends Activity {
    /** The app and the face share weather codes, so an older face shows wrong pictures. */
    private static final String WATCH_FACE = "NavNight km";
    private static final int PADDING_PX = 48;
    private static final int ICON_PX = 240;

    private TextView status;
    private TextView raw;
    private ImageView icon;
    private MusicScreenDemo musicDemo;
    private WeatherFaceDemo weatherDemo;
    private WatchSpeaker speaker;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        musicDemo = new MusicScreenDemo(new MusicScreen(this));
        weatherDemo = new WeatherFaceDemo(new WeatherFace(this));
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(PADDING_PX, PADDING_PX, PADDING_PX, PADDING_PX);

        status = new TextView(this);
        raw = new TextView(this);
        raw.setTextIsSelectable(true);
        icon = new ImageView(this);
        icon.setBackgroundColor(0xFF555555);

        column.addView(status);
        addButton(column, "1. Allow notification access",
                () -> startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
        addButton(column, "2. Send a test to the watch",
                () -> new WatchNotifier(this).send("→ 200 m", "Turn right onto MG Road"));
        addButton(column, "Music screen test (80 seconds)", musicDemo::start);
        addButton(column, "Stop Music screen test", musicDemo::stop);
        addButton(column, "Watch face test: all arrows (needs Gadgetbridge)", weatherDemo::start);
        addVoiceSetting(column);
        addButton(column, "3. Refresh last Maps data", this::refresh);
        column.addView(raw);
        column.addView(icon, new LinearLayout.LayoutParams(ICON_PX, ICON_PX));

        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        scroll.addView(column);
        setContentView(scroll);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(new String[] {Manifest.permission.POST_NOTIFICATIONS}, 0);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    @Override
    protected void onDestroy() {
        musicDemo.stop();
        weatherDemo.stop();
        speaker.close();
        super.onDestroy();
    }

    private void refresh() {
        NotificationManager manager = getSystemService(NotificationManager.class);
        String listeners = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        String thisListener = new ComponentName(this, MapsListenerService.class).flattenToString();
        boolean canRead = listeners != null && listeners.contains(thisListener);
        status.setText("Maps to Watch " + versionName() + " (use with watch face " + WATCH_FACE + ")"
                + "\nRead Maps notifications: " + (canRead ? "ON" : "OFF")
                + "\nSend notifications: " + (manager.areNotificationsEnabled() ? "ON" : "OFF"));
        raw.setText(MapsListenerService.lastRaw + "\n\nRecent turns, newest first:\n" + MapsListenerService.history()
                + "\n\nWatch voice: " + MapsListenerService.lastVoiceResult
                + "\n\nUnknown turn picture: "
                + (MapsListenerService.lastUnknownPicture.isEmpty() ? "none" : MapsListenerService.lastUnknownPicture));
        icon.setImageIcon(MapsListenerService.lastIcon);
    }

    private String versionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            throw new IllegalStateException("This app is not installed", e);
        }
    }

    private void addVoiceSetting(LinearLayout column) {
        AppSettings settings = new AppSettings(this);
        Switch toggle = new Switch(this);
        toggle.setText("Speak directions on the watch (experiment)");
        toggle.setChecked(settings.canSpeakOnWatch());
        toggle.setOnCheckedChangeListener((view, isOn) -> settings.setSpeakOnWatch(isOn));
        column.addView(toggle);

        TextView result = new TextView(this);
        speaker = new WatchSpeaker(this, result::setText);
        addButton(column, "Watch voice test", () -> {
            result.setText("Opening the call link to the watch...");
            speaker.say("In 200 metres, turn right onto MG Road");
        });
        column.addView(result);
    }

    private void addButton(LinearLayout column, String label, Runnable action) {
        Button button = new Button(this);
        button.setText(label);
        button.setOnClickListener(view -> action.run());
        column.addView(button);
    }
}
