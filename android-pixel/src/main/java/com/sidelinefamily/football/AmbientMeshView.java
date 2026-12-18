package com.sidelinefamily.football;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.View;

/**
 * Native Android 18 GPU-accelerated multi-stop team-reactive ambient mesh backdrop.
 * Responds dynamically to Away and Home team colors behind translucent frosted-glass cards.
 */
public final class AmbientMeshView extends View {

    private final Paint awayOrbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint homeOrbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bottomOrbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private int baseSurfaceColor = 0xFFF3F7F0;
    private int awayColor = 0xFFC44D21;
    private int homeColor = 0xFF1B5E3A;
    private boolean isNight = false;
    private int lastW = 0;
    private int lastH = 0;

    public AmbientMeshView(Context context) {
        super(context);
    }

    public void updateColors(int surfaceColor, int away, int home, boolean nightMode) {
        if (this.baseSurfaceColor == surfaceColor
                && this.awayColor == away
                && this.homeColor == home
                && this.isNight == nightMode
                && lastW == getWidth()
                && lastH == getHeight()) {
            return;
        }
        this.baseSurfaceColor = surfaceColor;
        this.awayColor = away;
        this.homeColor = home;
        this.isNight = nightMode;
        rebuildShaders(getWidth(), getHeight());
        invalidate();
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

        int alphaPrimary = isNight ? 58 : 44;
        int alphaBottom = isNight ? 46 : 34;
        float radius = Math.max(w, h) * 0.62f;

        awayOrbPaint.setShader(new RadialGradient(
                w * 0.12f,
                h * 0.08f,
                radius,
                new int[] {UiTheme.withAlpha(awayColor, alphaPrimary), Color.TRANSPARENT},
                null,
                Shader.TileMode.CLAMP));

        homeOrbPaint.setShader(new RadialGradient(
                w * 0.88f,
                h * 0.14f,
                radius,
                new int[] {UiTheme.withAlpha(homeColor, alphaPrimary), Color.TRANSPARENT},
                null,
                Shader.TileMode.CLAMP));

        int mixed = UiTheme.blendColors(awayColor, homeColor, 0.5f);
        bottomOrbPaint.setShader(new RadialGradient(
                w * 0.5f,
                h * 0.94f,
                radius * 0.85f,
                new int[] {UiTheme.withAlpha(mixed, alphaBottom), Color.TRANSPARENT},
                null,
                Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        canvas.drawColor(baseSurfaceColor);
        if (lastW <= 0 || lastH <= 0) return;
        canvas.drawRect(0, 0, lastW, lastH, awayOrbPaint);
        canvas.drawRect(0, 0, lastW, lastH, homeOrbPaint);
        canvas.drawRect(0, 0, lastW, lastH, bottomOrbPaint);
    }
}
