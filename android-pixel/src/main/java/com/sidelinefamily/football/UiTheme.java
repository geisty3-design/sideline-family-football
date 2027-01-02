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

    public final int activeTeamColor;

    public UiTheme(boolean isNight) {
        this(isNight, 0xFFD50A0A);
    }

    public UiTheme(boolean isNight, int rawTeamColor) {
        this.isNight = isNight;
        int teamRgb = 0xFF000000 | (rawTeamColor & 0x00FFFFFF);
        this.activeTeamColor = teamRgb;
        double teamLum = relativeLuminance(teamRgb);

        if (isNight) {
            // ESPN / FOX Sports Broadcast Carbon — Pure Neutral Obsidian (zero muddy tint)
            surfaceBg = 0xFF090C11;
            glassCardBg = 0xF211161F;
            glassTileBg = 0xF218202D;
            glassDockBg = 0xF50C1119;
            glassSheetBg = 0xFA0E131C;
            glassRimStroke = 0x16FFFFFF;

            textPrimary = 0xFFF8FAFC;
            textSecondary = 0xFF94A3B8;

            int liftedPrimary = teamRgb;
            if (teamLum < 0.12) {
                liftedPrimary = blendColors(teamRgb, 0xFFFFFFFF, 0.38f);
            } else if (teamLum < 0.28) {
                liftedPrimary = blendColors(teamRgb, 0xFFFFFFFF, 0.22f);
            }
            primary = liftedPrimary;
            onPrimary = relativeLuminance(primary) > 0.40 ? 0xFF090C11 : 0xFFFFFFFF;
            primaryContainer = withAlpha(blendColors(0xFF141B26, primary, 0.38f), 232);
            onPrimaryContainer = blendColors(0xFFFFFFFF, primary, 0.20f);

            secondary = primary;
            onSecondary = onPrimary;
            secondaryContainer = withAlpha(blendColors(0xFF141B26, primary, 0.32f), 228);
            onSecondaryContainer = blendColors(0xFFFFFFFF, primary, 0.18f);

            tertiaryContainer = 0x33FCC934;
            onTertiaryContainer = 0xFFFDE68A;

            errorContainer = 0x38EF4444;
            onErrorContainer = 0xFFFECACA;

            bugChassisBg = 0xFF0B1018;
            bugIslandBg = 0xE6070A10;
            bugPillBg = 0x1FFFFFFF;
            bugText = 0xFFF8FAFC;
            bugMuted = 0xFF94A3B8;
            bugLedGold = 0xFFFCC934;
            bugRunningGreen = 0xFF4ADE80;
        } else {
            // ESPN / FOX Sports Broadcast Platinum — Clean Neutral White & Deep Ink
            surfaceBg = 0xFFF2F4F8;
            glassCardBg = 0xFAFFFFFF;
            glassTileBg = 0xFFF1F5F9;
            glassDockBg = 0xFAFFFFFF;
            glassSheetBg = 0xFCFFFFFF;
            glassRimStroke = 0x160F172A;

            textPrimary = 0xFF0B111A;
            textSecondary = 0xFF475569;

            int crispPrimary = teamRgb;
            if (teamLum > 0.72) {
                crispPrimary = blendColors(teamRgb, 0xFF0B111A, 0.28f);
            } else if (teamLum > 0.56) {
                crispPrimary = blendColors(teamRgb, 0xFF0B111A, 0.16f);
            }
            primary = crispPrimary;
            onPrimary = relativeLuminance(primary) > 0.44 ? 0xFF0B111A : 0xFFFFFFFF;
            primaryContainer = withAlpha(blendColors(0xFFFFFFFF, primary, 0.16f), 242);
            onPrimaryContainer = blendColors(0xFF0B111A, primary, 0.46f);

            secondary = primary;
            onSecondary = onPrimary;
            secondaryContainer = withAlpha(blendColors(0xFFFFFFFF, primary, 0.14f), 240);
            onSecondaryContainer = onPrimaryContainer;

            tertiaryContainer = 0x44FCC934;
            onTertiaryContainer = 0xFF5C4200;

            errorContainer = 0x26DC2626;
            onErrorContainer = 0xFF7F1D1D;

            bugChassisBg = 0xFF0B1018;
            bugIslandBg = 0xE6070A10;
            bugPillBg = 0x1FFFFFFF;
            bugText = 0xFFF8FAFC;
            bugMuted = 0xFF94A3B8;
            bugLedGold = 0xFFFCC934;
            bugRunningGreen = 0xFF4ADE80;
        }
    }

    public static double relativeLuminance(int color) {
        double r = srgbChannelToLinear(Color.red(color) / 255.0);
        double g = srgbChannelToLinear(Color.green(color) / 255.0);
        double b = srgbChannelToLinear(Color.blue(color) / 255.0);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    private static double srgbChannelToLinear(double c) {
        return (c <= 0.03928) ? (c / 12.92) : Math.pow((c + 0.055) / 1.055, 2.4);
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
        return scorebugGradient(ctx, awayColor, homeColor, true, baseChassis);
    }

    public static GradientDrawable scorebugGradient(
            Context ctx, int awayColor, int homeColor, boolean awayHighlighted, int baseChassis) {
        int leftBlend = blendColors(baseChassis, awayColor, 0.42f);
        int midBlend = 0xFF090D14;
        int rightBlend = blendColors(baseChassis, homeColor, 0.42f);
        GradientDrawable gd = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[] {leftBlend, midBlend, rightBlend});
        gd.setCornerRadius(dp(ctx, 18f));
        gd.setStroke(Math.max(1, dp(ctx, 1f)), 0x22FFFFFF);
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
            private final OvershootInterpolator spring = new OvershootInterpolator(2.35f);

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (!v.isEnabled()) return false;
                int action = event.getActionMasked();
                if (action == MotionEvent.ACTION_DOWN) {
                    v.animate()
                            .scaleX(0.948f)
                            .scaleY(0.948f)
                            .setDuration(84L)
                            .start();
                } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                    v.animate()
                            .scaleX(1f)
                            .scaleY(1f)
                            .setInterpolator(spring)
                            .setDuration(235L)
                            .start();
                }
                return false;
            }
        });
    }

    public static void pulseScoreView(View scoreView) {
        scoreView.setScaleX(0.84f);
        scoreView.setScaleY(0.84f);
        scoreView.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setInterpolator(new OvershootInterpolator(2.75f))
                .setDuration(330L)
                .start();
    }
}
