package com.sidelinefamily.football;

import android.app.Activity;
import android.app.Dialog;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Wave 11 (v4.7.0): Two-Way Google Dreambeans (com.google.android.apps.labs.lotus) Integration:
 * 1. Incoming Native Android Share Target (Intent.ACTION_SEND text/plain & image/*) -> Dreambeans Story Locker
 *    with persistent local illustration caching, 1-tap Pin to Opponent Scout Book, and Pin to Game Note.
 * 2. Outgoing Opt-In Personal Intelligence Context Bridge (ZERO automatic Google Calendar writes):
 *    - 1080x1350 Photographic Gameday Memory Card saved directly to MediaStore Pictures/SidelineFamily
 *      so Google Photos indexes gameday moments for Dreambeans overnight visual stories.
 *    - Structured Gmail Self-Brief composer targeting com.google.android.gm / mailto: with 100% real game
 *      scores, play highlights, and roster notes.
 * 3. Direct 1-Tap Google Dreambeans App Launcher (com.google.android.apps.labs.lotus -> Play Store / Labs fallback).
 */
public final class DreambeansBridgeSuite {

    public static final String DREAMBEANS_PACKAGE = "com.google.android.apps.labs.lotus";
    private static final String GMAIL_PACKAGE = "com.google.android.gm";
    private static final String DREAMBEANS_LABS_URL = "https://labs.google/dreambeans";
    private static final String DREAMBEANS_PLAY_MARKET =
            "market://details?id=com.google.android.apps.labs.lotus";
    private static final String DREAMBEANS_PLAY_WEB =
            "https://play.google.com/store/apps/details?id=com.google.android.apps.labs.lotus";

    private static final String PREFS_NAME = "sideline_dreambeans_bridge_v1";
    private static final String KEY_LOCKER_JSON = "dreambeans_locker_items_v1";
    private static final String KEY_SELF_EMAIL = "dreambeans_self_email_v1";

    private static final String WAVE9_PREFS = "sideline_wave9_utility";
    private static final String WAVE9_SCOUT_KEY = "opponent_scout_notes_v1";

    private static final int GOLD_BG = 0xFFFCC934;
    private static final int GOLD_FG = 0xFF10161E;
    private static final int EMERALD = 0xFF50E39A;
    private static final int CRIMSON = 0xFFFF5C6C;
    private static final int SKY = 0xFF38BDF8;

    private static final Pattern URL_PATTERN =
            Pattern.compile("https?://[^\\s\"'<>]+", Pattern.CASE_INSENSITIVE);

    public interface BridgeCallbacks {
        void onPinBeanToGameNote(String noteTitle);
        void onScoutBookUpdated();
    }

    private DreambeansBridgeSuite() {}

    public static boolean isDreambeansInstalled(Context ctx) {
        try {
            return ctx.getPackageManager().getLaunchIntentForPackage(DREAMBEANS_PACKAGE) != null;
        } catch (Exception e) {
            return false;
        }
    }

    public static void openGoogleDreambeansApp(Activity activity) {
        try {
            Intent launch = activity.getPackageManager().getLaunchIntentForPackage(DREAMBEANS_PACKAGE);
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                activity.startActivity(launch);
                return;
            }
        } catch (Exception ignored) {
        }
        try {
            Intent market = new Intent(Intent.ACTION_VIEW, Uri.parse(DREAMBEANS_PLAY_MARKET));
            activity.startActivity(market);
        } catch (Exception e) {
            try {
                activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(DREAMBEANS_LABS_URL)));
            } catch (Exception ignored) {
            }
        }
    }

    // ========================================================================
    // INCOMING SHARE TARGET: GOOGLE DREAMBEANS -> SIDELINE FAMILY LOCKER
    // ========================================================================

    @SuppressWarnings("deprecation")
    public static boolean ingestIncomingAndroidShare(Context ctx, Intent intent) {
        if (ctx == null || intent == null) return false;
        if (!Intent.ACTION_SEND.equals(intent.getAction())) return false;

        String mime = intent.getType() == null ? "" : intent.getType().toLowerCase(Locale.US);
        String subject = intent.getStringExtra(Intent.EXTRA_SUBJECT);
        String text = intent.getStringExtra(Intent.EXTRA_TEXT);
        Uri streamUri = intent.getParcelableExtra(Intent.EXTRA_STREAM);

        String savedImagePath = "";
        if (streamUri != null && (mime.startsWith("image/") || text == null)) {
            savedImagePath = copySharedImageToInternalDir(ctx, streamUri);
        }

        String cleanText = text == null ? "" : text.trim();
        String url = extractFirstUrl(cleanText);
        String bodyWithoutUrl = !url.isEmpty() ? cleanText.replace(url, "").trim() : cleanText;
        String title = subject != null ? subject.trim() : "";
        if (title.isEmpty()) {
            if (!bodyWithoutUrl.isEmpty()) {
                String firstLine = bodyWithoutUrl.split("\\r?\\n")[0].trim();
                title = firstLine.length() > 72 ? firstLine.substring(0, 72) + "..." : firstLine;
            } else if (!url.isEmpty()) {
                title = url.contains("labs.google")
                        ? "Google Dreambeans Illustrated Story"
                        : "Shared Dreambeans Link";
            } else if (!savedImagePath.isEmpty()) {
                title = "Google Dreambeans Illustrated Card";
            }
        }

        // Reset intent action so rotation or resume never re-imports the same shared item
        intent.setAction(Intent.ACTION_MAIN);

        if (title.isEmpty() && bodyWithoutUrl.isEmpty() && url.isEmpty() && savedImagePath.isEmpty()) {
            return false;
        }

        saveBeanToLocker(ctx, title, bodyWithoutUrl, url, savedImagePath, "Shared via Android Share Sheet");
        return true;
    }

    private static String copySharedImageToInternalDir(Context ctx, Uri uri) {
        ContentResolver cr = ctx.getContentResolver();
        try (InputStream in = cr.openInputStream(uri)) {
            if (in == null) return "";
            Bitmap raw = BitmapFactory.decodeStream(in);
            if (raw == null) return "";
            int maxDim = 960;
            Bitmap scaled = raw;
            if (raw.getWidth() > maxDim || raw.getHeight() > maxDim) {
                float ratio = Math.min((float) maxDim / raw.getWidth(), (float) maxDim / raw.getHeight());
                int nw = Math.max(1, Math.round(raw.getWidth() * ratio));
                int nh = Math.max(1, Math.round(raw.getHeight() * ratio));
                scaled = Bitmap.createScaledBitmap(raw, nw, nh, true);
            }
            File dir = new File(ctx.getFilesDir(), "dreambeans");
            if (!dir.exists()) dir.mkdirs();
            File out = new File(dir, "bean_" + System.currentTimeMillis() + ".png");
            try (FileOutputStream fos = new FileOutputStream(out)) {
                scaled.compress(Bitmap.CompressFormat.PNG, 92, fos);
            }
            return out.getAbsolutePath();
        } catch (Exception e) {
            return "";
        }
    }

    public static List<JSONObject> loadLockerItems(Context ctx) {
        List<JSONObject> list = new ArrayList<>();
        String raw = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_LOCKER_JSON, "[]");
        try {
            JSONArray arr = new JSONArray(raw == null ? "[]" : raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o != null) list.add(o);
            }
        } catch (Exception ignored) {
        }
        return list;
    }

    private static void writeLockerItems(Context ctx, List<JSONObject> items) {
        JSONArray arr = new JSONArray();
        for (int i = 0; i < Math.min(60, items.size()); i++) {
            arr.put(items.get(i));
        }
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LOCKER_JSON, arr.toString())
                .apply();
    }

    public static void saveBeanToLocker(
            Context ctx,
            String title,
            String body,
            String url,
            String imagePath,
            String sourceLabel) {
        List<JSONObject> cur = loadLockerItems(ctx);
        JSONObject o = new JSONObject();
        try {
            o.put("id", "bean_" + System.currentTimeMillis());
            o.put("title", title == null || title.trim().isEmpty() ? "Dreambeans Story" : title.trim());
            o.put("body", body == null ? "" : body.trim());
            o.put("url", url == null ? "" : url.trim());
            o.put("imagePath", imagePath == null ? "" : imagePath.trim());
            o.put("source", sourceLabel == null ? "Google Dreambeans" : sourceLabel);
            o.put("savedAt", new SimpleDateFormat("MMM d, yyyy h:mm a", Locale.US).format(new Date()));
        } catch (Exception ignored) {
        }
        cur.add(0, o);
        writeLockerItems(ctx, cur);
    }

    // ========================================================================
    // OUTGOING BRIDGE #1: SAVE 1080x1350 GAMEDAY CARD TO GOOGLE PHOTOS
    // ========================================================================

    public static Uri saveGamedayStoryCardToGooglePhotos(
            Activity activity, GameState game, int stadiumDrawableResId) {
        Bitmap bmp = renderGamedayMemoryCardBitmap(activity, game, stadiumDrawableResId);
        if (bmp == null) return null;

        String away = game != null ? game.awayName : "Away";
        String home = game != null ? game.homeName : "Home";
        int aSc = game != null ? game.awayScore : 0;
        int hSc = game != null ? game.homeScore : 0;
        String dateStamp = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        String displayName = "SidelineFamily_" + dateStamp + "_" + System.currentTimeMillis() + ".png";
        String description = "Sideline Family Football Gameday Memory: "
                + away + " " + aSc + " vs " + home + " " + hSc + " (" + dateStamp + ")";

        ContentResolver resolver = activity.getContentResolver();
        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME, displayName);
        values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
        values.put(MediaStore.Images.Media.DESCRIPTION, description);
        if (Build.VERSION.SDK_INT >= 29) {
            values.put(MediaStore.Images.Media.RELATIVE_PATH,
                    Environment.DIRECTORY_PICTURES + "/SidelineFamily");
            values.put(MediaStore.Images.Media.IS_PENDING, 1);
        }

        Uri uri = null;
        try {
            uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            if (uri == null) return null;
            try (OutputStream out = resolver.openOutputStream(uri)) {
                if (out == null) return null;
                bmp.compress(Bitmap.CompressFormat.PNG, 95, out);
            }
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues done = new ContentValues();
                done.put(MediaStore.Images.Media.IS_PENDING, 0);
                resolver.update(uri, done, null, null);
            }
            return uri;
        } catch (Exception e) {
            if (uri != null) {
                try {
                    resolver.delete(uri, null, null);
                } catch (Exception ignored) {
                }
            }
            return null;
        }
    }

    private static Bitmap renderGamedayMemoryCardBitmap(
            Context ctx, GameState game, int stadiumResId) {
        int W = 1080;
        int H = 1350;
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(0xFF070B10);

        try {
            Bitmap bg = BitmapFactory.decodeResource(ctx.getResources(), stadiumResId);
            if (bg != null) {
                float scale = Math.max((float) W / bg.getWidth(), (float) H / bg.getHeight());
                int dw = Math.round(bg.getWidth() * scale);
                int dh = Math.round(bg.getHeight() * scale);
                Paint imgPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
                imgPaint.setAlpha(90);
                Bitmap scaled = Bitmap.createScaledBitmap(bg, dw, dh, true);
                c.drawBitmap(scaled, (W - dw) * 0.5f, (H - dh) * 0.5f, imgPaint);
            }
        } catch (Throwable ignored) {
        }

        Paint gradPaint = new Paint();
        gradPaint.setShader(new LinearGradient(
                0, 0, 0, H,
                new int[] {0x88070B10, 0xD8070B10, 0xF7070B10},
                new float[] {0f, 0.52f, 1f},
                Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, H, gradPaint);

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(GOLD_BG);
        c.drawRoundRect(new RectF(72, 74, 206, 84), 4, 4, p);

        p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        p.setTextSize(28f);
        c.drawText("SIDELINE FAMILY  •  GAMEDAY MEMORY CARD", 72, 128, p);

        String dateTxt = new SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.US).format(new Date());
        p.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        p.setColor(0xFFB8C7D8);
        p.setTextSize(27f);
        c.drawText(dateTxt, 72, 172, p);

        int awayCol = game != null ? game.parseAwayColor() : 0xFFC44D21;
        int homeCol = game != null ? game.parseHomeColor() : 0xFF1B5E3A;
        drawTeamScoreBlock(c, 238, "AWAY", game != null ? game.awayName : "Away",
                game != null ? game.awayScore : 0, awayCol);
        drawTeamScoreBlock(c, 478, "HOME", game != null ? game.homeName : "Home",
                game != null ? game.homeScore : 0, homeCol);

        // Highlights panel
        Paint cardP = new Paint(Paint.ANTI_ALIAS_FLAG);
        cardP.setColor(0xE60F1722);
        c.drawRoundRect(new RectF(72, 736, W - 72, 1185), 28, 28, cardP);

        p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        p.setColor(EMERALD);
        p.setTextSize(26f);
        c.drawText("REAL SCORING & SIDELINE HIGHLIGHTS", 112, 796, p);

        List<GameState.PlayEntry> highlights = new ArrayList<>();
        if (game != null && game.plays != null) {
            for (int i = Math.max(0, game.plays.size() - 6); i < game.plays.size(); i++) {
                GameState.PlayEntry pe = game.plays.get(i);
                if (pe != null && (pe.points > 0 || (pe.player != null && !pe.player.isEmpty()))) {
                    highlights.add(pe);
                }
            }
        }

        p.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        p.setColor(0xFFE8EEF5);
        p.setTextSize(27f);
        if (highlights.isEmpty()) {
            String fallback = (game != null ? game.awayName : "Away") + " vs "
                    + (game != null ? game.homeName : "Home")
                    + "  •  " + (game != null ? game.status.toUpperCase(Locale.US) : "GAMEDAY");
            c.drawText(fallback, 112, 864, p);
        } else {
            float py = 860f;
            for (GameState.PlayEntry pe : highlights) {
                String line = "• " + pe.label
                        + (pe.points > 0 ? (" (+" + pe.points + ")") : "")
                        + ((pe.player != null && !pe.player.isEmpty()) ? (" — " + pe.player) : "");
                if (line.length() > 54) line = line.substring(0, 54) + "...";
                c.drawText(line, 112, py, p);
                py += 50f;
            }
        }

        p.setColor(0xFF8CA0B5);
        p.setTextSize(23f);
        c.drawText("Saved in Pictures/SidelineFamily for Google Photos & Google Dreambeans", 72, 1266, p);
        return bmp;
    }

    private static void drawTeamScoreBlock(
            Canvas c, float topY, String sideTag, String teamName, int score, int teamColor) {
        Paint box = new Paint(Paint.ANTI_ALIAS_FLAG);
        box.setColor(0xEB111A26);
        c.drawRoundRect(new RectF(72, topY, 1008, topY + 208), 28, 28, box);

        box.setColor(teamColor);
        c.drawRoundRect(new RectF(72, topY, 96, topY + 208), 14, 14, box);

        Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
        txt.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        txt.setColor(0xFF93A5B8);
        txt.setTextSize(24f);
        c.drawText(sideTag, 126, topY + 58, txt);

        txt.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        txt.setColor(Color.WHITE);
        txt.setTextSize(52f);
        String cleanName = teamName == null ? "Team" : teamName;
        if (cleanName.length() > 18) cleanName = cleanName.substring(0, 18);
        c.drawText(cleanName, 126, topY + 136, txt);

        txt.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        txt.setColor(GOLD_BG);
        txt.setTextSize(112f);
        txt.setTextAlign(Paint.Align.RIGHT);
        c.drawText(String.valueOf(score), 968, topY + 148, txt);
    }

    // ========================================================================
    // OUTGOING BRIDGE #2: STRUCTURED GMAIL SELF-BRIEF FOR DREAMBEANS
    // ========================================================================

    public static String buildDreambeansGamedayBriefText(
            GameState game,
            List<SidelineDatabaseHelper.SavedGameSummary> savedGames,
            List<GameState.RosterPlayer> roster) {
        String dateStr = new SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.US).format(new Date());
        String away = game != null ? game.awayName : "Away";
        String home = game != null ? game.homeName : "Home";
        int aSc = game != null ? game.awayScore : 0;
        int hSc = game != null ? game.homeScore : 0;

        StringBuilder sb = new StringBuilder();
        sb.append("Sideline Family Gameday Brief — ").append(dateStr).append('\n');
        sb.append("Matchup: ").append(away).append(' ').append(aSc)
                .append(" vs ").append(home).append(' ').append(hSc).append('\n');
        if (game != null) {
            sb.append("Division: ").append(FootballRulesEngine.getLevelById(game.levelId).fullName)
                    .append(" • Status: ").append(game.status.toUpperCase(Locale.US)).append('\n');
            if (game.title != null && !game.title.trim().isEmpty()) {
                sb.append("Game Note / Venue: ").append(game.title.trim()).append('\n');
            }
            if (game.plays != null && !game.plays.isEmpty()) {
                sb.append("\nReal Scoring & Play Highlights:\n");
                int start = Math.max(0, game.plays.size() - 8);
                for (int i = start; i < game.plays.size(); i++) {
                    GameState.PlayEntry pe = game.plays.get(i);
                    if (pe == null) continue;
                    if (pe.points > 0 || (pe.player != null && !pe.player.isEmpty())) {
                        sb.append("• ").append(pe.label);
                        if (pe.points > 0) sb.append(" (+").append(pe.points).append(')');
                        if (pe.player != null && !pe.player.isEmpty()) sb.append(" — ").append(pe.player);
                        sb.append('\n');
                    }
                }
            }
        }
        if (savedGames != null && !savedGames.isEmpty()) {
            sb.append("\nSaved Season Games on Device: ").append(savedGames.size()).append('\n');
        }
        if (roster != null && !roster.isEmpty()) {
            sb.append("Active Family / Team Roster (").append(roster.size()).append("): ");
            for (int i = 0; i < Math.min(12, roster.size()); i++) {
                if (i > 0) sb.append(", ");
                sb.append(roster.get(i).displayTag());
            }
            sb.append('\n');
        }
        sb.append("\nSent manually from Sideline Family Football for Google Dreambeans personal story context.");
        return sb.toString();
    }

    public static void composeGmailSelfBrief(
            Activity activity,
            String selfEmail,
            String subject,
            String body) {
        Intent emailIntent = new Intent(Intent.ACTION_SENDTO);
        String mailtoUri = "mailto:" + (selfEmail == null ? "" : Uri.encode(selfEmail.trim()));
        emailIntent.setData(Uri.parse(mailtoUri));
        emailIntent.putExtra(Intent.EXTRA_SUBJECT, subject);
        emailIntent.putExtra(Intent.EXTRA_TEXT, body);
        try {
            if (activity.getPackageManager().getLaunchIntentForPackage(GMAIL_PACKAGE) != null) {
                emailIntent.setPackage(GMAIL_PACKAGE);
                activity.startActivity(emailIntent);
                return;
            }
        } catch (Exception ignored) {
            emailIntent.setPackage(null);
        }
        try {
            activity.startActivity(Intent.createChooser(emailIntent, "Send Gameday Brief via Gmail"));
        } catch (Exception e) {
            Toast.makeText(activity, "No email app found on device", Toast.LENGTH_SHORT).show();
        }
    }

    // ========================================================================
    // MAIN TWO-WAY DREAMBEANS BRIDGE & LOCKER BOTTOM SHEET
    // ========================================================================

    public static void showDreambeansBridgeSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final SidelineDatabaseHelper dbHelper,
            final int stadiumHeroResId,
            final boolean startOnLockerTab,
            final BridgeCallbacks callbacks) {
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createBottomSheet(activity, theme, root);

        root.addView(buildHeaderRow(activity, theme, "Google Dreambeans Bridge", dlg));
        root.addView(spaceV(activity, 8));

        final LinearLayout host = new LinearLayout(activity);
        host.setOrientation(LinearLayout.VERTICAL);
        root.addView(host);

        final String[] activeTab = {startOnLockerTab ? "locker" : "bridge"};
        final SharedPreferences sp = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

        final Runnable[] renderRef = new Runnable[1];
        renderRef[0] = new Runnable() {
            @Override
            public void run() {
                host.removeAllViews();
                final List<JSONObject> items = loadLockerItems(activity);
                final boolean installed = isDreambeansInstalled(activity);

                // Top Launch Bar
                LinearLayout launchCard = makeCard(activity, theme);
                LinearLayout topRow = new LinearLayout(activity);
                topRow.setOrientation(LinearLayout.HORIZONTAL);
                topRow.setGravity(Gravity.CENTER_VERTICAL);

                LinearLayout leftCopy = new LinearLayout(activity);
                leftCopy.setOrientation(LinearLayout.VERTICAL);
                leftCopy.addView(makeLabel(
                        activity,
                        installed ? "GOOGLE DREAMBEANS INSTALLED ✓" : "GOOGLE LABS DREAMBEANS",
                        10.5f,
                        installed ? EMERALD : GOLD_BG,
                        true));
                leftCopy.addView(makeLabel(
                        activity,
                        "2-way Share-Target Locker & Photos / Gmail story context",
                        11.5f,
                        theme.textSecondary,
                        false));
                topRow.addView(leftCopy, new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                TextView btnOpen = makeActionPill(
                        activity,
                        installed ? "Open Dreambeans ↗" : "Get Dreambeans ↗",
                        GOLD_BG,
                        GOLD_FG);
                btnOpen.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        openGoogleDreambeansApp(activity);
                    }
                });
                topRow.addView(btnOpen);
                launchCard.addView(topRow);
                host.addView(launchCard);
                host.addView(spaceV(activity, 10));

                // Segmented 2-Tab Bar
                LinearLayout tabRow = new LinearLayout(activity);
                tabRow.setOrientation(LinearLayout.HORIZONTAL);
                tabRow.setPadding(dp(activity, 4), dp(activity, 4), dp(activity, 4), dp(activity, 4));
                tabRow.setBackground(UiTheme.roundedShape(
                        activity, theme.glassTileBg, 999f, theme.glassRimStroke, 1f));

                String[][] tabs = {
                    {"bridge", "Send to Dreambeans"},
                    {"locker", "Story Locker (" + items.size() + ")"}
                };
                for (final String[] tb : tabs) {
                    boolean sel = tb[0].equals(activeTab[0]);
                    TextView tBtn = makeLabel(
                            activity, tb[1], 11.8f, sel ? theme.onPrimary : theme.textSecondary, true);
                    tBtn.setGravity(Gravity.CENTER);
                    tBtn.setMinimumHeight(dp(activity, 36));
                    if (sel) {
                        tBtn.setBackground(UiTheme.roundedShape(activity, theme.primary, 999f, 0, 0f));
                    }
                    tBtn.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            activeTab[0] = tb[0];
                            renderRef[0].run();
                        }
                    });
                    tabRow.addView(tBtn, new LinearLayout.LayoutParams(
                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                }
                host.addView(tabRow);
                host.addView(spaceV(activity, 10));

                if ("bridge".equals(activeTab[0])) {
                    // 1. Save Illustrated Gameday Card to Google Photos (Pictures/SidelineFamily)
                    LinearLayout photoCard = makeCard(activity, theme);
                    photoCard.addView(makeLabel(
                            activity,
                            "1. SAVE GAMEDAY STORY CARD TO GOOGLE PHOTOS",
                            11f,
                            EMERALD,
                            true));
                    photoCard.addView(spaceV(activity, 4));
                    photoCard.addView(makeLabel(
                            activity,
                            "Saves a 1080×1350 photographic Gameday Memory Card directly into Pictures/SidelineFamily so Google Photos backs it up for Dreambeans' overnight visual stories.",
                            12f,
                            theme.textSecondary,
                            false));
                    photoCard.addView(spaceV(activity, 8));

                    TextView btnPhoto = makeActionPill(
                            activity,
                            "Save Gameday Card to Google Photos",
                            theme.primary,
                            theme.onPrimary);
                    btnPhoto.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Uri savedUri = saveGamedayStoryCardToGooglePhotos(
                                    activity, game, stadiumHeroResId);
                            if (savedUri != null) {
                                Toast.makeText(
                                        activity,
                                        "Saved to Pictures/SidelineFamily for Google Photos & Dreambeans!",
                                        Toast.LENGTH_LONG).show();
                            } else {
                                Toast.makeText(
                                        activity,
                                        "Unable to write Gameday Card to MediaStore",
                                        Toast.LENGTH_SHORT).show();
                            }
                        }
                    });
                    photoCard.addView(btnPhoto);
                    host.addView(photoCard);
                    host.addView(spaceV(activity, 10));

                    // 2. Compose Structured Gmail Self-Brief (100% Manual — Zero Calendar Writes)
                    LinearLayout gmailCard = makeCard(activity, theme);
                    gmailCard.addView(makeLabel(
                            activity,
                            "2. COMPOSE GMAIL SELF-BRIEF (ZERO AUTO-CALENDAR WRITES)",
                            11f,
                            GOLD_BG,
                            true));
                    gmailCard.addView(spaceV(activity, 4));
                    gmailCard.addView(makeLabel(
                            activity,
                            "Drafts a real-stats gameday brief in Gmail so Dreambeans' Personal Intelligence connector can dream up morning highlights & tailgate ideas.",
                            12f,
                            theme.textSecondary,
                            false));
                    gmailCard.addView(spaceV(activity, 8));

                    final EditText etEmail = makeInput(
                            activity, theme, "Your Gmail address (optional, saved locally)");
                    etEmail.setInputType(InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
                    etEmail.setText(sp.getString(KEY_SELF_EMAIL, ""));
                    gmailCard.addView(etEmail);
                    gmailCard.addView(spaceV(activity, 8));

                    final List<SidelineDatabaseHelper.SavedGameSummary> savedGames =
                            dbHelper != null ? dbHelper.listSavedGames() : new ArrayList<SidelineDatabaseHelper.SavedGameSummary>();
                    final List<GameState.RosterPlayer> roster =
                            dbHelper != null ? dbHelper.listFamilyPlayers() : new ArrayList<GameState.RosterPlayer>();
                    final String briefBody = buildDreambeansGamedayBriefText(game, savedGames, roster);
                    final String dateShort = new SimpleDateFormat("MMM d, yyyy", Locale.US).format(new Date());
                    final String subject = "[Sideline Family Football] "
                            + (game != null ? game.awayName : "Away") + " "
                            + (game != null ? game.awayScore : 0) + " - "
                            + (game != null ? game.homeScore : 0) + " "
                            + (game != null ? game.homeName : "Home") + " (" + dateShort + ")";

                    TextView btnGmail = makeActionPill(
                            activity, "Compose Gameday Brief in Gmail", GOLD_BG, GOLD_FG);
                    btnGmail.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            String em = etEmail.getText().toString().trim();
                            sp.edit().putString(KEY_SELF_EMAIL, em).apply();
                            composeGmailSelfBrief(activity, em, subject, briefBody);
                        }
                    });
                    gmailCard.addView(btnGmail);
                    host.addView(gmailCard);
                } else {
                    // LOCKER TAB: Shared Stories & Illustrations from Google Dreambeans
                    LinearLayout clipCard = makeCard(activity, theme);
                    clipCard.addView(makeLabel(
                            activity,
                            "SHARE DIRECTLY FROM DREAMBEANS → SIDELINE FAMILY",
                            11f,
                            GOLD_BG,
                            true));
                    clipCard.addView(spaceV(activity, 4));
                    clipCard.addView(makeLabel(
                            activity,
                            "Inside Google Dreambeans, tap Share on any story or idea and pick Sideline Family—or paste a story link below:",
                            11.8f,
                            theme.textSecondary,
                            false));
                    clipCard.addView(spaceV(activity, 7));

                    final EditText etTitle = makeInput(activity, theme, "Story title or gameday idea...");
                    clipCard.addView(etTitle);
                    clipCard.addView(spaceV(activity, 6));

                    LinearLayout urlRow = new LinearLayout(activity);
                    urlRow.setOrientation(LinearLayout.HORIZONTAL);
                    final EditText etUrl = makeInput(activity, theme, "Dreambeans link or notes...");
                    urlRow.addView(etUrl, new LinearLayout.LayoutParams(
                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    urlRow.addView(spaceH(activity, 6));
                    TextView btnSave = makeActionPill(activity, "+ Save", theme.primary, theme.onPrimary);
                    btnSave.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            String t = etTitle.getText().toString().trim();
                            String u = etUrl.getText().toString().trim();
                            if (t.isEmpty() && u.isEmpty()) return;
                            String link = extractFirstUrl(u);
                            saveBeanToLocker(
                                    activity,
                                    t.isEmpty() ? "Dreambeans Idea" : t,
                                    u,
                                    link,
                                    "",
                                    "Manual Dreambeans Clip");
                            renderRef[0].run();
                        }
                    });
                    urlRow.addView(btnSave);
                    clipCard.addView(urlRow);
                    host.addView(clipCard);
                    host.addView(spaceV(activity, 10));

                    if (items.isEmpty()) {
                        host.addView(makeLabel(
                                activity,
                                "Your Dreambeans Locker is empty. Share any illustrated story or gameday idea from Google Dreambeans into Sideline Family to collect it here.",
                                12.5f,
                                theme.textSecondary,
                                false));
                    } else {
                        for (int i = 0; i < items.size(); i++) {
                            final int idx = i;
                            final JSONObject bean = items.get(i);
                            LinearLayout bCard = makeCard(activity, theme);

                            LinearLayout hdr = new LinearLayout(activity);
                            hdr.setOrientation(LinearLayout.HORIZONTAL);
                            hdr.setGravity(Gravity.CENTER_VERTICAL);
                            hdr.addView(
                                    makeLabel(activity, bean.optString("title", "Dreambeans Story"), 13.5f, GOLD_BG, true),
                                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                            TextView del = makeLabel(activity, "✕", 13f, CRIMSON, true);
                            del.setPadding(dp(activity, 8), dp(activity, 2), dp(activity, 4), dp(activity, 2));
                            del.setOnClickListener(new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    List<JSONObject> cur = loadLockerItems(activity);
                                    if (idx < cur.size()) {
                                        String imgP = cur.get(idx).optString("imagePath", "");
                                        if (!imgP.isEmpty()) {
                                            try {
                                                new File(imgP).delete();
                                            } catch (Exception ignored) {
                                            }
                                        }
                                        cur.remove(idx);
                                        writeLockerItems(activity, cur);
                                    }
                                    renderRef[0].run();
                                }
                            });
                            hdr.addView(del);
                            bCard.addView(hdr);

                            bCard.addView(makeLabel(
                                    activity,
                                    bean.optString("source", "Google Dreambeans") + "  •  "
                                            + bean.optString("savedAt", ""),
                                    10.5f,
                                    theme.textSecondary,
                                    false));

                            String imgPath = bean.optString("imagePath", "");
                            if (!imgPath.isEmpty() && new File(imgPath).isFile()) {
                                Bitmap thumb = BitmapFactory.decodeFile(imgPath);
                                if (thumb != null) {
                                    bCard.addView(spaceV(activity, 6));
                                    ImageView iv = new ImageView(activity);
                                    iv.setImageBitmap(thumb);
                                    iv.setAdjustViewBounds(true);
                                    iv.setMaxHeight(dp(activity, 190));
                                    iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                                    bCard.addView(iv, new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT));
                                }
                            }

                            String body = bean.optString("body", "");
                            if (!body.isEmpty()) {
                                bCard.addView(spaceV(activity, 5));
                                bCard.addView(makeLabel(activity, body, 12.2f, Color.WHITE, false));
                            }

                            bCard.addView(spaceV(activity, 8));
                            LinearLayout actRow = new LinearLayout(activity);
                            actRow.setOrientation(LinearLayout.HORIZONTAL);

                            final String linkUrl = bean.optString("url", "");
                            if (!linkUrl.isEmpty()) {
                                TextView btnOpenUrl = makeMicroPill(activity, "Open Link ↗", GOLD_BG, GOLD_FG);
                                btnOpenUrl.setOnClickListener(new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        try {
                                            activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(linkUrl)));
                                        } catch (Exception ignored) {
                                        }
                                    }
                                });
                                actRow.addView(btnOpenUrl);
                                actRow.addView(spaceH(activity, 6));
                            }

                            final String oppName = game != null ? game.awayName : "Opponent";
                            TextView btnPinScout = makeMicroPill(activity, "Pin to Scout Book", 0x3338BDF8, SKY);
                            btnPinScout.setOnClickListener(new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    pinBeanToWave9ScoutBook(activity, oppName, bean);
                                    if (callbacks != null) callbacks.onScoutBookUpdated();
                                    Toast.makeText(
                                            activity,
                                            "Pinned to " + oppName + " Scout Counter Sheet!",
                                            Toast.LENGTH_SHORT).show();
                                }
                            });
                            actRow.addView(btnPinScout);
                            actRow.addView(spaceH(activity, 6));

                            TextView btnPinGame = makeMicroPill(activity, "Pin Game Note", 0x24FFFFFF, Color.WHITE);
                            btnPinGame.setOnClickListener(new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    if (callbacks != null) {
                                        callbacks.onPinBeanToGameNote(bean.optString("title", "Dreambeans Note"));
                                    }
                                    Toast.makeText(activity, "Pinned to active game note!", Toast.LENGTH_SHORT).show();
                                }
                            });
                            actRow.addView(btnPinGame);

                            bCard.addView(actRow);
                            host.addView(bCard);
                            host.addView(spaceV(activity, 8));
                        }
                    }
                }
            }
        };
        renderRef[0].run();
        dlg.show();
    }

    private static void pinBeanToWave9ScoutBook(Context ctx, String opponentName, JSONObject bean) {
        try {
            SharedPreferences w9 = ctx.getSharedPreferences(WAVE9_PREFS, Context.MODE_PRIVATE);
            String raw = w9.getString(WAVE9_SCOUT_KEY, "[]");
            JSONArray arr = new JSONArray(raw == null ? "[]" : raw);

            JSONObject noteObj = new JSONObject();
            noteObj.put("id", "scout_db_" + System.currentTimeMillis());
            noteObj.put("opponent", opponentName == null || opponentName.trim().isEmpty() ? "Opponent" : opponentName.trim());
            noteObj.put("situation", "Dreambeans");
            String summary = bean.optString("title", "")
                    + (bean.optString("body", "").isEmpty() ? "" : (" — " + bean.optString("body", "")));
            if (summary.length() > 180) summary = summary.substring(0, 180) + "...";
            noteObj.put("note", summary);

            JSONArray next = new JSONArray();
            next.put(noteObj);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject existing = arr.optJSONObject(i);
                if (existing != null) next.put(existing);
            }
            w9.edit().putString(WAVE9_SCOUT_KEY, next.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    private static String extractFirstUrl(String text) {
        if (text == null || text.isEmpty()) return "";
        Matcher m = URL_PATTERN.matcher(text);
        return m.find() ? m.group() : "";
    }

    private static Dialog createBottomSheet(Activity activity, UiTheme theme, LinearLayout innerBody) {
        Dialog dlg = new Dialog(activity);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        innerBody.setPadding(dp(activity, 18), dp(activity, 16), dp(activity, 18), dp(activity, 24));
        scroll.setBackground(UiTheme.roundedShape(
                activity, 0xF70A1018, 24f, theme.glassRimStroke, 1.2f));
        scroll.addView(innerBody);
        dlg.setContentView(scroll);
        Window w = dlg.getWindow();
        if (w != null) {
            w.setBackgroundDrawableResource(android.R.color.transparent);
            WindowManager.LayoutParams lp = w.getAttributes();
            lp.width = (int) (activity.getResources().getDisplayMetrics().widthPixels * 0.96f);
            lp.height = WindowManager.LayoutParams.WRAP_CONTENT;
            lp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
            w.setAttributes(lp);
        }
        return dlg;
    }

    private static LinearLayout buildHeaderRow(
            Activity activity, UiTheme theme, String title, final Dialog dlg) {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView tv = makeLabel(activity, title, 17f, Color.WHITE, true);
        row.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView close = makeActionPill(activity, "Done", 0x22FFFFFF, Color.WHITE);
        close.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dlg.dismiss();
            }
        });
        row.addView(close);
        return row;
    }

    private static LinearLayout makeCard(Context ctx, UiTheme theme) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(ctx, 12), dp(ctx, 10), dp(ctx, 12), dp(ctx, 10));
        card.setBackground(UiTheme.roundedShape(ctx, theme.glassCardBg, 16f, theme.glassRimStroke, 1f));
        return card;
    }

    private static TextView makeLabel(Context ctx, String txt, float sp, int color, boolean bold) {
        TextView tv = new TextView(ctx);
        tv.setText(txt);
        tv.setTextSize(sp);
        tv.setTextColor(color);
        tv.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        return tv;
    }

    private static TextView makeActionPill(Context ctx, String txt, int bg, int fg) {
        TextView tv = new TextView(ctx);
        tv.setText(txt);
        tv.setTextSize(12.2f);
        tv.setTextColor(fg);
        tv.setGravity(Gravity.CENTER);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        tv.setPadding(dp(ctx, 12), dp(ctx, 8), dp(ctx, 12), dp(ctx, 8));
        tv.setBackground(UiTheme.roundedShape(ctx, bg, 999f, 0x33FFFFFF, 1f));
        UiTheme.attachSpringPress(tv);
        return tv;
    }

    private static TextView makeMicroPill(Context ctx, String txt, int bg, int fg) {
        TextView tv = new TextView(ctx);
        tv.setText(txt);
        tv.setTextSize(10.8f);
        tv.setTextColor(fg);
        tv.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        tv.setPadding(dp(ctx, 10), dp(ctx, 6), dp(ctx, 10), dp(ctx, 6));
        tv.setBackground(UiTheme.roundedShape(ctx, bg, 999f, 0x28FFFFFF, 1f));
        UiTheme.attachSpringPress(tv);
        return tv;
    }

    private static EditText makeInput(Context ctx, UiTheme theme, String hint) {
        EditText et = new EditText(ctx);
        et.setHint(hint);
        et.setHintTextColor(theme.textSecondary);
        et.setTextColor(Color.WHITE);
        et.setTextSize(12.8f);
        et.setSingleLine(true);
        et.setPadding(dp(ctx, 12), dp(ctx, 8), dp(ctx, 12), dp(ctx, 8));
        et.setBackground(UiTheme.roundedShape(ctx, 0x22000000, 12f, theme.glassRimStroke, 1f));
        return et;
    }

    private static View spaceV(Context ctx, int dpVal) {
        View v = new View(ctx);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(ctx, dpVal)));
        return v;
    }

    private static View spaceH(Context ctx, int dpVal) {
        View v = new View(ctx);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(ctx, dpVal), 1));
        return v;
    }

    private static int dp(Context ctx, float val) {
        return UiTheme.dp(ctx, val);
    }
}
