package com.sidelinefamily.football;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;
import java.util.Locale;

/**
 * Interactive native Android Canvas football field with mowed turf bands, team-colored endzones,
 * Flag Football 5-yd No-Run Zones, 7-yd Rusher Blitz dashed line, glowing First-Down Line-to-Gain,
 * and touch/drag Pigskin Ball spotting.
 */
public final class GridironFieldView extends View {

    public interface OnBallSpotListener {
        void onBallSpotted(int newYardLine);
    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dashedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Path clipPath = new Path();

    private int fieldLength = 50;
    private int ballOn = 5;
    private int yardsToGo = 20;
    private int down = 1;
    private String possession = "away";
    private String awayName = "TIGERS";
    private String homeName = "EAGLES";
    private int awayColor = 0xFFC44D21;
    private int homeColor = 0xFF1B5E3A;
    private boolean showNoRunZones = true;
    private int rushLineYards = 7;
    private int windMph = -1;
    private int windDeg = 0;
    private String windCardinal = "";

    private OnBallSpotListener spotListener;

    public GridironFieldView(Context context) {
        super(context);
        dashedPaint.setStyle(Paint.Style.STROKE);
        dashedPaint.setPathEffect(new DashPathEffect(new float[] {14f, 10f}, 0f));
        textPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        textPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setOnBallSpotListener(OnBallSpotListener listener) {
        this.spotListener = listener;
    }

    public void setWindOverlay(int windMph, int windDeg, String windCardinal) {
        this.windMph = windMph;
        this.windDeg = windDeg;
        this.windCardinal = windCardinal == null ? "" : windCardinal;
        invalidate();
    }

    public void bindState(GameState g, FootballRulesEngine.LevelSpec lvl) {
        this.fieldLength = Math.max(40, g.fieldLength);
        this.ballOn = Math.min(this.fieldLength - 1, Math.max(1, g.ballOn));
        this.yardsToGo = Math.max(1, g.yardsToGo);
        this.down = g.down;
        this.possession = g.possession;
        this.awayName = g.awayName == null ? "AWAY" : g.awayName.toUpperCase(Locale.US);
        this.homeName = g.homeName == null ? "HOME" : g.homeName.toUpperCase(Locale.US);
        this.awayColor = g.parseAwayColor();
        this.homeColor = g.parseHomeColor();
        this.showNoRunZones = lvl.noRunZones;
        this.rushLineYards = lvl.rushLineYards;
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        if (width <= 0) width = UiTheme.dp(getContext(), 340f);
        int desiredHeight = Math.max(UiTheme.dp(getContext(), 132f), Math.round(width * 0.34f));
        setMeasuredDimension(width, resolveSize(desiredHeight, heightMeasureSpec));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        float cornerR = UiTheme.dp(getContext(), 18f);
        clipPath.reset();
        rect.set(0, 0, w, h);
        clipPath.addRoundRect(rect, cornerR, cornerR, Path.Direction.CW);
        int saveAll = canvas.save();
        canvas.clipPath(clipPath);

        float ezW = w * 0.095f;
        float playW = w - (ezW * 2f);

        // 1. Alternating mowed turf stripes
        int bands = 10;
        float bandW = playW / bands;
        for (int i = 0; i < bands; i++) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor((i % 2 == 0) ? 0xFF23663A : 0xFF1E5832);
            canvas.drawRect(ezW + i * bandW, 0, ezW + (i + 1) * bandW, h, paint);
        }

        // 2. Team-colored Endzones
        paint.setColor(awayColor);
        canvas.drawRect(0, 0, ezW, h, paint);
        paint.setColor(homeColor);
        canvas.drawRect(w - ezW, 0, w, h, paint);

        // Vertical Endzone Team Labels
        textPaint.setColor(0xEEFFFFFF);
        textPaint.setTextSize(Math.min(ezW * 0.42f, UiTheme.dp(getContext(), 13f)));
        drawRotatedText(canvas, trimLabel(awayName, 10), ezW * 0.52f, h * 0.5f, -90f);
        drawRotatedText(canvas, trimLabel(homeName, 10), w - ezW * 0.52f, h * 0.5f, 90f);

        // 3. Flag Football 5-Yard No-Run Zones (50-yd NFL Flag includes midfield; 80-yd BAYFL Flag is endzones only)
        if (showNoRunZones) {
            paint.setColor(0x38FCC934);
            int mid = fieldLength / 2;
            drawYardBand(canvas, ezW, playW, h, 0, 5);
            if (fieldLength <= 50) {
                drawYardBand(canvas, ezW, playW, h, mid - 5, mid + 5);
            }
            drawYardBand(canvas, ezW, playW, h, fieldLength - 5, fieldLength);
        }

        // 4. Yard lines & Field numbers
        int step = fieldLength <= 50 ? 5 : 10;
        paint.setColor(0xAAFFFFFF);
        paint.setStrokeWidth(UiTheme.dp(getContext(), 1.2f));
        textPaint.setColor(0xCCFFFFFF);
        textPaint.setTextSize(UiTheme.dp(getContext(), 10f));

        for (int yd = 0; yd <= fieldLength; yd += step) {
            float x = ezW + (yd / (float) fieldLength) * playW;
            boolean isMid = (yd == fieldLength / 2);
            boolean isGoal = (yd == 0 || yd == fieldLength);
            paint.setStrokeWidth(UiTheme.dp(getContext(), (isMid || isGoal) ? 2.2f : 1.1f));
            paint.setColor((isMid || isGoal) ? 0xEEFFFFFF : 0x78FFFFFF);
            canvas.drawLine(x, 0, x, h, paint);

            if (!isGoal && (yd % 10 == 0 || isMid)) {
                int labelNum = yd <= fieldLength / 2 ? yd : (fieldLength - yd);
                canvas.drawText(String.valueOf(labelNum), x, h - UiTheme.dp(getContext(), 8f), textPaint);
                canvas.drawText(String.valueOf(labelNum), x, UiTheme.dp(getContext(), 15f), textPaint);
            }
        }

        // 5. Line of Scrimmage (Blue) & First-Down Line-to-Gain (Broadcast Yellow)
        float ballX = ezW + (ballOn / (float) fieldLength) * playW;
        int firstDownYd = "away".equals(possession)
                ? Math.min(fieldLength, ballOn + yardsToGo)
                : Math.max(0, ballOn - yardsToGo);
        float fdX = ezW + (firstDownYd / (float) fieldLength) * playW;

        paint.setColor(0xFFFCC934);
        paint.setStrokeWidth(UiTheme.dp(getContext(), 2.8f));
        canvas.drawLine(fdX, 0, fdX, h, paint);

        paint.setColor(0xFF4DA3FF);
        paint.setStrokeWidth(UiTheme.dp(getContext(), 2.4f));
        canvas.drawLine(ballX, 0, ballX, h, paint);

        // 6. Flag 7-Yard Rusher Blitz Marker (Dashed Orange Line)
        if (rushLineYards > 0) {
            int rushYd = "away".equals(possession)
                    ? Math.min(fieldLength, ballOn + rushLineYards)
                    : Math.max(0, ballOn - rushLineYards);
            if (rushYd > 0 && rushYd < fieldLength) {
                float rx = ezW + (rushYd / (float) fieldLength) * playW;
                dashedPaint.setColor(0xFFFF944D);
                dashedPaint.setStrokeWidth(UiTheme.dp(getContext(), 2f));
                canvas.drawLine(rx, 0, rx, h, dashedPaint);
            }
        }

        // 7. Pigskin Football Token + Down Badge
        float cy = h * 0.50f;
        float rx = UiTheme.dp(getContext(), 12f);
        float ry = UiTheme.dp(getContext(), 7.8f);

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0x44000000);
        rect.set(ballX - rx, cy - ry + 4f, ballX + rx, cy + ry + 4f);
        canvas.drawOval(rect, paint);

