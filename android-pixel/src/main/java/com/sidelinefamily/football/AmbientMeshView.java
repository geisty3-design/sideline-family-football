package com.sidelinefamily.football;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/**
 * Native Android 18 GPU-accelerated multi-stop team-reactive ambient mesh backdrop.
 * Smoothly morphs colors and highlighted-team focal position at 120Hz via ValueAnimator.
 */
public final class AmbientMeshView extends View {

    private final Paint awayOrbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint homeOrbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bottomOrbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private int baseSurfaceColor = 0xFFF2F4F8;
    private int awayColor = 0xFFD50A0A;
    private int homeColor = 0xFF0B4F9F;
    private float awayFocusRatio = 1.0f; // 1.0 = Away highlighted, 0.0 = Home highlighted
    private boolean isNight = false;

    private int targetSurfaceColor = 0xFFF2F4F8;
    private int targetAwayColor = 0xFFD50A0A;
    private int targetHomeColor = 0xFF0B4F9F;
    private float targetFocusRatio = 1.0f;
    private boolean initializedOnce = false;

    private ValueAnimator morphAnimator;
    private int lastW = 0;
    private int lastH = 0;

    public AmbientMeshView(Context context) {
        super(context);
    }

    public void updateColors(int surfaceColor, int away, int home, boolean nightMode) {
        updateColors(surfaceColor, away, home, true, nightMode);
    }

    public void updateColors(
            final int surfaceColor,
            final int away,
            final int home,
            final boolean awayActive,
            final boolean nightMode) {
        final float nextRatio = awayActive ? 1.0f : 0.0f;

        if (initializedOnce
                && this.targetSurfaceColor == surfaceColor
                && this.targetAwayColor == away
                && this.targetHomeColor == home
                && Math.abs(this.targetFocusRatio - nextRatio) < 0.001f
                && this.isNight == nightMode
                && lastW == getWidth()
                && lastH == getHeight()) {
            return;
        }

        this.targetSurfaceColor = surfaceColor;
        this.targetAwayColor = away;
        this.targetHomeColor = home;
        this.targetFocusRatio = nextRatio;
        this.isNight = nightMode;

        if (!initializedOnce || getWidth() <= 0 || getHeight() <= 0) {
            initializedOnce = true;
            this.baseSurfaceColor = surfaceColor;
            this.awayColor = away;
            this.homeColor = home;
            this.awayFocusRatio = nextRatio;
            rebuildShaders(getWidth(), getHeight());
            invalidate();
            return;
        }

        if (morphAnimator != null) {
            morphAnimator.cancel();
        }

        final int startSurface = this.baseSurfaceColor;
        final int startAway = this.awayColor;
        final int startHome = this.homeColor;
        final float startRatio = this.awayFocusRatio;

        morphAnimator = ValueAnimator.ofFloat(0f, 1f);
        morphAnimator.setDuration(260L);
        morphAnimator.setInterpolator(new DecelerateInterpolator(1.6f));
        morphAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                float t = ((Float) animation.getAnimatedValue()).floatValue();
                baseSurfaceColor = UiTheme.blendColors(startSurface, surfaceColor, t);
                awayColor = UiTheme.blendColors(startAway, away, t);
                homeColor = UiTheme.blendColors(startHome, home, t);
                awayFocusRatio = startRatio + (nextRatio - startRatio) * t;
                rebuildShaders(getWidth(), getHeight());
                invalidate();
            }
        });
        morphAnimator.start();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        rebuildShaders(w, h);
    }

    private void rebuildShaders(int w, int h) {
        if (w <= 0 || h <= 0) return;
        lastW = w;
        lastH = h;

        float r = awayFocusRatio;
        float invR = 1f - r;
        int activeAlpha = isNight ? 32 : 18;
        int passiveAlpha = isNight ? 18 : 10;
        float topRad = Math.max(w * 0.72f, h * 0.34f);

        int awayAlpha = Math.round(passiveAlpha + (activeAlpha - passiveAlpha) * r);
        awayOrbPaint.setShader(new RadialGradient(
                w * 0.16f,
                0f,
                topRad,
                new int[] {UiTheme.withAlpha(awayColor, awayAlpha), Color.TRANSPARENT},
                null,
                Shader.TileMode.CLAMP));

        int homeAlpha = Math.round(passiveAlpha + (activeAlpha - passiveAlpha) * invR);
        homeOrbPaint.setShader(new RadialGradient(
                w * 0.84f,
                0f,
                topRad,
                new int[] {UiTheme.withAlpha(homeColor, homeAlpha), Color.TRANSPARENT},
                null,
                Shader.TileMode.CLAMP));

        bottomOrbPaint.setShader(null);
        bottomOrbPaint.setColor(Color.TRANSPARENT);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        canvas.drawColor(baseSurfaceColor);
        if (lastW <= 0 || lastH <= 0) return;
        canvas.drawRect(0, 0, lastW, lastH, awayOrbPaint);
        canvas.drawRect(0, 0, lastW, lastH, homeOrbPaint);
    }
}
