package com.sidelinefamily.football;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;
import java.util.Locale;

/**
 * Next-Gen Stats Broadcast Interactive Football Field Canvas:
 * - Alternating mowed turf bands + Red Zone stadium glow inside the 20s
 * - Dual college/NFL middle-third yard hash marks & sideline chalk ticks
 * - Directional yard-line triangles (◀ 20, 40 ▶) + Midfield Shield Medallion
 * - Diagonal endzone varsity slashes + outlined vertical team wordmarks
 * - Flag Football 5-yd No-Run Zones & 7-yd Rusher Blitz dashed marker
 * - Live Last-Play Trajectory Trail (curved Bezier Pass Arc or glowing Ground Rush Laser)
 * - Touch/drag Pigskin Ball spotting + live wind vector compass pill
 */
public final class GridironFieldView extends View {

    public interface OnBallSpotListener {
        void onBallSpotted(int newYardLine);
    }

    public interface OnBallSwipeCommitListener {
        void onSwipePreview(int previewYardLine);
        void onSwipeCommitted(int startYardLine, int finalYardLine);
    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dashedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trailPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Path clipPath = new Path();
    private final Path arcPath = new Path();

    private int fieldLength = 50;
    private int ballOn = 5;
    private int prevBallOn = -1;
    private boolean lastPlayWasPass = false;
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
    private int swipeStartYard = -1;

    private OnBallSpotListener spotListener;
    private OnBallSwipeCommitListener swipeCommitListener;

    public GridironFieldView(Context context) {
        super(context);
        dashedPaint.setStyle(Paint.Style.STROKE);
        dashedPaint.setPathEffect(new DashPathEffect(new float[] {14f, 10f}, 0f));

        trailPaint.setStyle(Paint.Style.STROKE);
        trailPaint.setStrokeCap(Paint.Cap.ROUND);
        trailPaint.setStrokeJoin(Paint.Join.ROUND);

        Typeface condensedBold = Typeface.create("sans-serif-condensed", Typeface.BOLD);
        textPaint.setTypeface(condensedBold);
        textPaint.setTextAlign(Paint.Align.CENTER);

        textStrokePaint.setTypeface(condensedBold);
        textStrokePaint.setTextAlign(Paint.Align.CENTER);
        textStrokePaint.setStyle(Paint.Style.STROKE);
        textStrokePaint.setStrokeJoin(Paint.Join.ROUND);
    }

    public void setOnBallSpotListener(OnBallSpotListener listener) {
        this.spotListener = listener;
    }

    public void setOnBallSwipeCommitListener(OnBallSwipeCommitListener listener) {
        this.swipeCommitListener = listener;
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
        this.prevBallOn = g.prevBallOn;
        this.lastPlayWasPass = g.lastPlayWasPass;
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
        int desiredHeight = Math.max(UiTheme.dp(getContext(), 142f), Math.round(width * 0.36f));
        setMeasuredDimension(width, resolveSize(desiredHeight, heightMeasureSpec));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        float cornerR = UiTheme.dp(getContext(), 20f);
        clipPath.reset();
        rect.set(0, 0, w, h);
        clipPath.addRoundRect(rect, cornerR, cornerR, Path.Direction.CW);
        int saveAll = canvas.save();
        canvas.clipPath(clipPath);

        float ezW = w * 0.098f;
        float playW = w - (ezW * 2f);

        // 1. Alternating mowed stadium turf stripes
        int bands = 10;
        float bandW = playW / bands;
        for (int i = 0; i < bands; i++) {
            paint.setShader(null);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor((i % 2 == 0) ? 0xFF216337 : 0xFF1B532E);
            canvas.drawRect(ezW + i * bandW, 0, ezW + (i + 1) * bandW, h, paint);
        }

        // 1b. Broadcast Red Zone Glow inside opponent's 20-yard line (or 10-yd line on 50-yd fields)
        int rzDepth = fieldLength <= 50 ? 10 : 20;
        boolean awayInRedZone = "away".equals(possession) && ballOn >= (fieldLength - rzDepth);
        boolean homeInRedZone = "home".equals(possession) && ballOn <= rzDepth;
        float rzLeftX = ezW + (rzDepth / (float) fieldLength) * playW;
        float rzRightX = ezW + ((fieldLength - rzDepth) / (float) fieldLength) * playW;

        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new LinearGradient(
                ezW, 0f, rzLeftX, 0f,
                homeInRedZone ? 0x52FF3B30 : 0x20FF3B30,
                0x00FF3B30,
                Shader.TileMode.CLAMP));
        canvas.drawRect(ezW, 0, rzLeftX, h, paint);

