package com.mapstowatch;

import android.Manifest;
import android.app.NotificationManager;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.json.JSONException;
import org.json.JSONObject;

/** What the app's screen (assets/ui/app.js) can ask the phone to do. Only the app's own pages are ever loaded. */
final class AppBridge {
    private static final String MAPS = "com.google.android.apps.maps";
    private static final Uri GADGETBRIDGE_PAGE = Uri.parse("https://gadgetbridge.org/#downloads");
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT);

    private final MainActivity activity;
    private final AppSettings settings;

    AppBridge(MainActivity activity) {
        this.activity = activity;
        settings = new AppSettings(activity);
    }

    @JavascriptInterface
    public String settings() throws JSONException {
        return settings.toJson(ToolsActivity.versionName(activity));
    }

    @JavascriptInterface
    public void set(String key, String json) throws JSONException {
        settings.set(key, json);
    }

    @JavascriptInterface
    public String ride() throws JSONException {
        RideState.Snapshot ride = MapsListenerService.RIDE.now();
        JSONObject json = new JSONObject()
                .put("clock", LocalTime.now().format(CLOCK))
                .put("canRead", MapsListenerService.isAllowed(activity))
                .put("canNotify", activity.getSystemService(NotificationManager.class).areNotificationsEnabled())
                .put("hasGadgetbridge", isInstalled(WeatherFace.GADGETBRIDGE))
                .put("navigating", ride != null);
        if (ride == null) return json.toString();
        return json.put("turn", ride.step().direction().name().toLowerCase(Locale.ROOT))
                .put("meters", ride.step().meters)
                .put("road", ride.step().road())
                .put("eta", ride.trip().arrival)
                .put("left", ride.trip().distanceLeft)
                .put("progress", ride.progress())
                .put("close", ride.closeness())
                .put("passed", ride.passedRoad())
                .toString();
    }

    /** Returns a message for the user, or nothing when it worked. */
    @JavascriptInterface
    public String install(String design) {
        return FaceFiles.openInstaller(activity, design) ? "" : "Gadgetbridge could not open the face. Is it installed?";
    }

    /** Starts two-wheeler navigation to a saved place. Returns a message for the user, or nothing when it worked. */
    @JavascriptInterface
    public String go(String place) {
        Uri route = Uri.parse("google.navigation:q=" + Uri.encode(settings.place(place)) + "&mode=l");
        return start(new Intent(Intent.ACTION_VIEW, route).setPackage(MAPS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) ? "" : "Google Maps is not installed";
    }

    @JavascriptInterface
    public void open(String target) {
        switch (target) {
            case "tools" -> start(new Intent(activity, ToolsActivity.class));
            case "access" -> start(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
            case "notifications" -> openNotifications();
            case "gadgetbridge" -> start(new Intent(Intent.ACTION_VIEW, GADGETBRIDGE_PAGE));
            default -> throw new IllegalArgumentException("Unknown screen: " + target);
        }
    }

    /** Dark or light status bar icons, to suit the design. */
    @JavascriptInterface
    public void bars(boolean hasDarkIcons) {
        activity.runOnUiThread(() -> activity.setDarkIcons(hasDarkIcons));
    }

    private void openNotifications() {
        boolean canAsk = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && activity.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS);
        if (canAsk) {
            activity.runOnUiThread(activity::askForNotifications);
        } else {
            start(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, activity.getPackageName()));
        }
    }

    private boolean start(Intent intent) {
        try {
            activity.startActivity(intent);
            return true;
        } catch (ActivityNotFoundException e) {
            return false;
        }
    }

    private boolean isInstalled(String packageName) {
        try {
            activity.getPackageManager().getPackageInfo(packageName, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }
}