        paint.setColor(0xFFC44D21);
        rect.set(ballX - rx, cy - ry, ballX + rx, cy + ry);
        canvas.drawOval(rect, paint);

        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(0xFFFFF8EE);
        paint.setStrokeWidth(UiTheme.dp(getContext(), 1.5f));
        canvas.drawOval(rect, paint);
        canvas.drawLine(ballX - rx * 0.42f, cy, ballX + rx * 0.42f, cy, paint);

        // Direction arrow + Down pill above football
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xDD101820);
        float pillW = UiTheme.dp(getContext(), 38f);
        float pillH = UiTheme.dp(getContext(), 18f);
        rect.set(ballX - pillW / 2f, cy - ry - pillH - 6f, ballX + pillW / 2f, cy - ry - 6f);
        canvas.drawRoundRect(rect, pillH / 2f, pillH / 2f, paint);

        textPaint.setColor(0xFFFCC934);
        textPaint.setTextSize(UiTheme.dp(getContext(), 10f));
        String arrow = "away".equals(possession) ? (down + "▶") : ("◀" + down);
        canvas.drawText(arrow, ballX, rect.centerY() + UiTheme.dp(getContext(), 3.6f), textPaint);

        // 8. Live Sideline Wind Vector Compass Pill (for punts, kicks & deep passes)
        if (windMph >= 0) {
            float badgeW = UiTheme.dp(getContext(), 92f);
            float badgeH = UiTheme.dp(getContext(), 20f);
            float bx = w - ezW - badgeW - UiTheme.dp(getContext(), 6f);
            float by = UiTheme.dp(getContext(), 6f);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xCC0D161E);
            rect.set(bx, by, bx + badgeW, by + badgeH);
            canvas.drawRoundRect(rect, badgeH / 2f, badgeH / 2f, paint);