        paint.setShader(new LinearGradient(
                w - ezW, 0f, rzRightX, 0f,
                awayInRedZone ? 0x52FF3B30 : 0x20FF3B30,
                0x00FF3B30,
                Shader.TileMode.CLAMP));
        canvas.drawRect(rzRightX, 0, w - ezW, h, paint);
        paint.setShader(null);

        // 2. Team-colored Endzones with diagonal varsity speed stripes + outlined wordmarks
        drawStyledEndzone(canvas, 0f, ezW, h, awayColor, trimLabel(awayName, 10), -90f);
        drawStyledEndzone(canvas, w - ezW, w, h, homeColor, trimLabel(homeName, 10), 90f);

        // 2b. Midfield Broadcast Crest Medallion
        float midX = ezW + playW * 0.5f;
        float midCy = h * 0.5f;
        float midRad = Math.min(h * 0.19f, UiTheme.dp(getContext(), 22f));
        int activeMidColor = "home".equals(possession) ? homeColor : awayColor;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(UiTheme.withAlpha(activeMidColor, 58));
        canvas.drawCircle(midX, midCy, midRad, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(UiTheme.dp(getContext(), 1.5f));
        paint.setColor(0x58FFFFFF);
        canvas.drawCircle(midX, midCy, midRad, paint);
        canvas.drawCircle(midX, midCy, midRad * 0.68f, paint);

        // 3. Flag Football 5-Yard No-Run Zones
        if (showNoRunZones) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0x36FCC934);
            int mid = fieldLength / 2;
            drawYardBand(canvas, ezW, playW, h, 0, 5);
            if (fieldLength <= 50) {
                drawYardBand(canvas, ezW, playW, h, mid - 5, mid + 5);
            }
            drawYardBand(canvas, ezW, playW, h, fieldLength - 5, fieldLength);
        }

        // 4. Dual Stadium Hash Marks (every single yard along upper/lower middle third & sidelines)
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(UiTheme.dp(getContext(), 0.9f));
        paint.setColor(0x52FFFFFF);
        float hashUpperY = h * 0.35f;
        float hashLowerY = h * 0.65f;
        float hashHalf = UiTheme.dp(getContext(), 2.2f);
        float sideTick = UiTheme.dp(getContext(), 3.0f);
        int minorStep = fieldLength <= 60 ? 1 : 2;
        for (int yd = minorStep; yd < fieldLength; yd += minorStep) {
            if (yd % 5 == 0) continue;
            float hx = ezW + (yd / (float) fieldLength) * playW;
            canvas.drawLine(hx, hashUpperY - hashHalf, hx, hashUpperY + hashHalf, paint);
            canvas.drawLine(hx, hashLowerY - hashHalf, hx, hashLowerY + hashHalf, paint);
            canvas.drawLine(hx, 0f, hx, sideTick, paint);
            canvas.drawLine(hx, h - sideTick, hx, h, paint);
        }

        // 5. Major Yard Lines & Directional Broadcast Yard Numbers (◀ 20, 40 ▶)
        int step = fieldLength <= 50 ? 5 : 10;
        textPaint.setColor(0xD8FFFFFF);
        textPaint.setTextSize(UiTheme.dp(getContext(), 10.2f));

