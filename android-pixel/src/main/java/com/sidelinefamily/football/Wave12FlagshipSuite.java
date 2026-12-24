package com.sidelinefamily.football;

import android.app.Activity;
import android.app.Dialog;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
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
import android.media.MediaMetadataRetriever;
import android.media.MediaPlayer;
import android.media.PlaybackParams;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Wave 12 (v4.8.0): Native Android 18 6-Pillar Flagship Suite for Google Pixel:
 * 1. Hudl-Style Film Room, Slow-Mo (0.25x-1.5x PlaybackParams) & Canvas Telestrator + Video <-> Play Log
 * 2. Next-Gen Stats 2D QB Pass Spray Chart (12 Zones) & 7-Gap O-Line Run Heatmap (100% blank until charted)
 * 3. Division-Aware 4th-Down Decision Bot (All 19 Divisions) & Live Canvas Win-Probability Curve
 * 4. Instant "What's the Ruling?" Situational Referee Casebook (Youth/BAYFL vs NFHS vs NCAA vs NFL)
 * 5. Saturday Jamboree / 7-on-7 / Flag Multi-Field Tournament Director + Live Cloud QR (?tourney=XXXXXX)
 * 6. Hands-Free "Drive Home" Car Audio Mode for ★ My Teams (25s Live ESPN Score & RedZone Voice Announcer)
 * Strictly zero artificial/pre-populated numbers or automatic Google Calendar writes.
 */
public final class Wave12FlagshipSuite {

    public static final int REQ_WAVE12_PICK_VIDEO = 9412;

    private static final String PREFS_NAME = "sideline_wave12_flagship_v1";
    private static final String KEY_FILM_TAGS = "film_play_tags_json";
    private static final String KEY_NGS_EVENTS = "ngs_spray_events_json";
    private static final String KEY_TOURNEY_STATE = "tournament_director_json";
    private static final String CLOUD_TOURNEY_API = "https://sideline-family.cloud.run/api/tournament-hub";

    private static final int GOLD = 0xFFFCC934;
    private static final int GOLD_DARK_FG = 0xFF10161E;
    private static final int EMERALD = 0xFF50E39A;
    private static final int CRIMSON = 0xFFFF5C6C;
    private static final int SKY = 0xFF38BDF8;
    private static final int DEEP_SURFACE = 0xFF070B10;
    private static final int CARD_SURFACE = 0xFF0F1722;

    private static final ExecutorService IO_POOL = Executors.newSingleThreadExecutor();
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    public interface VideoPickedListener {
        void onVideoUriPicked(Uri uri);
    }

    public interface TournamentMatchupCallback {
        void onLoadTournamentMatchup(
                String title, String awayName, String homeName, int awayScore, int homeScore);
    }

    private static VideoPickedListener activeVideoPickedListener = null;

    private Wave12FlagshipSuite() {}

