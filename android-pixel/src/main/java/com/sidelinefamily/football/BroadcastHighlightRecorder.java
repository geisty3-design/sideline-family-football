package com.sidelinefamily.football;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SurfaceTexture;
import android.graphics.Typeface;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaFormat;
import android.media.MediaMuxer;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.view.Gravity;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.widget.FrameLayout;
import java.io.File;
import java.nio.ByteBuffer;
import java.util.Collections;
import java.util.Locale;

/**
 * Pillar 1 (v3.5.0): Native Pixel Camera2 + Hardware H.264 MediaCodec/MediaMuxer
 * "Broadcast Highlight Clip" Recorder.
 *
 * Renders a live rear-camera viewfinder (with automatic animated Turf Replay fallback if camera
 * permission is declined) and burns the live ESPN/FOX-style Sideline Family Scorebug directly
 * onto every H.264 video frame so parents can text 10s/15s MP4 clips straight from the sideline.
 */
public final class BroadcastHighlightRecorder {

    public interface RecordCallback {
        void onProgress(int elapsedSec, int targetSec);

        void onFinished(File mp4File);

        void onError(String message);
    }

    public interface StateProvider {
        GameState getLatestGameState();
    }

    private static final int VIDEO_W = 720;
    private static final int VIDEO_H = 1280;
    private static final int FPS = 20;
    private static final int BITRATE = 3_600_000;

    private final Context context;
    private final StateProvider stateProvider;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private FrameLayout containerView;
    private TextureView textureView;
    private LiveScorebugOverlayView liveOverlayView;

    private HandlerThread cameraThread;
    private Handler cameraHandler;
    private CameraDevice cameraDevice;
    private CameraCaptureSession captureSession;
    private boolean cameraAvailable = false;

    private volatile boolean recording = false;
    private Thread encoderThread;

    public BroadcastHighlightRecorder(Context context, StateProvider stateProvider) {
        this.context = context;
        this.stateProvider = stateProvider;
    }

    public boolean hasCameraPermission() {
        if (Build.VERSION.SDK_INT >= 23) {
            return context.checkSelfPermission(Manifest.permission.CAMERA)
                    == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }

    public boolean isRecording() {
        return recording;
    }

    public View createViewfinderView(int heightPx) {
        containerView = new FrameLayout(context);
        FrameLayout.LayoutParams lp =
                new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, heightPx);
        containerView.setLayoutParams(lp);
        containerView.setBackgroundColor(0xFF0D1A14);

        textureView = new TextureView(context);
        containerView.addView(
                textureView,
                new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        Gravity.CENTER));

