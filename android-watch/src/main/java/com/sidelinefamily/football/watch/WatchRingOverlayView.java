package com.sidelinefamily.football.watch;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import com.sidelinefamily.football.UiTheme;

/**
 * Circular Actua AMOLED chronograph bezel & dual-clock 360-degree arc ring engineered
 * specifically for the curved circular display of Google Pixel Watch 4 (41mm & 45mm).
 * Supports smooth 120Hz team-color ValueAnimator morphing AND <2%-lit-pixel Burn-In-Safe Wireframe AOD.
 */
public final class WatchRingOverlayView extends View {

    private final Paint auraPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint outerArcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint innerArcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final RectF outerOval = new RectF();
    private final RectF innerOval = new RectF();

    private int activeTeamColor = 0xFFC44D21;
    private int targetTeamColor = 0xFFC44D21;
    private ValueAnimator colorMorphAnimator;

    private float gameClockFraction = 1f;
    private float playClockFraction = 1f;
    private boolean gameClockRunning = false;
    private boolean playClockRunning = false;
    private boolean underTwoMinutes = false;
    private boolean playClockUrgent = false;
    private int activePage = 0;
    private int totalPages = 6;

    // Burn-in-safe Wireframe Ambient Always-On Display (AOD) mode
    private boolean ambientMode = false;
    private float burnInOffsetX = 0f;
    private float burnInOffsetY = 0f;

    private int lastW = 0;
    private int lastH = 0;
    private int lastAuraColor = 0;

    public WatchRingOverlayView(Context context) {
        super(context);
        tickPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStyle(Paint.Style.STROKE);
        outerArcPaint.setStyle(Paint.Style.STROKE);
        outerArcPaint.setStrokeCap(Paint.Cap.ROUND);
        innerArcPaint.setStyle(Paint.Style.STROKE);
        innerArcPaint.setStrokeCap(Paint.Cap.ROUND);
        dotPaint.setStyle(Paint.Style.FILL);
    }

    public void setAmbientMode(boolean ambient, float offsetX, float offsetY) {
        this.ambientMode = ambient;
        this.burnInOffsetX = offsetX;
        this.burnInOffsetY = offsetY;
        invalidate();
    }

