package com.mapstowatch;

import android.app.Activity;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Tests and details for finding problems. The app's own screen is MainActivity. */
public final class ToolsActivity extends Activity {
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
        addVoiceTest(column);
        addButton(column, "3. Refresh last Maps data", this::refresh);
        column.addView(raw);
        column.addView(icon, new LinearLayout.LayoutParams(ICON_PX, ICON_PX));

        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        scroll.addView(column);
        setContentView(scroll);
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
        boolean canRead = MapsListenerService.isAllowed(this);
        status.setText("Maps to Watch " + versionName(this)
                + "\nRead Maps notifications: " + (canRead ? "ON" : "OFF")
                + "\nSend notifications: " + (manager.areNotificationsEnabled() ? "ON" : "OFF"));
        raw.setText(MapsListenerService.lastRaw + "\n\nRecent turns, newest first:\n" + MapsListenerService.history()
                + "\n\nWatch voice: " + MapsListenerService.lastVoiceResult
                + "\n\nUnknown turn picture: "
                + (MapsListenerService.lastUnknownPicture.isEmpty() ? "none" : MapsListenerService.lastUnknownPicture));
        icon.setImageIcon(MapsListenerService.lastIcon);
    }

    static String versionName(Context context) {
        try {
            return context.getPackageManager().getPackageInfo(context.getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            throw new IllegalStateException("This app is not installed", e);
        }
    }

    private void addVoiceTest(LinearLayout column) {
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