            // Rotated directional wind arrow (meteorological windDeg = direction FROM, so blows toward +180)
            float acx = bx + UiTheme.dp(getContext(), 12f);
            float acy = by + badgeH * 0.5f;
            float aLen = UiTheme.dp(getContext(), 5f);
            int sc = canvas.save();
            canvas.rotate((windDeg + 180) % 360, acx, acy);
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(0xFF56D4FF);
            paint.setStrokeWidth(UiTheme.dp(getContext(), 1.8f));
            canvas.drawLine(acx, acy + aLen, acx, acy - aLen, paint);
            canvas.drawLine(acx, acy - aLen, acx - aLen * 0.6f, acy - aLen * 0.15f, paint);
            canvas.drawLine(acx, acy - aLen, acx + aLen * 0.6f, acy - aLen * 0.15f, paint);
            canvas.restoreToCount(sc);

            textPaint.setColor(0xFFEAF6FF);
            textPaint.setTextSize(UiTheme.dp(getContext(), 9.3f));
            String wLbl = windMph + " mph " + windCardinal;
            canvas.drawText(wLbl, bx + UiTheme.dp(getContext(), 53f), by + badgeH * 0.68f, textPaint);
        }

        // Outer subtle white chalk border
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(0x55FFFFFF);
        paint.setStrokeWidth(UiTheme.dp(getContext(), 1.5f));
        rect.set(1f, 1f, w - 1f, h - 1f);
        canvas.drawRoundRect(rect, cornerR, cornerR, paint);

        canvas.restoreToCount(saveAll);
    }

    private void drawYardBand(Canvas canvas, float ezW, float playW, int h, int startYd, int endYd) {
        float x1 = ezW + (Math.max(0, startYd) / (float) fieldLength) * playW;
        float x2 = ezW + (Math.min(fieldLength, endYd) / (float) fieldLength) * playW;
        paint.setStyle(Paint.Style.FILL);
        canvas.drawRect(x1, 0, x2, h, paint);
    }

    private void drawRotatedText(Canvas canvas, String text, float cx, float cy, float deg) {
        int s = canvas.save();
        canvas.rotate(deg, cx, cy);
        canvas.drawText(text, cx, cy + textPaint.getTextSize() * 0.34f, textPaint);
        canvas.restoreToCount(s);
    }

    private static String trimLabel(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
            if (getParent() != null) {
                getParent().requestDisallowInterceptTouchEvent(true);
            }
            int w = getWidth();
            if (w > 0 && spotListener != null) {
                float ezW = w * 0.095f;
                float playW = w - (ezW * 2f);
                float ratio = (event.getX() - ezW) / playW;
                int yd = Math.round(ratio * fieldLength);
                int clamped = Math.min(fieldLength - 1, Math.max(1, yd));
                if (clamped != ballOn || action == MotionEvent.ACTION_DOWN) {
                    spotListener.onBallSpotted(clamped);
                }
            }
            return true;
        }
        return super.onTouchEvent(event);
    }
}