    public static boolean handleActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode != REQ_WAVE12_PICK_VIDEO) return false;
        if (resultCode == Activity.RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            if (activeVideoPickedListener != null) {
                activeVideoPickedListener.onVideoUriPicked(uri);
            }
        }
        return true;
    }

    private static int dp(Context ctx, float val) {
        return Math.round(
                TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP, val, ctx.getResources().getDisplayMetrics()));
    }

    private static GradientDrawable roundedBg(int fill, int strokeColor, float radiusDp, Context ctx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fill);
        gd.setCornerRadius(dp(ctx, radiusDp));
        if (strokeColor != 0) {
            gd.setStroke(dp(ctx, 1f), strokeColor);
        }
        return gd;
    }

    private static TextView makePillBtn(
            Context ctx, String text, int bg, int fg, View.OnClickListener click) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(fg);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(ctx, 12), dp(ctx, 8), dp(ctx, 12), dp(ctx, 8));
        tv.setBackground(roundedBg(bg, 0x33FFFFFF, 999f, ctx));
        if (click != null) tv.setOnClickListener(click);
        return tv;
    }

    private static Dialog createBottomSheetDialog(Activity activity, String title, String subtitle) {
        final Dialog dlg = new Dialog(activity);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout outer = new LinearLayout(activity);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setBackground(roundedBg(DEEP_SURFACE, 0x33FFFFFF, 22f, activity));
        outer.setPadding(dp(activity, 16), dp(activity, 14), dp(activity, 16), dp(activity, 16));

        LinearLayout hdr = new LinearLayout(activity);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout titleCol = new LinearLayout(activity);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        titleCol.setLayoutParams(
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvTitle = new TextView(activity);
        tvTitle.setText(title);
        tvTitle.setTextColor(Color.WHITE);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
        ProStudioUi.applyTabularDisplay(tvTitle, 0.02f);
        titleCol.addView(tvTitle);

        if (subtitle != null && !subtitle.isEmpty()) {
            TextView tvSub = new TextView(activity);
            tvSub.setText(subtitle);
            tvSub.setTextColor(0xFF93A5B8);
            tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            titleCol.addView(tvSub);
        }
        hdr.addView(titleCol);

        TextView btnClose =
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
                        });
        hdr.addView(btnClose);
        outer.addView(hdr);

        View divider = new View(activity);
        LinearLayout.LayoutParams dlp =
                new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 1));
        dlp.topMargin = dp(activity, 10);
        dlp.bottomMargin = dp(activity, 10);
        divider.setLayoutParams(dlp);
        divider.setBackgroundColor(0x22FFFFFF);
        outer.addView(divider);

        ScrollView scroll = new ScrollView(activity);
        scroll.setTag("sheet_scroll_host");
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setTag("sheet_body_host");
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

    private static LinearLayout getSheetBody(Dialog dlg) {
        return (LinearLayout) dlg.getWindow().getDecorView().findViewWithTag("sheet_body_host");
    }

    private static Uri saveAndShareBitmapPng(
            Activity activity, Bitmap bmp, String prefix, String shareTitle) {
        if (bmp == null) return null;
        String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        String filename = prefix + "_" + stamp + ".png";
        ContentResolver resolver = activity.getContentResolver();
        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME, filename);
        values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
        if (Build.VERSION.SDK_INT >= 29) {
            values.put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    Environment.DIRECTORY_PICTURES + "/SidelineFamily");
            values.put(MediaStore.Images.Media.IS_PENDING, 1);
        }
        Uri uri = null;
        try {
            uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            if (uri == null) return null;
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
            return uri;
        } catch (Exception e) {
            Toast.makeText(activity, "Saved PNG to Pictures/SidelineFamily", Toast.LENGTH_SHORT)
                    .show();
            return uri;
        }
    }

    private static String formatTenthsTimestamp(int ms) {
        int safe = Math.max(0, ms);
        int mins = safe / 60000;
        int secs = (safe % 60000) / 1000;
        int tenths = (safe % 1000) / 100;
        return String.format(Locale.US, "%d:%02d.%d", mins, secs, tenths);
    }

    // =========================================================================
    // 1. HUDL-STYLE FILM ROOM, SLOW-MO SCRUBBER & CANVAS TELESTRATOR
    // =========================================================================

    private static final class TelestratorStroke {
        final String tool; // "arrow" | "circle" | "freehand"
        final int color;
        final List< float[] > pts = new ArrayList<>();

        TelestratorStroke(String tool, int color) {
            this.tool = tool;
            this.color = color;
        }
    }

    private static final class TelestratorOverlayView extends View {
        String activeTool = "arrow";
        int activeColor = GOLD;
        boolean hasLoadedVideo = false;
        final List<TelestratorStroke> strokes = new ArrayList<>();
        TelestratorStroke inFlight = null;
        Runnable onTouchPauseVideo = null;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        TelestratorOverlayView(Context ctx) {
            super(ctx);
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            int w = Math.max(1, getWidth());
            int h = Math.max(1, getHeight());
            float nx = Math.max(0f, Math.min(1f, event.getX() / w));
            float ny = Math.max(0f, Math.min(1f, event.getY() / h));

            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                if (onTouchPauseVideo != null) onTouchPauseVideo.run();
                inFlight = new TelestratorStroke(activeTool, activeColor);
                inFlight.pts.add(new float[] {nx, ny});
                invalidate();
                return true;
            } else if (action == MotionEvent.ACTION_MOVE && inFlight != null) {
                if ("freehand".equals(inFlight.tool)) {
                    inFlight.pts.add(new float[] {nx, ny});
                } else {
                    if (inFlight.pts.size() == 1) inFlight.pts.add(new float[] {nx, ny});
                    else inFlight.pts.set(1, new float[] {nx, ny});
                }
                invalidate();
                return true;
            } else if ((action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL)
                    && inFlight != null) {
                if (inFlight.pts.size() >= 2 || "freehand".equals(inFlight.tool)) {
                    strokes.add(inFlight);
                }
                inFlight = null;
                invalidate();
                return true;
            }
            return super.onTouchEvent(event);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            int w = getWidth();
            int h = getHeight();
            if (!hasLoadedVideo) {
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0xFF09141E);
                canvas.drawRect(0, 0, w, h, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(dp(getContext(), 1.2f));
                paint.setColor(0x22FFFFFF);
                for (int i = 1; i < 10; i++) {
                    float x = (w * i) / 10f;
                    canvas.drawLine(x, 0, x, h, paint);
                }
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0x99B6C4D4);
                paint.setTextSize(dp(getContext(), 12.5f));
                paint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText(
                        "Load Sideline Video Clip or Telestrate Directly on Chalkboard",
                        w / 2f,
                        h / 2f,
                        paint);
                paint.setTextAlign(Paint.Align.LEFT);
            }
            drawStrokesOntoCanvas(canvas, w, h, strokes, inFlight, getContext());
        }

        static void drawStrokesOntoCanvas(
                Canvas canvas,
                int w,
                int h,
                List<TelestratorStroke> list,
                TelestratorStroke current,
                Context ctx) {
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
            float strokePx = Math.max(6f, w * 0.0065f);

            List<TelestratorStroke> all = new ArrayList<>(list);
            if (current != null) all.add(current);

            for (TelestratorStroke st : all) {
                if (st.pts.isEmpty()) continue;
                p.setColor(st.color);
                p.setStrokeWidth(strokePx);
                p.setStyle(Paint.Style.STROKE);

                if ("freehand".equals(st.tool)) {
                    Path path = new Path();
                    for (int i = 0; i < st.pts.size(); i++) {
                        float px = st.pts.get(i)[0] * w;
                        float py = st.pts.get(i)[1] * h;
                        if (i == 0) path.moveTo(px, py);
                        else path.lineTo(px, py);
                    }
                    canvas.drawPath(path, p);
                } else if ("arrow".equals(st.tool) && st.pts.size() >= 2) {
                    float x0 = st.pts.get(0)[0] * w;
                    float y0 = st.pts.get(0)[1] * h;
                    float x1 = st.pts.get(st.pts.size() - 1)[0] * w;
                    float y1 = st.pts.get(st.pts.size() - 1)[1] * h;
                    canvas.drawLine(x0, y0, x1, y1, p);

                    double ang = Math.atan2(y1 - y0, x1 - x0);
                    float head = Math.max(dp(ctx, 13), w * 0.026f);
                    Path tri = new Path();
                    tri.moveTo(x1, y1);
                    tri.lineTo(
                            (float) (x1 - head * Math.cos(ang - Math.PI / 6.0)),
                            (float) (y1 - head * Math.sin(ang - Math.PI / 6.0)));
                    tri.lineTo(
                            (float) (x1 - head * Math.cos(ang + Math.PI / 6.0)),
                            (float) (y1 - head * Math.sin(ang + Math.PI / 6.0)));
                    tri.close();
                    p.setStyle(Paint.Style.FILL);
                    canvas.drawPath(tri, p);
                } else if ("circle".equals(st.tool) && st.pts.size() >= 2) {
                    float x0 = st.pts.get(0)[0] * w;
                    float y0 = st.pts.get(0)[1] * h;
                    float x1 = st.pts.get(st.pts.size() - 1)[0] * w;
                    float y1 = st.pts.get(st.pts.size() - 1)[1] * h;
                    RectF oval =
                            new RectF(
                                    Math.min(x0, x1),
                                    Math.min(y0, y1),
                                    Math.max(x0, x1),
                                    Math.max(y0, y1));
                    canvas.drawOval(oval, p);
                }
            }
        }
    }

    public static void showFilmRoomTelestratorSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final Dialog dlg =
                createBottomSheetDialog(
                        activity,
                        "HUDL-STYLE FILM ROOM & TELESTRATOR",
                        (game.awayName + " vs " + game.homeName) + " • Slow-Mo & Snap Timestamp Index");
        final LinearLayout body = getSheetBody(dlg);

        final SharedPreferences prefs =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        final String gameTagKey =
                (game.sqliteId > 0 ? ("g_" + game.sqliteId) : ("draft_" + game.title));

        final Uri[] activeVideoUri = new Uri[] {null};
        final MediaPlayer[] activeMp = new MediaPlayer[] {null};
        final float[] activeSpeed = new float[] {1.0f};

        // Top action row
        LinearLayout topRow = new LinearLayout(activity);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView btnLoadClip =
                makePillBtn(
                        activity,
                        "Load Sideline Video",
                        GOLD,
                        GOLD_DARK_FG,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                                pick.addCategory(Intent.CATEGORY_OPENABLE);
                                pick.setType("video/*");
                                pick.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                                activity.startActivityForResult(pick, REQ_WAVE12_PICK_VIDEO);
                            }
                        });
        topRow.addView(btnLoadClip);

        View topSpacer = new View(activity);
        topRow.addView(topSpacer, new LinearLayout.LayoutParams(dp(activity, 8), 1));

        final FrameLayout stage = new FrameLayout(activity);
        stage.setBackground(roundedBg(0xFF05080C, 0x33FFFFFF, 14f, activity));
        LinearLayout.LayoutParams stageLp =
                new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 215));
        stageLp.topMargin = dp(activity, 8);
        stageLp.bottomMargin = dp(activity, 8);

        final VideoView videoView = new VideoView(activity);
        FrameLayout.LayoutParams vLp =
                new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        Gravity.CENTER);
        stage.addView(videoView, vLp);

        final TelestratorOverlayView telestrator = new TelestratorOverlayView(activity);
        stage.addView(
                telestrator,
                new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        TextView btnExportPng =
                makePillBtn(
                        activity,
                        "Export Frame .PNG",
                        0xFF17362A,
                        EMERALD,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                if (videoView.isPlaying()) videoView.pause();
                                int outW = 1280;
                                int outH = 720;
                                Bitmap out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888);
                                Canvas c = new Canvas(out);
                                c.drawColor(0xFF070B10);

                                if (activeVideoUri[0] != null) {
                                    MediaMetadataRetriever mmr = new MediaMetadataRetriever();
                                    try {
                                        mmr.setDataSource(activity, activeVideoUri[0]);
                                        long us = Math.max(0L, videoView.getCurrentPosition()) * 1000L;
                                        Bitmap frame =
                                                mmr.getFrameAtTime(
                                                        us, MediaMetadataRetriever.OPTION_CLOSEST);
                                        if (frame != null) {
                                            float scale =
                                                    Math.min(
                                                            outW / (float) frame.getWidth(),
                                                            outH / (float) frame.getHeight());
                                            float dw = frame.getWidth() * scale;
                                            float dh = frame.getHeight() * scale;
                                            RectF dst =
                                                    new RectF(
                                                            (outW - dw) / 2f,
                                                            (outH - dh) / 2f,
                                                            (outW + dw) / 2f,
                                                            (outH + dh) / 2f);
                                            c.drawBitmap(frame, null, dst, null);
                                        }
                                    } catch (Throwable ignored) {
                                    } finally {
                                        try {
                                            mmr.release();
                                        } catch (Throwable ignored) {
                                        }
                                    }
                                }
                                TelestratorOverlayView.drawStrokesOntoCanvas(
                                        c, outW, outH, telestrator.strokes, null, activity);

                                Paint barP = new Paint(Paint.ANTI_ALIAS_FLAG);
                                barP.setColor(0xDD070B10);
                                c.drawRoundRect(
                                        new RectF(28, outH - 76, outW - 28, outH - 22), 12, 12, barP);
                                barP.setColor(GOLD);
                                barP.setTypeface(Typeface.DEFAULT_BOLD);
                                barP.setTextSize(23f);
                                c.drawText(
                                        "SIDELINE FILM ROOM  •  "
                                                + game.awayName
                                                + " "
                                                + game.awayScore
                                                + " - "
                                                + game.homeScore
                                                + " "
                                                + game.homeName
                                                + "  •  "
                                                + formatTenthsTimestamp(
                                                        videoView.getCurrentPosition()),
                                        48f,
                                        outH - 41f,
                                        barP);

                                saveAndShareBitmapPng(
                                        activity,
                                        out,
                                        "SidelineFilmRoom",
                                        "Sideline Family Telestrator Breakdown");
                            }
                        });
        topRow.addView(btnExportPng);
        body.addView(topRow);
        body.addView(stage, stageLp);

        // Transport + Scrubber card
        LinearLayout transportCard = new LinearLayout(activity);
        transportCard.setOrientation(LinearLayout.VERTICAL);
        transportCard.setBackground(roundedBg(CARD_SURFACE, 0x22FFFFFF, 12f, activity));
        transportCard.setPadding(dp(activity, 10), dp(activity, 10), dp(activity, 10), dp(activity, 10));

        LinearLayout scrubRow = new LinearLayout(activity);
        scrubRow.setOrientation(LinearLayout.HORIZONTAL);
        scrubRow.setGravity(Gravity.CENTER_VERTICAL);

        final TextView btnPlayPause =
                makePillBtn(activity, "Play", GOLD, GOLD_DARK_FG, null);
        scrubRow.addView(btnPlayPause);

        TextView btnStepBack =
                makePillBtn(
                        activity,
                        "-0.1s",
                        0xFF1B2838,
                        Color.WHITE,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                if (activeVideoUri[0] == null) return;
                                if (videoView.isPlaying()) videoView.pause();
                                videoView.seekTo(Math.max(0, videoView.getCurrentPosition() - 100));
                                btnPlayPause.setText("Play");
                            }
                        });
        LinearLayout.LayoutParams sbLp =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sbLp.leftMargin = dp(activity, 6);
        scrubRow.addView(btnStepBack, sbLp);

        TextView btnStepFwd =
                makePillBtn(
                        activity,
                        "+0.1s",
                        0xFF1B2838,
                        Color.WHITE,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                if (activeVideoUri[0] == null) return;
                                if (videoView.isPlaying()) videoView.pause();
                                int dur = Math.max(100, videoView.getDuration());
                                videoView.seekTo(
                                        Math.min(dur, videoView.getCurrentPosition() + 100));
                                btnPlayPause.setText("Play");
                            }
                        });
        scrubRow.addView(btnStepFwd, sbLp);

        final SeekBar seekBar = new SeekBar(activity);
        seekBar.setMax(1000);
        LinearLayout.LayoutParams skLp =
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        scrubRow.addView(seekBar, skLp);

        final TextView tvTime = new TextView(activity);
        tvTime.setText("0:00.0");
        tvTime.setTextColor(GOLD);
        tvTime.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        ProStudioUi.applyTabularSans(tvTime, 0.02f);
        scrubRow.addView(tvTime);
        transportCard.addView(scrubRow);

        // Speed & Telestrator Ink Strip
        HorizontalScrollView toolScroll = new HorizontalScrollView(activity);
        toolScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout toolRow = new LinearLayout(activity);
        toolRow.setOrientation(LinearLayout.HORIZONTAL);
        toolRow.setPadding(0, dp(activity, 8), 0, 0);

        final float[] speeds = new float[] {0.25f, 0.5f, 1.0f, 1.5f};
        final String[] speedLabels = new String[] {"0.25x", "0.5x", "1.0x", "1.5x"};
        final List<TextView> speedBtns = new ArrayList<>();
        for (int i = 0; i < speeds.length; i++) {
            final float sp = speeds[i];
            final TextView b =
                    makePillBtn(
                            activity,
                            speedLabels[i],
                            sp == 1.0f ? GOLD : 0xFF1B2838,
                            sp == 1.0f ? GOLD_DARK_FG : Color.WHITE,
                            null);
            speedBtns.add(b);
            b.setOnClickListener(
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            activeSpeed[0] = sp;
                            for (int k = 0; k < speedBtns.size(); k++) {
                                boolean sel = speeds[k] == sp;
                                speedBtns
                                        .get(k)
                                        .setBackground(
                                                roundedBg(
                                                        sel ? GOLD : 0xFF1B2838,
                                                        0x33FFFFFF,
                                                        999f,
                                                        activity));
                                speedBtns.get(k).setTextColor(sel ? GOLD_DARK_FG : Color.WHITE);
                            }
                            if (activeMp[0] != null) {
                                try {
                                    PlaybackParams params = activeMp[0].getPlaybackParams();
                                    params.setSpeed(sp);
                                    activeMp[0].setPlaybackParams(params);
                                } catch (Throwable ignored) {
                                }
                            }
                        }
                    });
            LinearLayout.LayoutParams lp =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(activity, 5);
            toolRow.addView(b, lp);
        }

        final String[] tools = new String[] {"arrow", "circle", "freehand"};
        final String[] toolNames = new String[] {"Arrow", "Spotlight", "Freehand"};
        final List<TextView> toolBtns = new ArrayList<>();
        for (int i = 0; i < tools.length; i++) {
            final String tKey = tools[i];
            final TextView b =
                    makePillBtn(
                            activity,
                            toolNames[i],
                            i == 0 ? 0xFF1E3A5F : 0xFF1B2838,
                            i == 0 ? SKY : Color.WHITE,
                            null);
            toolBtns.add(b);
            b.setOnClickListener(
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            telestrator.activeTool = tKey;
                            for (int k = 0; k < toolBtns.size(); k++) {
                                boolean sel = tools[k].equals(tKey);
                                toolBtns.get(k)
                                        .setBackground(
                                                roundedBg(
                                                        sel ? 0xFF1E3A5F : 0xFF1B2838,
                                                        0x33FFFFFF,
                                                        999f,
                                                        activity));
                                toolBtns.get(k).setTextColor(sel ? SKY : Color.WHITE);
                            }
                        }
                    });
            LinearLayout.LayoutParams lp =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(activity, 5);
            toolRow.addView(b, lp);
        }

        final int[] inkColors = new int[] {GOLD, CRIMSON, SKY};
        final String[] inkLabels = new String[] {"Gold Ink", "Red Ink", "Sky Ink"};
        for (int i = 0; i < inkColors.length; i++) {
            final int col = inkColors[i];
            TextView b =
                    makePillBtn(
                            activity,
                            inkLabels[i],
                            0xFF141E2B,
                            col,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    telestrator.activeColor = col;
                                }
                            });
            LinearLayout.LayoutParams lp =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(activity, 5);
            toolRow.addView(b, lp);
        }

        TextView btnUndo =
                makePillBtn(
                        activity,
                        "Undo",
                        0xFF1B2838,
                        Color.WHITE,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                if (!telestrator.strokes.isEmpty()) {
                                    telestrator.strokes.remove(telestrator.strokes.size() - 1);
                                    telestrator.invalidate();
                                }
                            }
                        });
        LinearLayout.LayoutParams uLp =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        uLp.rightMargin = dp(activity, 5);
        toolRow.addView(btnUndo, uLp);

        TextView btnClear =
                makePillBtn(
                        activity,
                        "Clear Ink",
                        0xFF331820,
                        0xFFFFB4AB,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                telestrator.strokes.clear();
                                telestrator.invalidate();
                            }
                        });
        toolRow.addView(btnClear);
        toolScroll.addView(toolRow);
        transportCard.addView(toolScroll);
        body.addView(transportCard);

        // Video <-> Play Log Timestamp Index
        LinearLayout playSection = new LinearLayout(activity);
        playSection.setOrientation(LinearLayout.VERTICAL);
        playSection.setBackground(roundedBg(CARD_SURFACE, 0x22FFFFFF, 12f, activity));
        playSection.setPadding(dp(activity, 12), dp(activity, 10), dp(activity, 12), dp(activity, 10));
        LinearLayout.LayoutParams psLp =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        psLp.topMargin = dp(activity, 10);

        TextView playHdr = new TextView(activity);
        playHdr.setText(
                "PLAY-BY-PLAY VIDEO TIMESTAMP INDEX (" + game.plays.size() + " LOGGED PLAYS)");
        playHdr.setTextColor(EMERALD);
        playHdr.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        ProStudioUi.applyMicroLabel(playHdr);
        playSection.addView(playHdr);

        final LinearLayout playListContainer = new LinearLayout(activity);
        playListContainer.setOrientation(LinearLayout.VERTICAL);
        playListContainer.setPadding(0, dp(activity, 6), 0, 0);
        playSection.addView(playListContainer);
        body.addView(playSection, psLp);

        final Runnable renderPlaysIndex =
                new Runnable() {
                    @Override
                    public void run() {
                        playListContainer.removeAllViews();
                        if (game.plays.isEmpty()) {
                            TextView empty = new TextView(activity);
                            empty.setText(
                                    "No plays logged in active game yet — score or log snaps on the Scoreboard tab to bind video timestamps.");
                            empty.setTextColor(0xFF93A5B8);
                            empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
                            playListContainer.addView(empty);
                            return;
                        }
                        JSONObject allTags;
                        try {
                            allTags = new JSONObject(prefs.getString(KEY_FILM_TAGS, "{}"));
                        } catch (Exception e) {
                            allTags = new JSONObject();
                        }
                        final JSONObject gameTags =
                                allTags.optJSONObject(gameTagKey) != null
                                        ? allTags.optJSONObject(gameTagKey)
                                        : new JSONObject();

                        for (int i = 0; i < game.plays.size(); i++) {
                            final int idx = i;
                            final GameState.PlayEntry pl = game.plays.get(i);
                            final String pKey = "p_" + idx;
                            final int taggedMs = gameTags.optInt(pKey, -1);

                            LinearLayout row = new LinearLayout(activity);
                            row.setOrientation(LinearLayout.HORIZONTAL);
                            row.setGravity(Gravity.CENTER_VERTICAL);
                            row.setPadding(
                                    dp(activity, 8),
                                    dp(activity, 7),
                                    dp(activity, 8),
                                    dp(activity, 7));
                            row.setBackground(roundedBg(0xFF141F2E, 0x18FFFFFF, 9f, activity));
                            LinearLayout.LayoutParams rLp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            rLp.topMargin = dp(activity, 5);

                            LinearLayout copy = new LinearLayout(activity);
                            copy.setOrientation(LinearLayout.VERTICAL);
                            copy.setLayoutParams(
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            TextView t1 = new TextView(activity);
                            t1.setText(
                                    pl.teamName
                                            + " • "
                                            + pl.label
                                            + (pl.player.isEmpty() ? "" : (" (" + pl.player + ")")));
                            t1.setTextColor(Color.WHITE);
                            t1.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
                            t1.setTypeface(Typeface.DEFAULT_BOLD);
                            copy.addView(t1);

                            TextView t2 = new TextView(activity);
                            t2.setText(pl.periodLabel + " " + pl.time + " • " + pl.awayScore + "-" + pl.homeScore);
                            t2.setTextColor(0xFF93A5B8);
                            t2.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
                            copy.addView(t2);
                            row.addView(copy);

                            if (taggedMs >= 0) {
                                TextView btnSeek =
                                        makePillBtn(
                                                activity,
                                                "▶ " + formatTenthsTimestamp(taggedMs),
                                                GOLD,
                                                GOLD_DARK_FG,
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        if (videoView.isPlaying()) videoView.pause();
                                                        videoView.seekTo(taggedMs);
                                                        btnPlayPause.setText("Play");
                                                    }
                                                });
                                LinearLayout.LayoutParams skBtnLp =
                                        new LinearLayout.LayoutParams(
                                                ViewGroup.LayoutParams.WRAP_CONTENT,
                                                ViewGroup.LayoutParams.WRAP_CONTENT);
                                skBtnLp.rightMargin = dp(activity, 5);
                                row.addView(btnSeek, skBtnLp);
                            }

                            TextView btnTag =
                                    makePillBtn(
                                            activity,
                                            taggedMs >= 0 ? "Re-Tag" : "Tag Time",
                                            0xFF1B2838,
                                            Color.WHITE,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    int curPos = Math.max(0, videoView.getCurrentPosition());
                                                    try {
                                                        JSONObject root =
                                                                new JSONObject(
                                                                        prefs.getString(
                                                                                KEY_FILM_TAGS, "{}"));
                                                        JSONObject gObj =
                                                                root.optJSONObject(gameTagKey);
                                                        if (gObj == null) gObj = new JSONObject();
                                                        gObj.put(pKey, curPos);
                                                        root.put(gameTagKey, gObj);
                                                        prefs.edit()
                                                                .putString(
                                                                        KEY_FILM_TAGS,
                                                                        root.toString())
                                                                .apply();
                                                        Toast.makeText(
                                                                        activity,
                                                                        "Tagged snap at "
                                                                                + formatTenthsTimestamp(
                                                                                        curPos),
                                                                        Toast.LENGTH_SHORT)
                                                                .show();
                                                    } catch (Exception ignored) {
                                                    }
                                                    run();
                                                }
                                            });
                            row.addView(btnTag);
                            playListContainer.addView(row, rLp);
                        }
                    }
                };
        renderPlaysIndex.run();

        telestrator.onTouchPauseVideo =
                new Runnable() {
                    @Override
                    public void run() {
                        if (videoView.isPlaying()) {
                            videoView.pause();
                            btnPlayPause.setText("Play");
                        }
                    }
                };

        videoView.setOnPreparedListener(
                new MediaPlayer.OnPreparedListener() {
                    @Override
                    public void onPrepared(MediaPlayer mp) {
                        activeMp[0] = mp;
                        try {
                            PlaybackParams p = mp.getPlaybackParams();
                            p.setSpeed(activeSpeed[0]);
                            mp.setPlaybackParams(p);
                        } catch (Throwable ignored) {
                        }
                        videoView.seekTo(1);
                    }
                });

        btnPlayPause.setOnClickListener(
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (activeVideoUri[0] == null) {
                            Toast.makeText(
                                            activity,
                                            "Tap 'Load Sideline Video' first to open a clip.",
                                            Toast.LENGTH_SHORT)
                                    .show();
                            return;
                        }
                        if (videoView.isPlaying()) {
                            videoView.pause();
                            btnPlayPause.setText("Play");
                        } else {
                            videoView.start();
                            if (activeMp[0] != null) {
                                try {
                                    PlaybackParams p = activeMp[0].getPlaybackParams();
                                    p.setSpeed(activeSpeed[0]);
                                    activeMp[0].setPlaybackParams(p);
                                } catch (Throwable ignored) {
                                }
                            }
                            btnPlayPause.setText("Pause");
                        }
                    }
                });

        seekBar.setOnSeekBarChangeListener(
                new SeekBar.OnSeekBarChangeListener() {
                    @Override
                    public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                        if (fromUser && activeVideoUri[0] != null) {
                            int dur = Math.max(1, videoView.getDuration());
                            int target = (int) ((progress / 1000f) * dur);
                            videoView.seekTo(target);
                            tvTime.setText(formatTenthsTimestamp(target));
                        }
                    }

                    @Override
                    public void onStartTrackingTouch(SeekBar sb) {
                        if (videoView.isPlaying()) {
                            videoView.pause();
                            btnPlayPause.setText("Play");
                        }
                    }

                    @Override
                    public void onStopTrackingTouch(SeekBar sb) {}
                });

        final Runnable ticker =
                new Runnable() {
                    @Override
                    public void run() {
                        if (!dlg.isShowing()) return;
                        if (activeVideoUri[0] != null) {
                            int cur = Math.max(0, videoView.getCurrentPosition());
                            int dur = Math.max(1, videoView.getDuration());
                            tvTime.setText(formatTenthsTimestamp(cur));
                            seekBar.setProgress(Math.min(1000, (int) ((cur * 1000L) / dur)));
                        }
                        MAIN_HANDLER.postDelayed(this, 100L);
                    }
                };

        activeVideoPickedListener =
                new VideoPickedListener() {
                    @Override
                    public void onVideoUriPicked(Uri uri) {
                        activeVideoUri[0] = uri;
                        telestrator.hasLoadedVideo = true;
                        telestrator.invalidate();
                        videoView.setVideoURI(uri);
                        Toast.makeText(
                                        activity,
                                        "Loaded sideline video — scrub or draw telestrator lines!",
                                        Toast.LENGTH_SHORT)
                                .show();
                    }
                };

        dlg.setOnDismissListener(
                new DialogInterface.OnDismissListener() {
                    @Override
                    public void onDismiss(DialogInterface dialog) {
                        activeVideoPickedListener = null;
                        try {
                            videoView.stopPlayback();
                        } catch (Throwable ignored) {
                        }
                    }
                });

        dlg.show();
        MAIN_HANDLER.postDelayed(ticker, 120L);
    }

    // =========================================================================
    // 2. NEXT-GEN STATS 2D QB PASS SPRAY CHART & 7-GAP O-LINE RUN HEATMAP
    // =========================================================================

    private static final String[] DEPTH_IDS = {"deep", "int", "short", "behind"};
    private static final String[] DEPTH_LABELS = {"20+ YDS", "10-19 YDS", "0-9 YDS", "BEHIND LOS"};
    private static final String[] LANE_IDS = {"L", "M", "R"};
    private static final String[] LANE_LABELS = {"LEFT", "MID", "RIGHT"};
    private static final String[] GAP_IDS = {"LE", "LC", "LB", "A", "RB", "RC", "RE"};
    private static final String[] GAP_LABELS = {
        "L-Edge", "L-C", "L-B", "A-Gap", "R-B", "R-C", "R-Edge"
    };

    private static JSONArray loadNgsArray(Context ctx) {
        try {
            return new JSONArray(
                    ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                            .getString(KEY_NGS_EVENTS, "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    private static void saveNgsArray(Context ctx, JSONArray arr) {
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_NGS_EVENTS, arr.toString())
                .apply();
    }

    private static Bitmap renderNgsSprayBitmap(
            Context ctx, List<JSONObject> sideEvents, String teamName, int accentColor) {
        int W = 1080;
        int H = 720;
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(0xFF07111A);

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xFF0D1824);
        c.drawRect(0, 0, W, 86, p);
        p.setColor(accentColor);
        c.drawRect(0, 0, 14, 86, p);

        int passAtt = 0;
        int passCmp = 0;
        int passYds = 0;
        int rushCar = 0;
        int rushYds = 0;
        for (JSONObject ev : sideEvents) {
            if ("pass".equals(ev.optString("kind"))) {
                passAtt++;
                String out = ev.optString("outcome");
                if ("comp".equals(out) || "td".equals(out)) {
                    passCmp++;
                    passYds += ev.optInt("yards", 0);
                }
            } else if ("run".equals(ev.optString("kind"))) {
                rushCar++;
                rushYds += ev.optInt("yards", 0);
            }
        }

        p.setColor(Color.WHITE);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setTextSize(25f);
        c.drawText(
                teamName.toUpperCase(Locale.US) + "  •  NEXT-GEN 2D PASS SPRAY & RUN-GAP HEATMAP",
                30f,
                38f,
                p);

        p.setColor(0xFF93A5B8);
        p.setTextSize(18f);
        String passSummary =
                passAtt == 0
                        ? "PASS: — (0 snaps charted)"
                        : String.format(
                                Locale.US,
                                "PASS: %d/%d (%d%%) • %d YDS",
                                passCmp,
                                passAtt,
                                Math.round((passCmp * 100f) / passAtt),
                                passYds);
        String runSummary =
                rushCar == 0
                        ? "RUN: — (0 carries charted)"
                        : String.format(
                                Locale.US,
                                "RUN: %d CAR • %d YDS (%.1f YPC)",
                                rushCar,
                                rushYds,
                                rushYds / (float) rushCar);
        c.drawText(passSummary + "    |    " + runSummary, 30f, 68f, p);

        float turfX = 32f;
        float turfY = 104f;
        float turfW = W - 64f;
        float turfH = 420f;
        float colW = turfW / 3f;
        float rowH = turfH / 4f;

        for (int r = 0; r < 4; r++) {
            for (int col = 0; col < 3; col++) {
                String zKey = DEPTH_IDS[r] + "_" + LANE_IDS[col];
                int att = 0;
                int cmp = 0;
                int yds = 0;
                int tds = 0;
                int ints = 0;
                for (JSONObject ev : sideEvents) {
                    if ("pass".equals(ev.optString("kind"))
                            && zKey.equals(ev.optString("zone"))) {
                        att++;
                        String out = ev.optString("outcome");
                        if ("comp".equals(out) || "td".equals(out)) {
                            cmp++;
                            yds += ev.optInt("yards", 0);
                        }
                        if ("td".equals(out)) tds++;
                        if ("int".equals(out)) ints++;
                    }
                }

                float x = turfX + col * colW;
                float y = turfY + r * rowH;
                RectF box = new RectF(x + 3, y + 3, x + colW - 3, y + rowH - 3);
                int fill = 0xFF0E2319;
                if (att > 0) {
                    float pct = cmp / (float) att;
                    if (pct >= 0.65f) fill = 0xFF194B34;
                    else if (pct >= 0.40f) fill = 0xFF473C14;
                    else fill = 0xFF481C22;
                }
                p.setStyle(Paint.Style.FILL);
                p.setColor(fill);
                c.drawRoundRect(box, 10f, 10f, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2f);
                p.setColor(0x28FFFFFF);
                c.drawRoundRect(box, 10f, 10f, p);

                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFF9DB2C7);
                p.setTextSize(14f);
                c.drawText(LANE_LABELS[col] + " • " + DEPTH_LABELS[r], x + 14f, y + 25f, p);

                p.setTextAlign(Paint.Align.CENTER);
                if (att == 0) {
                    p.setColor(0x44FFFFFF);
                    p.setTextSize(24f);
                    c.drawText("—", x + colW / 2f, y + 66f, p);
                } else {
                    p.setColor(Color.WHITE);
                    p.setTextSize(26f);
                    c.drawText(
                            cmp + "/" + att + " (" + Math.round((cmp * 100f) / att) + "%)",
                            x + colW / 2f,
                            y + 60f,
                            p);
                    p.setColor(GOLD);
                    p.setTextSize(16f);
                    String detail =
                            yds
                                    + " yds"
                                    + (tds > 0 ? (" • " + tds + " TD") : "")
                                    + (ints > 0 ? (" • " + ints + " INT") : "");
                    c.drawText(detail, x + colW / 2f, y + 86f, p);
                }
                p.setTextAlign(Paint.Align.LEFT);
            }
        }

        // Line of Scrimmage highlight
        float losY = turfY + rowH * 3f;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(4f);
        p.setColor(SKY);
        c.drawLine(turfX, losY, turfX + turfW, losY, p);

        // 7-Gap O-Line Run Heatmap
        p.setStyle(Paint.Style.FILL);
        p.setColor(GOLD);
        p.setTextSize(16f);
        c.drawText("OFFENSIVE LINE 7-GAP RUN EFFICIENCY", turfX, 554f, p);

        float gapW = turfW / 7f;
        for (int g = 0; g < 7; g++) {
            String gId = GAP_IDS[g];
            int car = 0;
            int yds = 0;
            for (JSONObject ev : sideEvents) {
                if ("run".equals(ev.optString("kind")) && gId.equals(ev.optString("gap"))) {
                    car++;
                    yds += ev.optInt("yards", 0);
                }
            }
            float gx = turfX + g * gapW;
            RectF gBox = new RectF(gx + 3, 566f, gx + gapW - 3, 696f);
            int gFill = 0xFF121D2B;
            if (car > 0) {
                float ypc = yds / (float) car;
                if (ypc >= 5.0f) gFill = 0xFF194B34;
                else if (ypc >= 3.2f) gFill = 0xFF473C14;
                else gFill = 0xFF481C22;
            }
            p.setStyle(Paint.Style.FILL);
            p.setColor(gFill);
            c.drawRoundRect(gBox, 10f, 10f, p);
            p.setStyle(Paint.Style.STROKE);
            p.setColor(0x28FFFFFF);
            c.drawRoundRect(gBox, 10f, 10f, p);

            p.setStyle(Paint.Style.FILL);
            p.setTextAlign(Paint.Align.CENTER);
            p.setColor(0xFFE5EEF8);
            p.setTextSize(15f);
            c.drawText(GAP_LABELS[g], gx + gapW / 2f, 594f, p);

            if (car == 0) {
                p.setColor(0x44FFFFFF);
                p.setTextSize(22f);
                c.drawText("—", gx + gapW / 2f, 642f, p);
            } else {
                p.setColor(Color.WHITE);
                p.setTextSize(21f);
                c.drawText(
                        String.format(Locale.US, "%.1f YPC", yds / (float) car),
                        gx + gapW / 2f,
                        636f,
                        p);
                p.setColor(GOLD);
                p.setTextSize(14f);
                c.drawText(car + " car • " + yds + "y", gx + gapW / 2f, 666f, p);
            }
            p.setTextAlign(Paint.Align.LEFT);
        }
        return bmp;
    }

    public static void showNextGenSprayAndRunGapSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final Dialog dlg =
                createBottomSheetDialog(
                        activity,
                        "NEXT-GEN 2D PASS SPRAY & RUN-GAP HEATMAP",
                        "12 Pass Turf Zones + 7 O-Line Run Gaps • Zero pre-filled stats");
        final LinearLayout body = getSheetBody(dlg);

        final String[] activeSide = new String[] {"away".equals(game.possession) ? "away" : "home"};
        final String[] passOutcome = new String[] {"comp"}; // comp | inc | td | int
        final Bitmap[] latestRendered = new Bitmap[] {null};

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        String teamName =
                                "away".equals(activeSide[0]) ? game.awayName : game.homeName;
                        String hex =
                                "away".equals(activeSide[0])
                                        ? game.awayColorHex
                                        : game.homeColorHex;
                        int teamColor = GOLD;
                        try {
                            teamColor = Color.parseColor(hex);
                        } catch (Exception ignored) {
                        }

                        JSONArray all = loadNgsArray(activity);
                        List<JSONObject> sideEvents = new ArrayList<>();
                        for (int i = 0; i < all.length(); i++) {
                            JSONObject o = all.optJSONObject(i);
                            if (o != null && activeSide[0].equals(o.optString("side"))) {
                                sideEvents.add(o);
                            }
                        }

                        // Top controls
                        HorizontalScrollView topScroll = new HorizontalScrollView(activity);
                        topScroll.setHorizontalScrollBarEnabled(false);
                        LinearLayout topRow = new LinearLayout(activity);
                        topRow.setOrientation(LinearLayout.HORIZONTAL);

                        TextView bAway =
                                makePillBtn(
                                        activity,
                                        game.awayName + " Offense",
                                        "away".equals(activeSide[0]) ? GOLD : 0xFF1B2838,
                                        "away".equals(activeSide[0]) ? GOLD_DARK_FG : Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                activeSide[0] = "away";
                                                rebuild[0].run();
                                            }
                                        });
                        LinearLayout.LayoutParams mLp =
                                new LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.WRAP_CONTENT,
                                        ViewGroup.LayoutParams.WRAP_CONTENT);
                        mLp.rightMargin = dp(activity, 6);
                        topRow.addView(bAway, mLp);

                        TextView bHome =
                                makePillBtn(
                                        activity,
                                        game.homeName + " Offense",
                                        "home".equals(activeSide[0]) ? GOLD : 0xFF1B2838,
                                        "home".equals(activeSide[0]) ? GOLD_DARK_FG : Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                activeSide[0] = "home";
                                                rebuild[0].run();
                                            }
                                        });
                        topRow.addView(bHome, mLp);

                        TextView bUndo =
                                makePillBtn(
                                        activity,
                                        "Undo",
                                        0xFF1B2838,
                                        Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                JSONArray cur = loadNgsArray(activity);
                                                JSONArray next = new JSONArray();
                                                int removeIdx = -1;
                                                for (int i = cur.length() - 1; i >= 0; i--) {
                                                    JSONObject o = cur.optJSONObject(i);
                                                    if (o != null
                                                            && activeSide[0].equals(
                                                                    o.optString("side"))) {
                                                        removeIdx = i;
                                                        break;
                                                    }
                                                }
                                                for (int i = 0; i < cur.length(); i++) {
                                                    if (i != removeIdx) next.put(cur.opt(i));
                                                }
                                                saveNgsArray(activity, next);
                                                rebuild[0].run();
                                            }
                                        });
                        topRow.addView(bUndo, mLp);

                        TextView bClear =
                                makePillBtn(
                                        activity,
                                        "Clear Side",
                                        0xFF331820,
                                        0xFFFFB4AB,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                JSONArray cur = loadNgsArray(activity);
                                                JSONArray next = new JSONArray();
                                                for (int i = 0; i < cur.length(); i++) {
                                                    JSONObject o = cur.optJSONObject(i);
                                                    if (o != null
                                                            && !activeSide[0].equals(
                                                                    o.optString("side"))) {
                                                        next.put(o);
                                                    }
                                                }
                                                saveNgsArray(activity, next);
                                                rebuild[0].run();
                                            }
                                        });
                        topRow.addView(bClear, mLp);

                        final String finalTeamName = teamName;
                        TextView bExport =
                                makePillBtn(
                                        activity,
                                        "Export .PNG",
                                        0xFF17362A,
                                        EMERALD,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                saveAndShareBitmapPng(
                                                        activity,
                                                        latestRendered[0],
                                                        "SidelineNextGenChart",
                                                        finalTeamName
                                                                + " Next-Gen Pass & Run Heatmap");
                                            }
                                        });
                        topRow.addView(bExport);
                        topScroll.addView(topRow);
                        body.addView(topScroll);

                        latestRendered[0] =
                                renderNgsSprayBitmap(activity, sideEvents, teamName, teamColor);
                        ImageView chartImg = new ImageView(activity);
                        chartImg.setAdjustViewBounds(true);
                        chartImg.setScaleType(ImageView.ScaleType.FIT_CENTER);
                        chartImg.setImageBitmap(latestRendered[0]);
                        LinearLayout.LayoutParams imgLp =
                                new LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.WRAP_CONTENT);
                        imgLp.topMargin = dp(activity, 8);
                        imgLp.bottomMargin = dp(activity, 8);
                        body.addView(chartImg, imgLp);

                        // Outcome & Yards Input Row
                        LinearLayout logCard = new LinearLayout(activity);
                        logCard.setOrientation(LinearLayout.VERTICAL);
                        logCard.setBackground(roundedBg(CARD_SURFACE, 0x22FFFFFF, 12f, activity));
                        logCard.setPadding(
                                dp(activity, 10),
                                dp(activity, 10),
                                dp(activity, 10),
                                dp(activity, 10));

                        LinearLayout outRow = new LinearLayout(activity);
                        outRow.setOrientation(LinearLayout.HORIZONTAL);
                        outRow.setGravity(Gravity.CENTER_VERTICAL);

                        final String[] outs = {"comp", "inc", "td", "int"};
                        final String[] outNames = {"Comp", "Inc", "Pass TD", "INT"};
                        for (int i = 0; i < outs.length; i++) {
                            final String oKey = outs[i];
                            boolean sel = oKey.equals(passOutcome[0]);
                            TextView ob =
                                    makePillBtn(
                                            activity,
                                            outNames[i],
                                            sel ? GOLD : 0xFF1B2838,
                                            sel ? GOLD_DARK_FG : Color.WHITE,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    passOutcome[0] = oKey;
                                                    rebuild[0].run();
                                                }
                                            });
                            outRow.addView(ob, mLp);
                        }

                        final EditText etYards = new EditText(activity);
                        etYards.setInputType(
                                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED);
                        etYards.setText("8");
                        etYards.setTextColor(Color.WHITE);
                        etYards.setHintTextColor(0xFF6E8196);
                        etYards.setHint("Yds");
                        etYards.setGravity(Gravity.CENTER);
                        etYards.setPadding(dp(activity, 8), dp(activity, 6), dp(activity, 8), dp(activity, 6));
                        etYards.setBackground(roundedBg(0xFF09111A, 0x33FFFFFF, 8f, activity));
                        outRow.addView(
                                etYards,
                                new LinearLayout.LayoutParams(
                                        dp(activity, 64), ViewGroup.LayoutParams.WRAP_CONTENT));
                        logCard.addView(outRow);

                        TextView zLbl = new TextView(activity);
                        zLbl.setText("TAP TARGET PASS ZONE (12 ZONES):");
                        zLbl.setTextColor(0xFF93A5B8);
                        zLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
                        zLbl.setPadding(0, dp(activity, 8), 0, dp(activity, 4));
                        ProStudioUi.applyMicroLabel(zLbl);
                        logCard.addView(zLbl);

                        for (int r = 0; r < 4; r++) {
                            LinearLayout zRow = new LinearLayout(activity);
                            zRow.setOrientation(LinearLayout.HORIZONTAL);
                            for (int col = 0; col < 3; col++) {
                                final String zoneId = DEPTH_IDS[r] + "_" + LANE_IDS[col];
                                TextView zb =
                                        makePillBtn(
                                                activity,
                                                LANE_LABELS[col] + " " + DEPTH_LABELS[r],
                                                0xFF142231,
                                                Color.WHITE,
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        int yds = 0;
                                                        try {
                                                            yds =
                                                                    Integer.parseInt(
                                                                            etYards.getText()
                                                                                    .toString()
                                                                                    .trim());
                                                        } catch (Exception ignored) {
                                                        }
                                                        if ("inc".equals(passOutcome[0])
                                                                || "int".equals(passOutcome[0])) {
                                                            yds = 0;
                                                        }
                                                        try {
                                                            JSONArray arr = loadNgsArray(activity);
                                                            JSONObject ev = new JSONObject();
                                                            ev.put("side", activeSide[0]);
                                                            ev.put("kind", "pass");
                                                            ev.put("zone", zoneId);
                                                            ev.put("outcome", passOutcome[0]);
                                                            ev.put("yards", yds);
                                                            arr.put(ev);
                                                            saveNgsArray(activity, arr);
                                                        } catch (Exception ignored) {
                                                        }
                                                        rebuild[0].run();
                                                    }
                                                });
                                LinearLayout.LayoutParams zLp =
                                        new LinearLayout.LayoutParams(
                                                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                                zLp.setMargins(dp(activity, 2), dp(activity, 2), dp(activity, 2), dp(activity, 2));
                                zRow.addView(zb, zLp);
                            }
                            logCard.addView(zRow);
                        }

                        TextView gLbl = new TextView(activity);
                        gLbl.setText("OR TAP O-LINE RUN GAP (7 GAPS):");
                        gLbl.setTextColor(0xFF93A5B8);
                        gLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
                        gLbl.setPadding(0, dp(activity, 8), 0, dp(activity, 4));
                        ProStudioUi.applyMicroLabel(gLbl);
                        logCard.addView(gLbl);

                        HorizontalScrollView gapScroll = new HorizontalScrollView(activity);
                        gapScroll.setHorizontalScrollBarEnabled(false);
                        LinearLayout gapRow = new LinearLayout(activity);
                        gapRow.setOrientation(LinearLayout.HORIZONTAL);
                        for (int g = 0; g < 7; g++) {
                            final String gapId = GAP_IDS[g];
                            TextView gb =
                                    makePillBtn(
                                            activity,
                                            GAP_LABELS[g],
                                            0xFF172A22,
                                            EMERALD,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    int yds = 0;
                                                    try {
                                                        yds =
                                                                Integer.parseInt(
                                                                        etYards.getText()
                                                                                .toString()
                                                                                .trim());
                                                    } catch (Exception ignored) {
                                                    }
                                                    try {
                                                        JSONArray arr = loadNgsArray(activity);
                                                        JSONObject ev = new JSONObject();
                                                        ev.put("side", activeSide[0]);
                                                        ev.put("kind", "run");
                                                        ev.put("gap", gapId);
                                                        ev.put("yards", yds);
                                                        arr.put(ev);
                                                        saveNgsArray(activity, arr);
                                                    } catch (Exception ignored) {
                                                    }
                                                    rebuild[0].run();
                                                }
                                            });
                            gapRow.addView(gb, mLp);
                        }
                        gapScroll.addView(gapRow);
                        logCard.addView(gapScroll);
                        body.addView(logCard);
                    }
                };

        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 3. DIVISION-AWARE 4TH-DOWN DECISION BOT & LIVE WIN-PROBABILITY CURVE
    // =========================================================================

    private static Bitmap renderWinProbabilityCurveBitmap(GameState game) {
        int W = 960;
        int H = 280;
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(0xFF07111A);

        float padL = 70f;
        float padR = 26f;
        float padT = 38f;
        float padB = 34f;
        float plotW = W - padL - padR;
        float plotH = H - padT - padB;

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0x26FFFFFF);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2f);
        p.setPathEffect(new DashPathEffect(new float[] {8f, 8f}, 0f));
        c.drawLine(padL, padT + plotH / 2f, padL + plotW, padT + plotH / 2f, p);
        p.setPathEffect(null);

        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF93A5B8);
        p.setTextSize(14f);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        c.drawText("HOME 100%", 6f, padT + 12f, p);
        c.drawText("50%", 24f, padT + plotH / 2f + 5f, p);
        c.drawText("AWAY 100%", 6f, padT + plotH, p);

        List<Double> wps = new ArrayList<>();
        wps.add(0.50);
        int runHome = 0;
        int runAway = 0;
        int n = game.plays.size();
        for (int i = 0; i < n; i++) {
            GameState.PlayEntry pl = game.plays.get(i);
            if (pl.points > 0) {
                if ("home".equals(pl.side)) runHome += pl.points;
                else runAway += pl.points;
            }
            double fracLeft = Math.max(0.04, 1.0 - (i + 1.0) / Math.max(n + 4.0, 24.0));
            double wp =
                    FootballRulesEngine.estimateWinProbability(
                            runHome - runAway, (int) (fracLeft * 2880), "home".equals(pl.side), 50);
            wps.add(wp);
        }

        int lineCol = EMERALD;
        try {
            lineCol = Color.parseColor(game.homeColorHex);
        } catch (Exception ignored) {
        }
        p.setStyle(Paint.Style.STROKE);
        p.setColor(lineCol);
        p.setStrokeWidth(4.5f);
        Path curve = new Path();
        for (int i = 0; i < wps.size(); i++) {
            float x =
                    padL
                            + (wps.size() == 1
                                    ? 0f
                                    : (i / (float) (wps.size() - 1)) * plotW);
            float y = (float) (padT + (1.0 - wps.get(i)) * plotH);
            if (i == 0) curve.moveTo(x, y);
            else curve.lineTo(x, y);
        }
        if (wps.size() == 1) {
            curve.lineTo(padL + plotW, padT + plotH / 2f);
        }
        c.drawPath(curve, p);

        p.setStyle(Paint.Style.FILL);
        p.setColor(GOLD);
        p.setTextSize(15f);
        p.setTextAlign(Paint.Align.RIGHT);
        double latestWp = wps.get(wps.size() - 1) * 100.0;
        String headline =
                n == 0
                        ? "0 plays logged — neutral 50.0% baseline"
                        : String.format(
                                Locale.US,
                                "%s Win Prob: %.1f%% (%d logged plays)",
                                game.homeName,
                                latestWp,
                                n);
        c.drawText(headline, W - 20f, 24f, p);
        p.setTextAlign(Paint.Align.LEFT);
        return bmp;
    }

    public static void showDivisionFourthDownBotSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
        final Dialog dlg =
                createBottomSheetDialog(
                        activity,
                        "19-DIVISION 4TH-DOWN BOT & WIN-PROB",
                        lvl.shortName + " • Go For It vs Field Goal vs Punt Math");
        final LinearLayout body = getSheetBody(dlg);

        final boolean offIsHome = "home".equals(game.possession);
        int initDiff =
                offIsHome ? (game.homeScore - game.awayScore) : (game.awayScore - game.homeScore);
        int distToGoal =
                "away".equals(game.possession)
                        ? Math.max(1, game.fieldLength - game.ballOn)
                        : Math.max(1, game.ballOn);
        int scaledYfog =
                game.fieldLength == 100
                        ? distToGoal
                        : Math.max(1, Math.min(99, (distToGoal * 100) / Math.max(1, game.fieldLength)));

        final int[] ytgState = new int[] {Math.max(1, Math.min(25, game.yardsToGo))};
        final int[] yfogState = new int[] {Math.max(1, Math.min(95, scaledYfog))};
        final int[] diffState = new int[] {Math.max(-28, Math.min(28, initDiff))};
        final int[] windState = new int[] {0};
        final int remSec =
                Math.max(
                        30,
                        (Math.max(1, game.totalPeriods - game.period)) * game.periodMinutes * 60
                                + game.clockSeconds);

        final LinearLayout resultHost = new LinearLayout(activity);
        resultHost.setOrientation(LinearLayout.VERTICAL);
        body.addView(resultHost);

        final Runnable refreshDecision =
                new Runnable() {
                    @Override
                    public void run() {
                        resultHost.removeAllViews();
                        FootballRulesEngine.FourthDownDecision d =
                                FootballRulesEngine.evaluateFourthDownDecision(
                                        game.levelId,
                                        diffState[0],
                                        remSec,
                                        ytgState[0],
                                        yfogState[0],
                                        windState[0]);

                        LinearLayout hero = new LinearLayout(activity);
                        hero.setOrientation(LinearLayout.VERTICAL);
                        hero.setBackground(roundedBg(0xFF10241D, EMERALD, 14f, activity));
                        hero.setPadding(
                                dp(activity, 14),
                                dp(activity, 12),
                                dp(activity, 14),
                                dp(activity, 12));

                        TextView kicker = new TextView(activity);
                        kicker.setText(d.tierLabel.toUpperCase(Locale.US));
                        kicker.setTextColor(GOLD);
                        kicker.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
                        ProStudioUi.applyMicroLabel(kicker);
                        hero.addView(kicker);

                        TextView callTv = new TextView(activity);
                        callTv.setText(
                                "RECOMMENDED CALL: "
                                        + d.recommendedAction
                                        + String.format(
                                                Locale.US, " (%.1f%% WP)", d.recommendedWp * 100.0));
                        callTv.setTextColor(EMERALD);
                        callTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
                        ProStudioUi.applyTabularDisplay(callTv, 0.02f);
                        hero.addView(callTv);

                        TextView subTv = new TextView(activity);
                        String beNote =
                                d.breakEvenPct != null
                                        ? (" • Break-even conversion needed: "
                                                + d.breakEvenPct
                                                + "%")
                                        : "";
                        subTv.setText(
                                (offIsHome ? game.homeName : game.awayName)
                                        + " • 4th & "
                                        + ytgState[0]
                                        + " at "
                                        + yfogState[0]
                                        + " yds from goal • "
                                        + d.recommendedDetail
                                        + beNote);
                        subTv.setTextColor(0xFFDCE6F2);
                        subTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
                        hero.addView(subTv);
                        resultHost.addView(hero);

                        // 3 Option comparison row
                        LinearLayout row = new LinearLayout(activity);
                        row.setOrientation(LinearLayout.HORIZONTAL);
                        LinearLayout.LayoutParams rowLp =
                                new LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.WRAP_CONTENT);
                        rowLp.topMargin = dp(activity, 8);

                        addDecisionCard(
                                activity,
                                row,
                                "GO FOR IT",
                                String.format(Locale.US, "%.1f%% WP", d.goWp * 100.0),
                                d.convProbPct + "% est. conv");
                        addDecisionCard(
                                activity,
                                row,
                                "FIELD GOAL",
                                d.fgWp != null
                                        ? String.format(Locale.US, "%.1f%% WP", d.fgWp * 100.0)
                                        : "Out / N/A",
                                d.fgWp != null
                                        ? (d.fgDistance + "y (" + d.fgMakeProbPct + "% make)")
                                        : "Beyond division range");
                        addDecisionCard(
                                activity,
                                row,
                                d.puntLabel,
                                d.puntWp != null
                                        ? String.format(Locale.US, "%.1f%% WP", d.puntWp * 100.0)
                                        : "No Punt",
                                d.puntWp != null
                                        ? ("~" + d.avgNetPuntYds + "y net flip")
                                        : "Flag 4-down turnover");
                        resultHost.addView(row, rowLp);
                    }
                };
        refreshDecision.run();

        // Interactive Sliders
        LinearLayout sliders = new LinearLayout(activity);
        sliders.setOrientation(LinearLayout.VERTICAL);
        sliders.setBackground(roundedBg(CARD_SURFACE, 0x22FFFFFF, 12f, activity));
        sliders.setPadding(dp(activity, 12), dp(activity, 10), dp(activity, 12), dp(activity, 10));
        LinearLayout.LayoutParams slLp =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slLp.topMargin = dp(activity, 10);

        addLabeledSlider(
                activity,
                sliders,
                "4th & Yards To Go",
                1,
                25,
                ytgState[0],
                " yds",
                new SliderListener() {
                    @Override
                    public void onValue(int val) {
                        ytgState[0] = val;
                        refreshDecision.run();
                    }
                });
        addLabeledSlider(
                activity,
                sliders,
                "Yards From Opponent End Zone",
                1,
                95,
                yfogState[0],
                " yds",
                new SliderListener() {
                    @Override
                    public void onValue(int val) {
                        yfogState[0] = val;
                        refreshDecision.run();
                    }
                });
        addLabeledSlider(
                activity,
                sliders,
                "Offense Score Margin",
                -28,
                28,
                diffState[0],
                " pts",
                new SliderListener() {
                    @Override
                    public void onValue(int val) {
                        diffState[0] = val;
                        refreshDecision.run();
                    }
                });
        addLabeledSlider(
                activity,
                sliders,
                "Wind / Wet-Ball FG Range Delta",
                -15,
                10,
                windState[0],
                " yds",
                new SliderListener() {
                    @Override
                    public void onValue(int val) {
                        windState[0] = val;
                        refreshDecision.run();
                    }
                });
        body.addView(sliders, slLp);

        // Live Play-by-Play Win Probability Curve
        ImageView wpImg = new ImageView(activity);
        wpImg.setAdjustViewBounds(true);
        wpImg.setScaleType(ImageView.ScaleType.FIT_CENTER);
        wpImg.setImageBitmap(renderWinProbabilityCurveBitmap(game));
        LinearLayout.LayoutParams wpLp =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        wpLp.topMargin = dp(activity, 10);
        body.addView(wpImg, wpLp);

        dlg.show();
    }

    private interface SliderListener {
        void onValue(int val);
    }

    private static void addDecisionCard(
            Context ctx, LinearLayout row, String title, String wpText, String meta) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(roundedBg(CARD_SURFACE, 0x22FFFFFF, 10f, ctx));
        card.setPadding(dp(ctx, 10), dp(ctx, 8), dp(ctx, 10), dp(ctx, 8));
        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(dp(ctx, 2), 0, dp(ctx, 2), 0);

        TextView t1 = new TextView(ctx);
        t1.setText(title);
        t1.setTextColor(GOLD);
        t1.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        t1.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(t1);

        TextView t2 = new TextView(ctx);
        t2.setText(wpText);
        t2.setTextColor(Color.WHITE);
        t2.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        ProStudioUi.applyTabularDisplay(t2, 0.01f);
        card.addView(t2);

        TextView t3 = new TextView(ctx);
        t3.setText(meta);
        t3.setTextColor(0xFF93A5B8);
        t3.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        card.addView(t3);
        row.addView(card, lp);
    }

    private static void addLabeledSlider(
            Context ctx,
            LinearLayout parent,
            final String label,
            final int minVal,
            int maxVal,
            int curVal,
            final String suffix,
            final SliderListener listener) {
        final TextView tv = new TextView(ctx);
        tv.setText(label + ": " + curVal + suffix);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        parent.addView(tv);

        SeekBar sb = new SeekBar(ctx);
        sb.setMax(maxVal - minVal);
        sb.setProgress(curVal - minVal);
        sb.setOnSeekBarChangeListener(
                new SeekBar.OnSeekBarChangeListener() {
                    @Override
                    public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                        int val = minVal + progress;
                        tv.setText(label + ": " + val + suffix);
                        if (fromUser) listener.onValue(val);
                    }

                    @Override
                    public void onStartTrackingTouch(SeekBar seekBar) {}

                    @Override
                    public void onStopTrackingTouch(SeekBar seekBar) {}
                });
        parent.addView(sb);
    }

    // =========================================================================
    // 4. INSTANT "WHAT'S THE RULING?" SITUATIONAL REFEREE CASEBOOK (19 LEAGUES)
    // =========================================================================

    private static final class CaseRuling {
        final String cat;
        final String title;
        final String spot;
        final String down;
        final String clock;
        final String youthBayfl;
        final String nfhs;
        final String ncaa;
        final String nfl;

        CaseRuling(
                String cat,
                String title,
                String spot,
                String down,
                String clock,
                String youthBayfl,
                String nfhs,
                String ncaa,
                String nfl) {
            this.cat = cat;
            this.title = title;
            this.spot = spot;
            this.down = down;
            this.clock = clock;
            this.youthBayfl = youthBayfl;
            this.nfhs = nfhs;
            this.ncaa = ncaa;
            this.nfl = nfl;
        }
    }

    private static List<CaseRuling> getRefereeCasebook() {
        List<CaseRuling> list = new ArrayList<>();
        list.add(
                new CaseRuling(
                        "kick",
                        "Kickoff Muffed by Receiver & Goes Out of Bounds Inside the 5",
                        "Inbounds OOB spot (not a free-kick OOB foul since receiver touched it first)",
                        "1st & 10 Receiving Team",
                        "Starts on Snap",
                        "Flag/8U-9U: No live kickoffs. BAYFL 10U+: 1st & 10 at OOB spot.",
                        "Receiving team 1st & 10 at OOB spot.",
                        "Receiving team 1st & 10 at OOB spot.",
                        "Receiving team 1st & 10 at OOB spot."));
        list.add(
                new CaseRuling(
                        "scoring",
                        "Offense Fumbles Forward Into Opponent End Zone & Out of Bounds",
                        "20-Yard Line Touchback (Tackle) / Dead Spot (Flag)",
                        "1st & 10 Defense (Turnover)",
                        "Starts on Snap",
                        "Flag: Dead where ball hits ground (offense keeps if <4th down). BAYFL Tackle: Touchback to defense at 20.",
                        "Touchback! Defense 1st & 10 at own 20.",
                        "Touchback! Defense 1st & 10 at own 20.",
                        "Touchback! Defense 1st & 10 at own 20."));
        list.add(
                new CaseRuling(
                        "clock",
                        "Inadvertent Whistle While Forward Pass Is in Flight",
                        "Previous Spot",
                        "Mandatory Replay of Previous Down",
                        "Starts on Ready-for-Play",
                        "Down replayed from previous spot; pass does not count.",
                        "Ball immediately dead; mandatory replay of down.",
                        "Down replayed from previous spot; accepted live-ball fouls enforced.",
                        "Down replayed from previous spot."));
        list.add(
                new CaseRuling(
                        "scoring",
                        "Defensive Pass Interference / Holding on Successful 2-Pt Try",
                        "Declined so 2 points stand (Personal fouls carry to Kickoff)",
                        "Try Good (2 Pts)",
                        "Untimed Down",
                        "Points stand; unsportsmanlike/personal fouls carry to next series.",
                        "Offense accepts points & declines DPI/holding; personal fouls carry to kickoff.",
                        "Points stand; personal fouls may enforce on kickoff.",
                        "Points stand; personal fouls carry to kickoff."));
        list.add(
                new CaseRuling(
                        "pass",
                        "QB Commits Intentional Grounding From Inside Own End Zone",
                        "Spot of Foul in End Zone = SAFETY (2 Pts Defense)",
                        "Safety (+2 Defense) & Free Kick",
                        "Free-Kick Clock",
                        "BAYFL Tackle: Safety (+2). Youth Flag: Loss of down at previous spot unless snapped in EZ.",
                        "Spot of foul in end zone = Safety (+2 pts defense).",
                        "Spot of foul in end zone = Safety (+2 pts defense).",
                        "Spot of foul in end zone = Safety (+2 pts defense)."));
        list.add(
                new CaseRuling(
                        "pass",
                        "Simultaneous Catch by Offensive Receiver & Defender",
                        "Spot of Catch",
                        "Awarded to Offense (1st Down or TD)",
                        "Normal Catch Clock",
                        "Joint possession tie goes to the offensive receiver.",
                        "Completed catch awarded to passing team (offense).",
                        "Completed catch awarded to offense.",
                        "Simultaneous catch with feet down belongs to offense."));
        list.add(
                new CaseRuling(
                        "pass",
                        "Defensive Pass Interference (DPI) — 15-Yard Cap vs Spot Foul",
                        "Division-Specific (15-Yd Cap vs Spot Foul)",
                        "Automatic 1st Down in All Codes",
                        "Starts on Snap",
                        "Flag: 10 yds + Auto 1st. BAYFL Tackle: NFHS 15 yds + Auto 1st.",
                        "15 yards from previous spot + Automatic 1st Down (NOT a spot foul).",
                        "Spot foul up to 15 yards max; capped at 15 yds + Auto 1st Down.",
                        "Full Spot Foul + Auto 1st Down (placed at 1-yd line on EZ DPI)."));
        list.add(
                new CaseRuling(
                        "clock",
                        "10-Second Clock Runoff Inside Final Minute",
                        "Per Foul Enforcement",
                        "NCAA & NFL ONLY — Zero Runoff in NFHS or Youth!",
                        "10s Runoff (NCAA/NFL) vs Captain Choice (NFHS)",
                        "NO 10-second runoff in Youth or BAYFL.",
                        "NO 10-second runoff rule in NFHS High School (Rule 3-4-7 captain choice).",
                        "Under 1:00 in 2Q/4Q with running clock, triggers 10-sec runoff (timeout avoids).",
                        "Inside final minute/2MW triggers 10-sec runoff unless timeout taken."));
        list.add(
                new CaseRuling(
                        "bayfl",
                        "BAYFL 20-Yard Walk-Off Punt & Flag 2-TD-Per-Half Player Cap",
                        "+20 Yards Walked Off from LOS",
                        "1st & 10 Receiving Team",
                        "Division Clock",
                        "BAYFL 8U-10U: Declared +20y walk-off punt (max to opp 20). BAYFL Flag: Max 2 offensive TDs per athlete per half.",
                        "Live scrimmage punt; no player TD cap.",
                        "Live scrimmage punt; no player TD cap.",
                        "Live scrimmage punt; no player TD cap."));
        list.add(
                new CaseRuling(
                        "bayfl",
                        "BAYFL Coach-on-Field Freeze & Youth A-Gap Blitz Restrictions",
                        "5-Yd Illegal Procedure / Defense",
                        "Replay Down (+5 Yds)",
                        "Ready-for-Play",
                        "BAYFL Flag & youngest divisions: 1 coach on field pre-snap must freeze silent 5+ yds back at cadence; A-gap blitz restricted.",
                        "No coaches permitted on field (15-yd sideline foul).",
                        "Coaches restricted to team box.",
                        "Coaches restricted to bench area."));
        list.add(
                new CaseRuling(
                        "scoring",
                        "Runner Extends Football Touching/Over Orange Goal-Line Pylon",
                        "Goal Line Plane",
                        "TOUCHDOWN (6 Pts) if ball breaks goal-line plane inside/over pylon",
                        "Stopped for Try",
                        "Touchdown when ball in possession touches or breaks plane inside/over pylon.",
                        "TD if ball breaks plane inside pylon (touching pylon while ball outside sideline plane is OOB short).",
                        "Ball touching pylon in runner control = Touchdown.",
                        "Ball touching or passing over pylon in runner control = Touchdown."));
        list.add(
                new CaseRuling(
                        "pass",
                        "Offensive Lineman Downfield on Screen Pass Caught Behind LOS",
                        "No Foul When Pass Does Not Cross Neutral Zone!",
                        "Legal Play",
                        "Running",
                        "Legal — screen caught behind LOS never triggers ineligible downfield.",
                        "Legal — NFHS ineligible-downfield applies ONLY when pass crosses beyond neutral zone.",
                        "Legal — pass did not cross neutral zone.",
                        "Legal — pass caught at or behind line of scrimmage."));
        list.add(
                new CaseRuling(
                        "kick",
                        "Fair Catch on Kickoff & Free-Kick Field Goal Option",
                        "25-Yd Touchback (NCAA) / Catch Spot (NFHS & NFL)",
                        "1st & 10 (or Untimed Free-Kick FG in NFHS/NFL)",
                        "Starts on Snap",
                        "Fair catch spotted at catch; pop-up kicks bounced off ground cannot be fair-caught.",
                        "Spotted at catch; NFHS permits an untimed Free-Kick Field Goal try after any fair catch!",
                        "Kickoff fair catch inside 25 = Touchback to 25-yd line.",
                        "Dynamic Kickoff landing-zone rules; Free-Kick FG allowed after fair catch."));
        list.add(
                new CaseRuling(
                        "scoring",
                        "Illegal Batting of Loose Ball in End Zone",
                        "10-Yard Penalty (or Safety if by Offense in Own EZ)",
                        "Foul Enforcement",
                        "Starts on Snap",
                        "Illegal bat = 10-yard penalty.",
                        "10-yard penalty + loss of down (if offense) or basic-spot enforcement.",
                        "10-yard penalty (Safety if offense bats ball in own end zone).",
                        "10-yard foul / half-distance enforcement."));
        list.add(
                new CaseRuling(
                        "pass",
                        "QB Arm Hit — Forward Motion Pass vs Backward Fumble",
                        "Previous Spot (Incomplete) vs Live Loose Ball",
                        "Next Down if Forward; Live Recovery if Backward",
                        "Stops on Incomplete",
                        "Flag: Any dropped backward pass/fumble is dead immediately on ground contact.",
                        "Hand moving forward with control = Incomplete Pass; prior loss = Fumble.",
                        "Forward arm motion with control = Incomplete Pass.",
                        "Forward hand motion with control = Incomplete Pass."));
        list.add(
                new CaseRuling(
                        "clock",
                        "Late Offensive Substitution in Hurry-Up — Umpire Hold",
                        "Line of Scrimmage",
                        "Umpire Holds Snap ~3s for Defense to Match Subs",
                        "Play Clock Keeps Running!",
                        "Defense granted fair opportunity to match offensive substitutions.",
                        "Defense given prompt opportunity to match subs.",
                        "Umpire holds ball 3s for defensive sub match; offense charged Delay if play clock expires.",
                        "Umpire holds snap so defense can match offensive substitutions."));
        list.add(
                new CaseRuling(
                        "bayfl",
                        "Targeting / Helmet-to-Helmet / Spearing Safety Enforcement",
                        "15 Yards (+ Auto 1st Down if by Defense)",
                        "15-Yd Personal Foul + Disqualification if Flagrant",
                        "Starts on Ready",
                        "15 yards + mandatory sideline concussion safety check / removal on head impact.",
                        "15 yards; flagrant targeting/spearing = immediate game ejection.",
                        "15 yards + disqualification from game.",
                        "15 yards + automatic 1st down; ejection if flagrant."));
        list.add(
                new CaseRuling(
                        "ot",
                        "Overtime Start Line, Possession Guarantee & Mandatory 2-Pt Rules",
                        "10-Yd (Youth/NFHS) | 25-Yd & 3OT Shootout (NCAA) | Kickoff (NFL)",
                        "Alternating Series",
                        "Untimed (Youth/NFHS/NCAA) vs 10:00 Clock (NFL)",
                        "BAYFL regular season ties allowed; playoffs use 10-yd PIAA/Kansas overtime.",
                        "Kansas Plan: Alternating 4-down series from 10-yd line.",
                        "25-yd line; 2OT requires 2-pt try after TD; 3OT+ alternating 2-pt shootout!",
                        "10:00 timed OT: BOTH teams guaranteed a possession even on opening-drive TD."));
        return list;
    }

    public static void showRefereeCasebookSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final Dialog dlg =
                createBottomSheetDialog(
                        activity,
                        "WHAT'S THE RULING? REFEREE CASEBOOK",
                        "18 Tricky Edge-Case Rulings Across BAYFL, NFHS, NCAA & NFL");
        final LinearLayout body = getSheetBody(dlg);

        String lid = game.levelId == null ? "" : game.levelId.toLowerCase(Locale.US);
        final int activeTierIdx =
                (lid.startsWith("bayfl_")
                                || lid.contains("flag")
                                || lid.contains("youth")
                                || lid.contains("peewee")
                                || lid.contains("ms"))
                        ? 0
                        : (lid.contains("hs")
                                        || lid.contains("nfhs")
                                        || lid.contains("8man")
                                        || lid.contains("6man"))
                                ? 1
                                : (lid.contains("college")
                                                || lid.contains("ncaa")
                                                || lid.contains("juco")
                                                || lid.contains("naia"))
                                        ? 2
                                        : 3;

        final EditText searchInput = new EditText(activity);
        searchInput.setHint("Search situation (pylon, muffed kickoff, 10-sec runoff, DPI, walk-off)...");
        searchInput.setHintTextColor(0xFF6E8196);
        searchInput.setTextColor(Color.WHITE);
        searchInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        searchInput.setPadding(
                dp(activity, 12), dp(activity, 10), dp(activity, 12), dp(activity, 10));
        searchInput.setBackground(roundedBg(0xFF0A131E, 0x33FFFFFF, 10f, activity));
        body.addView(searchInput);

        final String[] catIds = {"all", "kick", "scoring", "pass", "clock", "bayfl", "ot"};
        final String[] catLabels = {
            "All (18)", "Kick & Punt", "Scoring & Try", "Pass & Catch", "Clock", "BAYFL & Youth", "Overtime"
        };
        final String[] selectedCat = new String[] {"all"};

        HorizontalScrollView catScroll = new HorizontalScrollView(activity);
        catScroll.setHorizontalScrollBarEnabled(false);
        final LinearLayout catRow = new LinearLayout(activity);
        catRow.setOrientation(LinearLayout.HORIZONTAL);
        catRow.setPadding(0, dp(activity, 8), 0, dp(activity, 8));
        catScroll.addView(catRow);
        body.addView(catScroll);

        final LinearLayout cardsContainer = new LinearLayout(activity);
        cardsContainer.setOrientation(LinearLayout.VERTICAL);
        body.addView(cardsContainer);

        final List<CaseRuling> allCases = getRefereeCasebook();

        final Runnable renderCases =
                new Runnable() {
                    @Override
                    public void run() {
                        catRow.removeAllViews();
                        for (int i = 0; i < catIds.length; i++) {
                            final String cid = catIds[i];
                            boolean sel = cid.equals(selectedCat[0]);
                            TextView chip =
                                    makePillBtn(
                                            activity,
                                            catLabels[i],
                                            sel ? GOLD : 0xFF1B2838,
                                            sel ? GOLD_DARK_FG : Color.WHITE,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    selectedCat[0] = cid;
                                                    run();
                                                }
                                            });
                            LinearLayout.LayoutParams lp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.WRAP_CONTENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            lp.rightMargin = dp(activity, 6);
                            catRow.addView(chip, lp);
                        }

                        cardsContainer.removeAllViews();
                        String q =
                                searchInput
                                        .getText()
                                        .toString()
                                        .trim()
                                        .toLowerCase(Locale.US);
                        int shown = 0;
                        for (CaseRuling r : allCases) {
                            if (!"all".equals(selectedCat[0]) && !selectedCat[0].equals(r.cat)) {
                                continue;
                            }
                            if (!q.isEmpty()) {
                                String blob =
                                        (r.title
                                                        + " "
                                                        + r.spot
                                                        + " "
                                                        + r.youthBayfl
                                                        + " "
                                                        + r.nfhs
                                                        + " "
                                                        + r.ncaa
                                                        + " "
                                                        + r.nfl)
                                                .toLowerCase(Locale.US);
                                if (!blob.contains(q)) continue;
                            }
                            shown++;
                            LinearLayout card = new LinearLayout(activity);
                            card.setOrientation(LinearLayout.VERTICAL);
                            card.setBackground(roundedBg(CARD_SURFACE, 0x26FFFFFF, 12f, activity));
                            card.setPadding(
                                    dp(activity, 12),
                                    dp(activity, 10),
                                    dp(activity, 12),
                                    dp(activity, 10));
                            LinearLayout.LayoutParams cLp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            cLp.bottomMargin = dp(activity, 8);

                            TextView tvT = new TextView(activity);
                            tvT.setText(r.title);
                            tvT.setTextColor(Color.WHITE);
                            tvT.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
                            tvT.setTypeface(Typeface.DEFAULT_BOLD);
                            card.addView(tvT);

                            TextView tvBadges = new TextView(activity);
                            tvBadges.setText(
                                    "SPOT: " + r.spot + "\nDOWN: " + r.down + "  •  CLOCK: " + r.clock);
                            tvBadges.setTextColor(GOLD);
                            tvBadges.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
                            tvBadges.setPadding(0, dp(activity, 4), 0, dp(activity, 6));
                            card.addView(tvBadges);

                            String[] tierNames = {
                                "BAYFL / Youth", "NFHS High School", "NCAA College", "Pro (NFL)"
                            };
                            String[] tierTexts = {r.youthBayfl, r.nfhs, r.ncaa, r.nfl};
                            for (int t = 0; t < 4; t++) {
                                boolean isAct = (t == activeTierIdx);
                                LinearLayout tBox = new LinearLayout(activity);
                                tBox.setOrientation(LinearLayout.VERTICAL);
                                tBox.setBackground(
                                        roundedBg(
                                                isAct ? 0x22FCC934 : 0xFF141E2B,
                                                isAct ? GOLD : 0x18FFFFFF,
                                                8f,
                                                activity));
                                tBox.setPadding(
                                        dp(activity, 8),
                                        dp(activity, 6),
                                        dp(activity, 8),
                                        dp(activity, 6));
                                LinearLayout.LayoutParams tLp =
                                        new LinearLayout.LayoutParams(
                                                ViewGroup.LayoutParams.MATCH_PARENT,
                                                ViewGroup.LayoutParams.WRAP_CONTENT);
                                tLp.topMargin = dp(activity, 4);

                                TextView th = new TextView(activity);
                                th.setText(tierNames[t] + (isAct ? " ★ ACTIVE DIVISION" : ""));
                                th.setTextColor(isAct ? GOLD : 0xFF93A5B8);
                                th.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
                                th.setTypeface(Typeface.DEFAULT_BOLD);
                                tBox.addView(th);

                                TextView tb = new TextView(activity);
                                tb.setText(tierTexts[t]);
                                tb.setTextColor(0xFFE5EEF8);
                                tb.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
                                tBox.addView(tb);
                                card.addView(tBox, tLp);
                            }
                            cardsContainer.addView(card, cLp);
                        }
                        if (shown == 0) {
                            TextView empty = new TextView(activity);
                            empty.setText("No matching referee rulings found.");
                            empty.setTextColor(0xFF93A5B8);
                            cardsContainer.addView(empty);
                        }
                    }
                };
        renderCases.run();

        searchInput.addTextChangedListener(
                new TextWatcher() {
                    @Override
                    public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                    @Override
                    public void onTextChanged(CharSequence s, int start, int before, int count) {
                        renderCases.run();
                    }

                    @Override
                    public void afterTextChanged(Editable s) {}
                });

        dlg.show();
    }

    // =========================================================================
    // 5. MULTI-FIELD TOURNAMENT & JAMBOREE DIRECTOR + LIVE CLOUD QR (?tourney=)
    // =========================================================================

    private static String randomTourneyCode(int len) {
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        Random rnd = new Random();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < len; i++) sb.append(chars.charAt(rnd.nextInt(chars.length())));
        return sb.toString();
    }

    private static final class StandingsEntry {
        final String team;
        int w = 0;
        int l = 0;
        int t = 0;
        int pf = 0;
        int pa = 0;
        int gp = 0;

        StandingsEntry(String team) {
            this.team = team;
        }

        int diff() {
            return pf - pa;
        }

        int pts() {
            return w * 2 + t;
        }
    }

    private static List<StandingsEntry> computePoolStandings(
            JSONArray teamsArr, JSONArray poolGames) {
        Map<String, StandingsEntry> map = new HashMap<>();
        List<StandingsEntry> ordered = new ArrayList<>();
        for (int i = 0; i < teamsArr.length(); i++) {
            String t = teamsArr.optString(i, "").trim();
            if (!t.isEmpty() && !map.containsKey(t)) {
                StandingsEntry e = new StandingsEntry(t);
                map.put(t, e);
                ordered.add(e);
            }
        }
        for (int i = 0; i < poolGames.length(); i++) {
            JSONObject g = poolGames.optJSONObject(i);
            if (g == null || g.isNull("awayScore") || g.isNull("homeScore")) continue;
            int as = g.optInt("awayScore", -1);
            int hs = g.optInt("homeScore", -1);
            if (as < 0 || hs < 0) continue;
            String aw = g.optString("away");
            String hm = g.optString("home");
            StandingsEntry a = map.get(aw);
            StandingsEntry h = map.get(hm);
            if (a == null || h == null) continue;
            a.gp++;
            h.gp++;
            a.pf += as;
            a.pa += hs;
            h.pf += hs;
            h.pa += as;
            if (as > hs) {
                a.w++;
                h.l++;
            } else if (hs > as) {
                h.w++;
                a.l++;
            } else {
                a.t++;
                h.t++;
            }
        }
        Collections.sort(
                ordered,
                new Comparator<StandingsEntry>() {
                    @Override
                    public int compare(StandingsEntry a, StandingsEntry b) {
                        if (b.pts() != a.pts()) return b.pts() - a.pts();
                        if (b.diff() != a.diff()) return b.diff() - a.diff();
                        if (b.pf != a.pf) return b.pf - a.pf;
                        return a.team.compareToIgnoreCase(b.team);
                    }
                });
        return ordered;
    }

    public static void showTournamentDirectorSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final TournamentMatchupCallback callback) {
        final Dialog dlg =
                createBottomSheetDialog(
                        activity,
                        "TOURNAMENT & JAMBOREE DIRECTOR",
                        "Multi-Field Pool Play, Standings, Bracket & Live Family QR");
        final LinearLayout body = getSheetBody(dlg);
        final SharedPreferences prefs =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

        JSONObject initState;
        try {
            String raw = prefs.getString(KEY_TOURNEY_STATE, "");
            initState = raw.isEmpty() ? null : new JSONObject(raw);
        } catch (Exception e) {
            initState = null;
        }
        if (initState == null) {
            initState = new JSONObject();
            try {
                initState.put("code", randomTourneyCode(6));
                initState.put("writeToken", "td_" + randomTourneyCode(14));
                initState.put("title", "");
                initState.put("venue", "");
                initState.put("fieldCount", 2);
                initState.put("teams", new JSONArray());
                initState.put("poolGames", new JSONArray());
                initState.put("bracketGames", new JSONArray());
            } catch (Exception ignored) {
            }
        }
        final JSONObject st = initState;
        final String[] tab = new String[] {"director"}; // director | qr | lookup
        final JSONObject[] lookedUpPayload = new JSONObject[] {null};

        final Runnable saveSt =
                new Runnable() {
                    @Override
                    public void run() {
                        prefs.edit().putString(KEY_TOURNEY_STATE, st.toString()).apply();
                    }
                };

        final Runnable[] render = new Runnable[1];
        render[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final String code = st.optString("code", "JAM27A");
                        final String shareUrl =
                                "https://sideline-family.cloud.run/?tourney=" + code;

                        HorizontalScrollView navScroll = new HorizontalScrollView(activity);
                        navScroll.setHorizontalScrollBarEnabled(false);
                        LinearLayout nav = new LinearLayout(activity);
                        nav.setOrientation(LinearLayout.HORIZONTAL);
                        LinearLayout.LayoutParams mLp =
                                new LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.WRAP_CONTENT,
                                        ViewGroup.LayoutParams.WRAP_CONTENT);
                        mLp.rightMargin = dp(activity, 6);

                        nav.addView(
                                makePillBtn(
                                        activity,
                                        "Director & Standings",
                                        "director".equals(tab[0]) ? GOLD : 0xFF1B2838,
                                        "director".equals(tab[0]) ? GOLD_DARK_FG : Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                tab[0] = "director";
                                                render[0].run();
                                            }
                                        }),
                                mLp);
                        nav.addView(
                                makePillBtn(
                                        activity,
                                        "Live QR (" + code + ")",
                                        "qr".equals(tab[0]) ? GOLD : 0xFF1B2838,
                                        "qr".equals(tab[0]) ? GOLD_DARK_FG : Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                tab[0] = "qr";
                                                render[0].run();
                                            }
                                        }),
                                mLp);
                        nav.addView(
                                makePillBtn(
                                        activity,
                                        "View Shared Code",
                                        "lookup".equals(tab[0]) ? GOLD : 0xFF1B2838,
                                        "lookup".equals(tab[0]) ? GOLD_DARK_FG : Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                tab[0] = "lookup";
                                                render[0].run();
                                            }
                                        }),
                                mLp);
                        nav.addView(
                                makePillBtn(
                                        activity,
                                        "Publish Cloud QR",
                                        0xFF17362A,
                                        EMERALD,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                publishTournamentToCloud(
                                                        activity, st, render[0], tab);
                                            }
                                        }));
                        navScroll.addView(nav);
                        body.addView(navScroll);

                        if ("qr".equals(tab[0])) {
                            LinearLayout qrCard = new LinearLayout(activity);
                            qrCard.setOrientation(LinearLayout.VERTICAL);
                            qrCard.setGravity(Gravity.CENTER_HORIZONTAL);
                            qrCard.setBackground(roundedBg(CARD_SURFACE, 0x28FFFFFF, 14f, activity));
                            qrCard.setPadding(
                                    dp(activity, 16),
                                    dp(activity, 16),
                                    dp(activity, 16),
                                    dp(activity, 16));
                            LinearLayout.LayoutParams qLp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            qLp.topMargin = dp(activity, 10);

                            Bitmap qrBmp =
                                    QrCodeGenerator.renderQrBitmap(
                                            shareUrl, dp(activity, 190), Color.BLACK, Color.WHITE);
                            ImageView qrIv = new ImageView(activity);
                            qrIv.setImageBitmap(qrBmp);
                            qrCard.addView(
                                    qrIv,
                                    new LinearLayout.LayoutParams(
                                            dp(activity, 190), dp(activity, 190)));

                            TextView tvCode = new TextView(activity);
                            tvCode.setText("COMPLEX CODE: " + code);
                            tvCode.setTextColor(GOLD);
                            tvCode.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
                            tvCode.setPadding(0, dp(activity, 10), 0, dp(activity, 4));
                            ProStudioUi.applyTabularDisplay(tvCode, 0.08f);
                            qrCard.addView(tvCode);

                            TextView tvLink = new TextView(activity);
                            tvLink.setText(shareUrl);
                            tvLink.setTextColor(0xFFB6C4D4);
                            tvLink.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
                            qrCard.addView(tvLink);

                            TextView btnShareLink =
                                    makePillBtn(
                                            activity,
                                            "Share Complex QR Link",
                                            GOLD,
                                            GOLD_DARK_FG,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    Intent s = new Intent(Intent.ACTION_SEND);
                                                    s.setType("text/plain");
                                                    s.putExtra(
                                                            Intent.EXTRA_TEXT,
                                                            (st.optString(
                                                                                    "title",
                                                                                    "Saturday Football Jamboree")
                                                                            + " Live Standings & Field Assignments: ")
                                                                    + shareUrl);
                                                    activity.startActivity(
                                                            Intent.createChooser(
                                                                    s, "Share Tournament Link"));
                                                }
                                            });
                            LinearLayout.LayoutParams sLp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.WRAP_CONTENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            sLp.topMargin = dp(activity, 10);
                            qrCard.addView(btnShareLink, sLp);
                            body.addView(qrCard, qLp);
                            return;
                        }

                        if ("lookup".equals(tab[0])) {
                            LinearLayout lkCard = new LinearLayout(activity);
                            lkCard.setOrientation(LinearLayout.VERTICAL);
                            lkCard.setBackground(roundedBg(CARD_SURFACE, 0x28FFFFFF, 14f, activity));
                            lkCard.setPadding(
                                    dp(activity, 12),
                                    dp(activity, 12),
                                    dp(activity, 12),
                                    dp(activity, 12));
                            LinearLayout.LayoutParams lLp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            lLp.topMargin = dp(activity, 10);

                            final EditText etCode = new EditText(activity);
                            etCode.setHint("Enter 6-character Tournament Code...");
                            etCode.setHintTextColor(0xFF6E8196);
                            etCode.setTextColor(Color.WHITE);
                            etCode.setPadding(
                                    dp(activity, 10),
                                    dp(activity, 8),
                                    dp(activity, 10),
                                    dp(activity, 8));
                            etCode.setBackground(roundedBg(0xFF09111A, 0x33FFFFFF, 8f, activity));
                            lkCard.addView(etCode);

                            TextView btnFetch =
                                    makePillBtn(
                                            activity,
                                            "Load Live Complex Board",
                                            GOLD,
                                            GOLD_DARK_FG,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    String c =
                                                            etCode.getText()
                                                                    .toString()
                                                                    .trim()
                                                                    .toUpperCase(Locale.US);
                                                    if (c.isEmpty()) return;
                                                    fetchSharedTournament(
                                                            activity,
                                                            c,
                                                            lookedUpPayload,
                                                            render[0]);
                                                }
                                            });
                            LinearLayout.LayoutParams fLp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.WRAP_CONTENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            fLp.topMargin = dp(activity, 8);
                            lkCard.addView(btnFetch, fLp);

                            if (lookedUpPayload[0] != null) {
                                JSONObject tObj = lookedUpPayload[0].optJSONObject("tournament");
                                if (tObj != null) {
                                    TextView tvRes = new TextView(activity);
                                    StringBuilder sb = new StringBuilder();
                                    sb.append("\n")
                                            .append(tObj.optString("title", "Tournament"))
                                            .append("\n");
                                    JSONArray pg = tObj.optJSONArray("poolGames");
                                    if (pg != null) {
                                        for (int i = 0; i < pg.length(); i++) {
                                            JSONObject g = pg.optJSONObject(i);
                                            if (g == null) continue;
                                            String sc =
                                                    (!g.isNull("awayScore")
                                                                    && !g.isNull("homeScore"))
                                                            ? (g.optInt("awayScore")
                                                                    + " - "
                                                                    + g.optInt("homeScore"))
                                                            : "Scheduled";
                                            sb.append("• ")
                                                    .append(g.optString("field"))
                                                    .append(" (")
                                                    .append(g.optString("kickoff"))
                                                    .append("): ")
                                                    .append(g.optString("away"))
                                                    .append(" vs ")
                                                    .append(g.optString("home"))
                                                    .append(" -> ")
                                                    .append(sc)
                                                    .append("\n");
                                        }
                                    }
                                    tvRes.setText(sb.toString());
                                    tvRes.setTextColor(0xFFE5EEF8);
                                    tvRes.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
                                    lkCard.addView(tvRes);
                                }
                            }
                            body.addView(lkCard, lLp);
                            return;
                        }

                        // Director View
                        LinearLayout metaCard = new LinearLayout(activity);
                        metaCard.setOrientation(LinearLayout.VERTICAL);
                        metaCard.setBackground(roundedBg(CARD_SURFACE, 0x22FFFFFF, 12f, activity));
                        metaCard.setPadding(
                                dp(activity, 12),
                                dp(activity, 10),
                                dp(activity, 12),
                                dp(activity, 10));
                        LinearLayout.LayoutParams mcLp =
                                new LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.WRAP_CONTENT);
                        mcLp.topMargin = dp(activity, 10);

                        final EditText etTitle = new EditText(activity);
                        etTitle.setHint("Event Name (e.g. Saturday 7v7 Jamboree)");
                        etTitle.setHintTextColor(0xFF6E8196);
                        etTitle.setText(st.optString("title", ""));
                        etTitle.setTextColor(Color.WHITE);
                        etTitle.setBackground(roundedBg(0xFF09111A, 0x33FFFFFF, 8f, activity));
                        etTitle.setPadding(
                                dp(activity, 10), dp(activity, 8), dp(activity, 10), dp(activity, 8));
                        metaCard.addView(etTitle);

                        LinearLayout addTeamRow = new LinearLayout(activity);
                        addTeamRow.setOrientation(LinearLayout.HORIZONTAL);
                        addTeamRow.setGravity(Gravity.CENTER_VERTICAL);
                        LinearLayout.LayoutParams atrLp =
                                new LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.WRAP_CONTENT);
                        atrLp.topMargin = dp(activity, 8);

                        final EditText etTeam = new EditText(activity);
                        etTeam.setHint("Add real team name (or comma-separated)...");
                        etTeam.setHintTextColor(0xFF6E8196);
                        etTeam.setTextColor(Color.WHITE);
                        etTeam.setBackground(roundedBg(0xFF09111A, 0x33FFFFFF, 8f, activity));
                        etTeam.setPadding(
                                dp(activity, 10), dp(activity, 8), dp(activity, 10), dp(activity, 8));
                        addTeamRow.addView(
                                etTeam,
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                        TextView btnAddTeam =
                                makePillBtn(
                                        activity,
                                        "+ Add",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                try {
                                                    st.put(
                                                            "title",
                                                            etTitle.getText().toString().trim());
                                                    JSONArray teams = st.optJSONArray("teams");
                                                    if (teams == null) teams = new JSONArray();
                                                    String[] parts =
                                                            etTeam.getText()
                                                                    .toString()
                                                                    .split("[,\\n]");
                                                    for (String part : parts) {
                                                        String clean = part.trim();
                                                        if (!clean.isEmpty()
                                                                && teams.length() < 16) {
                                                            teams.put(clean);
                                                        }
                                                    }
                                                    st.put("teams", teams);
                                                    saveSt.run();
                                                    render[0].run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        });
                        LinearLayout.LayoutParams abLp =
                                new LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.WRAP_CONTENT,
                                        ViewGroup.LayoutParams.WRAP_CONTENT);
                        abLp.leftMargin = dp(activity, 6);
                        addTeamRow.addView(btnAddTeam, abLp);
                        metaCard.addView(addTeamRow, atrLp);

                        JSONArray teamsArr = st.optJSONArray("teams");
                        if (teamsArr == null) teamsArr = new JSONArray();
                        TextView tvTeams = new TextView(activity);
                        if (teamsArr.length() == 0) {
                            tvTeams.setText(
                                    "0 teams registered — starts 100% blank (zero fake teams or scores).");
                        } else {
                            StringBuilder tsb = new StringBuilder("Teams (" + teamsArr.length() + "): ");
                            for (int i = 0; i < teamsArr.length(); i++) {
                                if (i > 0) tsb.append(" • ");
                                tsb.append(teamsArr.optString(i));
                            }
                            tvTeams.setText(tsb.toString());
                        }
                        tvTeams.setTextColor(0xFFB6C4D4);
                        tvTeams.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
                        tvTeams.setPadding(0, dp(activity, 6), 0, dp(activity, 6));
                        metaCard.addView(tvTeams);

                        // Field count & Generate buttons
                        HorizontalScrollView genScroll = new HorizontalScrollView(activity);
                        genScroll.setHorizontalScrollBarEnabled(false);
                        LinearLayout genRow = new LinearLayout(activity);
                        genRow.setOrientation(LinearLayout.HORIZONTAL);

                        final int curFields = Math.max(1, st.optInt("fieldCount", 2));
                        genRow.addView(
                                makePillBtn(
                                        activity,
                                        "Fields: " + curFields + " (Tap +1)",
                                        0xFF1B2838,
                                        SKY,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                try {
                                                    st.put(
                                                            "title",
                                                            etTitle.getText().toString().trim());
                                                    int nextF = (curFields % 4) + 1;
                                                    st.put("fieldCount", nextF);
                                                    saveSt.run();
                                                    render[0].run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        }),
                                mLp);

                        final JSONArray finalTeams = teamsArr;
                        genRow.addView(
                                makePillBtn(
                                        activity,
                                        "Generate Pool Schedule",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                if (finalTeams.length() < 2) {
                                                    Toast.makeText(
                                                                    activity,
                                                                    "Add at least 2 real teams first.",
                                                                    Toast.LENGTH_SHORT)
                                                            .show();
                                                    return;
                                                }
                                                try {
                                                    st.put(
                                                            "title",
                                                            etTitle.getText().toString().trim());
                                                    st.put(
                                                            "poolGames",
                                                            generatePoolGamesJson(
                                                                    finalTeams, curFields));
                                                    saveSt.run();
                                                    render[0].run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        }),
                                mLp);

                        genRow.addView(
                                makePillBtn(
                                        activity,
                                        "Seed Bracket",
                                        0xFF1E3A5F,
                                        Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                JSONArray pg = st.optJSONArray("poolGames");
                                                if (pg == null) pg = new JSONArray();
                                                List<StandingsEntry> seeds =
                                                        computePoolStandings(finalTeams, pg);
                                                if (seeds.size() < 2) {
                                                    Toast.makeText(
                                                                    activity,
                                                                    "Add at least 2 teams first.",
                                                                    Toast.LENGTH_SHORT)
                                                            .show();
                                                    return;
                                                }
                                                try {
                                                    JSONArray br = new JSONArray();
                                                    if (seeds.size() >= 4) {
                                                        br.put(
                                                                makeTourneyGameJson(
                                                                        "Semifinal #1",
                                                                        "Field 1",
                                                                        "1:00 PM",
                                                                        "#4 " + seeds.get(3).team,
                                                                        "#1 " + seeds.get(0).team));
                                                        br.put(
                                                                makeTourneyGameJson(
                                                                        "Semifinal #2",
                                                                        "Field "
                                                                                + Math.min(
                                                                                        2,
                                                                                        curFields),
                                                                        "1:00 PM",
                                                                        "#3 " + seeds.get(2).team,
                                                                        "#2 " + seeds.get(1).team));
                                                    } else {
                                                        br.put(
                                                                makeTourneyGameJson(
                                                                        "Championship",
                                                                        "Field 1",
                                                                        "1:00 PM",
                                                                        "#2 " + seeds.get(1).team,
                                                                        "#1 " + seeds.get(0).team));
                                                    }
                                                    st.put("bracketGames", br);
                                                    saveSt.run();
                                                    render[0].run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        }),
                                mLp);

                        genRow.addView(
                                makePillBtn(
                                        activity,
                                        "Reset",
                                        0xFF331820,
                                        0xFFFFB4AB,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                try {
                                                    st.put("title", "");
                                                    st.put("teams", new JSONArray());
                                                    st.put("poolGames", new JSONArray());
                                                    st.put("bracketGames", new JSONArray());
                                                    saveSt.run();
                                                    render[0].run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        }));
                        genScroll.addView(genRow);
                        metaCard.addView(genScroll);
                        body.addView(metaCard, mcLp);

                        // Pool Standings
                        JSONArray poolGames = st.optJSONArray("poolGames");
                        if (poolGames == null) poolGames = new JSONArray();
                        List<StandingsEntry> standings = computePoolStandings(teamsArr, poolGames);
                        if (!standings.isEmpty()) {
                            LinearLayout stCard = new LinearLayout(activity);
                            stCard.setOrientation(LinearLayout.VERTICAL);
                            stCard.setBackground(roundedBg(CARD_SURFACE, 0x22FFFFFF, 12f, activity));
                            stCard.setPadding(
                                    dp(activity, 12),
                                    dp(activity, 10),
                                    dp(activity, 12),
                                    dp(activity, 10));
                            stCard.setLayoutParams(mcLp);

                            TextView sh = new TextView(activity);
                            sh.setText("LIVE POOL STANDINGS");
                            sh.setTextColor(EMERALD);
                            sh.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
                            ProStudioUi.applyMicroLabel(sh);
                            stCard.addView(sh);

                            for (int i = 0; i < standings.size(); i++) {
                                StandingsEntry r = standings.get(i);
                                TextView row = new TextView(activity);
                                String rec =
                                        r.gp == 0
                                                ? "—"
                                                : String.format(
                                                        Locale.US,
                                                        "%d-%d-%d  •  PF %d / PA %d (%+d)",
                                                        r.w,
                                                        r.l,
                                                        r.t,
                                                        r.pf,
                                                        r.pa,
                                                        r.diff());
                                row.setText("#" + (i + 1) + " " + r.team + "   —   " + rec);
                                row.setTextColor(Color.WHITE);
                                row.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
                                row.setPadding(0, dp(activity, 4), 0, 0);
                                stCard.addView(row);
                            }
                            body.addView(stCard);
                        }

                        // Render Pool & Bracket Matchups
                        appendTourneyGamesSection(
                                activity,
                                body,
                                "MULTI-FIELD POOL GAMES",
                                poolGames,
                                st,
                                saveSt,
                                render[0],
                                callback,
                                dlg);
                        JSONArray bracketGames = st.optJSONArray("bracketGames");
                        if (bracketGames != null && bracketGames.length() > 0) {
                            appendTourneyGamesSection(
                                    activity,
                                    body,
                                    "SEEDED ELIMINATION BRACKET",
                                    bracketGames,
                                    st,
                                    saveSt,
                                    render[0],
                                    callback,
                                    dlg);
                        }
                    }
                };

        render[0].run();
        dlg.show();
    }

    private static JSONObject makeTourneyGameJson(
            String round, String field, String kickoff, String away, String home)
            throws Exception {
        JSONObject g = new JSONObject();
        g.put("round", round);
        g.put("field", field);
        g.put("kickoff", kickoff);
        g.put("away", away);
        g.put("home", home);
        g.put("awayScore", JSONObject.NULL);
        g.put("homeScore", JSONObject.NULL);
        return g;
    }

    private static JSONArray generatePoolGamesJson(JSONArray teams, int fieldCount)
            throws Exception {
        JSONArray out = new JSONArray();
        int n = teams.length();
        List<String[]> pairs = new ArrayList<>();
        if (n <= 4) {
            for (int i = 0; i < n; i++) {
                for (int j = i + 1; j < n; j++) {
                    pairs.add(new String[] {teams.optString(i), teams.optString(j)});
                }
            }
        } else {
            for (int i = 0; i < n; i++) {
                pairs.add(new String[] {teams.optString(i), teams.optString((i + 1) % n)});
            }
        }
        int fMax = Math.max(1, fieldCount);
        for (int idx = 0; idx < pairs.size(); idx++) {
            int slot = idx / fMax;
            int fNum = (idx % fMax) + 1;
            int minsTotal = 9 * 60 + slot * 45;
            int hr24 = minsTotal / 60;
            int mm = minsTotal % 60;
            int hr12 = ((hr24 + 11) % 12) + 1;
            String timeStr =
                    String.format(
                            Locale.US, "%d:%02d %s", hr12, mm, hr24 >= 12 ? "PM" : "AM");
            out.put(
                    makeTourneyGameJson(
                            "Pool Slot " + (slot + 1),
                            "Field " + fNum,
                            timeStr,
                            pairs.get(idx)[0],
                            pairs.get(idx)[1]));
        }
        return out;
    }

    private static void appendTourneyGamesSection(
            final Activity activity,
            LinearLayout body,
            String sectionTitle,
            final JSONArray gamesArr,
            final JSONObject st,
            final Runnable saveSt,
            final Runnable rerender,
            final TournamentMatchupCallback callback,
            final Dialog dlg) {
        if (gamesArr == null || gamesArr.length() == 0) return;
        TextView hdr = new TextView(activity);
        hdr.setText(sectionTitle);
        hdr.setTextColor(GOLD);
        hdr.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        hdr.setPadding(0, dp(activity, 10), 0, dp(activity, 4));
        ProStudioUi.applyMicroLabel(hdr);
        body.addView(hdr);

        for (int i = 0; i < gamesArr.length(); i++) {
            final JSONObject g = gamesArr.optJSONObject(i);
            if (g == null) continue;
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(roundedBg(CARD_SURFACE, 0x20FFFFFF, 10f, activity));
            row.setPadding(dp(activity, 10), dp(activity, 8), dp(activity, 10), dp(activity, 8));
            LinearLayout.LayoutParams rLp =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rLp.bottomMargin = dp(activity, 6);

            LinearLayout info = new LinearLayout(activity);
            info.setOrientation(LinearLayout.VERTICAL);
            info.setLayoutParams(
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView tMeta = new TextView(activity);
            tMeta.setText(
                    g.optString("field")
                            + " • "
                            + g.optString("kickoff")
                            + " • "
                            + g.optString("round"));
            tMeta.setTextColor(GOLD);
            tMeta.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
            info.addView(tMeta);

            TextView tMatch = new TextView(activity);
            tMatch.setText(g.optString("away") + " vs " + g.optString("home"));
            tMatch.setTextColor(Color.WHITE);
            tMatch.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
            tMatch.setTypeface(Typeface.DEFAULT_BOLD);
            info.addView(tMatch);
            row.addView(info);

            final EditText etA = new EditText(activity);
            etA.setInputType(InputType.TYPE_CLASS_NUMBER);
            etA.setHint("—");
            etA.setHintTextColor(0xFF6E8196);
            etA.setText(g.isNull("awayScore") ? "" : String.valueOf(g.optInt("awayScore")));
            etA.setTextColor(Color.WHITE);
            etA.setGravity(Gravity.CENTER);
            etA.setBackground(roundedBg(0xFF09111A, 0x33FFFFFF, 6f, activity));
            row.addView(
                    etA, new LinearLayout.LayoutParams(dp(activity, 44), dp(activity, 34)));

            final EditText etH = new EditText(activity);
            etH.setInputType(InputType.TYPE_CLASS_NUMBER);
            etH.setHint("—");
            etH.setHintTextColor(0xFF6E8196);
            etH.setText(g.isNull("homeScore") ? "" : String.valueOf(g.optInt("homeScore")));
            etH.setTextColor(Color.WHITE);
            etH.setGravity(Gravity.CENTER);
            etH.setBackground(roundedBg(0xFF09111A, 0x33FFFFFF, 6f, activity));
            LinearLayout.LayoutParams hLp =
                    new LinearLayout.LayoutParams(dp(activity, 44), dp(activity, 34));
            hLp.leftMargin = dp(activity, 4);
            hLp.rightMargin = dp(activity, 6);
            row.addView(etH, hLp);

            TextView btnSaveScore =
                    makePillBtn(
                            activity,
                            "Save",
                            0xFF17362A,
                            EMERALD,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    try {
                                        String sa = etA.getText().toString().trim();
                                        String sh = etH.getText().toString().trim();
                                        g.put(
                                                "awayScore",
                                                sa.isEmpty()
                                                        ? JSONObject.NULL
                                                        : Integer.parseInt(sa));
                                        g.put(
                                                "homeScore",
                                                sh.isEmpty()
                                                        ? JSONObject.NULL
                                                        : Integer.parseInt(sh));
                                        saveSt.run();
                                        rerender.run();
                                    } catch (Exception ignored) {
                                    }
                                }
                            });
            row.addView(btnSaveScore);

            if (callback != null) {
                TextView btnLive =
                        makePillBtn(
                                activity,
                                "Live",
                                0xFF1B2838,
                                SKY,
                                new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        dlg.dismiss();
                                        callback.onLoadTournamentMatchup(
                                                st.optString("title", "Jamboree")
                                                        + " • "
                                                        + g.optString("field"),
                                                g.optString("away").replaceFirst("^#\\d+\\s+", ""),
                                                g.optString("home").replaceFirst("^#\\d+\\s+", ""),
                                                g.isNull("awayScore") ? 0 : g.optInt("awayScore"),
                                                g.isNull("homeScore") ? 0 : g.optInt("homeScore"));
                                    }
                                });
                LinearLayout.LayoutParams lLp =
                        new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT);
                lLp.leftMargin = dp(activity, 4);
                row.addView(btnLive, lLp);
            }
            body.addView(row, rLp);
        }
    }

    private static void publishTournamentToCloud(
            final Activity activity,
            final JSONObject st,
            final Runnable rerender,
            final String[] tab) {
        IO_POOL.execute(
                new Runnable() {
                    @Override
                    public void run() {
                        try {
                            URL u = new URL(CLOUD_TOURNEY_API);
                            HttpURLConnection conn = (HttpURLConnection) u.openConnection();
                            conn.setRequestMethod("POST");
                            conn.setConnectTimeout(9000);
                            conn.setReadTimeout(9000);
                            conn.setDoOutput(true);
                            conn.setRequestProperty(
                                    "Content-Type", "application/json; charset=utf-8");

                            JSONObject body = new JSONObject();
                            body.put("code", st.optString("code"));
                            body.put("writeToken", st.optString("writeToken"));
                            body.put("tournament", st);
                            byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
                            OutputStream os = conn.getOutputStream();
                            os.write(bytes);
                            os.close();

                            final int status = conn.getResponseCode();
                            MAIN_HANDLER.post(
                                    new Runnable() {
                                        @Override
                                        public void run() {
                                            if (status >= 200 && status < 300) {
                                                tab[0] = "qr";
                                                rerender.run();
                                                Toast.makeText(
                                                                activity,
                                                                "Published live Complex QR Board!",
                                                                Toast.LENGTH_SHORT)
                                                        .show();
                                            } else {
                                                Toast.makeText(
                                                                activity,
                                                                "Cloud publish returned HTTP "
                                                                        + status,
                                                                Toast.LENGTH_SHORT)
                                                        .show();
                                            }
                                        }
                                    });
                        } catch (final Exception e) {
                            MAIN_HANDLER.post(
                                    new Runnable() {
                                        @Override
                                        public void run() {
                                            Toast.makeText(
                                                            activity,
                                                            "Offline — QR ready locally ("
                                                                    + e.getMessage()
                                                                    + ")",
                                                            Toast.LENGTH_SHORT)
                                                    .show();
                                        }
                                    });
                        }
                    }
                });
    }

    private static void fetchSharedTournament(
            final Activity activity,
            final String code,
            final JSONObject[] targetSlot,
            final Runnable rerender) {
        IO_POOL.execute(
                new Runnable() {
                    @Override
                    public void run() {
                        try {
                            URL u = new URL(CLOUD_TOURNEY_API + "?code=" + Uri.encode(code));
                            HttpURLConnection conn = (HttpURLConnection) u.openConnection();
                            conn.setConnectTimeout(8000);
                            conn.setReadTimeout(8000);
                            if (conn.getResponseCode() != 200) {
                                throw new RuntimeException("Code not found");
                            }
                            BufferedReader br =
                                    new BufferedReader(
                                            new InputStreamReader(
                                                    conn.getInputStream(), StandardCharsets.UTF_8));
                            StringBuilder sb = new StringBuilder();
                            String line;
                            while ((line = br.readLine()) != null) sb.append(line);
                            br.close();
                            final JSONObject parsed = new JSONObject(sb.toString());
                            MAIN_HANDLER.post(
                                    new Runnable() {
                                        @Override
                                        public void run() {
                                            targetSlot[0] = parsed;
                                            rerender.run();
                                        }
                                    });
                        } catch (Exception e) {
                            MAIN_HANDLER.post(
                                    new Runnable() {
                                        @Override
                                        public void run() {
                                            Toast.makeText(
                                                            activity,
                                                            "Tournament code "
                                                                    + code
                                                                    + " not found.",
                                                            Toast.LENGTH_SHORT)
                                                    .show();
                                        }
                                    });
                        }
                    }
                });
    }

    // =========================================================================
    // 6. HANDS-FREE "DRIVE HOME" CAR AUDIO DASHBOARD FOR ★ MY TEAMS
    // =========================================================================

    private static boolean hasAnyStarredTeam(Context ctx) {
        SharedPreferences p = ctx.getSharedPreferences("sideline_wave7_hub", Context.MODE_PRIVATE);
        String csv = p.getString("fav_teams_csv", "");
        return csv != null && !csv.trim().isEmpty();
    }

    public static void showCarAudioDriveHomeDialog(
            final Activity activity,
            final UiTheme theme,
            final EspnRosterClient espnClient,
            final StadiumPaAnnouncer paAnnouncer) {
        final Dialog dlg = new Dialog(activity, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        if (dlg.getWindow() != null) {
            dlg.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }

        final boolean[] favsOnly = new boolean[] {hasAnyStarredTeam(activity)};
        final boolean[] voiceMuted = new boolean[] {false};
        final List<EspnRosterClient.LiveScoreboardGame> latestGames = new ArrayList<>();
        final Map<String, int[]> seenScores = new HashMap<>(); // eventId -> [away, home, rz(0/1), post(0/1)]
        final List<String> spokenLog = new ArrayList<>();
        final String[] statusText =
                new String[] {"Connecting to live NFL & NCAA scoreboard..."};

        final LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF05080C);
        root.setPadding(dp(activity, 16), dp(activity, 18), dp(activity, 16), dp(activity, 16));
        dlg.setContentView(root);

        final Runnable[] renderUi = new Runnable[1];
        renderUi[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        root.removeAllViews();

                        LinearLayout top = new LinearLayout(activity);
                        top.setOrientation(LinearLayout.HORIZONTAL);
                        top.setGravity(Gravity.CENTER_VERTICAL);

                        LinearLayout titleCol = new LinearLayout(activity);
                        titleCol.setOrientation(LinearLayout.VERTICAL);
                        titleCol.setLayoutParams(
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                        TextView kicker = new TextView(activity);
                        kicker.setText("HANDS-FREE DRIVE HOME CAR AUDIO • 25S LIVE POLL");
                        kicker.setTextColor(GOLD);
                        kicker.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
                        ProStudioUi.applyMicroLabel(kicker);
                        titleCol.addView(kicker);

                        TextView stLine = new TextView(activity);
                        stLine.setText(statusText[0]);
                        stLine.setTextColor(0xFF93A5B8);
                        stLine.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
                        titleCol.addView(stLine);
                        top.addView(titleCol);

                        TextView btnExit =
                                makePillBtn(
                                        activity,
                                        "Exit Car Mode",
                                        0xFF2B1820,
                                        0xFFFFB4AB,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                dlg.dismiss();
                                            }
                                        });
                        top.addView(btnExit);
                        root.addView(top);

                        // Big Automotive Touch Action Bar
                        LinearLayout bar = new LinearLayout(activity);
                        bar.setOrientation(LinearLayout.HORIZONTAL);
                        LinearLayout.LayoutParams barLp =
                                new LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.WRAP_CONTENT);
                        barLp.topMargin = dp(activity, 12);
                        barLp.bottomMargin = dp(activity, 12);

                        final List<EspnRosterClient.LiveScoreboardGame> watched = new ArrayList<>();
                        for (EspnRosterClient.LiveScoreboardGame g : latestGames) {
                            boolean isFav =
                                    Wave7LiveHubSuite.isFavoriteTeam(
                                                    activity, g.league, g.awayAbbrev)
                                            || Wave7LiveHubSuite.isFavoriteTeam(
                                                    activity, g.league, g.homeAbbrev);
                            if (!favsOnly[0] || isFav) watched.add(g);
                        }

                        TextView btnSpeakNow =
                                makePillBtn(
                                        activity,
                                        "Speak Scores Now",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                if (watched.isEmpty()) {
                                                    if (paAnnouncer != null) {
                                                        paAnnouncer.speakDirect(
                                                                "No active watched games on the scoreboard right now.");
                                                    }
                                                    return;
                                                }
                                                StringBuilder sb = new StringBuilder();
                                                int limit = Math.min(4, watched.size());
                                                for (int i = 0; i < limit; i++) {
                                                    EspnRosterClient.LiveScoreboardGame g =
                                                            watched.get(i);
                                                    if (i > 0) sb.append(". ");
                                                    if ("pre".equals(g.state)) {
                                                        sb.append(g.awayName)
                                                                .append(" at ")
                                                                .append(g.homeName)
                                                                .append(", ")
                                                                .append(g.statusDetail);
                                                    } else {
                                                        sb.append(g.awayName)
                                                                .append(" ")
                                                                .append(g.awayScore)
                                                                .append(", ")
                                                                .append(g.homeName)
                                                                .append(" ")
                                                                .append(g.homeScore)
                                                                .append(", ")
                                                                .append(g.statusDetail);
                                                    }
                                                }
                                                String msg = sb.toString();
                                                spokenLog.add(0, "Readout: " + msg);
                                                if (paAnnouncer != null) paAnnouncer.speakDirect(msg);
                                                renderUi[0].run();
                                            }
                                        });
                        LinearLayout.LayoutParams b1Lp =
                                new LinearLayout.LayoutParams(
                                        0, dp(activity, 50), 1.2f);
                        b1Lp.rightMargin = dp(activity, 8);
                        bar.addView(btnSpeakNow, b1Lp);

                        TextView btnMute =
                                makePillBtn(
                                        activity,
                                        voiceMuted[0] ? "Voice: MUTED" : "Voice: ON",
                                        voiceMuted[0] ? 0xFF1B2838 : 0xFF17362A,
                                        voiceMuted[0] ? 0xFF93A5B8 : EMERALD,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                voiceMuted[0] = !voiceMuted[0];
                                                renderUi[0].run();
                                            }
                                        });
                        LinearLayout.LayoutParams b2Lp =
                                new LinearLayout.LayoutParams(0, dp(activity, 50), 1f);
                        b2Lp.rightMargin = dp(activity, 8);
                        bar.addView(btnMute, b2Lp);

                        TextView btnFilter =
                                makePillBtn(
                                        activity,
                                        favsOnly[0] ? "★ My Teams" : "All Games",
                                        0xFF1B2838,
                                        Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                favsOnly[0] = !favsOnly[0];
                                                renderUi[0].run();
                                            }
                                        });
                        bar.addView(
                                btnFilter,
                                new LinearLayout.LayoutParams(0, dp(activity, 50), 1f));
                        root.addView(bar, barLp);

                        ScrollView sc = new ScrollView(activity);
                        LinearLayout list = new LinearLayout(activity);
                        list.setOrientation(LinearLayout.VERTICAL);

                        if (watched.isEmpty()) {
                            TextView empty = new TextView(activity);
                            empty.setText(
                                    favsOnly[0]
                                            ? "No ★ My Teams games on the live slate right now.\nTap '★ My Teams' above to switch to All NFL & NCAA games."
                                            : "No NFL or NCAA games returned on the current live slate.");
                            empty.setTextColor(0xFFB6C4D4);
                            empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
                            empty.setPadding(
                                    dp(activity, 14),
                                    dp(activity, 24),
                                    dp(activity, 14),
                                    dp(activity, 24));
                            list.addView(empty);
                        } else {
                            int maxShow = Math.min(8, watched.size());
                            for (int i = 0; i < maxShow; i++) {
                                EspnRosterClient.LiveScoreboardGame g = watched.get(i);
                                LinearLayout card = new LinearLayout(activity);
                                card.setOrientation(LinearLayout.VERTICAL);
                                int stroke =
                                        g.isRedZone
                                                ? CRIMSON
                                                : ("in".equals(g.state) ? EMERALD : 0x26FFFFFF);
                                card.setBackground(roundedBg(0xFF0B131E, stroke, 16f, activity));
                                card.setPadding(
                                        dp(activity, 16),
                                        dp(activity, 14),
                                        dp(activity, 16),
                                        dp(activity, 14));
                                LinearLayout.LayoutParams cLp =
                                        new LinearLayout.LayoutParams(
                                                ViewGroup.LayoutParams.MATCH_PARENT,
                                                ViewGroup.LayoutParams.WRAP_CONTENT);
                                cLp.bottomMargin = dp(activity, 10);

                                TextView meta = new TextView(activity);
                                meta.setText(
                                        g.league.toUpperCase(Locale.US)
                                                + "  •  "
                                                + (g.isRedZone ? "RED ZONE" : g.statusDetail));
                                meta.setTextColor(g.isRedZone ? CRIMSON : GOLD);
                                meta.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
                                meta.setTypeface(Typeface.DEFAULT_BOLD);
                                card.addView(meta);

                                card.addView(
                                        makeOversizedCarScoreRow(
                                                activity,
                                                g.awayAbbrev,
                                                "pre".equals(g.state)
                                                        ? "—"
                                                        : String.valueOf(g.awayScore)));
                                card.addView(
                                        makeOversizedCarScoreRow(
                                                activity,
                                                g.homeAbbrev,
                                                "pre".equals(g.state)
                                                        ? "—"
                                                        : String.valueOf(g.homeScore)));
                                list.addView(card, cLp);
                            }
                        }

                        if (!spokenLog.isEmpty()) {
                            TextView logHdr = new TextView(activity);
                            logHdr.setText("RECENT AUTOMATIC VOICE CALLOUTS");
                            logHdr.setTextColor(EMERALD);
                            logHdr.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
                            logHdr.setPadding(0, dp(activity, 8), 0, dp(activity, 4));
                            ProStudioUi.applyMicroLabel(logHdr);
                            list.addView(logHdr);

                            int maxLog = Math.min(5, spokenLog.size());
                            for (int i = 0; i < maxLog; i++) {
                                TextView lt = new TextView(activity);
                                lt.setText("• " + spokenLog.get(i));
                                lt.setTextColor(0xFFDCE6F2);
                                lt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
                                list.addView(lt);
                            }
                        }

                        sc.addView(list);
                        root.addView(
                                sc,
                                new LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
                    }
                };

        final boolean[] firstFetch = new boolean[] {true};
        final Runnable pollLoop =
                new Runnable() {
                    @Override
                    public void run() {
                        if (!dlg.isShowing()) return;
                        espnClient.fetchLiveScoreboard(
                                "all",
                                new EspnRosterClient.LiveScoreboardCallback() {
                                    @Override
                                    public void onSuccess(
                                            List<EspnRosterClient.LiveScoreboardGame> games) {
                                        if (!dlg.isShowing()) return;
                                        latestGames.clear();
                                        if (games != null) latestGames.addAll(games);
                                        String nowStr =
                                                new SimpleDateFormat("h:mm:ss a", Locale.US)
                                                        .format(new Date());
                                        statusText[0] = "Live Sync " + nowStr;

                                        for (EspnRosterClient.LiveScoreboardGame g : latestGames) {
                                            boolean watched =
                                                    !favsOnly[0]
                                                            || Wave7LiveHubSuite.isFavoriteTeam(
                                                                    activity,
                                                                    g.league,
                                                                    g.awayAbbrev)
                                                            || Wave7LiveHubSuite.isFavoriteTeam(
                                                                    activity,
                                                                    g.league,
                                                                    g.homeAbbrev);
                                            int[] prev = seenScores.get(g.eventId);
                                            int rzFlag = g.isRedZone ? 1 : 0;
                                            int postFlag = "post".equals(g.state) ? 1 : 0;
                                            if (prev != null && !firstFetch[0] && watched) {
                                                String callout = null;
                                                if (g.awayScore != prev[0]
                                                        || g.homeScore != prev[1]) {
                                                    callout =
                                                            "Score update: "
                                                                    + g.awayName
                                                                    + " "
                                                                    + g.awayScore
                                                                    + ", "
                                                                    + g.homeName
                                                                    + " "
                                                                    + g.homeScore
                                                                    + ". "
                                                                    + g.statusDetail;
                                                } else if (rzFlag == 1 && prev[2] == 0) {
                                                    callout =
                                                            "Red Zone alert: "
                                                                    + g.awayName
                                                                    + " at "
                                                                    + g.homeName;
                                                } else if (postFlag == 1 && prev[3] == 0) {
                                                    callout =
                                                            "Final score: "
                                                                    + g.awayName
                                                                    + " "
                                                                    + g.awayScore
                                                                    + ", "
                                                                    + g.homeName
                                                                    + " "
                                                                    + g.homeScore;
                                                }
                                                if (callout != null) {
                                                    spokenLog.add(0, callout);
                                                    if (!voiceMuted[0] && paAnnouncer != null) {
                                                        paAnnouncer.speakDirect(callout);
                                                    }
                                                }
                                            }
                                            seenScores.put(
                                                    g.eventId,
                                                    new int[] {
                                                        g.awayScore, g.homeScore, rzFlag, postFlag
                                                    });
                                        }
                                        firstFetch[0] = false;
                                        renderUi[0].run();
                                    }

                                    @Override
                                    public void onError(String message) {
                                        if (!dlg.isShowing()) return;
                                        statusText[0] = "Retrying live scoreboard in 25s...";
                                        renderUi[0].run();
                                    }
                                });
                        MAIN_HANDLER.postDelayed(this, 25000L);
                    }
                };

        renderUi[0].run();
        dlg.show();
        MAIN_HANDLER.post(pollLoop);
    }

    private static LinearLayout makeOversizedCarScoreRow(
            Context ctx, String abbrev, String scoreText) {
        LinearLayout r = new LinearLayout(ctx);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, dp(ctx, 4), 0, 0);

        TextView tvTeam = new TextView(ctx);
        tvTeam.setText(abbrev);
        tvTeam.setTextColor(Color.WHITE);
        tvTeam.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28f);
        ProStudioUi.applyTabularDisplay(tvTeam, 0.03f);
        tvTeam.setLayoutParams(
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        r.addView(tvTeam);

        TextView tvSc = new TextView(ctx);
        tvSc.setText(scoreText);
        tvSc.setTextColor(GOLD);
        tvSc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 30f);
        ProStudioUi.applyTabularDisplay(tvSc, 0.02f);
        r.addView(tvSc);
        return r;
    }
}
