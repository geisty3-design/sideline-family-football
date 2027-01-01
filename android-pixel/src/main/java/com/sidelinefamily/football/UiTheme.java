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
        this(isNight, 0xFFC44D21);
    }

    public UiTheme(boolean isNight, int rawTeamColor) {
        this.isNight = isNight;
        int teamRgb = 0xFF000000 | (rawTeamColor & 0x00FFFFFF);
        this.activeTeamColor = teamRgb;
        double teamLum = relativeLuminance(teamRgb);

        if (isNight) {
            // Android 18 Beta • Pixel 10 Pro XL Super Actua OLED Obsidian tinted with highlighted team seed
            surfaceBg = blendColors(0xFF06090E, teamRgb, 0.075f);
            glassCardBg = withAlpha(blendColors(0xFF111720, teamRgb, 0.13f), 198);
            glassTileBg = withAlpha(blendColors(0xFF19222E, teamRgb, 0.17f), 208);
            glassDockBg = withAlpha(blendColors(0xFF121A24, teamRgb, 0.19f), 218);
            glassSheetBg = withAlpha(blendColors(0xFF0E151E, teamRgb, 0.13f), 226);
            glassRimStroke = withAlpha(blendColors(0xFFFFFFFF, teamRgb, 0.54f), 68);

            textPrimary = 0xFFF5F8F6;
            textSecondary = 0xFFB0BDCA;

            int liftedPrimary = teamRgb;
            if (teamLum < 0.12) {
                liftedPrimary = blendColors(teamRgb, 0xFFFFFFFF, 0.40f);
            } else if (teamLum < 0.28) {
                liftedPrimary = blendColors(teamRgb, 0xFFFFFFFF, 0.24f);
            }
            primary = liftedPrimary;
            onPrimary = relativeLuminance(primary) > 0.40 ? 0xFF0A1016 : 0xFFFFFFFF;
            primaryContainer = withAlpha(blendColors(0xFF121A23, primary, 0.48f), 228);
            onPrimaryContainer = blendColors(0xFFFFFFFF, primary, 0.24f);

            secondary = primary;
            onSecondary = onPrimary;
            secondaryContainer = withAlpha(blendColors(0xFF131C25, primary, 0.38f), 224);
            onSecondaryContainer = blendColors(0xFFFFFFFF, primary, 0.20f);

            tertiaryContainer = 0xDE5A430D;
            onTertiaryContainer = 0xFFFFE5A3;

            errorContainer = 0xDE5C1920;
            onErrorContainer = 0xFFFFD9DC;

            bugChassisBg = withAlpha(blendColors(0xFF0C121A, teamRgb, 0.16f), 236);
            bugIslandBg = 0xD417202C;
            bugPillBg = 0x22FFFFFF;
            bugText = 0xFFF7FAF6;
            bugMuted = 0xFFAAB8C5;
            bugLedGold = 0xFFFCC934;
            bugRunningGreen = 0xFF5CE085;
        } else {
            // Android 18 Beta • Pixel 10 Pro XL Super Actua Daylight Spatial Glass
            surfaceBg = blendColors(0xFFF3F6F4, teamRgb, 0.065f);
            glassCardBg = withAlpha(blendColors(0xFFFFFFFF, teamRgb, 0.05f), 214);
            glassTileBg = withAlpha(blendColors(0xFFEAF0ED, teamRgb, 0.12f), 222);
            glassDockBg = withAlpha(blendColors(0xFFECF2EF, teamRgb, 0.14f), 228);
            glassSheetBg = withAlpha(blendColors(0xFFF6F9F7, teamRgb, 0.08f), 234);
            glassRimStroke = withAlpha(blendColors(0xFFFFFFFF, teamRgb, 0.36f), 192);

            textPrimary = 0xFF111A15;
            textSecondary = 0xFF47564D;

            int crispPrimary = teamRgb;
            if (teamLum > 0.72) {
                crispPrimary = blendColors(teamRgb, 0xFF10171E, 0.28f);
            } else if (teamLum > 0.56) {
                crispPrimary = blendColors(teamRgb, 0xFF10171E, 0.16f);
            }
            primary = crispPrimary;
            onPrimary = relativeLuminance(primary) > 0.44 ? 0xFF0E151B : 0xFFFFFFFF;
            primaryContainer = withAlpha(blendColors(0xFFFFFFFF, primary, 0.22f), 236);
            onPrimaryContainer = blendColors(0xFF0F171E, primary, 0.46f);

            secondary = primary;
            onSecondary = onPrimary;
            secondaryContainer = withAlpha(blendColors(0xFFFFFFFF, primary, 0.18f), 234);
            onSecondaryContainer = onPrimaryContainer;

            tertiaryContainer = 0xEEFCE4A6;
            onTertiaryContainer = 0xFF3D2A00;

            errorContainer = 0xEEFAD6D9;
            onErrorContainer = 0xFF5C1118;

            bugChassisBg = withAlpha(blendColors(0xFF101822, teamRgb, 0.17f), 242);
            bugIslandBg = 0xD41D2835;
            bugPillBg = 0x22FFFFFF;
            bugText = 0xFFF7FAF5;
            bugMuted = 0xFFABB8C4;
            bugLedGold = 0xFFFCC934;
            bugRunningGreen = 0xFF5CE085;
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
        int leftBlend = blendColors(baseChassis, awayColor, awayHighlighted ? 0.48f : 0.20f);
        int midBlend = blendColors(baseChassis, awayHighlighted ? awayColor : homeColor, 0.16f);
        int rightBlend = blendColors(baseChassis, homeColor, awayHighlighted ? 0.20f : 0.48f);
        GradientDrawable gd = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[] {leftBlend, midBlend, rightBlend});
        gd.setCornerRadius(dp(ctx, 34f));
        int activeRim = withAlpha(awayHighlighted ? awayColor : homeColor, 158);
        gd.setStroke(Math.max(1, dp(ctx, 1.5f)), activeRim);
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
