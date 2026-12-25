package com.sidelinefamily.football;

import android.Manifest;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.Dialog;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Sideline Family V7.0 Major Release (Wave 15) — Native Android 18 Suite for Google Pixel:
 * 1. Animated Playbook & Route-Tree Motion Designer ("Chalkboard-to-Motion" + Watch 4 Beam + PNG)
 * 2. Youth / BAYFL Pre-Game Weigh-In, Ball-Carrier Striper & Jersey Check-In Inspector + PNG
 * 3. Live Drive Ledger, Red-Zone Efficiency & Official NFL (0-158.3) / NCAA Passer Rating Engine
 * 4. Pixel Watch 4 "Silent Huddle Play-Caller" (/api/wrist-playcall 6-digit PIN beam)
 * 5. Live NFL Playoff Picture & NCAA Conference Standings Center (/api/live-standings)
 * 6. Hands-Free Winter-Glove Voice Scorekeeper (On-device SpeechRecognizer + Spot-Ball & VoicePlayParser)
 * 7. Team Helmet, Uniform & Loaner Gear Inventory Vault (NOCSAE Serial, Pad Size & Return CSV)
 * Strictly zero artificial/pre-populated numbers or automatic Google Calendar writes.
 */
public final class Wave15V7MajorSuite {

    public interface VoiceGloveCallbacks {
        void onExecuteVoiceTranscript(String transcript);

        void onSpotChains(int down, int yardsToGo, int ballOn);

        void onRequestAudioPermissionIfNeeded();
    }

    private static final String PREFS_NAME = "sideline_v7_major_suite_v1";
    private static final String KEY_PLAYBOOK = "animated_playbook_json";
    private static final String KEY_WEIGHIN = "pregame_weighin_json";
    private static final String KEY_DRIVE_QBR = "drive_qbr_ledger_json";
    private static final String KEY_WRIST_PIN = "wrist_playcall_pin6";
    private static final String KEY_WRIST_COACH = "wrist_playcall_coach";
    private static final String KEY_GEAR_VAULT = "equipment_gear_vault_json";

    private static final String CLOUD_ORIGIN = "https://sideline-family.cloud.run";
    private static final String API_WRIST_PLAYCALL = CLOUD_ORIGIN + "/api/wrist-playcall";
    private static final String API_LIVE_STANDINGS = CLOUD_ORIGIN + "/api/live-standings";

    private static final int GOLD = 0xFFFCC934;
    private static final int GOLD_DARK_FG = 0xFF10161E;
    private static final int EMERALD = 0xFF50E39A;
    private static final int CRIMSON = 0xFFFF5C6C;
    private static final int SKY = 0xFF38BDF8;
    private static final int DEEP_SURFACE = 0xFF070B10;
    private static final int CARD_SURFACE = 0xFF0F1722;

    private static final ExecutorService IO_POOL = Executors.newSingleThreadExecutor();
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    private Wave15V7MajorSuite() {}

