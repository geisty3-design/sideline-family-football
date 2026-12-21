package com.sidelinefamily.football;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;

/**
 * Pure Android SDK ContentProvider serving downloaded OTA update APKs from getCacheDir()/updates
 * to the Android system PackageInstaller via content://com.sidelinefamily.football.fileprovider/...
 * without requiring external AndroidX dependencies.
 */
public final class ApkFileProvider extends ContentProvider {

    private static final String MIME_APK = "application/vnd.android.package-archive";
    private static final String MIME_PNG = "image/png";
    private static final String MIME_MP4 = "video/mp4";
    private static final String[] DEFAULT_COLUMNS = {
        OpenableColumns.DISPLAY_NAME,
        OpenableColumns.SIZE
    };

    public static String authority(Context context) {
        return context.getPackageName() + ".fileprovider";
    }

    public static Uri getUriForApk(Context context, File apkFile) {
        return new Uri.Builder()
                .scheme("content")
                .authority(authority(context))
                .appendPath("updates")
                .appendPath(apkFile.getName())
                .build();
    }

    public static Uri getUriForSharedFile(Context context, File sharedFile) {
        return new Uri.Builder()
                .scheme("content")
                .authority(authority(context))
                .appendPath("shares")
                .appendPath(sharedFile.getName())
                .build();
    }

    public static Uri getUriForSharedPng(Context context, File pngFile) {
        return getUriForSharedFile(context, pngFile);
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    private File resolveSafeFile(Uri uri) throws FileNotFoundException {
        Context ctx = getContext();
        if (ctx == null || uri == null) {
            throw new FileNotFoundException("Invalid context or URI");
        }
        java.util.List<String> segs = uri.getPathSegments();
        String folder = (segs != null && segs.size() >= 2 && "shares".equals(segs.get(0)))
                ? "shares"
                : "updates";
        String fileName = uri.getLastPathSegment();
        if (fileName == null || fileName.trim().isEmpty()
                || fileName.contains("/") || fileName.contains("..")) {
            throw new FileNotFoundException("Invalid filename in URI: " + uri);
        }
        try {
            File baseDir = new File(ctx.getCacheDir(), folder).getCanonicalFile();
            File target = new File(baseDir, fileName).getCanonicalFile();
            String dirPrefix = baseDir.getPath().endsWith(File.separator)
                    ? baseDir.getPath()
                    : baseDir.getPath() + File.separator;
            if (!target.getPath().startsWith(dirPrefix) || !target.isFile()) {
                throw new FileNotFoundException("File not found in cache/" + folder + ": " + fileName);
            }
            return target;
        } catch (IOException e) {
            throw new FileNotFoundException("Unable to resolve path: " + e.getMessage());
        }
    }

    @Override
    public Cursor query(
            Uri uri,
            String[] projection,
            String selection,
            String[] selectionArgs,
            String sortOrder) {
        File file;
        try {
            file = resolveSafeFile(uri);
        } catch (FileNotFoundException e) {
            return null;
        }

        String[] cols = (projection != null && projection.length > 0) ? projection : DEFAULT_COLUMNS;
        String[] outCols = new String[cols.length];
        Object[] outVals = new Object[cols.length];
        int count = 0;

        for (String col : cols) {
            if (OpenableColumns.DISPLAY_NAME.equals(col)) {
                outCols[count] = OpenableColumns.DISPLAY_NAME;
                outVals[count] = file.getName();
                count++;
            } else if (OpenableColumns.SIZE.equals(col)) {
                outCols[count] = OpenableColumns.SIZE;
                outVals[count] = Long.valueOf(file.length());
                count++;
            }
        }

        String[] trimmedCols = new String[count];
        Object[] trimmedVals = new Object[count];
        System.arraycopy(outCols, 0, trimmedCols, 0, count);
        System.arraycopy(outVals, 0, trimmedVals, 0, count);

        MatrixCursor cursor = new MatrixCursor(trimmedCols, 1);
        cursor.addRow(trimmedVals);
        return cursor;
    }

    @Override
    public String getType(Uri uri) {
        String last = uri != null ? uri.getLastPathSegment() : null;
        if (last != null) {
            String lower = last.toLowerCase(java.util.Locale.US);
            if (lower.endsWith(".png")) return MIME_PNG;
            if (lower.endsWith(".mp4")) return MIME_MP4;
            if (lower.endsWith(".ics")) return "text/calendar";
            if (lower.endsWith(".csv")) return "text/csv";
            if (lower.endsWith(".json")) return "application/json";
            if (lower.endsWith(".wav")) return "audio/wav";
        }
        return MIME_APK;
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        File file = resolveSafeFile(uri);
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        throw new UnsupportedOperationException("Read-only ApkFileProvider");
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException("Read-only ApkFileProvider");
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException("Read-only ApkFileProvider");
    }
}