        for (int yd = 0; yd <= fieldLength; yd += step) {
            float x = ezW + (yd / (float) fieldLength) * playW;
            boolean isMid = (yd == fieldLength / 2);
            boolean isGoal = (yd == 0 || yd == fieldLength);
            paint.setStrokeWidth(UiTheme.dp(getContext(), (isMid || isGoal) ? 2.2f : 1.1f));
            paint.setColor((isMid || isGoal) ? 0xEEFFFFFF : 0x76FFFFFF);
            canvas.drawLine(x, 0, x, h, paint);

            if (!isGoal && !isMid) {
                canvas.drawLine(x - hashHalf, hashUpperY, x + hashHalf, hashUpperY, paint);
                canvas.drawLine(x - hashHalf, hashLowerY, x + hashHalf, hashLowerY, paint);
            }

            if (!isGoal && (yd % 10 == 0 || isMid)) {
                int labelNum = yd <= fieldLength / 2 ? yd : (fieldLength - yd);
                String numTxt;
                if (isMid) {
                    numTxt = String.valueOf(labelNum);
                } else if (yd < fieldLength / 2) {
                    numTxt = "◂" + labelNum;
                } else {
                    numTxt = labelNum + "▸";
                }
                canvas.drawText(numTxt, x, h - UiTheme.dp(getContext(), 7.5f), textPaint);
                canvas.drawText(numTxt, x, UiTheme.dp(getContext(), 14.5f), textPaint);
            }
        }

        // 6. Line of Scrimmage (Blue) & First-Down Line-to-Gain (Broadcast Yellow)
        float ballX = ezW + (ballOn / (float) fieldLength) * playW;
        int firstDownYd = "away".equals(possession)
                ? Math.min(fieldLength, ballOn + yardsToGo)
                : Math.max(0, ballOn - yardsToGo);
        float fdX = ezW + (firstDownYd / (float) fieldLength) * playW;

        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(0xFFFCC934);
        paint.setStrokeWidth(UiTheme.dp(getContext(), 2.8f));
        canvas.drawLine(fdX, 0, fdX, h, paint);

        paint.setColor(0xFF4DA3FF);
        paint.setStrokeWidth(UiTheme.dp(getContext(), 2.4f));
        canvas.drawLine(ballX, 0, ballX, h, paint);

        // 7. Flag 7-Yard Rusher Blitz Marker (Dashed Orange Line)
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

        // 8. Next-Gen Stats Last-Play Trajectory Trail (Curved Pass Arc or Glowing Ground Rush Laser)
        float cy = h * 0.52f;
        if (prevBallOn > 0 && prevBallOn < fieldLength && prevBallOn != ballOn) {
            float prevX = ezW + (prevBallOn / (float) fieldLength) * playW;
            int rawDelta = "away".equals(possession) ? (ballOn - prevBallOn) : (prevBallOn - ballOn);
            int activeTrailColor = "home".equals(possession)
                    ? UiTheme.blendColors(homeColor, 0xFFFFFFFF, 0.32f)
                    : UiTheme.blendColors(awayColor, 0xFFFFFFFF, 0.32f);

            // Origin ring at previous line of scrimmage
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xAAFFFFFF);
            canvas.drawCircle(prevX, cy, UiTheme.dp(getContext(), 3.6f), paint);

            if (lastPlayWasPass) {
                // Dashed ground shadow
                dashedPaint.setColor(0x66FFFFFF);
                dashedPaint.setStrokeWidth(UiTheme.dp(getContext(), 1.5f));
                canvas.drawLine(prevX, cy, ballX, cy, dashedPaint);

                // Curved quadratic Bezier aerial pass arc
                float midArcX = (prevX + ballX) * 0.5f;
                float span = Math.abs(ballX - prevX);
                float lift = Math.min(h * 0.36f, Math.max(UiTheme.dp(getContext(), 20f), span * 0.42f));
                arcPath.reset();
                arcPath.moveTo(prevX, cy);
                arcPath.quadTo(midArcX, cy - lift, ballX, cy);

                trailPaint.setColor(UiTheme.withAlpha(0xFF56D4FF, 110));
                trailPaint.setStrokeWidth(UiTheme.dp(getContext(), 6.5f));
                canvas.drawPath(arcPath, trailPaint);

                trailPaint.setColor(0xFF7CE2FF);
                trailPaint.setStrokeWidth(UiTheme.dp(getContext(), 2.6f));
                canvas.drawPath(arcPath, trailPaint);
            } else {
                // Glowing ground rush laser vector
                trailPaint.setColor(UiTheme.withAlpha(activeTrailColor, 115));
                trailPaint.setStrokeWidth(UiTheme.dp(getContext(), 7.0f));
                canvas.drawLine(prevX, cy, ballX, cy, trailPaint);

                trailPaint.setColor(0xFFFCC934);
                trailPaint.setStrokeWidth(UiTheme.dp(getContext(), 2.8f));
                canvas.drawLine(prevX, cy, ballX, cy, trailPaint);
            }

