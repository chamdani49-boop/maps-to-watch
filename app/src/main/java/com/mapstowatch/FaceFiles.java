package com.mapstowatch;

import android.content.ActivityNotFoundException;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.regex.Pattern;

/** Hands the watch face files inside this app to Gadgetbridge, which installs them on the watch. */
public final class FaceFiles extends ContentProvider {
    /** Gadgetbridge's install screen: its name in 2026 versions, then in 2024 versions. */
    private static final String[] INSTALLERS = {".activities.install.FileInstallerActivity", ".activities.FwAppInstallerActivity"};
    private static final String TYPE = "application/octet-stream";
    private static final Pattern FILE_NAME = Pattern.compile("[a-z]+\\.bin");

    /** Opens Gadgetbridge's own install screen with this face. The user confirms there. False when that is impossible. */
    static boolean openInstaller(Context context, String design) {
        Uri face = new Uri.Builder().scheme("content").authority(context.getPackageName() + ".faces").path(design + ".bin").build();
        Intent open = new Intent(Intent.ACTION_VIEW).setDataAndType(face, TYPE)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        for (String installer : INSTALLERS) {
            if (start(context, new Intent(open).setClassName(WeatherFace.GADGETBRIDGE, WeatherFace.GADGETBRIDGE + installer))) return true;
        }
        // Another version may use a new name, so let Android find the screen.
        return start(context, open.setPackage(WeatherFace.GADGETBRIDGE));
    }

    /** False when the screen doesn't exist or is closed to other apps. */
    private static boolean start(Context context, Intent open) {
        try {
            context.startActivity(open);
            return true;
        } catch (ActivityNotFoundException | SecurityException e) {
            return false;
        }
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        if (!"r".equals(mode)) throw new FileNotFoundException("Faces are read only");
        return ParcelFileDescriptor.open(copyOf(uri), ParcelFileDescriptor.MODE_READ_ONLY);
    }

    /** Gadgetbridge asks for the name and size before it reads the file. */
    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        try {
            File file = copyOf(uri);
            MatrixCursor cursor = new MatrixCursor(new String[] {OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE});
            cursor.addRow(new Object[] {file.getName(), file.length()});
            return cursor;
        } catch (FileNotFoundException e) {
            return null;
        }
    }

    @Override
    public String getType(Uri uri) {
        return TYPE;
    }

    /** Files inside an app have no path of their own, so the face is copied to the cache first. */
    private File copyOf(Uri uri) throws FileNotFoundException {
        String name = uri.getLastPathSegment();
        if (name == null || !FILE_NAME.matcher(name).matches()) throw new FileNotFoundException("No such face: " + uri);
        File copy = new File(getContext().getCacheDir(), name);
        try (InputStream face = getContext().getAssets().open("faces/" + name)) {
            File part = File.createTempFile("face", null, getContext().getCacheDir());
            Files.copy(face, part.toPath(), StandardCopyOption.REPLACE_EXISTING);
            Files.move(part.toPath(), copy.toPath(), StandardCopyOption.REPLACE_EXISTING);
            return copy;
        } catch (IOException e) {
            throw (FileNotFoundException) new FileNotFoundException("Could not read face " + name).initCause(e);
        }
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        throw new UnsupportedOperationException("Faces are read only");
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException("Faces are read only");
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException("Faces are read only");
    }
}