    private static int dp(Context ctx, float val) {
        return Math.round(
                TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP, val, ctx.getResources().getDisplayMetrics()));
    }

    private static GradientDrawable roundedBg(int fill, int strokeColor, int strokePx, int radiusPx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fill);
        gd.setCornerRadius(radiusPx);
        if (strokePx > 0) gd.setStroke(strokePx, strokeColor);
        return gd;
    }

    private static TextView makePillBtn(
            Context ctx, String label, int bg, int fg, View.OnClickListener listener) {
        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextColor(fg);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(ctx, 13), dp(ctx, 9), dp(ctx, 13), dp(ctx, 9));
        tv.setBackground(roundedBg(bg, 0x33FFFFFF, dp(ctx, 1), dp(ctx, 18)));
        tv.setOnClickListener(listener);
        return tv;
    }

    private static EditText makeInput(Context ctx, String hint, String initial, int inputType) {
        EditText et = new EditText(ctx);
        et.setHint(hint);
        et.setHintTextColor(0x77CBD5E1);
        et.setText(initial == null ? "" : initial);
        et.setTextColor(Color.WHITE);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        et.setInputType(inputType);
        et.setPadding(dp(ctx, 12), dp(ctx, 10), dp(ctx, 12), dp(ctx, 10));
        et.setBackground(roundedBg(0xFF131D2B, 0x38FFFFFF, dp(ctx, 1), dp(ctx, 12)));
        return et;
    }

    private static LinearLayout makeCard(Context ctx) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(ctx, 14), dp(ctx, 12), dp(ctx, 14), dp(ctx, 12));
        card.setBackground(roundedBg(CARD_SURFACE, 0x26FFFFFF, dp(ctx, 1), dp(ctx, 16)));
        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(ctx, 10);
        card.setLayoutParams(lp);
        return card;
    }

    private static TextView makeText(Context ctx, String text, float sp, int color, boolean bold) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(color);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        if (bold) tv.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        return tv;
    }

    private static Dialog createV7BottomSheet(Activity activity, String title, String subtitle) {
        final Dialog dlg = new Dialog(activity);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout outer = new LinearLayout(activity);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setPadding(dp(activity, 18), dp(activity, 16), dp(activity, 18), dp(activity, 20));
        outer.setBackground(roundedBg(DEEP_SURFACE, 0x30FCC934, dp(activity, 1), dp(activity, 24)));

        LinearLayout hdr = new LinearLayout(activity);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout titleCol = new LinearLayout(activity);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        titleCol.setLayoutParams(
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        titleCol.addView(makeText(activity, title, 17.5f, Color.WHITE, true));
        if (subtitle != null && !subtitle.isEmpty()) {
            titleCol.addView(makeText(activity, subtitle, 12f, 0xFFB8C7D9, false));
        }
        hdr.addView(titleCol);
        hdr.addView(
                makePillBtn(
                        activity,
                        "Done",
                        0xFF1B2838,
                        Color.WHITE,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                dlg.dismiss();
                            }
                        }));
        outer.addView(hdr);

        View div = new View(activity);
        LinearLayout.LayoutParams dlp =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 1));
        dlp.topMargin = dp(activity, 10);
        dlp.bottomMargin = dp(activity, 10);
        div.setLayoutParams(dlp);
        div.setBackgroundColor(0x22FFFFFF);
        outer.addView(div);

        ScrollView scroll = new ScrollView(activity);
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setTag("v7_sheet_body");
        scroll.addView(body);
        outer.addView(
                scroll,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        dlg.setContentView(outer);
        if (dlg.getWindow() != null) {
            dlg.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dlg.getWindow()
                    .setLayout(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT);
            dlg.getWindow().setGravity(Gravity.BOTTOM);
        }
        return dlg;
    }

    private static LinearLayout getBody(Dialog dlg) {
        return (LinearLayout) dlg.getWindow().getDecorView().findViewWithTag("v7_sheet_body");
    }

    private static void saveAndSharePng(
            Activity activity, Bitmap bmp, String prefix, String shareTitle) {
        if (bmp == null) return;
        String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        ContentResolver resolver = activity.getContentResolver();
        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME, prefix + "_" + stamp + ".png");
        values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
        if (Build.VERSION.SDK_INT >= 29) {
            values.put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    Environment.DIRECTORY_PICTURES + "/SidelineFamily");
            values.put(MediaStore.Images.Media.IS_PENDING, 1);
        }
        try {
            Uri uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            if (uri == null) return;
            OutputStream out = resolver.openOutputStream(uri);
            if (out != null) {
                try {
                    bmp.compress(Bitmap.CompressFormat.PNG, 95, out);
                } finally {
                    out.close();
                }
            }
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues done = new ContentValues();
                done.put(MediaStore.Images.Media.IS_PENDING, 0);
                resolver.update(uri, done, null, null);
            }
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("image/png");
            share.putExtra(Intent.EXTRA_STREAM, uri);
            share.putExtra(Intent.EXTRA_TEXT, shareTitle);
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            activity.startActivity(Intent.createChooser(share, shareTitle));
        } catch (Exception e) {
            Toast.makeText(activity, "Saved PNG to Pictures/SidelineFamily", Toast.LENGTH_SHORT)
                    .show();
        }
    }

    private static String httpGetString(String urlStr) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setConnectTimeout(6500);
        conn.setReadTimeout(8000);
        conn.setRequestMethod("GET");
        conn.setRequestProperty("Accept", "application/json");
        conn.setRequestProperty("User-Agent", "SidelineFamilyPixel/7.0.0");
        int code = conn.getResponseCode();
        BufferedReader br =
                new BufferedReader(
                        new InputStreamReader(
                                code >= 200 && code < 300
                                        ? conn.getInputStream()
                                        : conn.getErrorStream(),
                                StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) sb.append(line);
        br.close();
        if (code < 200 || code >= 300) throw new Exception("HTTP " + code);
        return sb.toString();
    }

    // =========================================================================
    // 1. ANIMATED PLAYBOOK & ROUTE-TREE MOTION DESIGNER ("CHALKBOARD-TO-MOTION")
    // =========================================================================
    private static final class PlayToken {
        String label;
        float x;
        float y;
        String route;
        int color;

        PlayToken(String label, float x, float y, String route, int color) {
            this.label = label;
            this.x = x;
            this.y = y;
            this.route = route;
            this.color = color;
        }
    }

    private static List<PlayToken> createFormationTokens(String preset) {
        List<PlayToken> list = new ArrayList<>();
        if ("5v5".equals(preset)) {
            list.add(new PlayToken("X", 0.16f, 0.72f, "SLANT", SKY));
            list.add(new PlayToken("C", 0.50f, 0.72f, "DRAG", EMERALD));
            list.add(new PlayToken("Z", 0.84f, 0.72f, "POST", GOLD));
            list.add(new PlayToken("RB", 0.38f, 0.84f, "WHEEL", CRIMSON));
            list.add(new PlayToken("QB", 0.50f, 0.85f, "DROP", Color.WHITE));
        } else if ("7v7".equals(preset)) {
            list.add(new PlayToken("X", 0.14f, 0.72f, "POST", SKY));
            list.add(new PlayToken("C", 0.50f, 0.72f, "BLOCK", 0xFF94A3B8));
            list.add(new PlayToken("H", 0.66f, 0.75f, "DRAG", EMERALD));
            list.add(new PlayToken("Y", 0.76f, 0.72f, "CORNER", GOLD));
            list.add(new PlayToken("Z", 0.88f, 0.75f, "STREAK", SKY));
            list.add(new PlayToken("RB", 0.42f, 0.85f, "ORBIT", CRIMSON));
            list.add(new PlayToken("QB", 0.50f, 0.85f, "DROP", Color.WHITE));
        } else {
            list.add(new PlayToken("X", 0.12f, 0.72f, "POST", SKY));
            list.add(new PlayToken("H", 0.26f, 0.75f, "DRAG", EMERALD));
            list.add(new PlayToken("LT", 0.40f, 0.72f, "BLOCK", 0xFF94A3B8));
            list.add(new PlayToken("LG", 0.45f, 0.72f, "PULL", 0xFF94A3B8));
            list.add(new PlayToken("C", 0.50f, 0.72f, "BLOCK", 0xFF94A3B8));
            list.add(new PlayToken("RG", 0.55f, 0.72f, "BLOCK", 0xFF94A3B8));
            list.add(new PlayToken("RT", 0.60f, 0.72f, "BLOCK", 0xFF94A3B8));
            list.add(new PlayToken("Y", 0.74f, 0.75f, "CORNER", GOLD));
            list.add(new PlayToken("Z", 0.88f, 0.72f, "STREAK", SKY));
            list.add(new PlayToken("RB", 0.43f, 0.85f, "WHEEL", CRIMSON));
            list.add(new PlayToken("QB", 0.50f, 0.85f, "DROP", Color.WHITE));
        }
        return list;
    }

    private static float[][] computeWaypoints(PlayToken tok) {
        float flip = tok.x > 0.5f ? -1f : 1f;
        float dx1 = 0f;
        float dy1 = -0.25f;
        float dx2 = 0f;
        float dy2 = -0.55f;
        String r = tok.route;
        if ("SLANT".equals(r)) {
            dy1 = -0.13f;
            dx2 = 0.18f * flip;
            dy2 = -0.36f;
        } else if ("POST".equals(r)) {
            dy1 = -0.25f;
            dx2 = 0.18f * flip;
            dy2 = -0.55f;
        } else if ("CORNER".equals(r)) {
            dy1 = -0.25f;
            dx2 = -0.18f * flip;
            dy2 = -0.53f;
        } else if ("OUT".equals(r)) {
            dy1 = -0.22f;
            dx2 = -0.20f * flip;
            dy2 = -0.22f;
        } else if ("DRAG".equals(r)) {
            dy1 = -0.09f;
            dx2 = 0.30f * flip;
            dy2 = -0.11f;
        } else if ("WHEEL".equals(r)) {
            dx1 = -0.14f * flip;
            dy1 = -0.04f;
            dx2 = -0.18f * flip;
            dy2 = -0.52f;
        } else if ("ORBIT".equals(r)) {
            dx1 = 0.16f;
            dy1 = 0.07f;
            dx2 = 0.32f;
            dy2 = -0.09f;
        } else if ("PULL".equals(r)) {
            dx1 = 0.12f;
            dy1 = 0.04f;
            dx2 = 0.24f;
            dy2 = -0.14f;
        } else if ("BLOCK".equals(r)) {
            dy1 = -0.05f;
            dy2 = -0.08f;
        } else if ("DROP".equals(r)) {
            dy1 = 0.07f;
            dy2 = 0.10f;
        }
        return new float[][] {
            {tok.x, tok.y},
            {clampF(tok.x + dx1, 0.06f, 0.94f), clampF(tok.y + dy1, 0.10f, 0.94f)},
            {clampF(tok.x + dx2, 0.06f, 0.94f), clampF(tok.y + dy2, 0.10f, 0.94f)}
        };
    }

    private static float clampF(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static final class AnimatedPlaybookCanvasView extends View {
        List<PlayToken> tokens;
        int selectedIdx = 0;
        float progress = 0f;
        String headerLabel = "#218 • MESH POST WHEEL";
        Runnable onTokenSelected;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        AnimatedPlaybookCanvasView(Context ctx, List<PlayToken> tokens) {
            super(ctx);
            this.tokens = tokens;
        }

        @Override
        protected void onDraw(Canvas c) {
            super.onDraw(c);
            drawPlaybookOntoCanvas(
                    c, getWidth(), getHeight(), tokens, selectedIdx, progress, headerLabel, paint);
        }

        @Override
        public boolean onTouchEvent(MotionEvent ev) {
            if (ev.getAction() == MotionEvent.ACTION_DOWN && getWidth() > 0 && getHeight() > 0) {
                float nx = ev.getX() / getWidth();
                float ny = ev.getY() / getHeight();
                int best = -1;
                float bestDist = 0.10f;
                for (int i = 0; i < tokens.size(); i++) {
                    PlayToken t = tokens.get(i);
                    float d = (float) Math.hypot(t.x - nx, t.y - ny);
                    if (d < bestDist) {
                        bestDist = d;
                        best = i;
                    }
                }
                if (best >= 0) {
                    selectedIdx = best;
                    invalidate();
                    if (onTokenSelected != null) onTokenSelected.run();
                    return true;
                }
            }
            return super.onTouchEvent(ev);
        }
    }

    private static void drawPlaybookOntoCanvas(
            Canvas c,
            int w,
            int h,
            List<PlayToken> tokens,
            int selectedIdx,
            float prog,
            String header,
            Paint p) {
        if (w <= 4 || h <= 4) return;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF091E15);
        c.drawRoundRect(new RectF(0, 0, w, h), 26f, 26f, p);

        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2f);
        p.setColor(0x24FFFFFF);
        for (int y = h / 7; y < h; y += h / 6) {
            c.drawLine(0, y, w, y, p);
        }

        float losY = h * 0.72f;
        p.setColor(SKY);
        p.setStrokeWidth(3.5f);
        p.setPathEffect(new DashPathEffect(new float[] {14f, 10f}, 0f));
        c.drawLine(0, losY, w, losY, p);
        p.setPathEffect(null);

        for (int i = 0; i < tokens.size(); i++) {
            PlayToken tok = tokens.get(i);
            float[][] pts = computeWaypoints(tok);
            Path path = new Path();
            path.moveTo(pts[0][0] * w, pts[0][1] * h);
            path.lineTo(pts[1][0] * w, pts[1][1] * h);
            path.lineTo(pts[2][0] * w, pts[2][1] * h);

            p.setStyle(Paint.Style.STROKE);
            p.setColor(tok.color);
            p.setStrokeWidth(i == selectedIdx ? 6f : 4f);
            c.drawPath(path, p);

            // Animated token position along 2 segments
            float t = clampF(prog, 0f, 1f) * 2f;
            int seg = t >= 1f ? 1 : 0;
            float lt = t >= 1f ? (t - 1f) : t;
            float cx = (pts[seg][0] + (pts[seg + 1][0] - pts[seg][0]) * lt) * w;
            float cy = (pts[seg][1] + (pts[seg + 1][1] - pts[seg][1]) * lt) * h;

            float rad = i == selectedIdx ? 26f : 22f;
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF0B131E);
            c.drawCircle(cx, cy, rad, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(i == selectedIdx ? 5f : 3.5f);
            p.setColor(i == selectedIdx ? GOLD : tok.color);
            c.drawCircle(cx, cy, rad, p);

            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.WHITE);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
            p.setTextSize(19f);
            c.drawText(tok.label, cx, cy + 6f, p);
        }

        p.setTextAlign(Paint.Align.LEFT);
        p.setColor(0xD8070B10);
        c.drawRoundRect(new RectF(18, 14, Math.min(w - 18, 520), 62), 12f, 12f, p);
        p.setColor(GOLD);
        p.setTextSize(23f);
        c.drawText(header, 32, 46, p);
    }

    public static void showAnimatedPlaybookSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final Dialog dlg =
                createV7BottomSheet(
                        activity,
                        "ANIMATED PLAYBOOK & ROUTE-TREE STUDIO",
                        "Chalkboard-to-Motion turf simulator, Watch 4 beam & Wristband Play Card PNG");
        final LinearLayout body = getBody(dlg);

        final String[] preset = {
            game.levelId != null && game.levelId.contains("flag") ? "5v5" : "11v11"
        };
        final List<PlayToken> tokens = createFormationTokens(preset[0]);
        final AnimatedPlaybookCanvasView canvasView =
                new AnimatedPlaybookCanvasView(activity, tokens);
        LinearLayout.LayoutParams cvLp =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 235));
        cvLp.bottomMargin = dp(activity, 10);
        canvasView.setLayoutParams(cvLp);

        final EditText etCode = makeInput(activity, "Code #", "218", InputType.TYPE_CLASS_NUMBER);
        final EditText etName =
                makeInput(
                        activity,
                        "Play Concept Name",
                        "Mesh Post Wheel",
                        InputType.TYPE_CLASS_TEXT);

        // Top controls: Formation + Animate Snap + Beam Watch 4
        HorizontalScrollView topScroll = new HorizontalScrollView(activity);
        LinearLayout topRow = new LinearLayout(activity);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setPadding(0, 0, 0, dp(activity, 8));

        final TextView tvSelectedTok =
                makeText(activity, "Selected Player: X (Tap token or pill)", 12.5f, GOLD, true);

        final String[][] forms = {{"5v5", "5v5 Flag"}, {"7v7", "7v7 Trips"}, {"11v11", "11v11 Gun"}};
        for (int i = 0; i < forms.length; i++) {
            final String fKey = forms[i][0];
            TextView fBtn =
                    makePillBtn(
                            activity,
                            forms[i][1],
                            0xFF172436,
                            Color.WHITE,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    preset[0] = fKey;
                                    tokens.clear();
                                    tokens.addAll(createFormationTokens(fKey));
                                    canvasView.selectedIdx = 0;
                                    canvasView.progress = 0f;
                                    tvSelectedTok.setText(
                                            "Selected Player: " + tokens.get(0).label);
                                    canvasView.invalidate();
                                }
                            });
            LinearLayout.LayoutParams lp =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(activity, 6);
            fBtn.setLayoutParams(lp);
            topRow.addView(fBtn);
        }

        TextView animBtn =
                makePillBtn(
                        activity,
                        "▶ Animate Snap",
                        EMERALD,
                        GOLD_DARK_FG,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                canvasView.headerLabel =
                                        "#"
                                                + etCode.getText().toString().trim()
                                                + " • "
                                                + etName.getText()
                                                        .toString()
                                                        .trim()
                                                        .toUpperCase(Locale.US);
                                ValueAnimator va = ValueAnimator.ofFloat(0f, 1f);
                                va.setDuration(2100L);
                                va.addUpdateListener(
                                        new ValueAnimator.AnimatorUpdateListener() {
                                            @Override
                                            public void onAnimationUpdate(ValueAnimator animation) {
                                                canvasView.progress =
                                                        (Float) animation.getAnimatedValue();
                                                canvasView.invalidate();
                                            }
                                        });
                                va.start();
                            }
                        });
        topRow.addView(animBtn);
        topScroll.addView(topRow);
        body.addView(topScroll);

        canvasView.onTokenSelected =
                new Runnable() {
                    @Override
                    public void run() {
                        PlayToken t = tokens.get(canvasView.selectedIdx);
                        tvSelectedTok.setText(
                                "Selected Player: " + t.label + " • Route: " + t.route);
                    }
                };
        body.addView(canvasView);

        // Route picker card
        LinearLayout routeCard = makeCard(activity);
        routeCard.addView(tvSelectedTok);
        HorizontalScrollView rtScroll = new HorizontalScrollView(activity);
        LinearLayout rtRow = new LinearLayout(activity);
        rtRow.setOrientation(LinearLayout.HORIZONTAL);
        rtRow.setPadding(0, dp(activity, 6), 0, 0);
        final String[] routes = {
            "STREAK", "SLANT", "POST", "CORNER", "OUT", "DRAG", "WHEEL", "ORBIT", "PULL", "BLOCK"
        };
        for (int i = 0; i < routes.length; i++) {
            final String rt = routes[i];
            TextView rBtn =
                    makePillBtn(
                            activity,
                            rt,
                            0xFF1A283A,
                            SKY,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    if (canvasView.selectedIdx < tokens.size()) {
                                        PlayToken tok = tokens.get(canvasView.selectedIdx);
                                        tok.route = rt;
                                        canvasView.progress = 0f;
                                        tvSelectedTok.setText(
                                                "Selected Player: "
                                                        + tok.label
                                                        + " • Route: "
                                                        + rt);
                                        canvasView.invalidate();
                                    }
                                }
                            });
            LinearLayout.LayoutParams lp =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(activity, 6);
            rBtn.setLayoutParams(lp);
            rtRow.addView(rBtn);
        }
        rtScroll.addView(rtRow);
        routeCard.addView(rtScroll);
        body.addView(routeCard);

        // Play metadata + Export PNG + Beam to Watch 4
        LinearLayout metaCard = makeCard(activity);
        metaCard.addView(etCode);
        LinearLayout.LayoutParams nlp =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = dp(activity, 6);
        etName.setLayoutParams(nlp);
        metaCard.addView(etName);

        LinearLayout actRow = new LinearLayout(activity);
        actRow.setOrientation(LinearLayout.HORIZONTAL);
        actRow.setPadding(0, dp(activity, 10), 0, 0);
        actRow.addView(
                makePillBtn(
                        activity,
                        "Beam to Watch 4",
                        GOLD,
                        GOLD_DARK_FG,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                dlg.dismiss();
                                showSilentWristPlayCallerSheet(
                                        activity,
                                        theme,
                                        game,
                                        etCode.getText().toString().trim(),
                                        etName.getText().toString().trim(),
                                        preset[0].toUpperCase(Locale.US));
                            }
                        }));
        View spc = new View(activity);
        spc.setLayoutParams(new LinearLayout.LayoutParams(dp(activity, 8), 1));
        actRow.addView(spc);
        actRow.addView(
                makePillBtn(
                        activity,
                        "Export Play Card PNG",
                        0xFF192B40,
                        SKY,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                String hdr =
                                        "#"
                                                + etCode.getText().toString().trim()
                                                + " • "
                                                + etName.getText()
                                                        .toString()
                                                        .trim()
                                                        .toUpperCase(Locale.US);
                                Bitmap bmp =
                                        Bitmap.createBitmap(1080, 680, Bitmap.Config.ARGB_8888);
                                Canvas c = new Canvas(bmp);
                                drawPlaybookOntoCanvas(
                                        c,
                                        1080,
                                        680,
                                        tokens,
                                        -1,
                                        0f,
                                        hdr,
                                        new Paint(Paint.ANTI_ALIAS_FLAG));
                                saveAndSharePng(activity, bmp, "PlayCard", hdr);
                            }
                        }));
        metaCard.addView(actRow);
        body.addView(metaCard);
        dlg.show();
    }

    // =========================================================================
    // 2. PRE-GAME WEIGH-IN, BALL-CARRIER STRIPER & JERSEY CHECK-IN INSPECTOR
    // =========================================================================
    public static void showPreGameWeighInInspectorSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final SidelineDatabaseHelper dbHelper) {
        final Dialog dlg =
                createV7BottomSheet(
                        activity,
                        "PRE-GAME WEIGH-IN & JERSEY INSPECTOR",
                        "Youth / BAYFL ball-carrier striper check, equipment sign-off & official PNG");
        final LinearLayout body = getBody(dlg);
        final List<GameState.RosterPlayer> roster =
                dbHelper != null
                        ? dbHelper.listFamilyPlayers()
                        : new ArrayList<GameState.RosterPlayer>();
        final SharedPreferences sp =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

        final Runnable render =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        JSONObject storeObj;
                        try {
                            storeObj = new JSONObject(sp.getString(KEY_WEIGHIN, "{}"));
                        } catch (Exception e) {
                            storeObj = new JSONObject();
                        }
                        final JSONObject store = storeObj;
                        final double maxLbs = store.optDouble("_maxLbs", 0.0);

                        LinearLayout cfgCard = makeCard(activity);
                        FootballRulesEngine.LevelSpec lvl =
                                FootballRulesEngine.getLevelById(game.levelId);
                        cfgCard.addView(
                                makeText(
                                        activity,
                                        "DIVISION: "
                                                + (lvl != null ? lvl.shortName : game.levelId)
                                                + " • ZERO SYNTHETIC WEIGHTS",
                                        13.5f,
                                        GOLD,
                                        true));
                        final EditText etMax =
                                makeInput(
                                        activity,
                                        "Optional Ball-Carrier Weight Limit lbs (e.g. 115)",
                                        maxLbs > 0 ? String.valueOf((int) maxLbs) : "",
                                        InputType.TYPE_CLASS_NUMBER);
                        final EditText etSig1 =
                                makeInput(
                                        activity,
                                        "Head Coach Verification Name",
                                        store.optString("_sig1", ""),
                                        InputType.TYPE_CLASS_TEXT);
                        final EditText etSig2 =
                                makeInput(
                                        activity,
                                        "Opponent Coach / Commissioner Witness",
                                        store.optString("_sig2", ""),
                                        InputType.TYPE_CLASS_TEXT);
                        for (EditText et : new EditText[] {etMax, etSig1, etSig2}) {
                            LinearLayout.LayoutParams lp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            lp.topMargin = dp(activity, 6);
                            et.setLayoutParams(lp);
                            cfgCard.addView(et);
                        }

                        LinearLayout topBtns = new LinearLayout(activity);
                        topBtns.setOrientation(LinearLayout.HORIZONTAL);
                        topBtns.setPadding(0, dp(activity, 8), 0, 0);
                        final Runnable self = this;
                        topBtns.addView(
                                makePillBtn(
                                        activity,
                                        "Save Limit & Signatures",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                try {
                                                    String m = etMax.getText().toString().trim();
                                                    store.put(
                                                            "_maxLbs",
                                                            m.isEmpty()
                                                                    ? 0.0
                                                                    : Double.parseDouble(m));
                                                    store.put(
                                                            "_sig1",
                                                            etSig1.getText().toString().trim());
                                                    store.put(
                                                            "_sig2",
                                                            etSig2.getText().toString().trim());
                                                    sp.edit()
                                                            .putString(
                                                                    KEY_WEIGHIN, store.toString())
                                                            .apply();
                                                    self.run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        }));
                        View spc = new View(activity);
                        spc.setLayoutParams(new LinearLayout.LayoutParams(dp(activity, 8), 1));
                        topBtns.addView(spc);
                        topBtns.addView(
                                makePillBtn(
                                        activity,
                                        "Export Check-In PNG",
                                        0xFF192B40,
                                        SKY,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                saveAndSharePng(
                                                        activity,
                                                        renderWeighInSheetBitmap(
                                                                game, roster, store),
                                                        "PreGame_CheckIn",
                                                        "Official Pre-Game Weigh-In & Jersey Check");
                                            }
                                        }));
                        cfgCard.addView(topBtns);
                        body.addView(cfgCard);

                        if (roster.isEmpty()) {
                            LinearLayout empty = makeCard(activity);
                            empty.addView(
                                    makeText(
                                            activity,
                                            "No Family Roster athletes added yet. Add players on the Roster tab first.",
                                            12.5f,
                                            0xFFB8C7D9,
                                            false));
                            body.addView(empty);
                            return;
                        }

                        for (int i = 0; i < roster.size(); i++) {
                            final GameState.RosterPlayer rp = roster.get(i);
                            final String key = rp.displayTag();
                            JSONObject rec = store.optJSONObject(key);
                            if (rec == null) rec = new JSONObject();
                            final JSONObject pRec = rec;

                            double wt = pRec.optDouble("wt", 0.0);
                            boolean striper = maxLbs > 0 && wt > maxLbs;

                            LinearLayout pCard = makeCard(activity);
                            pCard.addView(
                                    makeText(
                                            activity,
                                            rp.chipLabel()
                                                    + (wt > 0 && maxLbs > 0
                                                            ? (striper
                                                                    ? "  •  [STRIPER / LINE-ONLY]"
                                                                    : "  •  [BALL-CARRIER ELIGIBLE]")
                                                            : ""),
                                            14f,
                                            striper ? GOLD : EMERALD,
                                            true));

                            LinearLayout cbRow = new LinearLayout(activity);
                            cbRow.setOrientation(LinearLayout.HORIZONTAL);
                            final CheckBox cbPres = new CheckBox(activity);
                            cbPres.setText("Present");
                            cbPres.setTextColor(Color.WHITE);
                            cbPres.setChecked(pRec.optBoolean("present", false));

                            final CheckBox cbJer = new CheckBox(activity);
                            cbJer.setText("Jersey #");
                            cbJer.setTextColor(Color.WHITE);
                            cbJer.setChecked(pRec.optBoolean("jersey", false));

                            final CheckBox cbGear = new CheckBox(activity);
                            cbGear.setText("Pads/Mouth");
                            cbGear.setTextColor(Color.WHITE);
                            cbGear.setChecked(pRec.optBoolean("gear", false));

                            cbRow.addView(cbPres);
                            cbRow.addView(cbJer);
                            cbRow.addView(cbGear);
                            pCard.addView(cbRow);

                            LinearLayout wtRow = new LinearLayout(activity);
                            wtRow.setOrientation(LinearLayout.HORIZONTAL);
                            final EditText etWt =
                                    makeInput(
                                            activity,
                                            "Scale Weight lbs (optional)",
                                            wt > 0 ? String.valueOf(wt) : "",
                                            InputType.TYPE_CLASS_NUMBER
                                                    | InputType.TYPE_NUMBER_FLAG_DECIMAL);
                            etWt.setLayoutParams(
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            wtRow.addView(etWt);
                            View g = new View(activity);
                            g.setLayoutParams(new LinearLayout.LayoutParams(dp(activity, 8), 1));
                            wtRow.addView(g);
                            wtRow.addView(
                                    makePillBtn(
                                            activity,
                                            "Verify",
                                            0xFF172838,
                                            SKY,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    try {
                                                        pRec.put("present", cbPres.isChecked());
                                                        pRec.put("jersey", cbJer.isChecked());
                                                        pRec.put("gear", cbGear.isChecked());
                                                        String wStr =
                                                                etWt.getText().toString().trim();
                                                        pRec.put(
                                                                "wt",
                                                                wStr.isEmpty()
                                                                        ? 0.0
                                                                        : Double.parseDouble(wStr));
                                                        store.put(key, pRec);
                                                        sp.edit()
                                                                .putString(
                                                                        KEY_WEIGHIN,
                                                                        store.toString())
                                                                .apply();
                                                        self.run();
                                                    } catch (Exception ignored) {
                                                    }
                                                }
                                            }));
                            pCard.addView(wtRow);
                            body.addView(pCard);
                        }
                    }
                };
        render.run();
        dlg.show();
    }

    private static Bitmap renderWeighInSheetBitmap(
            GameState game, List<GameState.RosterPlayer> roster, JSONObject store) {
        int W = 1080;
        int H = 1350;
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        c.drawColor(DEEP_SURFACE);
        p.setColor(GOLD);
        p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        p.setTextSize(38f);
        c.drawText("OFFICIAL PRE-GAME WEIGH-IN & JERSEY VERIFICATION", 56, 86, p);
        p.setColor(SKY);
        p.setTextSize(28f);
        c.drawText(game.awayName + " vs " + game.homeName, 56, 130, p);

        double maxLbs = store.optDouble("_maxLbs", 0.0);
        int lim = Math.min(roster.size(), 18);
        for (int i = 0; i < lim; i++) {
            GameState.RosterPlayer rp = roster.get(i);
            JSONObject rec = store.optJSONObject(rp.displayTag());
            float y = 190 + i * 56;
            p.setColor(0xFF121C2A);
            c.drawRoundRect(new RectF(56, y - 36, W - 56, y + 12), 12f, 12f, p);
            p.setColor(Color.WHITE);
            p.setTextSize(24f);
            c.drawText(rp.chipLabel(), 74, y - 4, p);
            boolean ok = rec != null && rec.optBoolean("present") && rec.optBoolean("gear");
            double wt = rec != null ? rec.optDouble("wt", 0.0) : 0.0;
            boolean striper = maxLbs > 0 && wt > maxLbs;
            p.setColor(striper ? GOLD : ok ? EMERALD : 0xFF94A3B8);
            String st =
                    (ok ? "CLEARED" : "PENDING")
                            + (wt > 0 ? String.format(Locale.US, " • %.1f lbs", wt) : "")
                            + (striper ? " [STRIPER]" : "");
            c.drawText(st, 560, y - 4, p);
        }
        p.setColor(0xFF94A3B8);
        p.setTextSize(24f);
        c.drawText(
                "Head Coach: "
                        + store.optString("_sig1", "________________")
                        + "    Witness: "
                        + store.optString("_sig2", "________________"),
                56,
                H - 72,
                p);
        return bmp;
    }

    // =========================================================================
    // 3. LIVE DRIVE LEDGER, RED-ZONE EFFICIENCY & NFL (0-158.3) / NCAA PASSER RTG
    // =========================================================================
    private static String computeNflPasserRating(int comp, int att, int yds, int td, int ints) {
        if (att <= 0) return "—";
        double a = Math.max(0.0, Math.min(2.375, ((comp / (double) att) - 0.3) * 5.0));
        double b = Math.max(0.0, Math.min(2.375, ((yds / (double) att) - 3.0) * 0.25));
        double c = Math.max(0.0, Math.min(2.375, (td / (double) att) * 20.0));
        double d = Math.max(0.0, Math.min(2.375, 2.375 - ((ints / (double) att) * 25.0)));
        return String.format(Locale.US, "%.1f", ((a + b + c + d) / 6.0) * 100.0);
    }

    private static String computeNcaaPasserRating(int comp, int att, int yds, int td, int ints) {
        if (att <= 0) return "—";
        double val = (8.4 * yds + 330.0 * td + 100.0 * comp - 200.0 * ints) / att;
        return String.format(Locale.US, "%.1f", val);
    }

    public static void showDriveLedgerAndPasserRatingSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final Dialog dlg =
                createV7BottomSheet(
                        activity,
                        "DRIVE LEDGER & NFL / NCAA PASSER RATING",
                        "100% real logged QB rating (0–158.3), 3rd-down %, Red-Zone TD % & drive outcomes");
        final LinearLayout body = getBody(dlg);
        final SharedPreferences sp =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        final String[] side = {"home".equals(game.possession) ? "home" : "away"};

        final Runnable render =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        JSONObject rootObj;
                        try {
                            rootObj = new JSONObject(sp.getString(KEY_DRIVE_QBR, "{}"));
                        } catch (Exception e) {
                            rootObj = new JSONObject();
                        }
                        final JSONObject root = rootObj;
                        JSONObject sObj = root.optJSONObject(side[0]);
                        if (sObj == null) sObj = new JSONObject();
                        final JSONObject cur = sObj;
                        JSONArray drArr = root.optJSONArray("drives");
                        if (drArr == null) drArr = new JSONArray();
                        final JSONArray drives = drArr;

                        final String tmName =
                                "home".equals(side[0]) ? game.homeName : game.awayName;
                        final Runnable self = this;

                        LinearLayout sideRow = new LinearLayout(activity);
                        sideRow.setOrientation(LinearLayout.HORIZONTAL);
                        sideRow.setPadding(0, 0, 0, dp(activity, 8));
                        sideRow.addView(
                                makePillBtn(
                                        activity,
                                        game.awayName,
                                        "away".equals(side[0]) ? GOLD : 0xFF172436,
                                        "away".equals(side[0]) ? GOLD_DARK_FG : Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                side[0] = "away";
                                                self.run();
                                            }
                                        }));
                        View spc = new View(activity);
                        spc.setLayoutParams(new LinearLayout.LayoutParams(dp(activity, 8), 1));
                        sideRow.addView(spc);
                        sideRow.addView(
                                makePillBtn(
                                        activity,
                                        game.homeName,
                                        "home".equals(side[0]) ? GOLD : 0xFF172436,
                                        "home".equals(side[0]) ? GOLD_DARK_FG : Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                side[0] = "home";
                                                self.run();
                                            }
                                        }));
                        body.addView(sideRow);

                        int comp = cur.optInt("comp", 0);
                        int att = cur.optInt("att", 0);
                        int yds = cur.optInt("yds", 0);
                        int td = cur.optInt("td", 0);
                        int ints = cur.optInt("int", 0);
                        int c3 = cur.optInt("c3", 0);
                        int a3 = cur.optInt("a3", 0);
                        int rzTd = cur.optInt("rzTd", 0);
                        int rzAtt = cur.optInt("rzAtt", 0);
                        int exp15 = cur.optInt("exp15", 0);

                        LinearLayout kpiCard = makeCard(activity);
                        kpiCard.addView(
                                makeText(
                                        activity,
                                        tmName.toUpperCase(Locale.US)
                                                + "  •  NFL RTG: "
                                                + computeNflPasserRating(comp, att, yds, td, ints)
                                                + "  •  NCAA RTG: "
                                                + computeNcaaPasserRating(comp, att, yds, td, ints),
                                        15.5f,
                                        GOLD,
                                        true));
                        kpiCard.addView(
                                makeText(
                                        activity,
                                        "Passing: "
                                                + comp
                                                + "/"
                                                + att
                                                + " for "
                                                + yds
                                                + " yds • "
                                                + td
                                                + " TD / "
                                                + ints
                                                + " INT • Explosive 15+ yd: "
                                                + exp15,
                                        13f,
                                        Color.WHITE,
                                        false));
                        String thirdStr =
                                a3 > 0 ? ((c3 * 100 / a3) + "% (" + c3 + "/" + a3 + ")") : "—";
                        String rzStr =
                                rzAtt > 0
                                        ? ((rzTd * 100 / rzAtt) + "% (" + rzTd + "/" + rzAtt + ")")
                                        : "—";
                        kpiCard.addView(
                                makeText(
                                        activity,
                                        "3rd-Down Conv: "
                                                + thirdStr
                                                + "   •   Red-Zone TD %: "
                                                + rzStr,
                                        13f,
                                        EMERALD,
                                        true));
                        body.addView(kpiCard);

                        // Logger Card
                        LinearLayout logCard = makeCard(activity);
                        logCard.addView(
                                makeText(
                                        activity,
                                        "LOG VERIFIED PASS & SITUATION (" + tmName + ")",
                                        13f,
                                        SKY,
                                        true));
                        final EditText etYds =
                                makeInput(
                                        activity,
                                        "Pass Yards on Snap (e.g. 14)",
                                        "",
                                        InputType.TYPE_CLASS_NUMBER
                                                | InputType.TYPE_NUMBER_FLAG_SIGNED);
                        logCard.addView(etYds);

                        HorizontalScrollView pScroll = new HorizontalScrollView(activity);
                        LinearLayout pRow = new LinearLayout(activity);
                        pRow.setOrientation(LinearLayout.HORIZONTAL);
                        pRow.setPadding(0, dp(activity, 8), 0, 0);
                        final String[][] actions = {
                            {"+ Comp", "comp"},
                            {"+ TD Pass", "td"},
                            {"+ Incomp", "inc"},
                            {"+ INT", "int"},
                            {"3rd Conv", "3ok"},
                            {"3rd Stop", "3no"},
                            {"RZ TD", "rzt"},
                            {"RZ Stop", "rzs"}
                        };
                        for (int i = 0; i < actions.length; i++) {
                            final String act = actions[i][1];
                            TextView btn =
                                    makePillBtn(
                                            activity,
                                            actions[i][0],
                                            i < 2 ? GOLD : 0xFF1A293B,
                                            i < 2 ? GOLD_DARK_FG : Color.WHITE,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    int y = 0;
                                                    try {
                                                        y =
                                                                Integer.parseInt(
                                                                        etYds.getText()
                                                                                .toString()
                                                                                .trim());
                                                    } catch (Exception ignored) {
                                                    }
                                                    try {
                                                        if ("comp".equals(act)
                                                                || "td".equals(act)) {
                                                            cur.put("att", cur.optInt("att") + 1);
                                                            cur.put("comp", cur.optInt("comp") + 1);
                                                            cur.put("yds", cur.optInt("yds") + y);
                                                            if (y >= 15) {
                                                                cur.put(
                                                                        "exp15",
                                                                        cur.optInt("exp15") + 1);
                                                            }
                                                            if ("td".equals(act)) {
                                                                cur.put("td", cur.optInt("td") + 1);
                                                            }
                                                        } else if ("inc".equals(act)) {
                                                            cur.put("att", cur.optInt("att") + 1);
                                                        } else if ("int".equals(act)) {
                                                            cur.put("att", cur.optInt("att") + 1);
                                                            cur.put("int", cur.optInt("int") + 1);
                                                        } else if ("3ok".equals(act)) {
                                                            cur.put("a3", cur.optInt("a3") + 1);
                                                            cur.put("c3", cur.optInt("c3") + 1);
                                                        } else if ("3no".equals(act)) {
                                                            cur.put("a3", cur.optInt("a3") + 1);
                                                        } else if ("rzt".equals(act)) {
                                                            cur.put(
                                                                    "rzAtt",
                                                                    cur.optInt("rzAtt") + 1);
                                                            cur.put("rzTd", cur.optInt("rzTd") + 1);
                                                        } else if ("rzs".equals(act)) {
                                                            cur.put(
                                                                    "rzAtt",
                                                                    cur.optInt("rzAtt") + 1);
                                                        }
                                                        root.put(side[0], cur);
                                                        sp.edit()
                                                                .putString(
                                                                        KEY_DRIVE_QBR,
                                                                        root.toString())
                                                                .apply();
                                                        self.run();
                                                    } catch (Exception ignored) {
                                                    }
                                                }
                                            });
                            LinearLayout.LayoutParams lp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.WRAP_CONTENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            lp.rightMargin = dp(activity, 6);
                            btn.setLayoutParams(lp);
                            pRow.addView(btn);
                        }
                        pScroll.addView(pRow);
                        logCard.addView(pScroll);
                        body.addView(logCard);

                        // Drive Outcome Ledger
                        LinearLayout drvCard = makeCard(activity);
                        drvCard.addView(
                                makeText(
                                        activity,
                                        "DRIVE OUTCOME LEDGER (" + drives.length() + " DRIVES)",
                                        13.5f,
                                        GOLD,
                                        true));
                        HorizontalScrollView dScroll = new HorizontalScrollView(activity);
                        LinearLayout dRow = new LinearLayout(activity);
                        dRow.setOrientation(LinearLayout.HORIZONTAL);
                        dRow.setPadding(0, dp(activity, 6), 0, dp(activity, 6));
                        final String[] outcomes = {
                            "TOUCHDOWN", "FIELD GOAL", "PUNT", "DOWNS", "TURNOVER", "HALF"
                        };
                        for (int i = 0; i < outcomes.length; i++) {
                            final String outLabel = outcomes[i];
                            TextView dBtn =
                                    makePillBtn(
                                            activity,
                                            outLabel,
                                            0xFF172638,
                                            EMERALD,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    try {
                                                        JSONObject d = new JSONObject();
                                                        d.put("team", tmName);
                                                        d.put(
                                                                "period",
                                                                game.getPeriodShortLabel(
                                                                        game.period));
                                                        d.put("result", outLabel);
                                                        drives.put(d);
                                                        root.put("drives", drives);
                                                        sp.edit()
                                                                .putString(
                                                                        KEY_DRIVE_QBR,
                                                                        root.toString())
                                                                .apply();
                                                        self.run();
                                                    } catch (Exception ignored) {
                                                    }
                                                }
                                            });
                            LinearLayout.LayoutParams lp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.WRAP_CONTENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            lp.rightMargin = dp(activity, 6);
                            dBtn.setLayoutParams(lp);
                            dRow.addView(dBtn);
                        }
                        dScroll.addView(dRow);
                        drvCard.addView(dScroll);

                        for (int i = drives.length() - 1;
                                i >= Math.max(0, drives.length() - 6);
                                i--) {
                            JSONObject d = drives.optJSONObject(i);
                            if (d == null) continue;
                            drvCard.addView(
                                    makeText(
                                            activity,
                                            "#"
                                                    + (i + 1)
                                                    + " • "
                                                    + d.optString("team")
                                                    + " ("
                                                    + d.optString("period")
                                                    + ") → "
                                                    + d.optString("result"),
                                            12.5f,
                                            Color.WHITE,
                                            false));
                        }
                        body.addView(drvCard);
                    }
                };
        render.run();
        dlg.show();
    }

    // =========================================================================
    // 4. PIXEL WATCH 4 "SILENT HUDDLE PLAY-CALLER" (/api/wrist-playcall)
    // =========================================================================
    public static void showSilentWristPlayCallerSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            String prefillCode,
            String prefillPlay,
            String prefillForm) {
        final Dialog dlg =
                createV7BottomSheet(
                        activity,
                        "PIXEL WATCH 4 SILENT HUDDLE PLAY-CALLER",
                        "Beam 3-digit wristband codes & color quadrants silently to Watch 4 wrists");
        final LinearLayout body = getBody(dlg);
        final SharedPreferences sp =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String savedPin = sp.getString(KEY_WRIST_PIN, "");
        if (savedPin.length() != 6) {
            savedPin = String.format(Locale.US, "%06d", 100000 + new Random().nextInt(900000));
            sp.edit().putString(KEY_WRIST_PIN, savedPin).apply();
        }

        LinearLayout pinCard = makeCard(activity);
        pinCard.addView(
                makeText(
                        activity,
                        "6-DIGIT HUDDLE PIN (ENTER ON PIXEL WATCH 4 HUDDLE RECEIVER)",
                        13f,
                        GOLD,
                        true));
        final EditText etPin =
                makeInput(activity, "6-Digit Huddle PIN", savedPin, InputType.TYPE_CLASS_NUMBER);
        final EditText etCoach =
                makeInput(
                        activity,
                        "Coach / Coordinator Role",
                        sp.getString(KEY_WRIST_COACH, "Offensive Coord"),
                        InputType.TYPE_CLASS_TEXT);
        LinearLayout.LayoutParams clp =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.topMargin = dp(activity, 6);
        etCoach.setLayoutParams(clp);
        pinCard.addView(etPin);
        pinCard.addView(etCoach);
        body.addView(pinCard);

        LinearLayout callCard = makeCard(activity);
        callCard.addView(
                makeText(activity, "WRISTBAND PLAY-CALL PACKET", 13.5f, EMERALD, true));
        final EditText etCode =
                makeInput(
                        activity,
                        "3-Digit Code (e.g. 218)",
                        prefillCode == null || prefillCode.isEmpty() ? "218" : prefillCode,
                        InputType.TYPE_CLASS_NUMBER);
        final EditText etWord =
                makeInput(
                        activity,
                        "Code Word (e.g. FALCON)",
                        "FALCON",
                        InputType.TYPE_CLASS_TEXT);
        final EditText etForm =
                makeInput(
                        activity,
                        "Formation (e.g. TRIPS RIGHT)",
                        prefillForm == null || prefillForm.isEmpty() ? "TRIPS RIGHT" : prefillForm,
                        InputType.TYPE_CLASS_TEXT);
        final EditText etPlay =
                makeInput(
                        activity,
                        "Play Concept (e.g. Mesh Post Wheel)",
                        prefillPlay == null || prefillPlay.isEmpty()
                                ? "Mesh Post Wheel"
                                : prefillPlay,
                        InputType.TYPE_CLASS_TEXT);
        for (EditText et : new EditText[] {etCode, etWord, etForm, etPlay}) {
            LinearLayout.LayoutParams lp =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(activity, 6);
            et.setLayoutParams(lp);
            callCard.addView(et);
        }

        final String[] colorTag = {"GOLD"};
        LinearLayout colRow = new LinearLayout(activity);
        colRow.setOrientation(LinearLayout.HORIZONTAL);
        colRow.setPadding(0, dp(activity, 8), 0, dp(activity, 8));
        final String[][] cols = {
            {"GOLD", "#FCC934"}, {"SKY", "#38BDF8"}, {"TURF", "#50E39A"}, {"CRIMSON", "#FF5C6C"}
        };
        for (int i = 0; i < cols.length; i++) {
            final String cName = cols[i][0];
            TextView cb =
                    makePillBtn(
                            activity,
                            cName,
                            Color.parseColor(cols[i][1]),
                            GOLD_DARK_FG,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    colorTag[0] = cName;
                                    Toast.makeText(
                                                    activity,
                                                    "Quadrant: " + cName,
                                                    Toast.LENGTH_SHORT)
                                            .show();
                                }
                            });
            LinearLayout.LayoutParams lp =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(activity, 6);
            cb.setLayoutParams(lp);
            colRow.addView(cb);
        }
        callCard.addView(colRow);

        final TextView tvStatus =
                makeText(
                        activity,
                        "Ready — linked Pixel Watch 4 wrists will vibrate discreetly with the play card.",
                        12.5f,
                        SKY,
                        false);

        callCard.addView(
                makePillBtn(
                        activity,
                        "Beam Silent Haptic Play-Call to Watch 4",
                        GOLD,
                        GOLD_DARK_FG,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                final String pin =
                                        etPin.getText().toString().trim().replaceAll("\\D", "");
                                if (pin.length() != 6) {
                                    Toast.makeText(
                                                    activity,
                                                    "Enter a 6-digit numeric Huddle PIN",
                                                    Toast.LENGTH_SHORT)
                                            .show();
                                    return;
                                }
                                sp.edit()
                                        .putString(KEY_WRIST_PIN, pin)
                                        .putString(
                                                KEY_WRIST_COACH,
                                                etCoach.getText().toString().trim())
                                        .apply();
                                try {
                                    final String code = etCode.getText().toString().trim();
                                    final String play = etPlay.getText().toString().trim();
                                    JSONObject req = new JSONObject();
                                    req.put("pin", pin);
                                    req.put("coachName", etCoach.getText().toString().trim());
                                    req.put("code", code);
                                    req.put("word", etWord.getText().toString().trim());
                                    req.put("color", colorTag[0]);
                                    req.put("formation", etForm.getText().toString().trim());
                                    req.put("playName", play);
                                    tvStatus.setText("Beaming #" + code + " to Watch 4...");
                                    Wave14V6MajorSuite.postJsonWithDeadZoneQueue(
                                            activity,
                                            API_WRIST_PLAYCALL,
                                            req,
                                            "Watch Play-Call #" + code,
                                            new Wave14V6MajorSuite.PostResultCallback() {
                                                @Override
                                                public void onComplete(
                                                        boolean deliveredNow,
                                                        boolean queuedOffline,
                                                        String responseOrError) {
                                                    tvStatus.setText(
                                                            deliveredNow
                                                                    ? ("Beamed #"
                                                                            + code
                                                                            + " ("
                                                                            + play
                                                                            + ") to Watch 4 PIN "
                                                                            + pin
                                                                            + "!")
                                                                    : "Offline: queued in Dead-Zone Sync");
                                                }
                                            });
                                } catch (Exception ignored) {
                                }
                            }
                        }));
        tvStatus.setPadding(0, dp(activity, 8), 0, 0);
        callCard.addView(tvStatus);
        body.addView(callCard);
        dlg.show();
    }

    // =========================================================================
    // 5. LIVE NFL PLAYOFF PICTURE & NCAA CONFERENCE STANDINGS CENTER
    // =========================================================================
    public static void showLiveStandingsCenterSheet(final Activity activity, final UiTheme theme) {
        final Dialog dlg =
                createV7BottomSheet(
                        activity,
                        "LIVE NFL PLAYOFF & NCAA STANDINGS HUB",
                        "Real-time official AFC/NFC playoff seeds & NCAA conference tables");
        final LinearLayout body = getBody(dlg);
        final String[] league = {"nfl"};
        final int[] groupIdx = {0};
        final JSONArray[] cachedGroups = {new JSONArray()};

        final LinearLayout contentHost = new LinearLayout(activity);
        contentHost.setOrientation(LinearLayout.VERTICAL);

        final Runnable renderGroups =
                new Runnable() {
                    @Override
                    public void run() {
                        contentHost.removeAllViews();
                        JSONArray groups = cachedGroups[0];
                        if (groups == null || groups.length() == 0) {
                            LinearLayout c = makeCard(activity);
                            c.addView(
                                    makeText(
                                            activity,
                                            "Loading live official standings...",
                                            13f,
                                            SKY,
                                            true));
                            contentHost.addView(c);
                            return;
                        }

                        HorizontalScrollView gScroll = new HorizontalScrollView(activity);
                        LinearLayout gRow = new LinearLayout(activity);
                        gRow.setOrientation(LinearLayout.HORIZONTAL);
                        gRow.setPadding(0, 0, 0, dp(activity, 8));
                        final Runnable self = this;
                        for (int i = 0; i < groups.length(); i++) {
                            final int idx = i;
                            JSONObject gObj = groups.optJSONObject(i);
                            if (gObj == null) continue;
                            boolean sel = idx == groupIdx[0];
                            TextView chip =
                                    makePillBtn(
                                            activity,
                                            gObj.optString("groupName", "Conference"),
                                            sel ? GOLD : 0xFF172436,
                                            sel ? GOLD_DARK_FG : Color.WHITE,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    groupIdx[0] = idx;
                                                    self.run();
                                                }
                                            });
                            LinearLayout.LayoutParams lp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.WRAP_CONTENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            lp.rightMargin = dp(activity, 6);
                            chip.setLayoutParams(lp);
                            gRow.addView(chip);
                        }
                        gScroll.addView(gRow);
                        contentHost.addView(gScroll);

                        JSONObject activeGrp = groups.optJSONObject(groupIdx[0]);
                        if (activeGrp == null) return;
                        JSONArray teams = activeGrp.optJSONArray("teams");
                        LinearLayout table = makeCard(activity);
                        table.addView(
                                makeText(
                                        activity,
                                        activeGrp.optString("groupName", "STANDINGS").toUpperCase(Locale.US),
                                        14.5f,
                                        GOLD,
                                        true));
                        if (teams != null) {
                            for (int i = 0; i < teams.length(); i++) {
                                JSONObject t = teams.optJSONObject(i);
                                if (t == null) continue;
                                int seed = t.optInt("seed", 0);
                                String rec =
                                        t.optString(
                                                "record",
                                                t.optString(
                                                        "overallRecord",
                                                        t.optInt("wins") + "-" + t.optInt("losses")));
                                String line =
                                        (seed > 0 ? ("#" + seed + " ") : ((i + 1) + ". "))
                                                + t.optString("name", "Team")
                                                + "   "
                                                + rec
                                                + "   (PF "
                                                + t.optInt("pf", 0)
                                                + " / PA "
                                                + t.optInt("pa", 0)
                                                + " / "
                                                + t.optString("diff", "0")
                                                + ")";
                                table.addView(
                                        makeText(
                                                activity,
                                                line,
                                                12.8f,
                                                (seed > 0 && seed <= 7) ? EMERALD : Color.WHITE,
                                                i < 4));
                            }
                        }
                        contentHost.addView(table);
                    }
                };

        final Runnable fetchStandings =
                new Runnable() {
                    @Override
                    public void run() {
                        cachedGroups[0] = new JSONArray();
                        renderGroups.run();
                        final String lg = league[0];
                        IO_POOL.execute(
                                new Runnable() {
                                    @Override
                                    public void run() {
                                        try {
                                            String raw =
                                                    httpGetString(
                                                            API_LIVE_STANDINGS + "?league=" + lg);
                                            JSONObject resp = new JSONObject(raw);
                                            final JSONArray grps = resp.optJSONArray("groups");
                                            MAIN_HANDLER.post(
                                                    new Runnable() {
                                                        @Override
                                                        public void run() {
                                                            cachedGroups[0] =
                                                                    grps != null
                                                                            ? grps
                                                                            : new JSONArray();
                                                            groupIdx[0] = 0;
                                                            renderGroups.run();
                                                        }
                                                    });
                                        } catch (Exception e) {
                                            MAIN_HANDLER.post(
                                                    new Runnable() {
                                                        @Override
                                                        public void run() {
                                                            contentHost.removeAllViews();
                                                            LinearLayout err = makeCard(activity);
                                                            err.addView(
                                                                    makeText(
                                                                            activity,
                                                                            "Live standings feed temporarily unreachable — check connection and tap Refresh.",
                                                                            12.5f,
                                                                            CRIMSON,
                                                                            false));
                                                            contentHost.addView(err);
                                                        }
                                                    });
                                        }
                                    }
                                });
                    }
                };

        LinearLayout lgRow = new LinearLayout(activity);
        lgRow.setOrientation(LinearLayout.HORIZONTAL);
        lgRow.setPadding(0, 0, 0, dp(activity, 8));
        lgRow.addView(
                makePillBtn(
                        activity,
                        "NFL Playoff & Divisions",
                        GOLD,
                        GOLD_DARK_FG,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                league[0] = "nfl";
                                fetchStandings.run();
                            }
                        }));
        View spc = new View(activity);
        spc.setLayoutParams(new LinearLayout.LayoutParams(dp(activity, 8), 1));
        lgRow.addView(spc);
        lgRow.addView(
                makePillBtn(
                        activity,
                        "NCAA Conferences",
                        0xFF192B40,
                        SKY,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                league[0] = "college-football";
                                fetchStandings.run();
                            }
                        }));
        body.addView(lgRow);
        body.addView(contentHost);

        fetchStandings.run();
        dlg.show();
    }

    // =========================================================================
    // 6. HANDS-FREE WINTER-GLOVE VOICE SCOREKEEPER
    // =========================================================================
    private static final Pattern SPOT_BALL_PATTERN =
            Pattern.compile("(?:ball on|spot at|at the)\\s*(\\d{1,2})\\b");

    public static void showWinterGloveVoiceScorekeeperSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final VoiceGloveCallbacks voiceCallbacks) {
        final Dialog dlg =
                createV7BottomSheet(
                        activity,
                        "WINTER-GLOVE HANDS-FREE VOICE SCOREKEEPER",
                        "Giant glove-friendly push-to-speak pad for Touchdowns, Clocks, Timeouts & Chains");
        final LinearLayout body = getBody(dlg);

        final SpeechRecognizer[] recognizerRef = {null};
        final boolean[] listening = {false};

        final TextView giantPad = new TextView(activity);
        giantPad.setText("🎙 TAP GIANT GLOVE PAD TO SPEAK PLAY");
        giantPad.setTextColor(GOLD_DARK_FG);
        giantPad.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16.5f);
        giantPad.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        giantPad.setGravity(Gravity.CENTER);
        giantPad.setPadding(dp(activity, 18), dp(activity, 28), dp(activity, 18), dp(activity, 28));
        giantPad.setBackground(roundedBg(GOLD, Color.WHITE, dp(activity, 2), dp(activity, 22)));
        LinearLayout.LayoutParams padLp =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        padLp.bottomMargin = dp(activity, 10);
        giantPad.setLayoutParams(padLp);
        body.addView(giantPad);

        final LinearLayout logCard = makeCard(activity);
        final TextView tvHeard =
                makeText(
                        activity,
                        "Say: \"Touchdown Home #12\", \"Field goal Away\", \"Timeout Home\", \"First down ball on 38\", \"Gain of 9\", \"Stop clock\"",
                        12.5f,
                        0xFFD6E2F0,
                        false);
        logCard.addView(tvHeard);
        body.addView(logCard);

        final Runnable dispatchPhrase =
                new Runnable() {
                    @Override
                    public void run() {}
                };

        final EditText etManual =
                makeInput(
                        activity,
                        "Or dictate/type phrase (e.g. First down ball on 38)",
                        "",
                        InputType.TYPE_CLASS_TEXT);
        LinearLayout manCard = makeCard(activity);
        manCard.addView(etManual);
        LinearLayout manBtnRow = new LinearLayout(activity);
        manBtnRow.setPadding(0, dp(activity, 8), 0, 0);
        manBtnRow.addView(
                makePillBtn(
                        activity,
                        "Execute Spoken / Typed Command",
                        EMERALD,
                        GOLD_DARK_FG,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                String txt = etManual.getText().toString().trim();
                                if (!txt.isEmpty()) {
                                    applyGloveSpokenPhrase(txt, game, voiceCallbacks, tvHeard);
                                    etManual.setText("");
                                }
                            }
                        }));
        manCard.addView(manBtnRow);
        body.addView(manCard);

        giantPad.setOnClickListener(
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (Build.VERSION.SDK_INT >= 23
                                && activity.checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                                        != PackageManager.PERMISSION_GRANTED) {
                            if (voiceCallbacks != null) {
                                voiceCallbacks.onRequestAudioPermissionIfNeeded();
                            }
                            Toast.makeText(
                                            activity,
                                            "Allow Microphone permission, then tap the Glove Pad again",
                                            Toast.LENGTH_SHORT)
                                    .show();
                            return;
                        }
                        if (!SpeechRecognizer.isRecognitionAvailable(activity)) {
                            Toast.makeText(
                                            activity,
                                            "On-device speech service unavailable — use Gboard mic below",
                                            Toast.LENGTH_SHORT)
                                    .show();
                            return;
                        }
                        try {
                            if (listening[0] && recognizerRef[0] != null) {
                                recognizerRef[0].stopListening();
                                listening[0] = false;
                                giantPad.setText("🎙 TAP GIANT GLOVE PAD TO SPEAK PLAY");
                                giantPad.setBackground(
                                        roundedBg(
                                                GOLD,
                                                Color.WHITE,
                                                dp(activity, 2),
                                                dp(activity, 22)));
                                return;
                            }
                            if (recognizerRef[0] == null) {
                                recognizerRef[0] = SpeechRecognizer.createSpeechRecognizer(activity);
                                recognizerRef[0].setRecognitionListener(
                                        new RecognitionListener() {
                                            @Override
                                            public void onReadyForSpeech(Bundle params) {}

                                            @Override
                                            public void onBeginningOfSpeech() {}

                                            @Override
                                            public void onRmsChanged(float rmsdB) {}

                                            @Override
                                            public void onBufferReceived(byte[] buffer) {}

                                            @Override
                                            public void onEndOfSpeech() {
                                                listening[0] = false;
                                                giantPad.setText(
                                                        "🎙 TAP GIANT GLOVE PAD TO SPEAK PLAY");
                                                giantPad.setBackground(
                                                        roundedBg(
                                                                GOLD,
                                                                Color.WHITE,
                                                                dp(activity, 2),
                                                                dp(activity, 22)));
                                            }

                                            @Override
                                            public void onError(int error) {
                                                listening[0] = false;
                                                giantPad.setText(
                                                        "🎙 TAP GIANT GLOVE PAD TO SPEAK PLAY");
                                                giantPad.setBackground(
                                                        roundedBg(
                                                                GOLD,
                                                                Color.WHITE,
                                                                dp(activity, 2),
                                                                dp(activity, 22)));
                                                tvHeard.setText(
                                                        "Didn't catch that — tap Glove Pad and speak clearly.");
                                            }

                                            @Override
                                            public void onResults(Bundle results) {
                                                ArrayList<String> matches =
                                                        results.getStringArrayList(
                                                                SpeechRecognizer
                                                                        .RESULTS_RECOGNITION);
                                                if (matches != null && !matches.isEmpty()) {
                                                    applyGloveSpokenPhrase(
                                                            matches.get(0),
                                                            game,
                                                            voiceCallbacks,
                                                            tvHeard);
                                                }
                                            }

                                            @Override
                                            public void onPartialResults(Bundle partialResults) {}

                                            @Override
                                            public void onEvent(int eventType, Bundle params) {}
                                        });
                            }
                            Intent recIntent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
                            recIntent.putExtra(
                                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
                            recIntent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US");
                            recIntent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
                            listening[0] = true;
                            giantPad.setText("● LISTENING HANDS-FREE... SPEAK NOW");
                            giantPad.setBackground(
                                    roundedBg(
                                            CRIMSON,
                                            Color.WHITE,
                                            dp(activity, 2),
                                            dp(activity, 22)));
                            recognizerRef[0].startListening(recIntent);
                        } catch (Exception e) {
                            tvHeard.setText("Voice error: " + e.getMessage());
                        }
                    }
                });

        dlg.setOnDismissListener(
                new DialogInterface.OnDismissListener() {
                    @Override
                    public void onDismiss(DialogInterface dialog) {
                        if (recognizerRef[0] != null) {
                            try {
                                recognizerRef[0].destroy();
                            } catch (Exception ignored) {
                            }
                            recognizerRef[0] = null;
                        }
                    }
                });
        dlg.show();
    }

    private static void applyGloveSpokenPhrase(
            String phrase,
            GameState game,
            VoiceGloveCallbacks voiceCallbacks,
            TextView tvHeard) {
        String low = phrase.toLowerCase(Locale.US);
        Matcher m = SPOT_BALL_PATTERN.matcher(low);
        if (m.find() && voiceCallbacks != null) {
            int yard =
                    Math.max(1, Math.min(game.fieldLength - 1, Integer.parseInt(m.group(1))));
            int down =
                    low.contains("second down")
                            ? 2
                            : low.contains("third down")
                                    ? 3
                                    : low.contains("fourth down") ? 4 : 1;
            voiceCallbacks.onSpotChains(down, 10, yard);
            tvHeard.setText("APPLIED: Spotted Ball on " + yard + " • " + down + " & 10");
            tvHeard.setTextColor(EMERALD);
            return;
        }
        if (voiceCallbacks != null) {
            voiceCallbacks.onExecuteVoiceTranscript(phrase);
        }
        tvHeard.setText("APPLIED VOICE COMMAND: \"" + phrase + "\"");
        tvHeard.setTextColor(EMERALD);
    }

    // =========================================================================
    // 7. TEAM HELMET, UNIFORM & LOANER GEAR INVENTORY VAULT
    // =========================================================================
    public static void showEquipmentInventoryVaultSheet(
            final Activity activity,
            final UiTheme theme,
            final SidelineDatabaseHelper dbHelper) {
        final Dialog dlg =
                createV7BottomSheet(
                        activity,
                        "TEAM HELMET, UNIFORM & GEAR VAULT",
                        "NOCSAE helmet serial, pad size & end-of-season return ledger (0 fake entries)");
        final LinearLayout body = getBody(dlg);
        final SharedPreferences sp =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        final String[] filter = {"all"};

        final Runnable render =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        JSONArray arrObj;
                        try {
                            arrObj = new JSONArray(sp.getString(KEY_GEAR_VAULT, "[]"));
                        } catch (Exception e) {
                            arrObj = new JSONArray();
                        }
                        final JSONArray items = arrObj;
                        final Runnable self = this;

                        int outCount = 0;
                        for (int i = 0; i < items.length(); i++) {
                            JSONObject o = items.optJSONObject(i);
                            if (o != null && !o.optBoolean("returned", false)) outCount++;
                        }

                        LinearLayout fltRow = new LinearLayout(activity);
                        fltRow.setOrientation(LinearLayout.HORIZONTAL);
                        fltRow.setPadding(0, 0, 0, dp(activity, 8));
                        final String[][] flts = {
                            {"all", "All (" + items.length() + ")"},
                            {"out", "Out (" + outCount + ")"},
                            {"ret", "Returned (" + (items.length() - outCount) + ")"}
                        };
                        for (int i = 0; i < flts.length; i++) {
                            final String fk = flts[i][0];
                            TextView chip =
                                    makePillBtn(
                                            activity,
                                            flts[i][1],
                                            fk.equals(filter[0]) ? GOLD : 0xFF172436,
                                            fk.equals(filter[0]) ? GOLD_DARK_FG : Color.WHITE,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    filter[0] = fk;
                                                    self.run();
                                                }
                                            });
                            LinearLayout.LayoutParams lp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.WRAP_CONTENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            lp.rightMargin = dp(activity, 6);
                            chip.setLayoutParams(lp);
                            fltRow.addView(chip);
                        }
                        fltRow.addView(
                                makePillBtn(
                                        activity,
                                        "Share CSV",
                                        0xFF192B40,
                                        SKY,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                StringBuilder csv =
                                                        new StringBuilder(
                                                                "Athlete,Helmet_NOCSAE,Shoulder_Pads,Uniform,Status\n");
                                                for (int i = 0; i < items.length(); i++) {
                                                    JSONObject o = items.optJSONObject(i);
                                                    if (o == null) continue;
                                                    csv.append("\"")
                                                            .append(o.optString("player"))
                                                            .append("\",\"")
                                                            .append(o.optString("helmet"))
                                                            .append("\",\"")
                                                            .append(o.optString("pads"))
                                                            .append("\",\"")
                                                            .append(o.optString("uniform"))
                                                            .append("\",\"")
                                                            .append(
                                                                    o.optBoolean("returned")
                                                                            ? "Returned"
                                                                            : "Checked Out")
                                                            .append("\"\n");
                                                }
                                                Intent send = new Intent(Intent.ACTION_SEND);
                                                send.setType("text/plain");
                                                send.putExtra(
                                                        Intent.EXTRA_SUBJECT,
                                                        "Sideline Equipment Inventory CSV");
                                                send.putExtra(Intent.EXTRA_TEXT, csv.toString());
                                                activity.startActivity(
                                                        Intent.createChooser(
                                                                send, "Export Gear Audit CSV"));
                                            }
                                        }));
                        body.addView(fltRow);

                        LinearLayout addCard = makeCard(activity);
                        addCard.addView(
                                makeText(
                                        activity,
                                        "ISSUE HELMET / PADS / LOANER UNIFORM",
                                        13.5f,
                                        GOLD,
                                        true));
                        String hintPlayer = "Athlete Name & Jersey #";
                        if (dbHelper != null && !dbHelper.listFamilyPlayers().isEmpty()) {
                            hintPlayer =
                                    "Athlete (e.g. "
                                            + dbHelper.listFamilyPlayers().get(0).displayTag()
                                            + ")";
                        }
                        final EditText etPlayer =
                                makeInput(activity, hintPlayer, "", InputType.TYPE_CLASS_TEXT);
                        final EditText etHelmet =
                                makeInput(
                                        activity,
                                        "Helmet Serial & NOCSAE Year (e.g. SpeedFlex #44 • 2026)",
                                        "",
                                        InputType.TYPE_CLASS_TEXT);
                        final EditText etPads =
                                makeInput(
                                        activity,
                                        "Shoulder Pads Size (e.g. Youth M)",
                                        "",
                                        InputType.TYPE_CLASS_TEXT);
                        final EditText etUni =
                                makeInput(
                                        activity,
                                        "Loaner Jersey / Pants Set",
                                        "",
                                        InputType.TYPE_CLASS_TEXT);
                        for (EditText et : new EditText[] {etPlayer, etHelmet, etPads, etUni}) {
                            LinearLayout.LayoutParams lp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            lp.topMargin = dp(activity, 6);
                            et.setLayoutParams(lp);
                            addCard.addView(et);
                        }
                        LinearLayout btnWrap = new LinearLayout(activity);
                        btnWrap.setPadding(0, dp(activity, 8), 0, 0);
                        btnWrap.addView(
                                makePillBtn(
                                        activity,
                                        "+ Issue Gear to Athlete",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                String pl = etPlayer.getText().toString().trim();
                                                if (pl.isEmpty()) return;
                                                try {
                                                    JSONObject o = new JSONObject();
                                                    o.put("player", pl);
                                                    o.put(
                                                            "helmet",
                                                            etHelmet.getText().toString().trim());
                                                    o.put(
                                                            "pads",
                                                            etPads.getText().toString().trim());
                                                    o.put(
                                                            "uniform",
                                                            etUni.getText().toString().trim());
                                                    o.put("returned", false);
                                                    items.put(o);
                                                    sp.edit()
                                                            .putString(
                                                                    KEY_GEAR_VAULT,
                                                                    items.toString())
                                                            .apply();
                                                    self.run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        }));
                        addCard.addView(btnWrap);
                        body.addView(addCard);

                        for (int i = items.length() - 1; i >= 0; i--) {
                            final int idx = i;
                            final JSONObject it = items.optJSONObject(i);
                            if (it == null) continue;
                            final boolean ret = it.optBoolean("returned", false);
                            if ("out".equals(filter[0]) && ret) continue;
                            if ("ret".equals(filter[0]) && !ret) continue;

                            LinearLayout row = makeCard(activity);
                            row.setOrientation(LinearLayout.HORIZONTAL);
                            row.setGravity(Gravity.CENTER_VERTICAL);
                            LinearLayout left = new LinearLayout(activity);
                            left.setOrientation(LinearLayout.VERTICAL);
                            left.setLayoutParams(
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            left.addView(
                                    makeText(
                                            activity,
                                            it.optString("player"),
                                            14f,
                                            ret ? EMERALD : Color.WHITE,
                                            true));
                            left.addView(
                                    makeText(
                                            activity,
                                            "Helmet: "
                                                    + it.optString("helmet", "—")
                                                    + " • Pads: "
                                                    + it.optString("pads", "—")
                                                    + " • Uni: "
                                                    + it.optString("uniform", "—"),
                                            12f,
                                            0xFF94A3B8,
                                            false));
                            row.addView(left);
                            row.addView(
                                    makePillBtn(
                                            activity,
                                            ret ? "Returned ✓" : "Mark Returned",
                                            ret ? 0xFF142B22 : 0xFF2B2210,
                                            ret ? EMERALD : GOLD,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    try {
                                                        it.put("returned", !ret);
                                                        items.put(idx, it);
                                                        sp.edit()
                                                                .putString(
                                                                        KEY_GEAR_VAULT,
                                                                        items.toString())
                                                                .apply();
                                                        self.run();
                                                    } catch (Exception ignored) {
                                                    }
                                                }
                                            }));
                            body.addView(row);
                        }
                    }
                };
        render.run();
        dlg.show();
    }
}