            // Compact yardage delta badge along trajectory
            if (Math.abs(rawDelta) >= 1) {
                String ydTag = (rawDelta > 0 ? "+" : "") + rawDelta + (lastPlayWasPass ? " AIR" : " YD");
                float tagX = Math.max(ezW + UiTheme.dp(getContext(), 24f),
                        Math.min(w - ezW - UiTheme.dp(getContext(), 24f), (prevX + ballX) * 0.5f));
                float tagY = cy + UiTheme.dp(getContext(), 23f);
                float tw = UiTheme.dp(getContext(), 42f);
                float th = UiTheme.dp(getContext(), 15.5f);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0xD80D161E);
                rect.set(tagX - tw * 0.5f, tagY - th * 0.5f, tagX + tw * 0.5f, tagY + th * 0.5f);
                canvas.drawRoundRect(rect, th * 0.5f, th * 0.5f, paint);

                textPaint.setColor(lastPlayWasPass ? 0xFF7CE2FF : 0xFFFCC934);
                textPaint.setTextSize(UiTheme.dp(getContext(), 8.8f));
                canvas.drawText(ydTag, tagX, tagY + UiTheme.dp(getContext(), 3.1f), textPaint);
            }
        }

        // 9. Pigskin Football Token + Down Badge
        float rx = UiTheme.dp(getContext(), 12f);
        float ry = UiTheme.dp(getContext(), 7.8f);

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0x48000000);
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
        paint.setColor(0xE00E161E);
        float pillW = UiTheme.dp(getContext(), 40f);
        float pillH = UiTheme.dp(getContext(), 18.5f);
        rect.set(ballX - pillW / 2f, cy - ry - pillH - 6f, ballX + pillW / 2f, cy - ry - 6f);
        canvas.drawRoundRect(rect, pillH / 2f, pillH / 2f, paint);

        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(0x66FCC934);
        paint.setStrokeWidth(UiTheme.dp(getContext(), 1f));
        canvas.drawRoundRect(rect, pillH / 2f, pillH / 2f, paint);

        textPaint.setColor(0xFFFCC934);
        textPaint.setTextSize(UiTheme.dp(getContext(), 10f));
        String arrow = "away".equals(possession) ? (down + " ▶") : ("◀ " + down);
        canvas.drawText(arrow, ballX, rect.centerY() + UiTheme.dp(getContext(), 3.6f), textPaint);

        // Red Zone Active Pill (top-left of field when offense enters Red Zone)
        if (awayInRedZone || homeInRedZone) {
            float rzw = UiTheme.dp(getContext(), 68f);
            float rzh = UiTheme.dp(getContext(), 18.5f);
            float rzx = ezW + UiTheme.dp(getContext(), 6f);
            float rzy = UiTheme.dp(getContext(), 6f);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xDD991B1B);
            rect.set(rzx, rzy, rzx + rzw, rzy + rzh);
            canvas.drawRoundRect(rect, rzh * 0.5f, rzh * 0.5f, paint);
            textPaint.setColor(0xFFFFE4E6);
            textPaint.setTextSize(UiTheme.dp(getContext(), 8.8f));
            canvas.drawText("RED ZONE", rzx + rzw * 0.5f, rzy + rzh * 0.68f, textPaint);
        }

        // 10. Live Sideline Wind Vector Compass Pill
        if (windMph >= 0) {
            float badgeW = UiTheme.dp(getContext(), 92f);
            float badgeH = UiTheme.dp(getContext(), 20f);
            float bx = w - ezW - badgeW - UiTheme.dp(getContext(), 6f);
            float by = UiTheme.dp(getContext(), 6f);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xCC0D161E);
            rect.set(bx, by, bx + badgeW, by + badgeH);
            canvas.drawRoundRect(rect, badgeH / 2f, badgeH / 2f, paint);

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

        // Outer stadium chalk border
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(0x66FFFFFF);
        paint.setStrokeWidth(UiTheme.dp(getContext(), 1.5f));
        rect.set(1f, 1f, w - 1f, h - 1f);
        canvas.drawRoundRect(rect, cornerR, cornerR, paint);

        canvas.restoreToCount(saveAll);
    }

    private void drawStyledEndzone(
            Canvas canvas, float left, float right, float h, int teamColor, String wordmark, float deg) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(teamColor);
        canvas.drawRect(left, 0f, right, h, paint);

        int save = canvas.save();
        canvas.clipRect(left, 0f, right, h);
        paint.setColor(0x1EFFFFFF);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(UiTheme.dp(getContext(), 6f));
        float span = right - left;
        for (float y = -span; y < h + span; y += UiTheme.dp(getContext(), 18f)) {
            canvas.drawLine(left - 6f, y, right + 6f, y + span, paint);
        }
        canvas.restoreToCount(save);

        float fontSize = Math.min(span * 0.44f, UiTheme.dp(getContext(), 13.5f));
        textPaint.setTextSize(fontSize);
        textPaint.setColor(0xF5FFFFFF);
        textStrokePaint.setTextSize(fontSize);
        textStrokePaint.setStrokeWidth(UiTheme.dp(getContext(), 2.4f));
        textStrokePaint.setColor(0x88000000);

        float cx = (left + right) * 0.5f;
        float cy = h * 0.5f;
        int rot = canvas.save();
        canvas.rotate(deg, cx, cy);
        float ty = cy + fontSize * 0.34f;
        canvas.drawText(wordmark, cx, ty, textStrokePaint);
        canvas.drawText(wordmark, cx, ty, textPaint);
        canvas.restoreToCount(rot);
    }

    private void drawYardBand(Canvas canvas, float ezW, float playW, int h, int startYd, int endYd) {
        float x1 = ezW + (Math.max(0, startYd) / (float) fieldLength) * playW;
        float x2 = ezW + (Math.min(fieldLength, endYd) / (float) fieldLength) * playW;
        paint.setStyle(Paint.Style.FILL);
        canvas.drawRect(x1, 0, x2, h, paint);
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
            if (w > 0) {
                float ezW = w * 0.098f;
                float playW = w - (ezW * 2f);
                float ratio = (event.getX() - ezW) / playW;
                int yd = Math.round(ratio * fieldLength);
                int clamped = Math.min(fieldLength - 1, Math.max(1, yd));
                if (action == MotionEvent.ACTION_DOWN) {
                    swipeStartYard = this.ballOn;
                }
                if (swipeCommitListener != null) {
                    if (clamped != this.ballOn || action == MotionEvent.ACTION_DOWN) {
                        this.ballOn = clamped;
                        invalidate();
                        swipeCommitListener.onSwipePreview(clamped);
                    }
                } else if (spotListener != null) {
                    if (clamped != ballOn || action == MotionEvent.ACTION_DOWN) {
                        spotListener.onBallSpotted(clamped);
                    }
                }
            }
            return true;
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            if (swipeCommitListener != null && swipeStartYard >= 1) {
                int startYd = swipeStartYard;
                swipeStartYard = -1;
                swipeCommitListener.onSwipeCommitted(startYd, this.ballOn);
                return true;
            }
            swipeStartYard = -1;
        }
        return super.onTouchEvent(event);
    }
}
