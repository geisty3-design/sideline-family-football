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
            // Android 18 Pixel OLED Dark tinted subtly with the highlighted team's color
            surfaceBg = blendColors(0xFF0B0F14, teamRgb, 0.06f);
            glassCardBg = withAlpha(blendColors(0xFF151C24, teamRgb, 0.11f), 206);
            glassTileBg = withAlpha(blendColors(0xFF1D2630, teamRgb, 0.15f), 214);
            glassDockBg = withAlpha(blendColors(0xFF161F28, teamRgb, 0.16f), 226);
            glassSheetBg = withAlpha(blendColors(0xFF141B23, teamRgb, 0.10f), 245);
            glassRimStroke = withAlpha(blendColors(0xFFFFFFFF, teamRgb, 0.48f), 52);

            textPrimary = 0xFFF3F6F2;
            textSecondary = 0xFFAAB6C2;

            int liftedPrimary = teamRgb;
            if (teamLum < 0.12) {
                liftedPrimary = blendColors(teamRgb, 0xFFFFFFFF, 0.38f);
            } else if (teamLum < 0.28) {
                liftedPrimary = blendColors(teamRgb, 0xFFFFFFFF, 0.22f);
            }
            primary = liftedPrimary;
            onPrimary = relativeLuminance(primary) > 0.40 ? 0xFF0C1218 : 0xFFFFFFFF;
            primaryContainer = withAlpha(blendColors(0xFF141C24, primary, 0.44f), 226);
            onPrimaryContainer = blendColors(0xFFFFFFFF, primary, 0.22f);

            secondary = primary;
            onSecondary = onPrimary;
            secondaryContainer = withAlpha(blendColors(0xFF151E26, primary, 0.34f), 220);
            onSecondaryContainer = blendColors(0xFFFFFFFF, primary, 0.18f);

            tertiaryContainer = 0xD85A430D;
            onTertiaryContainer = 0xFFFFE29A;

            errorContainer = 0xD85C1920;
            onErrorContainer = 0xFFFFD9DC;

            bugChassisBg = withAlpha(blendColors(0xFF101720, teamRgb, 0.14f), 240);
            bugIslandBg = 0xCC1A232F;
            bugPillBg = 0x1FFFFFFF;
            bugText = 0xFFF5F8F3;
            bugMuted = 0xFFA6B4C0;
            bugLedGold = 0xFFFCC934;
            bugRunningGreen = 0xFF5CE085;
        } else {
            // Android 18 Daylight Frosted Glass tinted subtly with the highlighted team's color
            surfaceBg = blendColors(0xFFF4F7F4, teamRgb, 0.06f);
            glassCardBg = withAlpha(blendColors(0xFFFFFFFF, teamRgb, 0.04f), 218);
            glassTileBg = withAlpha(blendColors(0xFFECF1EE, teamRgb, 0.11f), 224);
            glassDockBg = withAlpha(blendColors(0xFFEEF3F0, teamRgb, 0.13f), 232);
            glassSheetBg = withAlpha(blendColors(0xFFF7F9F7, teamRgb, 0.07f), 246);
            glassRimStroke = withAlpha(blendColors(0xFFFFFFFF, teamRgb, 0.32f), 178);

            textPrimary = 0xFF141E18;
            textSecondary = 0xFF4A5950;

            int crispPrimary = teamRgb;
            if (teamLum > 0.72) {
                crispPrimary = blendColors(teamRgb, 0xFF10171E, 0.28f);
            } else if (teamLum > 0.56) {
                crispPrimary = blendColors(teamRgb, 0xFF10171E, 0.16f);
            }
            primary = crispPrimary;
            onPrimary = relativeLuminance(primary) > 0.44 ? 0xFF0E151B : 0xFFFFFFFF;
            primaryContainer = withAlpha(blendColors(0xFFFFFFFF, primary, 0.20f), 236);
            onPrimaryContainer = blendColors(0xFF0F171E, primary, 0.44f);

            secondary = primary;
            onSecondary = onPrimary;
            secondaryContainer = withAlpha(blendColors(0xFFFFFFFF, primary, 0.16f), 234);
            onSecondaryContainer = onPrimaryContainer;

            tertiaryContainer = 0xEEFCE4A6;
            onTertiaryContainer = 0xFF3D2A00;

            errorContainer = 0xEEFAD6D9;
            onErrorContainer = 0xFF5C1118;

            bugChassisBg = withAlpha(blendColors(0xFF131C25, teamRgb, 0.16f), 244);
            bugIslandBg = 0xCC1F2A36;
            bugPillBg = 0x1FFFFFFF;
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
        int leftBlend = blendColors(baseChassis, awayColor, awayHighlighted ? 0.44f : 0.18f);
        int midBlend = blendColors(baseChassis, awayHighlighted ? awayColor : homeColor, 0.14f);
        int rightBlend = blendColors(baseChassis, homeColor, awayHighlighted ? 0.18f : 0.44f);
        GradientDrawable gd = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[] {leftBlend, midBlend, rightBlend});
        gd.setCornerRadius(dp(ctx, 30f));
        int activeRim = withAlpha(awayHighlighted ? awayColor : homeColor, 140);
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
