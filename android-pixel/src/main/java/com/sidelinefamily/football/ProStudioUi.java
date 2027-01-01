package com.sidelinefamily.football;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.view.Gravity;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Shared Pro-Studio UI Engine for both Native Pixel Phone (Android 18) and Standalone Pixel Watch 4:
 * - Custom 2dp monochromatic geometric vector Path Drawables (zero cartoon OS emojis)
 * - Beveled metallic/glass Broadcast Team Shield Crest with async LruCache NFL/NCAA transparent logo rendering
 * - Condensed tabular ("tnum") broadcast display typography
 * - Kinetic ESPN/FOX-style "TOUCHDOWN!" diagonal team-color slash banner takeover
 */
public final class ProStudioUi {

    public static final int ICON_FOOTBALL = 1;
    public static final int ICON_MIC = 2;
    public static final int ICON_CAM = 3;
    public static final int ICON_TOOLS = 4;
    public static final int ICON_FLAG = 5;
    public static final int ICON_PLAYERS = 6;
    public static final int ICON_SAVE = 7;
    public static final int ICON_RULES = 8;
    public static final int ICON_SUN = 9;
    public static final int ICON_MOON = 10;
    public static final int ICON_SPEAKER_ON = 11;
    public static final int ICON_SPEAKER_OFF = 12;
    public static final int ICON_BRIGHTNESS = 13;
    public static final int ICON_DOWNLOAD = 14;
    public static final int ICON_SHARE = 15;
    public static final int ICON_WATCH = 16;
    public static final int ICON_TROPHY = 17;
    public static final int ICON_SHIELD = 18;
    public static final int ICON_UNDO = 19;
    public static final int ICON_CLOCK = 20;
    public static final int ICON_SYNC = 21;
    public static final int ICON_AOD = 22;
    public static final int ICON_RESET = 23;
    public static final int ICON_EXIT = 24;
    public static final int ICON_CHECK = 25;
    public static final int ICON_BOLT = 26;
    public static final int ICON_JUMBOTRON = 27;
    public static final int ICON_STOPWATCH = 28;
    public static final int ICON_HEADSET = 29;
    public static final int ICON_FORMATION = 30;
    public static final int ICON_VAULT = 31;
    public static final int ICON_RADAR = 32;
    public static final int ICON_CALENDAR = 33;
    public static final int ICON_CARD = 34;
    public static final int ICON_QR = 35;
    public static final int ICON_FILM = 36;
    public static final int ICON_LIVE_SIGNAL = 37;

    private static final Typeface CONDENSED_BOLD =
            Typeface.create("sans-serif-condensed", Typeface.BOLD);
    private static final Typeface SANS_BOLD = Typeface.create("sans-serif", Typeface.BOLD);

    private static final LruCache<String, Bitmap> LOGO_CACHE = new LruCache<>(120);
    private static final Set<String> IN_FLIGHT_URLS =
            Collections.synchronizedSet(new HashSet<String>());
    private static final ExecutorService LOGO_POOL = Executors.newFixedThreadPool(3);
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    private ProStudioUi() {}

    public static void applyTabularDisplay(TextView tv, float letterSpacing) {
        tv.setTypeface(CONDENSED_BOLD);
        tv.setFontFeatureSettings("tnum");
        tv.setLetterSpacing(letterSpacing);
    }

    public static void applyTabularSans(TextView tv, float letterSpacing) {
        tv.setTypeface(SANS_BOLD);
        tv.setFontFeatureSettings("tnum");
        tv.setLetterSpacing(letterSpacing);
    }

    public static void applyMicroLabel(TextView tv) {
        tv.setTypeface(SANS_BOLD);
        tv.setAllCaps(true);
        tv.setLetterSpacing(0.09f);
    }

    public static VectorIconDrawable createIcon(
            Context ctx, int iconId, int tintColor, float sizeDp) {
        int px = Math.max(12, UiTheme.dp(ctx, sizeDp));
        VectorIconDrawable d = new VectorIconDrawable(iconId, tintColor, px);
        d.setBounds(0, 0, px, px);
        return d;
    }

    public static void attachStartIcon(
            Context ctx, TextView tv, int iconId, int tintColor, float sizeDp, float padDp) {
        VectorIconDrawable d = createIcon(ctx, iconId, tintColor, sizeDp);
        tv.setCompoundDrawables(d, null, null, null);
        tv.setCompoundDrawablePadding(UiTheme.dp(ctx, padDp));
    }

    public static ImageView makeIconView(
            Context ctx, int iconId, int tintColor, float sizeDp) {
        ImageView iv = new ImageView(ctx);
        iv.setImageDrawable(createIcon(ctx, iconId, tintColor, sizeDp));
        iv.setScaleType(ImageView.ScaleType.CENTER);
        return iv;
    }

