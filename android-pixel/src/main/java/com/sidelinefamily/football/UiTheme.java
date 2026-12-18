package com.sidelinefamily.football;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.OvershootInterpolator;

/**
 * Native Android 18 Spatial Frosted Glass & Material 3 Expressive visual tokens,
 * squircle/capsule GradientDrawables with 1dp specular rim borders, and 120Hz spring touch physics.
 */
public final class UiTheme {

    public final boolean isNight;

    // Base surfaces
    public final int surfaceBg;
    public final int glassCardBg;
    public final int glassTileBg;
    public final int glassDockBg;
    public final int glassSheetBg;
    public final int glassRimStroke;

    // Typography
    public final int textPrimary;
    public final int textSecondary;

    // Material You Expressive Accents (Zero purple; warm Pigskin Terracotta, Turf Emerald & Referee Amber)
    public final int primary;
    public final int onPrimary;
    public final int primaryContainer;
    public final int onPrimaryContainer;

    public final int secondary;
    public final int onSecondary;
    public final int secondaryContainer;
    public final int onSecondaryContainer;

    public final int tertiaryContainer;
    public final int onTertiaryContainer;

    public final int errorContainer;
    public final int onErrorContainer;

    // Live Activity Scorebug Chassis
    public final int bugChassisBg;
    public final int bugIslandBg;
    public final int bugPillBg;
    public final int bugText;
    public final int bugMuted;
    public final int bugLedGold;
    public final int bugRunningGreen;

    public UiTheme(boolean isNight) {
        this.isNight = isNight;
        if (isNight) {
            // Android 18 Pixel OLED Dark with disciplined luminance caps
            surfaceBg = 0xFF0C1014;
            glassCardBg = 0xC8161D24;
            glassTileBg = 0xCC1E2730;
            glassDockBg = 0xD8182028;
            glassSheetBg = 0xF2151C23;
            glassRimStroke = 0x1FFFFFFF;

            textPrimary = 0xFFF1F5EE;
            textSecondary = 0xFFA7B3BE;

            primary = 0xFFF4895F;
            onPrimary = 0xFF3A1204;
            primaryContainer = 0xD85E2611;
            onPrimaryContainer = 0xFFFFDBD0;

            secondary = 0xFF34A85A;
            onSecondary = 0xFFFFFFFF;
            secondaryContainer = 0xD81C472B;
            onSecondaryContainer = 0xFFBDF2CC;

            tertiaryContainer = 0xD85A430D;
            onTertiaryContainer = 0xFFFFE29A;

            errorContainer = 0xD85C1920;
            onErrorContainer = 0xFFFFD9DC;

            bugChassisBg = 0xEE111820;
            bugIslandBg = 0xCC1B2430;
            bugPillBg = 0x1FFFFFFF;
            bugText = 0xFFF5F8F3;
            bugMuted = 0xFFA4B2BF;
            bugLedGold = 0xFFFCC934;
            bugRunningGreen = 0xFF5CE085;
        } else {
            // Android 18 Daylight Turf Frosted Glass
            surfaceBg = 0xFFF3F7F0;
            glassCardBg = 0xCCFFFFFF;
            glassTileBg = 0xD6EBF1E8;
            glassDockBg = 0xE0EDF3EA;
            glassSheetBg = 0xF5F6F9F4;
            glassRimStroke = 0x99FFFFFF;

            textPrimary = 0xFF152018;
            textSecondary = 0xFF4B5B4F;

            primary = 0xFFC1491D;
            onPrimary = 0xFFFFFFFF;
            primaryContainer = 0xE6FAD9CD;
            onPrimaryContainer = 0xFF461302;

            secondary = 0xFF216B39;
            onSecondary = 0xFFFFFFFF;
            secondaryContainer = 0xE6CEEBD5;
            onSecondaryContainer = 0xFF0A3318;

            tertiaryContainer = 0xEEFCE4A6;
            onTertiaryContainer = 0xFF3D2A00;

            errorContainer = 0xEEFAD6D9;
            onErrorContainer = 0xFF5C1118;

            bugChassisBg = 0xF4141D26;
            bugIslandBg = 0xCC202B37;
            bugPillBg = 0x1FFFFFFF;
            bugText = 0xFFF7FAF5;
            bugMuted = 0xFFABB8C4;
            bugLedGold = 0xFFFCC934;
            bugRunningGreen = 0xFF5CE085;
        }
    }

    public static int dp(Context ctx, float dpVal) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dpVal, ctx.getResources().getDisplayMetrics()));
    }

    public static GradientDrawable roundedShape(
            Context ctx, int fillColor, float radiusDp, int strokeColor, float strokeWidthDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.RECTANGLE);
        gd.setColor(fillColor);
        gd.setCornerRadius(dp(ctx, radiusDp));
        if (strokeWidthDp > 0f && strokeColor != Color.TRANSPARENT) {
            gd.setStroke(Math.max(1, dp(ctx, strokeWidthDp)), strokeColor);
        }
        return gd;
    }

    public static GradientDrawable scorebugGradient(
            Context ctx, int awayColor, int homeColor, int baseChassis) {
        int leftBlend = blendColors(baseChassis, awayColor, 0.28f);
        int rightBlend = blendColors(baseChassis, homeColor, 0.28f);
        GradientDrawable gd = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[] {leftBlend, baseChassis, rightBlend});
        gd.setCornerRadius(dp(ctx, 30f));
        gd.setStroke(Math.max(1, dp(ctx, 1f)), 0x26FFFFFF);
        return gd;
    }

    public static int blendColors(int base, int overlay, float ratio) {
        float inv = 1f - ratio;
        int a = Color.alpha(base);
        int r = Math.min(255, Math.round(Color.red(base) * inv + Color.red(overlay) * ratio));
        int g = Math.min(255, Math.round(Color.green(base) * inv + Color.green(overlay) * ratio));
        int b = Math.min(255, Math.round(Color.blue(base) * inv + Color.blue(overlay) * ratio));
        return Color.argb(a, r, g, b);
    }

    public static int withAlpha(int color, int alpha) {
        return Color.argb(
                Math.max(0, Math.min(255, alpha)),
                Color.red(color),
                Color.green(color),
                Color.blue(color));
    }

    public static void attachSpringPress(final View view) {
        view.setOnTouchListener(new View.OnTouchListener() {
            private final OvershootInterpolator spring = new OvershootInterpolator(2.1f);

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (!v.isEnabled()) return false;
                int action = event.getActionMasked();
                if (action == MotionEvent.ACTION_DOWN) {
                    v.animate()
                            .scaleX(0.95f)
                            .scaleY(0.95f)
                            .setDuration(90L)
                            .start();
                } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                    v.animate()
                            .scaleX(1f)
                            .scaleY(1f)
                            .setInterpolator(spring)
                            .setDuration(210L)
                            .start();
                }
                return false;
            }
        });
    }

    public static void pulseScoreView(View scoreView) {
        scoreView.setScaleX(0.86f);
        scoreView.setScaleY(0.86f);
        scoreView.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setInterpolator(new OvershootInterpolator(2.6f))
                .setDuration(320L)
                .start();
    }
}