    public void updateWatchState(
            int highlightedTeamColor,
            float gameFrac,
            boolean gameRunning,
            boolean twoMinAlert,
            float playFrac,
            boolean playRunning,
            boolean playUrgent,
            int pageIdx) {
        final int nextColor = 0xFF000000 | (highlightedTeamColor & 0x00FFFFFF);
        this.gameClockFraction = Math.max(0f, Math.min(1f, gameFrac));
        this.gameClockRunning = gameRunning;
        this.underTwoMinutes = twoMinAlert;
        this.playClockFraction = Math.max(0f, Math.min(1f, playFrac));
        this.playClockRunning = playRunning;
        this.playClockUrgent = playUrgent;
        this.activePage = pageIdx;

        if (nextColor != this.targetTeamColor) {
            this.targetTeamColor = nextColor;
            if (getWidth() > 0 && getHeight() > 0 && !ambientMode) {
                if (colorMorphAnimator != null) colorMorphAnimator.cancel();
                final int fromColor = this.activeTeamColor;
                colorMorphAnimator = ValueAnimator.ofFloat(0f, 1f);
                colorMorphAnimator.setDuration(240L);
                colorMorphAnimator.setInterpolator(new DecelerateInterpolator(1.5f));
                colorMorphAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                    @Override
                    public void onAnimationUpdate(ValueAnimator animation) {
                        float t = ((Float) animation.getAnimatedValue()).floatValue();
                        activeTeamColor = UiTheme.blendColors(fromColor, nextColor, t);
                        rebuildAura(getWidth(), getHeight());
                        invalidate();
                    }
                });
                colorMorphAnimator.start();
            } else {
                this.activeTeamColor = nextColor;
                rebuildAura(getWidth(), getHeight());
            }
        }
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        lastW = w;
        lastH = h;
        rebuildAura(w, h);
    }

    private void rebuildAura(int w, int h) {
        if (w <= 0 || h <= 0) return;
        lastAuraColor = activeTeamColor;
        float r = Math.min(w, h) * 0.52f;
        auraPaint.setShader(new RadialGradient(
                w * 0.5f,
                h * 0.44f,
                r,
                new int[] {
                    UiTheme.withAlpha(activeTeamColor, 62),
                    UiTheme.withAlpha(activeTeamColor, 18),
                    Color.TRANSPARENT
                },
                new float[] {0f, 0.58f, 1f},
                Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        // True #000000 OLED black base for maximum Pixel Watch 4 battery life
        canvas.drawColor(Color.BLACK);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        // Burn-in-safe Wireframe Ambient AOD (<2% lit pixels, zero radial aura, 1.1dp hollow ring)
        if (ambientMode) {
            float cx = w * 0.5f + burnInOffsetX;
            float cy = h * 0.5f + burnInOffsetY;
            float minR = Math.min(w, h) * 0.5f;
            float rWire = minR - UiTheme.dp(getContext(), 9.5f);

            outerOval.set(cx - rWire, cy - rWire, cx + rWire, cy + rWire);
            trackPaint.setStrokeWidth(UiTheme.dp(getContext(), 0.9f));
            trackPaint.setColor(0x229AA8B6);
            canvas.drawArc(outerOval, -90f, 360f, false, trackPaint);

            outerArcPaint.setStrokeWidth(UiTheme.dp(getContext(), 1.3f));
            outerArcPaint.setColor(0x90B8C4CE);
            float sweep = Math.max(4f, 360f * gameClockFraction);
            canvas.drawArc(outerOval, -90f, sweep, false, outerArcPaint);

            // 12 sparse hour/5-minute cardinal wireframe ticks only
            tickPaint.setStrokeWidth(UiTheme.dp(getContext(), 0.9f));
            tickPaint.setColor(0x409AA8B6);
            for (int i = 0; i < 12; i++) {
                double rad = Math.toRadians(i * 30.0 - 90.0);
                float cos = (float) Math.cos(rad);
                float sin = (float) Math.sin(rad);
                float len = UiTheme.dp(getContext(), 3.2f);
                canvas.drawLine(
                        cx + cos * (rWire - UiTheme.dp(getContext(), 3.5f) - len),
                        cy + sin * (rWire - UiTheme.dp(getContext(), 3.5f) - len),
                        cx + cos * (rWire - UiTheme.dp(getContext(), 3.5f)),
                        cy + sin * (rWire - UiTheme.dp(getContext(), 3.5f)),
                        tickPaint);
            }
            return;
        }

        if (w != lastW || h != lastH || lastAuraColor != activeTeamColor) {
            lastW = w;
            lastH = h;
            rebuildAura(w, h);
        }

        // Subtle highlighted-team OLED radial glow
        canvas.drawRect(0, 0, w, h, auraPaint);

        float cx = w * 0.5f;
        float cy = h * 0.5f;
        float minR = Math.min(w, h) * 0.5f;

        float outerStroke = UiTheme.dp(getContext(), 5.0f);
        float innerStroke = UiTheme.dp(getContext(), 2.8f);
        float edgePad = UiTheme.dp(getContext(), 3.5f) + outerStroke * 0.5f;

        // 1. 60 Chronograph Bezel Tick Marks
        tickPaint.setStrokeWidth(UiTheme.dp(getContext(), 1.1f));
        float tickOuter = minR - UiTheme.dp(getContext(), 1.5f);
        for (int i = 0; i < 60; i++) {
            boolean major = (i % 5 == 0);
            double rad = Math.toRadians(i * 6.0 - 90.0);
            float cos = (float) Math.cos(rad);
            float sin = (float) Math.sin(rad);
            float len = UiTheme.dp(getContext(), major ? 4.2f : 2.2f);
            tickPaint.setColor(major ? 0x44FFFFFF : 0x1EFFFFFF);
            canvas.drawLine(
                    cx + cos * (tickOuter - len),
                    cy + sin * (tickOuter - len),
                    cx + cos * tickOuter,
                    cy + sin * tickOuter,
                    tickPaint);
        }

        // 2. Outer 360° Game Clock Progress Ring
        float rOuter = minR - edgePad;
        outerOval.set(cx - rOuter, cy - rOuter, cx + rOuter, cy + rOuter);
        trackPaint.setStrokeWidth(outerStroke);
        trackPaint.setColor(UiTheme.withAlpha(activeTeamColor, 44));
        canvas.drawArc(outerOval, -90f, 360f, false, trackPaint);

        int outerColor = underTwoMinutes
                ? 0xFFFF5C6C
                : (gameClockRunning ? 0xFF5CE085 : liftForOled(activeTeamColor));
        outerArcPaint.setStrokeWidth(outerStroke);
        outerArcPaint.setColor(outerColor);
        float gameSweep = Math.max(4f, 360f * gameClockFraction);
        canvas.drawArc(outerOval, -90f, gameSweep, false, outerArcPaint);

        // 3. Inner 360° Play / Pass / 5-Mississippi Snap Clock Ring
        float rInner = rOuter - outerStroke * 0.5f - UiTheme.dp(getContext(), 3.2f) - innerStroke * 0.5f;
        innerOval.set(cx - rInner, cy - rInner, cx + rInner, cy + rInner);
        trackPaint.setStrokeWidth(innerStroke);
        trackPaint.setColor(0x22FCC934);
        canvas.drawArc(innerOval, -90f, 360f, false, trackPaint);

        innerArcPaint.setStrokeWidth(innerStroke);
        innerArcPaint.setColor(playClockUrgent ? 0xFFFF5C6C : (playClockRunning ? 0xFFFCC934 : 0x99FCC934));
        float playSweep = Math.max(3f, 360f * playClockFraction);
        canvas.drawArc(innerOval, -90f, playSweep, false, innerArcPaint);

        // 4. 4 Circular Page Indicator Dots along top inner arc
        float dotRadius = UiTheme.dp(getContext(), 2.4f);
        float dotArcR = rInner - UiTheme.dp(getContext(), 6.5f);
        float spreadDeg = 7.5f;
        float startDeg = -90f - ((totalPages - 1) * spreadDeg * 0.5f);
        for (int p = 0; p < totalPages; p++) {
            double rad = Math.toRadians(startDeg + p * spreadDeg);
            float dx = cx + (float) Math.cos(rad) * dotArcR;
            float dy = cy + (float) Math.sin(rad) * dotArcR;
            boolean sel = (p == activePage);
            dotPaint.setColor(sel ? liftForOled(activeTeamColor) : 0x45FFFFFF);
            canvas.drawCircle(dx, dy, sel ? (dotRadius * 1.35f) : dotRadius, dotPaint);
        }
    }

    public static int liftForOled(int teamColor) {
        int rgb = 0xFF000000 | (teamColor & 0x00FFFFFF);
        double lum = UiTheme.relativeLuminance(rgb);
        if (lum < 0.14) {
            return UiTheme.blendColors(rgb, 0xFFFFFFFF, 0.40f);
        } else if (lum < 0.30) {
            return UiTheme.blendColors(rgb, 0xFFFFFFFF, 0.22f);
        }
        return rgb;
    }
}