        liveOverlayView = new LiveScorebugOverlayView(context);
        containerView.addView(
                liveOverlayView,
                new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT));

        textureView.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
            @Override
            public void onSurfaceTextureAvailable(SurfaceTexture surface, int width, int height) {
                if (hasCameraPermission()) {
                    openRearCamera(surface);
                } else {
                    cameraAvailable = false;
                    if (liveOverlayView != null) liveOverlayView.invalidate();
                }
            }

            @Override
            public void onSurfaceTextureSizeChanged(SurfaceTexture s, int w, int h) {}

            @Override
            public boolean onSurfaceTextureDestroyed(SurfaceTexture surface) {
                closeCameraOnly();
                return true;
            }

            @Override
            public void onSurfaceTextureUpdated(SurfaceTexture surface) {
                if (liveOverlayView != null) liveOverlayView.invalidate();
            }
        });

        return containerView;
    }

    public void refreshCameraIfPermitted() {
        if (textureView != null && textureView.isAvailable() && hasCameraPermission() && cameraDevice == null) {
            openRearCamera(textureView.getSurfaceTexture());
        }
        if (liveOverlayView != null) liveOverlayView.invalidate();
    }

    private void openRearCamera(final SurfaceTexture surfaceTexture) {
        try {
            if (cameraThread == null) {
                cameraThread = new HandlerThread("SidelineCameraThread");
                cameraThread.start();
                cameraHandler = new Handler(cameraThread.getLooper());
            }
            CameraManager cm = (CameraManager) context.getSystemService(Context.CAMERA_SERVICE);
            if (cm == null) return;
            String chosenId = null;
            for (String id : cm.getCameraIdList()) {
                CameraCharacteristics cc = cm.getCameraCharacteristics(id);
                Integer facing = cc.get(CameraCharacteristics.LENS_FACING);
                if (facing != null && facing == CameraCharacteristics.LENS_FACING_BACK) {
                    chosenId = id;
                    break;
                }
                if (chosenId == null) chosenId = id;
            }
            if (chosenId == null) return;

            surfaceTexture.setDefaultBufferSize(VIDEO_W, VIDEO_H);
            final Surface previewSurface = new Surface(surfaceTexture);

            cm.openCamera(chosenId, new CameraDevice.StateCallback() {
                @Override
                public void onOpened(final CameraDevice camera) {
                    cameraDevice = camera;
                    cameraAvailable = true;
                    try {
                        final CaptureRequest.Builder req =
                                camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
                        req.addTarget(previewSurface);
                        req.set(
                                CaptureRequest.CONTROL_AF_MODE,
                                CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO);
                        camera.createCaptureSession(
                                Collections.singletonList(previewSurface),
                                new CameraCaptureSession.StateCallback() {
                                    @Override
                                    public void onConfigured(CameraCaptureSession session) {
                                        if (cameraDevice == null) return;
                                        captureSession = session;
                                        try {
                                            session.setRepeatingRequest(
                                                    req.build(), null, cameraHandler);
                                        } catch (Throwable ignored) {
                                        }
                                    }

                                    @Override
                                    public void onConfigureFailed(CameraCaptureSession session) {}
                                },
                                cameraHandler);
                    } catch (Throwable ignored) {
                    }
                }

                @Override
                public void onDisconnected(CameraDevice camera) {
                    cameraAvailable = false;
                    try {
                        camera.close();
                    } catch (Throwable ignored) {
                    }
                    cameraDevice = null;
                }

                @Override
                public void onError(CameraDevice camera, int error) {
                    cameraAvailable = false;
                    try {
                        camera.close();
                    } catch (Throwable ignored) {
                    }
                    cameraDevice = null;
                }
            }, cameraHandler);
        } catch (SecurityException ignored) {
            cameraAvailable = false;
        } catch (Throwable ignored) {
            cameraAvailable = false;
        }
    }

    public void startRecordingClip(final int durationSeconds, final RecordCallback callback) {
        if (recording) return;
        final int targetSec = Math.max(4, Math.min(20, durationSeconds));
        recording = true;
        if (liveOverlayView != null) liveOverlayView.invalidate();

        encoderThread = new Thread(new Runnable() {
            @Override
            public void run() {
                encodeMp4Loop(targetSec, callback);
            }
        }, "SidelineHighlightMp4Encoder");
        encoderThread.start();
    }

    public void stopRecordingEarly() {
        recording = false;
    }

    private void encodeMp4Loop(final int targetSec, final RecordCallback callback) {
        MediaCodec encoder = null;
        MediaMuxer muxer = null;
        Surface inputSurface = null;
        boolean muxerStarted = false;
        int trackIndex = -1;

        try {
            File dir = new File(context.getCacheDir(), "shares");
            if (!dir.exists()) dir.mkdirs();
            final File outFile = new File(dir, "SidelineFamily-Highlight.mp4");
            if (outFile.exists()) outFile.delete();

            MediaFormat format =
                    MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, VIDEO_W, VIDEO_H);
            format.setInteger(
                    MediaFormat.KEY_COLOR_FORMAT,
                    MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface);
            format.setInteger(MediaFormat.KEY_BIT_RATE, BITRATE);
            format.setInteger(MediaFormat.KEY_FRAME_RATE, FPS);
            format.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1);

            encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC);
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
            inputSurface = encoder.createInputSurface();
            encoder.start();

            muxer = new MediaMuxer(
                    outFile.getAbsolutePath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
            MediaCodec.BufferInfo bufferInfo = new MediaCodec.BufferInfo();

            int totalFrames = targetSec * FPS;
            long frameIntervalMs = 1000L / FPS;
            int lastReportedSec = -1;

            for (int frameIdx = 0; frameIdx < totalFrames && recording; frameIdx++) {
                long frameStart = System.currentTimeMillis();
                final Bitmap camSnap = captureCurrentCameraBitmapSafely();
                GameState g = stateProvider.getLatestGameState();

                Canvas canvas = null;
                try {
                    if (Build.VERSION.SDK_INT >= 23) {
                        canvas = inputSurface.lockHardwareCanvas();
                    } else {
                        canvas = inputSurface.lockCanvas(null);
                    }
                } catch (Throwable fallbackErr) {
                    try {
                        canvas = inputSurface.lockCanvas(null);
                    } catch (Throwable ignored) {
                    }
                }

                if (canvas != null) {
                    try {
                        drawFullBroadcastFrame(
                                canvas,
                                VIDEO_W,
                                VIDEO_H,
                                camSnap,
                                g,
                                frameIdx,
                                totalFrames);
                    } finally {
                        try {
                            inputSurface.unlockCanvasAndPost(canvas);
                        } catch (Throwable ignored) {
                        }
                    }
                }
                if (camSnap != null && !camSnap.isRecycled()) {
                    camSnap.recycle();
                }

                // Drain encoded H.264 packets
                int[] muxState = drainEncoder(encoder, muxer, bufferInfo, trackIndex, muxerStarted, false);
                trackIndex = muxState[0];
                muxerStarted = muxState[1] == 1;

                final int elapsedSec = (frameIdx + 1) / FPS;
                if (elapsedSec != lastReportedSec) {
                    lastReportedSec = elapsedSec;
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            if (liveOverlayView != null) liveOverlayView.invalidate();
                            if (callback != null) callback.onProgress(elapsedSec, targetSec);
                        }
                    });
                }

                long took = System.currentTimeMillis() - frameStart;
                long sleepMs = frameIntervalMs - took;
                if (sleepMs > 2) {
                    try {
                        Thread.sleep(sleepMs);
                    } catch (InterruptedException ignored) {
                        break;
                    }
                }
            }

            // Signal EOS and drain remaining H.264 packets
            encoder.signalEndOfInputStream();
            int[] muxState = drainEncoder(encoder, muxer, bufferInfo, trackIndex, muxerStarted, true);
            muxerStarted = muxState[1] == 1;

            recording = false;
            try {
                if (muxerStarted) {
                    muxer.stop();
                }
            } catch (Throwable ignored) {
            }

            mainHandler.post(new Runnable() {
                @Override
                public void run() {
                    if (liveOverlayView != null) liveOverlayView.invalidate();
                    if (callback != null) {
                        if (outFile.exists() && outFile.length() > 512) {
                            callback.onFinished(outFile);
                        } else {
                            callback.onError("Clip was too short — record for at least 2 seconds.");
                        }
                    }
                }
            });
        } catch (final Throwable t) {
            recording = false;
            mainHandler.post(new Runnable() {
                @Override
                public void run() {
                    if (liveOverlayView != null) liveOverlayView.invalidate();
                    if (callback != null) {
                        callback.onError("Video encoder error: " + t.getMessage());
                    }
                }
            });
        } finally {
            recording = false;
            if (inputSurface != null) {
                try {
                    inputSurface.release();
                } catch (Throwable ignored) {
                }
            }
            if (encoder != null) {
                try {
                    encoder.stop();
                } catch (Throwable ignored) {
                }
                try {
                    encoder.release();
                } catch (Throwable ignored) {
                }
            }
            if (muxer != null) {
                try {
                    muxer.release();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private Bitmap captureCurrentCameraBitmapSafely() {
        if (!cameraAvailable || textureView == null || !textureView.isAvailable()) {
            return null;
        }
        final Bitmap[] holder = new Bitmap[1];
        final Object lock = new Object();
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                synchronized (lock) {
                    try {
                        if (textureView != null && textureView.isAvailable()) {
                            holder[0] = textureView.getBitmap(VIDEO_W, VIDEO_H);
                        }
                    } catch (Throwable ignored) {
                    } finally {
                        lock.notifyAll();
                    }
                }
            }
        });
        synchronized (lock) {
            try {
                lock.wait(55L);
            } catch (InterruptedException ignored) {
            }
        }
        return holder[0];
    }

    private static int[] drainEncoder(
            MediaCodec encoder,
            MediaMuxer muxer,
            MediaCodec.BufferInfo info,
            int trackIdx,
            boolean started,
            boolean endOfStream) {
        int spinCount = 0;
        while (spinCount < 45) {
            spinCount++;
            int outIdx = encoder.dequeueOutputBuffer(info, endOfStream ? 10_000L : 0L);
            if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) {
                if (!endOfStream) break;
            } else if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                if (!started) {
                    MediaFormat newFormat = encoder.getOutputFormat();
                    trackIdx = muxer.addTrack(newFormat);
                    muxer.start();
                    started = true;
                }
            } else if (outIdx >= 0) {
                ByteBuffer encodedData = encoder.getOutputBuffer(outIdx);
                if (encodedData != null) {
                    if ((info.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                        info.size = 0;
                    }
                    if (info.size != 0 && started) {
                        encodedData.position(info.offset);
                        encodedData.limit(info.offset + info.size);
                        if (info.presentationTimeUs < 0) {
                            info.presentationTimeUs = 0;
                        }
                        muxer.writeSampleData(trackIdx, encodedData, info);
                    }
                }
                encoder.releaseOutputBuffer(outIdx, false);
                if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                    break;
                }
            }
        }
        return new int[] {trackIdx, started ? 1 : 0};
    }

    public static void drawFullBroadcastFrame(
            Canvas c,
            int w,
            int h,
            Bitmap cameraFrame,
            GameState g,
            int frameIdx,
            int totalFrames) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        if (cameraFrame != null && !cameraFrame.isRecycled()) {
            c.drawBitmap(
                    cameraFrame,
                    new Rect(0, 0, cameraFrame.getWidth(), cameraFrame.getHeight()),
                    new Rect(0, 0, w, h),
                    p);
        } else {
            // Animated Broadcast Stadium Turf Replay canvas when recording without camera permission
            p.setShader(new LinearGradient(
                    0, 0, 0, h, 0xFF0E2A1A, 0xFF164A2B, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h, p);
            p.setShader(null);

            p.setColor(0x24FFFFFF);
            p.setStrokeWidth(2f);
            for (int y = 180; y < h - 220; y += 90) {
                c.drawLine(40, y, w - 40, y, p);
            }
            if (g != null) {
                float progress = totalFrames > 0 ? ((float) frameIdx / totalFrames) : 0.5f;
                float ballY = (h * 0.68f) - (progress * h * 0.24f);
                float ballX = (w * 0.5f) + (float) Math.sin(frameIdx * 0.22) * 58f;

                p.setColor(0x55F5B324);
                p.setStrokeWidth(7f);
                c.drawLine(w * 0.5f, h * 0.70f, ballX, ballY, p);

                p.setColor(0xFFB8441B);
                p.setStyle(Paint.Style.FILL);
                c.drawOval(new RectF(ballX - 24, ballY - 15, ballX + 24, ballY + 15), p);
                p.setStyle(Paint.Style.STROKE);
                p.setColor(Color.WHITE);
                p.setStrokeWidth(3f);
                c.drawOval(new RectF(ballX - 24, ballY - 15, ballX + 24, ballY + 15), p);
                p.setStyle(Paint.Style.FILL);
            }
        }

        drawBurnedScorebugOverlay(c, w, h, g, true);
    }

    public static void drawBurnedScorebugOverlay(
            Canvas c, int w, int h, GameState g, boolean showRecDot) {
        if (g == null) return;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        // Top-left LIVE BROADCAST pill
        float pad = w * 0.04f;
        p.setColor(0xCC0A1219);
        c.drawRoundRect(new RectF(pad, pad, pad + 260f, pad + 44f), 22f, 22f, p);
        p.setColor(showRecDot ? 0xFFFF4D5E : 0xFF4ADE80);
        c.drawCircle(pad + 22f, pad + 22f, 7f, p);
        p.setColor(Color.WHITE);
        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        p.setTextSize(18f);
        c.drawText("SIDELINE FAMILY HD", pad + 38f, pad + 28f, p);

        // Bottom ESPN/FOX Broadcast Lower-Third Scorebug
        float bugLeft = w * 0.04f;
        float bugRight = w * 0.96f;
        float bugBottom = h - (h * 0.045f);
        float bugTop = bugBottom - 168f;
        float bugW = bugRight - bugLeft;

        p.setColor(0xEA0C151E);
        c.drawRoundRect(new RectF(bugLeft, bugTop, bugRight, bugBottom), 26f, 26f, p);

        p.setStyle(Paint.Style.STROKE);
        p.setColor(0x55FFFFFF);
        p.setStrokeWidth(2f);
        c.drawRoundRect(new RectF(bugLeft, bugTop, bugRight, bugBottom), 26f, 26f, p);
        p.setStyle(Paint.Style.FILL);

        float teamBoxW = (bugW - 36f) * 0.5f;
        RectF awayRect = new RectF(bugLeft + 12f, bugTop + 12f, bugLeft + 12f + teamBoxW, bugTop + 88f);
        RectF homeRect = new RectF(bugRight - 12f - teamBoxW, bugTop + 12f, bugRight - 12f, bugTop + 88f);

        p.setColor(g.parseAwayColor());
        c.drawRoundRect(awayRect, 18f, 18f, p);
        p.setColor(g.parseHomeColor());
        c.drawRoundRect(homeRect, 18f, 18f, p);

        p.setColor(Color.WHITE);
        p.setTextSize(23f);
        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        String awayLabel = (("away".equals(g.possession) ? "🏈 " : "") + g.awayName)
                .toUpperCase(Locale.US);
        if (awayLabel.length() > 13) awayLabel = awayLabel.substring(0, 13);
        c.drawText(awayLabel, awayRect.left + 14f, awayRect.centerY() + 8f, p);

        String homeLabel = (("home".equals(g.possession) ? "🏈 " : "") + g.homeName)
                .toUpperCase(Locale.US);
        if (homeLabel.length() > 13) homeLabel = homeLabel.substring(0, 13);
        c.drawText(homeLabel, homeRect.left + 14f, homeRect.centerY() + 8f, p);

        p.setTextAlign(Paint.Align.RIGHT);
        p.setTextSize(38f);
        c.drawText(String.valueOf(g.awayScore), awayRect.right - 14f, awayRect.centerY() + 13f, p);
        c.drawText(String.valueOf(g.homeScore), homeRect.right - 14f, homeRect.centerY() + 13f, p);

        // Situation & Clock Ticker Bar
        p.setTextAlign(Paint.Align.LEFT);
        p.setColor(0xFFF5B324);
        p.setTextSize(21f);
        String clockBar = g.getPeriodShortLabel(g.period)
                + "  " + GameState.formatClock(g.clockSeconds)
                + "   •   " + g.formatDownAndDistance();
        c.drawText(clockBar, bugLeft + 18f, bugTop + 122f, p);

        // Latest play ticker
        p.setColor(0xFFD2E0EC);
        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
        p.setTextSize(18f);
        String ticker = g.title;
        if (!g.plays.isEmpty()) {
            GameState.PlayEntry pe = g.plays.get(0);
            String who = (pe.player != null && !pe.player.isEmpty()) ? (" (" + pe.player + ")") : "";
            ticker = "LATEST: " + pe.teamName + " — " + pe.label + who;
        }
        if (ticker.length() > 54) ticker = ticker.substring(0, 54) + "…";
        c.drawText(ticker, bugLeft + 18f, bugTop + 150f, p);
    }

    private final class LiveScorebugOverlayView extends View {
        public LiveScorebugOverlayView(Context ctx) {
            super(ctx);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;

            GameState g = stateProvider.getLatestGameState();
            if (!cameraAvailable) {
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                p.setColor(0xFFE2EBF3);
                p.setTextAlign(Paint.Align.CENTER);
                p.setTextSize(26f);
                p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
                canvas.drawText(
                        hasCameraPermission()
                                ? "Initializing Pixel Camera Viewfinder..."
                                : "🏟 Turf Replay Mode (Grant Camera for Live Video)",
                        w * 0.5f,
                        h * 0.36f,
                        p);
            }

            canvas.save();
            float scale = (float) w / VIDEO_W;
            canvas.scale(scale, scale);
            drawBurnedScorebugOverlay(
                    canvas,
                    VIDEO_W,
                    (int) (h / Math.max(0.2f, scale)),
                    g,
                    recording);
            canvas.restore();
        }
    }

    private void closeCameraOnly() {
        cameraAvailable = false;
        if (captureSession != null) {
            try {
                captureSession.close();
            } catch (Throwable ignored) {
            }
            captureSession = null;
        }
        if (cameraDevice != null) {
            try {
                cameraDevice.close();
            } catch (Throwable ignored) {
            }
            cameraDevice = null;
        }
    }

    public void release() {
        recording = false;
        closeCameraOnly();
        if (cameraThread != null) {
            try {
                cameraThread.quitSafely();
            } catch (Throwable ignored) {
            }
            cameraThread = null;
            cameraHandler = null;
        }
    }
}