    public static String computeMonogram(String rawTeamName) {
        if (rawTeamName == null) return "SF";
        String cleaned = rawTeamName
                .replaceAll("\\([^)]*\\)", " ")
                .replaceAll("[^A-Za-z0-9 ]", " ")
                .trim()
                .replaceAll("\\s+", " ");
        if (cleaned.isEmpty()) return "SF";
        String[] parts = cleaned.split(" ");
        if (parts.length >= 2) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < parts.length && sb.length() < 3; i++) {
                String p = parts[i];
                if (!p.isEmpty()) {
                    sb.append(Character.toUpperCase(p.charAt(0)));
                }
            }
            if (sb.length() >= 2) return sb.toString();
        }
        String single = parts[0].toUpperCase(Locale.US);
        return single.length() <= 3 ? single : single.substring(0, 3);
    }

    /**
     * Draws a beveled broadcast team shield crest (with cached NFL/NCAA logo or monogram) onto any Canvas
     * (used by Home-Screen Live Scorebug Widget and Holographic Foil Trading Cards).
     */
    public static void drawShieldCrestDirect(
            Canvas canvas,
            float left,
            float top,
            float size,
            String teamName,
            int rawColor,
            String logoUrl,
            boolean highlighted) {
        if (canvas == null || size <= 4f) return;
        int teamColor = 0xFF000000 | (rawColor & 0x00FFFFFF);
        String safeUrl = logoUrl == null ? "" : logoUrl.trim();
        if (!safeUrl.isEmpty() && LOGO_CACHE.get(safeUrl) == null) {
            requestLogoAsync(safeUrl, null);
        }

        float pad = Math.max(1.5f, size * 0.05f);
        float l = left + pad;
        float t = top + pad;
        float r = left + size - pad;
        float b = top + size - pad;
        float cx = (l + r) * 0.5f;

        Path shield = new Path();
        shield.moveTo(cx, t);
        shield.lineTo(r, t + (b - t) * 0.14f);
        shield.lineTo(r, t + (b - t) * 0.54f);
        shield.quadTo(r, t + (b - t) * 0.80f, cx, b);
        shield.quadTo(l, t + (b - t) * 0.80f, l, t + (b - t) * 0.54f);
        shield.lineTo(l, t + (b - t) * 0.14f);
        shield.close();

        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        int topLight = UiTheme.blendColors(teamColor, 0xFFFFFFFF, 0.24f);
        int bottomDark = UiTheme.blendColors(teamColor, 0xFF070B10, 0.42f);
        fill.setShader(new LinearGradient(
                0f, t, 0f, b,
                new int[] {topLight, teamColor, bottomDark},
                new float[] {0f, 0.48f, 1f},
                Shader.TileMode.CLAMP));
        canvas.drawPath(shield, fill);

        int save = canvas.save();
        canvas.clipPath(shield);
        Path sash = new Path();
        sash.moveTo(l, t + (b - t) * 0.55f);
        sash.lineTo(r, t + (b - t) * 0.18f);
        sash.lineTo(r, t + (b - t) * 0.40f);
        sash.lineTo(l, t + (b - t) * 0.77f);
        sash.close();
        Paint sashP = new Paint(Paint.ANTI_ALIAS_FLAG);
        sashP.setColor(0x24FFFFFF);
        canvas.drawPath(sash, sashP);

        Bitmap logoBmp = safeUrl.isEmpty() ? null : LOGO_CACHE.get(safeUrl);
        float midY = top + size * 0.49f;
        if (logoBmp != null && !logoBmp.isRecycled()) {
            float rad = size * 0.34f;
            Paint plate = new Paint(Paint.ANTI_ALIAS_FLAG);
            plate.setColor(0x38FFFFFF);
            canvas.drawCircle(cx, midY, rad * 1.02f, plate);
            float box = rad * 1.72f;
            float sc = Math.min(box / logoBmp.getWidth(), box / logoBmp.getHeight());
            float dw = logoBmp.getWidth() * sc;
            float dh = logoBmp.getHeight() * sc;
            RectF dst = new RectF(cx - dw * 0.5f, midY - dh * 0.5f, cx + dw * 0.5f, midY + dh * 0.5f);
            canvas.drawBitmap(logoBmp, null, dst, new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG));
        } else {
            String mono = computeMonogram(teamName);
            Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
            tp.setTypeface(CONDENSED_BOLD);
            tp.setTextAlign(Paint.Align.CENTER);
            float ts = size * (mono.length() >= 3 ? 0.33f : 0.39f);
            tp.setTextSize(ts);
            boolean darkTxt = UiTheme.relativeLuminance(teamColor) > 0.58;
            tp.setColor(darkTxt ? 0xFF0E151B : 0xFFFFFFFF);
            Paint.FontMetrics fm = tp.getFontMetrics();
            canvas.drawText(mono, cx, midY - (fm.ascent + fm.descent) * 0.5f, tp);
        }
        canvas.restoreToCount(save);

        Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeWidth(Math.max(1.5f, size * 0.048f));
        rim.setColor(highlighted ? 0xFFFCC934 : 0xB8FFFFFF);
        canvas.drawPath(shield, rim);
    }

    /**
     * Crisp 2dp monochromatic geometric vector icon Drawable drawn on a 24x24 logical grid.
     */
    public static final class VectorIconDrawable extends Drawable {
        private final int iconId;
        private int tintColor;
        private final int intrinsicPx;
        private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF oval = new RectF();

        public VectorIconDrawable(int iconId, int tintColor, int intrinsicPx) {
            this.iconId = iconId;
            this.tintColor = tintColor;
            this.intrinsicPx = intrinsicPx;

            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setStrokeCap(Paint.Cap.ROUND);
            strokePaint.setStrokeJoin(Paint.Join.ROUND);

            fillPaint.setStyle(Paint.Style.FILL);
            syncColors();
        }

        public void setTintColor(int color) {
            this.tintColor = color;
            syncColors();
            invalidateSelf();
        }

        private void syncColors() {
            strokePaint.setColor(tintColor);
            fillPaint.setColor(tintColor);
        }

        @Override
        public int getIntrinsicWidth() {
            return intrinsicPx;
        }

        @Override
        public int getIntrinsicHeight() {
            return intrinsicPx;
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            if (b.width() <= 0 || b.height() <= 0) return;
            float scale = Math.min(b.width(), b.height()) / 24f;
            strokePaint.setStrokeWidth(Math.max(1.6f, 2.05f * scale));

            int save = canvas.save();
            canvas.translate(
                    b.left + (b.width() - 24f * scale) * 0.5f,
                    b.top + (b.height() - 24f * scale) * 0.5f);
            canvas.scale(scale, scale);

            path.reset();
            switch (iconId) {
                case ICON_FOOTBALL: {
                    canvas.save();
                    canvas.rotate(-35f, 12f, 12f);
                    oval.set(3.5f, 6.8f, 20.5f, 17.2f);
                    canvas.drawOval(oval, strokePaint);
                    canvas.drawLine(8.5f, 12f, 15.5f, 12f, strokePaint);
                    canvas.drawLine(10.2f, 10.3f, 10.2f, 13.7f, strokePaint);
                    canvas.drawLine(12.0f, 10.3f, 12.0f, 13.7f, strokePaint);
                    canvas.drawLine(13.8f, 10.3f, 13.8f, 13.7f, strokePaint);
                    canvas.restore();
                    break;
                }
                case ICON_MIC: {
                    oval.set(9f, 3f, 15f, 13.5f);
                    canvas.drawRoundRect(oval, 3f, 3f, strokePaint);
                    oval.set(5.5f, 7.5f, 18.5f, 17.5f);
                    canvas.drawArc(oval, 0f, 180f, false, strokePaint);
                    canvas.drawLine(12f, 17.5f, 12f, 21f, strokePaint);
                    canvas.drawLine(8.5f, 21f, 15.5f, 21f, strokePaint);
                    break;
                }
                case ICON_CAM: {
                    oval.set(2.8f, 6.5f, 15.6f, 17.5f);
                    canvas.drawRoundRect(oval, 2.4f, 2.4f, strokePaint);
                    path.moveTo(15.6f, 10.2f);
                    path.lineTo(21.2f, 7.4f);
                    path.lineTo(21.2f, 16.6f);
                    path.lineTo(15.6f, 13.8f);
                    path.close();
                    canvas.drawPath(path, strokePaint);
                    break;
                }
                case ICON_TOOLS: {
                    canvas.drawLine(4f, 7f, 20f, 7f, strokePaint);
                    canvas.drawLine(4f, 12f, 20f, 12f, strokePaint);
                    canvas.drawLine(4f, 17f, 20f, 17f, strokePaint);
                    canvas.drawCircle(9f, 7f, 2.1f, fillPaint);
                    canvas.drawCircle(15.5f, 12f, 2.1f, fillPaint);
                    canvas.drawCircle(10.5f, 17f, 2.1f, fillPaint);
                    break;
                }
                case ICON_FLAG: {
                    canvas.drawLine(5.5f, 3.5f, 5.5f, 20.5f, strokePaint);
                    path.moveTo(5.5f, 4.5f);
                    path.lineTo(18.5f, 6.5f);
                    path.lineTo(15.5f, 10.2f);
                    path.lineTo(18.5f, 13.8f);
                    path.lineTo(5.5f, 13.8f);
                    canvas.drawPath(path, strokePaint);
                    break;
                }
                case ICON_PLAYERS: {
                    canvas.drawCircle(9f, 8.2f, 3.2f, strokePaint);
                    oval.set(3.2f, 14f, 14.8f, 21.5f);
                    canvas.drawArc(oval, 180f, 180f, false, strokePaint);
                    canvas.drawCircle(16.6f, 9.2f, 2.4f, strokePaint);
                    oval.set(13.0f, 14.6f, 21.2f, 20.8f);
                    canvas.drawArc(oval, 200f, 140f, false, strokePaint);
                    break;
                }
                case ICON_SAVE: {
                    path.moveTo(6f, 3.8f);
                    path.lineTo(18f, 3.8f);
                    path.lineTo(18f, 20.5f);
                    path.lineTo(12f, 16.0f);
                    path.lineTo(6f, 20.5f);
                    path.close();
                    canvas.drawPath(path, strokePaint);
                    break;
                }
                case ICON_RULES: {
                    path.moveTo(12f, 5.5f);
                    path.quadTo(7.5f, 4.2f, 3.5f, 5.5f);
                    path.lineTo(3.5f, 18.8f);
                    path.quadTo(7.5f, 17.5f, 12f, 18.8f);
                    path.quadTo(16.5f, 17.5f, 20.5f, 18.8f);
                    path.lineTo(20.5f, 5.5f);
                    path.quadTo(16.5f, 4.2f, 12f, 5.5f);
                    canvas.drawPath(path, strokePaint);
                    canvas.drawLine(12f, 5.6f, 12f, 18.8f, strokePaint);
                    break;
                }
                case ICON_SUN:
                case ICON_BRIGHTNESS: {
                    float r = iconId == ICON_BRIGHTNESS ? 4.8f : 4.2f;
                    canvas.drawCircle(12f, 12f, r, strokePaint);
                    for (int a = 0; a < 360; a += 45) {
                        double rad = Math.toRadians(a);
                        float x1 = 12f + (float) Math.cos(rad) * 7.2f;
                        float y1 = 12f + (float) Math.sin(rad) * 7.2f;
                        float x2 = 12f + (float) Math.cos(rad) * 9.6f;
                        float y2 = 12f + (float) Math.sin(rad) * 9.6f;
                        canvas.drawLine(x1, y1, x2, y2, strokePaint);
                    }
                    break;
                }
                case ICON_MOON: {
                    path.moveTo(16.5f, 4.2f);
                    path.quadTo(9.2f, 5.2f, 8.2f, 12f);
                    path.quadTo(9.2f, 18.8f, 17.8f, 18.5f);
                    path.quadTo(13.8f, 21.4f, 8.6f, 19.4f);
                    path.quadTo(3.5f, 16.5f, 4.4f, 10.2f);
                    path.quadTo(5.6f, 4.2f, 16.5f, 4.2f);
                    canvas.drawPath(path, strokePaint);
                    break;
                }
                case ICON_SPEAKER_ON:
                case ICON_SPEAKER_OFF: {
                    path.moveTo(4f, 9.5f);
                    path.lineTo(8f, 9.5f);
                    path.lineTo(13f, 5.2f);
                    path.lineTo(13f, 18.8f);
                    path.lineTo(8f, 14.5f);
                    path.lineTo(4f, 14.5f);
                    path.close();
                    canvas.drawPath(path, strokePaint);
                    if (iconId == ICON_SPEAKER_ON) {
                        oval.set(13.5f, 8.2f, 17.5f, 15.8f);
                        canvas.drawArc(oval, -55f, 110f, false, strokePaint);
                        oval.set(14.5f, 5.5f, 20.5f, 18.5f);
                        canvas.drawArc(oval, -55f, 110f, false, strokePaint);
                    } else {
                        canvas.drawLine(16f, 9.5f, 20.5f, 14.5f, strokePaint);
                        canvas.drawLine(20.5f, 9.5f, 16f, 14.5f, strokePaint);
                    }
                    break;
                }
                case ICON_DOWNLOAD: {
                    canvas.drawLine(12f, 4f, 12f, 15.2f, strokePaint);
                    canvas.drawLine(7.8f, 11.2f, 12f, 15.5f, strokePaint);
                    canvas.drawLine(16.2f, 11.2f, 12f, 15.5f, strokePaint);
                    canvas.drawLine(5f, 19.5f, 19f, 19.5f, strokePaint);
                    break;
                }
                case ICON_SHARE: {
                    canvas.drawCircle(17.5f, 5.5f, 2.3f, strokePaint);
                    canvas.drawCircle(6.2f, 12f, 2.3f, strokePaint);
                    canvas.drawCircle(17.5f, 18.5f, 2.3f, strokePaint);
                    canvas.drawLine(8.3f, 10.9f, 15.4f, 6.7f, strokePaint);
                    canvas.drawLine(8.3f, 13.1f, 15.4f, 17.3f, strokePaint);
                    break;
                }
                case ICON_WATCH: {
                    canvas.drawCircle(12f, 12f, 6.2f, strokePaint);
                    canvas.drawLine(9.5f, 2.8f, 14.5f, 2.8f, strokePaint);
                    canvas.drawLine(9.5f, 2.8f, 9.0f, 5.8f, strokePaint);
                    canvas.drawLine(14.5f, 2.8f, 15.0f, 5.8f, strokePaint);
                    canvas.drawLine(9.5f, 21.2f, 14.5f, 21.2f, strokePaint);
                    canvas.drawLine(9.5f, 21.2f, 9.0f, 18.2f, strokePaint);
                    canvas.drawLine(14.5f, 21.2f, 15.0f, 18.2f, strokePaint);
                    canvas.drawLine(12f, 12f, 12f, 9.2f, strokePaint);
                    canvas.drawLine(12f, 12f, 14.5f, 13.4f, strokePaint);
                    break;
                }
                case ICON_TROPHY: {
                    path.moveTo(7f, 4.5f);
                    path.lineTo(17f, 4.5f);
                    path.lineTo(16.2f, 11.5f);
                    path.quadTo(12f, 15.2f, 7.8f, 11.5f);
                    path.close();
                    canvas.drawPath(path, strokePaint);
                    canvas.drawLine(12f, 14f, 12f, 19.5f, strokePaint);
                    canvas.drawLine(8.2f, 19.5f, 15.8f, 19.5f, strokePaint);
                    break;
                }
                case ICON_SHIELD: {
                    path.moveTo(12f, 3.2f);
                    path.lineTo(19.2f, 6.0f);
                    path.lineTo(18.5f, 12.6f);
                    path.quadTo(17.5f, 17.8f, 12f, 20.8f);
                    path.quadTo(6.5f, 17.8f, 5.5f, 12.6f);
                    path.lineTo(4.8f, 6.0f);
                    path.close();
                    canvas.drawPath(path, strokePaint);
                    break;
                }
                case ICON_UNDO:
                case ICON_RESET: {
                    path.moveTo(8.5f, 6.5f);
                    path.lineTo(4.5f, 10.2f);
                    path.lineTo(8.5f, 13.9f);
                    canvas.drawPath(path, strokePaint);
                    oval.set(5f, 10.2f, 19.5f, 19.5f);
                    canvas.drawArc(oval, -90f, 210f, false, strokePaint);
                    canvas.drawLine(4.8f, 10.2f, 12.5f, 10.2f, strokePaint);
                    break;
                }
                case ICON_CLOCK: {
                    canvas.drawCircle(12f, 12f, 8.2f, strokePaint);
                    canvas.drawLine(12f, 7.2f, 12f, 12.2f, strokePaint);
                    canvas.drawLine(12f, 12.2f, 15.8f, 14.4f, strokePaint);
                    break;
                }
                case ICON_SYNC: {
                    oval.set(4.5f, 4.5f, 19.5f, 19.5f);
                    canvas.drawArc(oval, -145f, 135f, false, strokePaint);
                    canvas.drawArc(oval, 35f, 135f, false, strokePaint);
                    canvas.drawLine(16.8f, 4.6f, 19.4f, 8.8f, strokePaint);
                    canvas.drawLine(19.4f, 8.8f, 15.0f, 9.0f, strokePaint);
                    canvas.drawLine(7.2f, 19.4f, 4.6f, 15.2f, strokePaint);
                    canvas.drawLine(4.6f, 15.2f, 9.0f, 15.0f, strokePaint);
                    break;
                }
                case ICON_AOD: {
                    canvas.drawCircle(12f, 12f, 8.4f, strokePaint);
                    canvas.drawCircle(12f, 12f, 3.0f, strokePaint);
                    break;
                }
                case ICON_EXIT: {
                    canvas.drawLine(6.5f, 6.5f, 17.5f, 17.5f, strokePaint);
                    canvas.drawLine(17.5f, 6.5f, 6.5f, 17.5f, strokePaint);
                    break;
                }
                case ICON_CHECK: {
                    path.moveTo(4.8f, 12.5f);
                    path.lineTo(9.8f, 17.5f);
                    path.lineTo(19.4f, 7.0f);
                    canvas.drawPath(path, strokePaint);
                    break;
                }
                case ICON_JUMBOTRON: {
                    oval.set(2.8f, 4.2f, 21.2f, 16.8f);
                    canvas.drawRoundRect(oval, 2.4f, 2.4f, strokePaint);
                    canvas.drawLine(12f, 16.8f, 12f, 20.4f, strokePaint);
                    canvas.drawLine(8.2f, 20.4f, 15.8f, 20.4f, strokePaint);
                    break;
                }
                case ICON_STOPWATCH: {
                    canvas.drawCircle(12f, 13.2f, 7.2f, strokePaint);
                    canvas.drawLine(12f, 9.2f, 12f, 13.2f, strokePaint);
                    canvas.drawLine(12f, 13.2f, 15.0f, 15.0f, strokePaint);
                    canvas.drawLine(9.5f, 3.2f, 14.5f, 3.2f, strokePaint);
                    canvas.drawLine(12f, 3.2f, 12f, 6.0f, strokePaint);
                    break;
                }
                case ICON_HEADSET: {
                    oval.set(4.5f, 4.5f, 19.5f, 19.5f);
                    canvas.drawArc(oval, 180f, 180f, false, strokePaint);
                    oval.set(3.2f, 12.0f, 6.8f, 17.8f);
                    canvas.drawRoundRect(oval, 1.4f, 1.4f, strokePaint);
                    oval.set(17.2f, 12.0f, 20.8f, 17.8f);
                    canvas.drawRoundRect(oval, 1.4f, 1.4f, strokePaint);
                    canvas.drawLine(18.5f, 17.8f, 14.5f, 20.6f, strokePaint);
                    break;
                }
                case ICON_FORMATION: {
                    canvas.drawCircle(6.5f, 8.2f, 2.2f, strokePaint);
                    canvas.drawCircle(17.5f, 8.2f, 2.2f, strokePaint);
                    canvas.drawCircle(12f, 15.8f, 2.4f, strokePaint);
                    canvas.drawLine(3.5f, 12f, 20.5f, 12f, strokePaint);
                    break;
                }
                case ICON_VAULT: {
                    oval.set(3.5f, 4.5f, 20.5f, 19.5f);
                    canvas.drawRoundRect(oval, 2.6f, 2.6f, strokePaint);
                    canvas.drawCircle(12f, 12f, 3.4f, strokePaint);
                    canvas.drawLine(12f, 6.8f, 12f, 8.6f, strokePaint);
                    canvas.drawLine(12f, 15.4f, 12f, 17.2f, strokePaint);
                    break;
                }
                case ICON_RADAR: {
                    oval.set(3.5f, 4.5f, 20.5f, 19.5f);
                    canvas.drawRoundRect(oval, 2.0f, 2.0f, strokePaint);
                    canvas.drawLine(9.2f, 4.5f, 9.2f, 19.5f, strokePaint);
                    canvas.drawLine(14.8f, 4.5f, 14.8f, 19.5f, strokePaint);
                    canvas.drawLine(3.5f, 9.5f, 20.5f, 9.5f, strokePaint);
                    canvas.drawLine(3.5f, 14.5f, 20.5f, 14.5f, strokePaint);
                    break;
                }
                case ICON_CALENDAR: {
                    oval.set(3.5f, 5.2f, 20.5f, 20.2f);
                    canvas.drawRoundRect(oval, 2.2f, 2.2f, strokePaint);
                    canvas.drawLine(8.0f, 3.0f, 8.0f, 6.8f, strokePaint);
                    canvas.drawLine(16.0f, 3.0f, 16.0f, 6.8f, strokePaint);
                    canvas.drawLine(3.5f, 9.8f, 20.5f, 9.8f, strokePaint);
                    break;
                }
                case ICON_CARD: {
                    oval.set(5.2f, 3.0f, 18.8f, 21.0f);
                    canvas.drawRoundRect(oval, 2.4f, 2.4f, strokePaint);
                    canvas.drawCircle(12f, 11.2f, 2.6f, strokePaint);
                    canvas.drawLine(8.5f, 16.8f, 15.5f, 16.8f, strokePaint);
                    break;
                }
                case ICON_QR: {
                    oval.set(3.5f, 3.5f, 10.0f, 10.0f);
                    canvas.drawRoundRect(oval, 1.2f, 1.2f, strokePaint);
                    oval.set(14.0f, 3.5f, 20.5f, 10.0f);
                    canvas.drawRoundRect(oval, 1.2f, 1.2f, strokePaint);
                    oval.set(3.5f, 14.0f, 10.0f, 20.5f);
                    canvas.drawRoundRect(oval, 1.2f, 1.2f, strokePaint);
                    oval.set(14.0f, 14.0f, 20.5f, 20.5f);
                    canvas.drawRoundRect(oval, 1.2f, 1.2f, strokePaint);
                    break;
                }
                case ICON_FILM: {
                    oval.set(6.0f, 3.0f, 18.0f, 21.0f);
                    canvas.drawRoundRect(oval, 2.4f, 2.4f, strokePaint);
                    path.moveTo(10.4f, 9.4f);
                    path.lineTo(15.0f, 12.0f);
                    path.lineTo(10.4f, 14.6f);
                    path.close();
                    canvas.drawPath(path, fillPaint);
                    break;
                }
                case ICON_BOLT:
                default: {
                    path.moveTo(13.2f, 3.2f);
                    path.lineTo(5.8f, 13.2f);
                    path.lineTo(11.6f, 13.2f);
                    path.lineTo(10.6f, 20.8f);
                    path.lineTo(18.2f, 10.8f);
                    path.lineTo(12.4f, 10.8f);
                    path.close();
                    canvas.drawPath(path, strokePaint);
                    break;
                }
                case ICON_LIVE_SIGNAL: {
                    canvas.drawCircle(12f, 12f, 2.2f, fillPaint);
                    oval.set(6.5f, 6.5f, 17.5f, 17.5f);
                    canvas.drawArc(oval, -45f, 90f, false, strokePaint);
                    canvas.drawArc(oval, 135f, 90f, false, strokePaint);
                    oval.set(3.0f, 3.0f, 21.0f, 21.0f);
                    canvas.drawArc(oval, -45f, 90f, false, strokePaint);
                    canvas.drawArc(oval, 135f, 90f, false, strokePaint);
                    break;
                }
            }
            canvas.restoreToCount(save);
        }

        @Override
        public void setAlpha(int alpha) {
            strokePaint.setAlpha(alpha);
            fillPaint.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
            strokePaint.setColorFilter(colorFilter);
            fillPaint.setColorFilter(colorFilter);
        }

        @Override
        @SuppressWarnings("deprecation")
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    /**
     * Broadcast Team Shield Crest View:
     * Renders a beveled metallic/glass athletic varsity crest in the team's dynamic color
     * with a crisp condensed monogram ("FT", "TIG", "EAG"), OR automatically downloads and caches
     * official transparent NFL / NCAA D1-D3 team logos when logoUrl is present!
     */
    public static final class TeamCrestView extends View {
        private String teamName = "Tigers";
        private String monogram = "TIG";
        private int teamColor = 0xFFC44D21;
        private String logoUrl = "";
        private boolean highlighted = false;

        private final Path shieldPath = new Path();
        private final Path sashPath = new Path();
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint sashPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint innerRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint logoPlatePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF dstRect = new RectF();

        private int lastW = 0;
        private int lastH = 0;

        public TeamCrestView(Context context) {
            super(context);
            rimPaint.setStyle(Paint.Style.STROKE);
            innerRimPaint.setStyle(Paint.Style.STROKE);
            textPaint.setTypeface(CONDENSED_BOLD);
            textPaint.setTextAlign(Paint.Align.CENTER);
        }

        public void bindTeam(String name, int color, String url, boolean isHighlighted) {
            String safeName = name == null ? "Team" : name;
            String safeUrl = url == null ? "" : url.trim();
            int opaque = 0xFF000000 | (color & 0x00FFFFFF);

            boolean changed = !safeName.equals(this.teamName)
                    || this.teamColor != opaque
                    || !safeUrl.equals(this.logoUrl)
                    || this.highlighted != isHighlighted;

            this.teamName = safeName;
            this.monogram = computeMonogram(safeName);
            this.teamColor = opaque;
            this.logoUrl = safeUrl;
            this.highlighted = isHighlighted;

            if (!safeUrl.isEmpty() && LOGO_CACHE.get(safeUrl) == null) {
                requestLogoAsync(safeUrl, this);
            }
            if (changed) {
                rebuildGeometry(getWidth(), getHeight());
                invalidate();
            }
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            rebuildGeometry(w, h);
        }

        private void rebuildGeometry(int w, int h) {
            if (w <= 0 || h <= 0) return;
            lastW = w;
            lastH = h;

            float pad = Math.max(1.5f, Math.min(w, h) * 0.06f);
            float l = pad;
            float t = pad;
            float r = w - pad;
            float b = h - pad;
            float cx = w * 0.5f;

            shieldPath.reset();
            shieldPath.moveTo(cx, t);
            shieldPath.lineTo(r, t + (b - t) * 0.14f);
            shieldPath.lineTo(r - (r - l) * 0.05f, t + (b - t) * 0.58f);
            shieldPath.quadTo(r - (r - l) * 0.14f, t + (b - t) * 0.84f, cx, b);
            shieldPath.quadTo(l + (r - l) * 0.14f, t + (b - t) * 0.84f, l + (r - l) * 0.05f, t + (b - t) * 0.58f);
            shieldPath.lineTo(l, t + (b - t) * 0.14f);
            shieldPath.close();

            sashPath.reset();
            sashPath.moveTo(l, t + (b - t) * 0.55f);
            sashPath.lineTo(r, t + (b - t) * 0.18f);
            sashPath.lineTo(r, t + (b - t) * 0.40f);
            sashPath.lineTo(l, t + (b - t) * 0.77f);
            sashPath.close();

            int topLight = UiTheme.blendColors(teamColor, 0xFFFFFFFF, 0.24f);
            int bottomDark = UiTheme.blendColors(teamColor, 0xFF070B10, 0.42f);
            fillPaint.setShader(new LinearGradient(
                    0f, t, 0f, b,
                    new int[] {topLight, teamColor, bottomDark},
                    new float[] {0f, 0.48f, 1f},
                    Shader.TileMode.CLAMP));

            sashPaint.setColor(0x24FFFFFF);

            rimPaint.setStrokeWidth(Math.max(1.4f, Math.min(w, h) * 0.048f));
            rimPaint.setColor(highlighted ? 0xFFFCC934 : 0xB8FFFFFF);

            innerRimPaint.setStrokeWidth(Math.max(1f, Math.min(w, h) * 0.025f));
            innerRimPaint.setColor(0x38000000);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            if (lastW <= 0 || lastH <= 0) {
                rebuildGeometry(getWidth(), getHeight());
                if (lastW <= 0 || lastH <= 0) return;
            }
            canvas.drawPath(shieldPath, fillPaint);

            int save = canvas.save();
            canvas.clipPath(shieldPath);
            canvas.drawPath(sashPath, sashPaint);

            Bitmap logoBmp = logoUrl.isEmpty() ? null : LOGO_CACHE.get(logoUrl);
            if (logoBmp != null && !logoBmp.isRecycled()) {
                float cx = lastW * 0.5f;
                float cy = lastH * 0.49f;
                float radius = Math.min(lastW, lastH) * 0.34f;
                logoPlatePaint.setColor(0x36FFFFFF);
                canvas.drawCircle(cx, cy, radius * 1.02f, logoPlatePaint);

                float box = radius * 1.72f;
                float scale = Math.min(box / logoBmp.getWidth(), box / logoBmp.getHeight());
                float dw = logoBmp.getWidth() * scale;
                float dh = logoBmp.getHeight() * scale;
                dstRect.set(cx - dw * 0.5f, cy - dh * 0.5f, cx + dw * 0.5f, cy + dh * 0.5f);
                canvas.drawBitmap(logoBmp, null, dstRect, bitmapPaint);
            } else {
                float baseSize = Math.min(lastW, lastH) * (monogram.length() >= 3 ? 0.33f : 0.39f);
                textPaint.setTextSize(baseSize);
                boolean darkText = UiTheme.relativeLuminance(teamColor) > 0.58;
                textPaint.setColor(darkText ? 0xFF0E151B : 0xFFFFFFFF);
                textPaint.setShadowLayer(
                        Math.max(1f, baseSize * 0.14f),
                        0f,
                        Math.max(1f, baseSize * 0.08f),
                        darkText ? 0x26FFFFFF : 0x77000000);
                Paint.FontMetrics fm = textPaint.getFontMetrics();
                float textY = (lastH * 0.49f) - (fm.ascent + fm.descent) * 0.5f;
                canvas.drawText(monogram, lastW * 0.5f, textY, textPaint);
            }
            canvas.restoreToCount(save);

            canvas.drawPath(shieldPath, innerRimPaint);
            canvas.drawPath(shieldPath, rimPaint);
        }
    }

    private static void requestLogoAsync(final String urlStr, final View targetView) {
        if (urlStr == null || !urlStr.startsWith("https://")) return;
        if (!IN_FLIGHT_URLS.add(urlStr)) return;
        LOGO_POOL.execute(new Runnable() {
            @Override
            public void run() {
                HttpURLConnection conn = null;
                try {
                    URL url = new URL(urlStr);
                    conn = (HttpURLConnection) url.openConnection();
                    conn.setConnectTimeout(6500);
                    conn.setReadTimeout(6500);
                    conn.setRequestProperty("User-Agent", "SidelineFamilyPixel/3.8");
                    if (conn.getResponseCode() == 200) {
                        InputStream is = conn.getInputStream();
                        Bitmap raw = BitmapFactory.decodeStream(is);
                        is.close();
                        if (raw != null) {
                            int maxSide = 160;
                            final Bitmap scaled;
                            if (raw.getWidth() > maxSide || raw.getHeight() > maxSide) {
                                float ratio = Math.min(
                                        (float) maxSide / raw.getWidth(),
                                        (float) maxSide / raw.getHeight());
                                scaled = Bitmap.createScaledBitmap(
                                        raw,
                                        Math.max(1, Math.round(raw.getWidth() * ratio)),
                                        Math.max(1, Math.round(raw.getHeight() * ratio)),
                                        true);
                            } else {
                                scaled = raw;
                            }
                            LOGO_CACHE.put(urlStr, scaled);
                            MAIN_HANDLER.post(new Runnable() {
                                @Override
                                public void run() {
                                    if (targetView != null) targetView.invalidate();
                                }
                            });
                        }
                    }
                } catch (Exception ignored) {
                } finally {
                    IN_FLIGHT_URLS.remove(urlStr);
                    if (conn != null) conn.disconnect();
                }
            }
        });
    }

    /**
     * Kinetic ESPN/FOX-style "TOUCHDOWN!" diagonal team-color broadcast slash banner.
     * Works on both the Pixel Phone (top broadcast overlay) and Pixel Watch 4 (compact circular banner).
     */
    public static void showTouchdownSlashBanner(
            final FrameLayout rootFrame,
            String teamName,
            int rawTeamColor,
            String logoUrl,
            boolean compactWatchMode) {
        if (rootFrame == null) return;
        final Context ctx = rootFrame.getContext();
        final int teamColor = 0xFF000000 | (rawTeamColor & 0x00FFFFFF);

        // Remove any existing TD slash banner before launching fresh takeover
        for (int i = rootFrame.getChildCount() - 1; i >= 0; i--) {
            View child = rootFrame.getChildAt(i);
            if ("td_slash_banner".equals(child.getTag())) {
                rootFrame.removeViewAt(i);
            }
        }

        final SlashBannerContainer banner = new SlashBannerContainer(ctx, teamColor, compactWatchMode);
        banner.setTag("td_slash_banner");
        banner.setOrientation(LinearLayout.HORIZONTAL);
        banner.setGravity(Gravity.CENTER_VERTICAL);
        int hPad = UiTheme.dp(ctx, compactWatchMode ? 12f : 18f);
        int vPad = UiTheme.dp(ctx, compactWatchMode ? 8f : 12f);
        banner.setPadding(hPad, vPad, hPad, vPad);
        banner.setElevation(UiTheme.dp(ctx, 20f));

        TeamCrestView crest = new TeamCrestView(ctx);
        crest.bindTeam(teamName, teamColor, logoUrl, true);
        int crestPx = UiTheme.dp(ctx, compactWatchMode ? 28f : 44f);
        LinearLayout.LayoutParams crestLp = new LinearLayout.LayoutParams(crestPx, crestPx);
        crestLp.rightMargin = UiTheme.dp(ctx, compactWatchMode ? 8f : 14f);
        banner.addView(crest, crestLp);

        LinearLayout textCol = new LinearLayout(ctx);
        textCol.setOrientation(LinearLayout.VERTICAL);

        TextView headline = new TextView(ctx);
        headline.setText("TOUCHDOWN!");
        headline.setTextSize(compactWatchMode ? 16f : 26f);
        headline.setTextColor(0xFFFFFFFF);
        applyTabularDisplay(headline, 0.04f);
        headline.setShadowLayer(UiTheme.dp(ctx, 3f), 0f, UiTheme.dp(ctx, 1.5f), 0x88000000);
        textCol.addView(headline);

        TextView sub = new TextView(ctx);
        String cleanTeam = (teamName == null || teamName.trim().isEmpty())
                ? "SIDELINE FAMILY"
                : teamName.trim().toUpperCase(Locale.US);
        sub.setText(cleanTeam + "  •  +6 PTS");
        sub.setTextSize(compactWatchMode ? 9.5f : 12f);
        sub.setTextColor(0xFFFCC934);
        applyMicroLabel(sub);
        textCol.addView(sub);

        banner.addView(textCol);

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                compactWatchMode
                        ? FrameLayout.LayoutParams.WRAP_CONTENT
                        : FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT);
        lp.gravity = compactWatchMode
                ? Gravity.CENTER
                : (Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        if (!compactWatchMode) {
            lp.leftMargin = UiTheme.dp(ctx, 14f);
            lp.rightMargin = UiTheme.dp(ctx, 14f);
            lp.topMargin = UiTheme.dp(ctx, 74f);
        }
        rootFrame.addView(banner, lp);

        banner.setAlpha(0f);
        banner.setScaleX(0.84f);
        banner.setScaleY(0.84f);
        banner.setTranslationX(-UiTheme.dp(ctx, compactWatchMode ? 24f : 48f));
        banner.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .translationX(0f)
                .setDuration(280L)
                .setInterpolator(new OvershootInterpolator(2.1f))
                .start();

        banner.postDelayed(new Runnable() {
            @Override
            public void run() {
                banner.animate()
                        .alpha(0f)
                        .translationX(UiTheme.dp(ctx, 42f))
                        .scaleX(0.92f)
                        .scaleY(0.92f)
                        .setDuration(240L)
                        .withEndAction(new Runnable() {
                            @Override
                            public void run() {
                                if (banner.getParent() == rootFrame) {
                                    rootFrame.removeView(banner);
                                }
                            }
                        })
                        .start();
            }
        }, 1480L);
    }

    private static final class SlashBannerContainer extends LinearLayout {
        private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint slashPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path clipPath = new Path();
        private final Path slashPath = new Path();
        private final RectF bounds = new RectF();
        private final int teamColor;
        private final float radiusPx;

        SlashBannerContainer(Context ctx, int teamColor, boolean compact) {
            super(ctx);
            setWillNotDraw(false);
            this.teamColor = teamColor;
            this.radiusPx = UiTheme.dp(ctx, compact ? 20f : 22f);
            rimPaint.setStyle(Paint.Style.STROKE);
            rimPaint.setStrokeWidth(UiTheme.dp(ctx, 1.8f));
            rimPaint.setColor(0xFFFCC934);
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            if (w <= 0 || h <= 0) return;
            int darkStart = UiTheme.blendColors(teamColor, 0xFF0A0F16, 0.45f);
            int brightMid = UiTheme.blendColors(teamColor, 0xFFFFFFFF, 0.14f);
            int darkEnd = 0xF2101720;
            bgPaint.setShader(new LinearGradient(
                    0f, 0f, w, h,
                    new int[] {darkStart, brightMid, darkEnd},
                    new float[] {0f, 0.55f, 1f},
                    Shader.TileMode.CLAMP));
            slashPaint.setColor(0x30FCC934);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;
            bounds.set(1f, 1f, w - 1f, h - 1f);
            canvas.drawRoundRect(bounds, radiusPx, radiusPx, bgPaint);

            clipPath.reset();
            clipPath.addRoundRect(bounds, radiusPx, radiusPx, Path.Direction.CW);
            int save = canvas.save();
            canvas.clipPath(clipPath);

            // Diagonal ESPN/FOX varsity speed slashes on the right third
            float s1 = w * 0.68f;
            slashPath.reset();
            slashPath.moveTo(s1, 0f);
            slashPath.lineTo(s1 + h * 0.42f, 0f);
            slashPath.lineTo(s1 + h * 0.10f, h);
            slashPath.lineTo(s1 - h * 0.32f, h);
            slashPath.close();
            canvas.drawPath(slashPath, slashPaint);

            float s2 = w * 0.84f;
            slashPath.reset();
            slashPath.moveTo(s2, 0f);
            slashPath.lineTo(s2 + h * 0.24f, 0f);
            slashPath.lineTo(s2 - h * 0.08f, h);
            slashPath.lineTo(s2 - h * 0.32f, h);
            slashPath.close();
            canvas.drawPath(slashPath, slashPaint);
            canvas.restoreToCount(save);

            canvas.drawRoundRect(bounds, radiusPx, radiusPx, rimPaint);
            super.onDraw(canvas);
        }
    }

    // =========================================================================
    // v4.1.0 PHOTOGRAPHIC PRO-BROADCAST HERO & SCOREBUG BACKDROP ENGINE
    // =========================================================================
    private static final LruCache<Integer, Bitmap> PHOTO_RES_CACHE = new LruCache<>(8);

    private static Bitmap getCachedPhotoDrawableBitmap(Context ctx, int drawableResId) {
        if (ctx == null || drawableResId == 0) return null;
        Bitmap hit = PHOTO_RES_CACHE.get(Integer.valueOf(drawableResId));
        if (hit != null && !hit.isRecycled()) return hit;
        try {
            Bitmap decoded = BitmapFactory.decodeResource(ctx.getResources(), drawableResId);
            if (decoded != null) {
                PHOTO_RES_CACHE.put(Integer.valueOf(drawableResId), decoded);
                return decoded;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    public static Drawable createPhotographicCardDrawable(
            Context ctx,
            int drawableResId,
            int tintLeftColor,
            int tintRightColor,
            float radiusDp,
            int scrimAlpha) {
        final Bitmap photo = getCachedPhotoDrawableBitmap(ctx, drawableResId);
        final float radPx = UiTheme.dp(ctx, radiusDp);
        final int clamped = Math.max(30, Math.min(210, scrimAlpha));
        final int leftCol = (clamped << 24)
                | (UiTheme.blendColors(0xFF000000 | (tintLeftColor & 0x00FFFFFF), 0xFF060B11, 0.42f) & 0x00FFFFFF);
        final int midCol = (Math.max(22, clamped - 86) << 24) | 0x070C14;
        final int rightCol = (Math.max(28, clamped - 24) << 24)
                | (UiTheme.blendColors(0xFF000000 | (tintRightColor & 0x00FFFFFF), 0xFF060B11, 0.48f) & 0x00FFFFFF);
        final float rimStroke = Math.max(1f, UiTheme.dp(ctx, 1f));

        return new Drawable() {
            private final Paint bmpPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            private final Paint scrimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint vignettePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Path clip = new Path();
            private final Rect srcRect = new Rect();
            private final RectF dstRect = new RectF();

            {
                rimPaint.setStyle(Paint.Style.STROKE);
                rimPaint.setStrokeWidth(rimStroke);
                rimPaint.setColor(0x42FFFFFF);
            }

            @Override
            public void draw(Canvas canvas) {
                Rect b = getBounds();
                if (b.width() <= 2 || b.height() <= 2) return;
                dstRect.set(b.left, b.top, b.right, b.bottom);

                clip.reset();
                clip.addRoundRect(dstRect, radPx, radPx, Path.Direction.CW);
                int save = canvas.save();
                canvas.clipPath(clip);

                if (photo != null && !photo.isRecycled()) {
                    int bw = photo.getWidth();
                    int bh = photo.getHeight();
                    float scale = Math.max(dstRect.width() / (float) bw, dstRect.height() / (float) bh);
                    int cropW = Math.min(bw, Math.max(1, Math.round(dstRect.width() / scale)));
                    int cropH = Math.min(bh, Math.max(1, Math.round(dstRect.height() / scale)));
                    int sx = (bw - cropW) / 2;
                    int sy = (bh - cropH) / 2;
                    srcRect.set(sx, sy, sx + cropW, sy + cropH);
                    canvas.drawBitmap(photo, srcRect, dstRect, bmpPaint);
                } else {
                    canvas.drawColor(0xFF0A121B);
                }

                scrimPaint.setShader(new LinearGradient(
                        dstRect.left, dstRect.top, dstRect.right, dstRect.bottom,
                        new int[] {leftCol, midCol, rightCol},
                        new float[] {0f, 0.52f, 1f},
                        Shader.TileMode.CLAMP));
                canvas.drawRect(dstRect, scrimPaint);

                vignettePaint.setShader(new LinearGradient(
                        0f, dstRect.top, 0f, dstRect.bottom,
                        new int[] {0x1E05090E, 0x0C05090E, 0xCC04080E},
                        new float[] {0f, 0.48f, 1f},
                        Shader.TileMode.CLAMP));
                canvas.drawRect(dstRect, vignettePaint);

                canvas.restoreToCount(save);

                RectF rimRect = new RectF(
                        dstRect.left + rimStroke * 0.5f,
                        dstRect.top + rimStroke * 0.5f,
                        dstRect.right - rimStroke * 0.5f,
                        dstRect.bottom - rimStroke * 0.5f);
                canvas.drawRoundRect(rimRect, radPx, radPx, rimPaint);
            }

            @Override
            public void setAlpha(int alpha) {
                bmpPaint.setAlpha(alpha);
            }

            @Override
            public void setColorFilter(ColorFilter colorFilter) {
                bmpPaint.setColorFilter(colorFilter);
            }

            @Override
            @SuppressWarnings("deprecation")
            public int getOpacity() {
                return PixelFormat.TRANSLUCENT;
            }
        };
    }

    public static LinearLayout buildPhotographicHeroCard(
            Context ctx,
            int drawableResId,
            int accentColor,
            String kicker,
            String headline,
            View actionStrip) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.BOTTOM);
        card.setMinimumHeight(UiTheme.dp(ctx, 156f));
        int hPad = UiTheme.dp(ctx, 18f);
        int vPad = UiTheme.dp(ctx, 16f);
        card.setPadding(hPad, UiTheme.dp(ctx, 26f), hPad, vPad);
        card.setBackground(createPhotographicCardDrawable(
                ctx, drawableResId, accentColor, 0xFF09131F, 28f, 134));

        if (kicker != null && !kicker.isEmpty()) {
            TextView tvKick = new TextView(ctx);
            tvKick.setText(kicker.toUpperCase(Locale.US));
            tvKick.setTextSize(10.5f);
            tvKick.setTextColor(0xFFFCC934);
            applyMicroLabel(tvKick);
            card.addView(tvKick);
        }

        TextView tvHead = new TextView(ctx);
        tvHead.setText(headline == null ? "" : headline.toUpperCase(Locale.US));
        tvHead.setTextSize(25f);
        tvHead.setTextColor(Color.WHITE);
        applyTabularDisplay(tvHead, 0.02f);
        tvHead.setShadowLayer(UiTheme.dp(ctx, 4f), 0f, UiTheme.dp(ctx, 2f), 0xAA000000);
        card.addView(tvHead);

        if (actionStrip != null) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = UiTheme.dp(ctx, 10f);
            card.addView(actionStrip, lp);
        }
        return card;
    }

    /**
     * Circular Athlete Headshot Portrait View (NFL/NCAA ESPN CDN Headshot OR Local Youth Portrait Bitmap)
     * with metallic team-color specular ring and condensed jersey/initials fallback.
     */
    public static final class HeadshotAvatarView extends View {
        private String label = "AT";
        private String imageUrl = "";
        private Bitmap localPhoto = null;
        private int ringColor = 0xFFFCC934;

        private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bmpPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint txtPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path clipCircle = new Path();
        private final Rect srcRect = new Rect();
        private final RectF dstRect = new RectF();

        public HeadshotAvatarView(Context context) {
            super(context);
            ringPaint.setStyle(Paint.Style.STROKE);
            txtPaint.setTypeface(CONDENSED_BOLD);
            txtPaint.setTextAlign(Paint.Align.CENTER);
        }

        public void bindAvatar(
                String playerName,
                String jerseyBadge,
                String headshotUrl,
                Bitmap customLocalBitmap,
                int accentColor) {
            this.ringColor = 0xFF000000 | (accentColor & 0x00FFFFFF);
            this.localPhoto = customLocalBitmap;
            this.imageUrl = headshotUrl == null ? "" : headshotUrl.trim();
            if (jerseyBadge != null && !jerseyBadge.trim().isEmpty()) {
                String j = jerseyBadge.trim();
                this.label = j.startsWith("#") ? j : ("#" + j);
            } else {
                this.label = computeMonogram(playerName);
            }
            if (this.localPhoto == null && !this.imageUrl.isEmpty()
                    && LOGO_CACHE.get(this.imageUrl) == null) {
                requestLogoAsync(this.imageUrl, this);
            }
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 2 || h <= 2) return;
            float cx = w * 0.5f;
            float cy = h * 0.5f;
            float stroke = Math.max(1.8f, Math.min(w, h) * 0.06f);
            float rad = Math.min(w, h) * 0.5f - stroke * 0.6f;

            bgPaint.setColor(0xFF0B131E);
            canvas.drawCircle(cx, cy, rad, bgPaint);

            Bitmap bmp = (localPhoto != null && !localPhoto.isRecycled())
                    ? localPhoto
                    : (imageUrl.isEmpty() ? null : LOGO_CACHE.get(imageUrl));

            if (bmp != null && !bmp.isRecycled()) {
                clipCircle.reset();
                clipCircle.addCircle(cx, cy, rad, Path.Direction.CW);
                int save = canvas.save();
                canvas.clipPath(clipCircle);

                int bw = bmp.getWidth();
                int bh = bmp.getHeight();
                dstRect.set(cx - rad, cy - rad, cx + rad, cy + rad);
                float scale = Math.max(dstRect.width() / (float) bw, dstRect.height() / (float) bh);
                int cropW = Math.min(bw, Math.max(1, Math.round(dstRect.width() / scale)));
                int cropH = Math.min(bh, Math.max(1, Math.round(dstRect.height() / scale)));
                int sx = (bw - cropW) / 2;
                int sy = Math.max(0, (bh - cropH) / 4);
                srcRect.set(sx, sy, sx + cropW, Math.min(bh, sy + cropH));
                canvas.drawBitmap(bmp, srcRect, dstRect, bmpPaint);
                canvas.restoreToCount(save);
            } else {
                txtPaint.setColor(0xFFFCC934);
                txtPaint.setTextSize(rad * (label.length() >= 3 ? 0.64f : 0.78f));
                Paint.FontMetrics fm = txtPaint.getFontMetrics();
                canvas.drawText(label, cx, cy - (fm.ascent + fm.descent) * 0.5f, txtPaint);
            }

            ringPaint.setStrokeWidth(stroke);
            ringPaint.setColor(ringColor);
            canvas.drawCircle(cx, cy, rad, ringPaint);
        }
    }

    public static void requestRemoteBannerAsync(final String urlStr, final View targetView) {
        if (urlStr == null || !urlStr.startsWith("https://")) return;
        if (!IN_FLIGHT_URLS.add(urlStr)) return;
        LOGO_POOL.execute(new Runnable() {
            @Override
            public void run() {
                HttpURLConnection conn = null;
                try {
                    URL url = new URL(urlStr);
                    conn = (HttpURLConnection) url.openConnection();
                    conn.setConnectTimeout(7000);
                    conn.setReadTimeout(7000);
                    conn.setRequestProperty("User-Agent", "SidelineFamilyPixel/4.3");
                    if (conn.getResponseCode() == 200) {
                        InputStream is = conn.getInputStream();
                        Bitmap raw = BitmapFactory.decodeStream(is);
                        is.close();
                        if (raw != null) {
                            int maxSide = 440;
                            final Bitmap scaled;
                            if (raw.getWidth() > maxSide || raw.getHeight() > maxSide) {
                                float ratio = Math.min(
                                        (float) maxSide / raw.getWidth(),
                                        (float) maxSide / raw.getHeight());
                                scaled = Bitmap.createScaledBitmap(
                                        raw,
                                        Math.max(1, Math.round(raw.getWidth() * ratio)),
                                        Math.max(1, Math.round(raw.getHeight() * ratio)),
                                        true);
                            } else {
                                scaled = raw;
                            }
                            LOGO_CACHE.put(urlStr, scaled);
                            MAIN_HANDLER.post(new Runnable() {
                                @Override
                                public void run() {
                                    if (targetView != null) targetView.invalidate();
                                }
                            });
                        }
                    }
                } catch (Exception ignored) {
                } finally {
                    IN_FLIGHT_URLS.remove(urlStr);
                    if (conn != null) conn.disconnect();
                }
            }
        });
    }

    public static Drawable createRemotePhotoCardDrawable(
            final Context ctx,
            final String remoteUrl,
            final int fallbackResId,
            final float radiusDp,
            final View hostView) {
        final String cleanUrl = remoteUrl == null ? "" : remoteUrl.trim();
        if (!cleanUrl.isEmpty() && LOGO_CACHE.get(cleanUrl) == null) {
            requestRemoteBannerAsync(cleanUrl, hostView);
        }
        final Drawable fallbackDrawable = createPhotographicCardDrawable(
                ctx, fallbackResId, 0xFF102030, 0xFF05090F, radiusDp, 138);
        final float radPx = UiTheme.dp(ctx, radiusDp);
        final float rimStroke = Math.max(1f, UiTheme.dp(ctx, 1f));

        return new Drawable() {
            private final Paint bmpPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            private final Paint vignettePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Path clip = new Path();
            private final Rect srcRect = new Rect();
            private final RectF dstRect = new RectF();

            {
                rimPaint.setStyle(Paint.Style.STROKE);
                rimPaint.setStrokeWidth(rimStroke);
                rimPaint.setColor(0x38FFFFFF);
            }

            @Override
            public void draw(Canvas canvas) {
                Rect b = getBounds();
                if (b.width() <= 2 || b.height() <= 2) return;
                Bitmap remoteBmp = cleanUrl.isEmpty() ? null : LOGO_CACHE.get(cleanUrl);
                if (remoteBmp == null || remoteBmp.isRecycled()) {
                    fallbackDrawable.setBounds(b);
                    fallbackDrawable.draw(canvas);
                    return;
                }
                dstRect.set(b.left, b.top, b.right, b.bottom);
                clip.reset();
                clip.addRoundRect(dstRect, radPx, radPx, Path.Direction.CW);
                int save = canvas.save();
                canvas.clipPath(clip);

                int bw = remoteBmp.getWidth();
                int bh = remoteBmp.getHeight();
                float scale = Math.max(dstRect.width() / (float) bw, dstRect.height() / (float) bh);
                int cropW = Math.min(bw, Math.max(1, Math.round(dstRect.width() / scale)));
                int cropH = Math.min(bh, Math.max(1, Math.round(dstRect.height() / scale)));
                int sx = (bw - cropW) / 2;
                int sy = Math.max(0, (bh - cropH) / 3);
                srcRect.set(sx, sy, sx + cropW, Math.min(bh, sy + cropH));
                canvas.drawBitmap(remoteBmp, srcRect, dstRect, bmpPaint);

                vignettePaint.setShader(new LinearGradient(
                        0f, dstRect.top, 0f, dstRect.bottom,
                        new int[] {0x2205090E, 0x6605090E, 0xEB04080E},
                        new float[] {0f, 0.48f, 1f},
                        Shader.TileMode.CLAMP));
                canvas.drawRect(dstRect, vignettePaint);
                canvas.restoreToCount(save);

                RectF rimRect = new RectF(
                        dstRect.left + rimStroke * 0.5f,
                        dstRect.top + rimStroke * 0.5f,
                        dstRect.right - rimStroke * 0.5f,
                        dstRect.bottom - rimStroke * 0.5f);
                canvas.drawRoundRect(rimRect, radPx, radPx, rimPaint);
            }

            @Override
            public void setAlpha(int alpha) {
                bmpPaint.setAlpha(alpha);
            }

            @Override
            public void setColorFilter(ColorFilter colorFilter) {
                bmpPaint.setColorFilter(colorFilter);
            }

            @Override
            @SuppressWarnings("deprecation")
            public int getOpacity() {
                return PixelFormat.TRANSLUCENT;
            }
        };
    }

    /**
     * Enables real-time Android 18 Beta GPU Gaussian background & behind-window frosted glass blur
     * on Google Pixel 10 Pro XL (SDK 31–36), with graceful dim-scrim fallback when window blur is disabled.
     */
    public static void applyAndroid18WindowBlur(android.view.Window w, boolean isNight) {
        if (w == null) return;
        try {
            w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
            w.setDimAmount(isNight ? 0.50f : 0.30f);
            w.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            if (android.os.Build.VERSION.SDK_INT >= 31) {
                w.addFlags(android.view.WindowManager.LayoutParams.FLAG_BLUR_BEHIND);
                android.view.WindowManager.LayoutParams lp = w.getAttributes();
                lp.setBlurBehindRadius(36);
                w.setAttributes(lp);
                w.setBackgroundBlurRadius(56);
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * Builds an authentic Android 18 Beta • Google Pixel 10 Pro XL floating concentric bottom sheet
     * (36dp Super Actua bezel-matched squircle corners, 8dp floating edge inset, GPU frosted window blur,
     * 46×5dp luminous drag handle, Material 3 Expressive tonal kicker pill & 120Hz spring Done button).
     */
    public static android.app.Dialog createPixel10Android18Sheet(
            final android.app.Activity activity,
            UiTheme activeTheme,
            String kicker,
            String title,
            LinearLayout bodyHost) {
        final UiTheme th = activeTheme != null ? activeTheme : new UiTheme(true);
        final android.app.Dialog dlg = new android.app.Dialog(activity);
        dlg.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);

        LinearLayout wrapper = new LinearLayout(activity);
        wrapper.setOrientation(LinearLayout.VERTICAL);
        wrapper.setPadding(
                UiTheme.dp(activity, 18),
                UiTheme.dp(activity, 10),
                UiTheme.dp(activity, 18),
                UiTheme.dp(activity, 20));
        wrapper.setBackground(
                UiTheme.roundedShape(
                        activity, th.glassSheetBg, 36f, th.glassRimStroke, 1.25f));
        if (android.os.Build.VERSION.SDK_INT >= 21) {
            wrapper.setElevation(UiTheme.dp(activity, 18));
        }

        // Android 18 Beta Expressive Drag Handle Pill (46dp x 5dp)
        View handle = new View(activity);
        handle.setBackground(
                UiTheme.roundedShape(activity, th.textSecondary, 999f, Color.TRANSPARENT, 0f));
        handle.setAlpha(0.48f);
        LinearLayout.LayoutParams hlp =
                new LinearLayout.LayoutParams(
                        UiTheme.dp(activity, 46), UiTheme.dp(activity, 5));
        hlp.gravity = Gravity.CENTER_HORIZONTAL;
        hlp.bottomMargin = UiTheme.dp(activity, 12);
        wrapper.addView(handle, hlp);

        // Material 3 Expressive Sheet Header (Tonal Kicker Capsule + Title + Spring Done Pill)
        if ((kicker != null && !kicker.isEmpty()) || (title != null && !title.isEmpty())) {
            LinearLayout hdr = new LinearLayout(activity);
            hdr.setOrientation(LinearLayout.HORIZONTAL);
            hdr.setGravity(Gravity.CENTER_VERTICAL);

            LinearLayout titleCol = new LinearLayout(activity);
            titleCol.setOrientation(LinearLayout.VERTICAL);

            if (kicker != null && !kicker.isEmpty()) {
                TextView tvKicker = new TextView(activity);
                tvKicker.setText(kicker);
                tvKicker.setTextColor(th.onPrimaryContainer);
                tvKicker.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 9.8f);
                applyMicroLabel(tvKicker);
                tvKicker.setPadding(
                        UiTheme.dp(activity, 9),
                        UiTheme.dp(activity, 3),
                        UiTheme.dp(activity, 9),
                        UiTheme.dp(activity, 3));
                tvKicker.setBackground(
                        UiTheme.roundedShape(
                                activity, th.primaryContainer, 999f, th.glassRimStroke, 1f));
                LinearLayout.LayoutParams klp =
                        new LinearLayout.LayoutParams(
                                android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
                                android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
                klp.bottomMargin = UiTheme.dp(activity, 5);
                titleCol.addView(tvKicker, klp);
            }

            if (title != null && !title.isEmpty()) {
                TextView tvTitle = new TextView(activity);
                tvTitle.setText(title);
                tvTitle.setTextColor(th.textPrimary);
                tvTitle.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 17.5f);
                tvTitle.setTypeface(SANS_BOLD);
                tvTitle.setLetterSpacing(-0.015f);
                titleCol.addView(tvTitle);
            }

            hdr.addView(
                    titleCol,
                    new LinearLayout.LayoutParams(
                            0, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView btnDone = new TextView(activity);
            btnDone.setText("Done");
            btnDone.setTextColor(th.textPrimary);
            btnDone.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 12.5f);
            btnDone.setTypeface(SANS_BOLD);
            btnDone.setGravity(Gravity.CENTER);
            btnDone.setMinimumHeight(UiTheme.dp(activity, 38));
            btnDone.setPadding(
                    UiTheme.dp(activity, 15),
                    UiTheme.dp(activity, 8),
                    UiTheme.dp(activity, 15),
                    UiTheme.dp(activity, 8));
            btnDone.setBackground(
                    UiTheme.roundedShape(
                            activity, th.glassTileBg, 999f, th.glassRimStroke, 1f));
            btnDone.setOnClickListener(
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            dlg.dismiss();
                        }
                    });
            UiTheme.attachSpringPress(btnDone);
            LinearLayout.LayoutParams dlp =
                    new LinearLayout.LayoutParams(
                            android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
                            android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
            dlp.leftMargin = UiTheme.dp(activity, 10);
            hdr.addView(btnDone, dlp);

            wrapper.addView(hdr);

            View spacer = new View(activity);
            spacer.setLayoutParams(new LinearLayout.LayoutParams(1, UiTheme.dp(activity, 12)));
            wrapper.addView(spacer);
        }

        android.widget.ScrollView scroll = new android.widget.ScrollView(activity);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(
                bodyHost,
                new FrameLayout.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.WRAP_CONTENT));
        wrapper.addView(
                scroll,
                new LinearLayout.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.WRAP_CONTENT));

        FrameLayout marginHost = new FrameLayout(activity);
        marginHost.setPadding(
                UiTheme.dp(activity, 8),
                UiTheme.dp(activity, 28),
                UiTheme.dp(activity, 8),
                UiTheme.dp(activity, 10));
        marginHost.addView(wrapper);

        dlg.setContentView(marginHost);
        android.view.Window w = dlg.getWindow();
        if (w != null) {
            applyAndroid18WindowBlur(w, th.isNight);
            w.setLayout(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setGravity(Gravity.BOTTOM);
        }
        return dlg;
    }
}


