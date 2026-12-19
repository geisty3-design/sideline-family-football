package com.sidelinefamily.football;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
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
import android.view.MotionEvent;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.view.ViewParent;
import android.widget.FrameLayout;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Native Pixel Camera2 + Hardware H.264 MediaCodec/MediaMuxer
 * "Broadcast Highlight Clip & Madden/Romo Coach's Telestrator" Recorder (v3.9.0).
 *
 * Features:
 * - Live rear-camera viewfinder (with automatic animated Turf Replay fallback if camera declined)
 * - Finger-drawn Coach's Film-Room Telestrator (Route Arrows, Spotlight Circles, Freehand Chalk)
 *   in Madden Yellow, Pass Cyan, or Blitz Red burned directly onto every encoded H.264 MP4 frame
 * - True 0.5x Slow-Motion Replay encoding (twin-frame 20fps H.264 cadence for 100% player compatibility)
 * - 1-Tap Coach's Telestrator Still Breakdown PNG export
 */
public final class BroadcastHighlightRecorder {

    public static final int TOOL_OFF = 0;
    public static final int TOOL_FREEHAND = 1;
    public static final int TOOL_ARROW = 2;
    public static final int TOOL_CIRCLE = 3;

    public static final int COLOR_MADDEN_YELLOW = 0xFFFCC934;
    public static final int COLOR_PASS_CYAN = 0xFF56D4FF;
    public static final int COLOR_BLITZ_RED = 0xFFFF4D5E;

    public static final class TelestratorStroke {
        public final int tool;
        public final int color;
        public final List<float[]> points = new CopyOnWriteArrayList<>();

        public TelestratorStroke(int tool, int color) {
            this.tool = tool;
            this.color = color;
        }
    }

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
    private static final int BITRATE = 3_800_000;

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
    private volatile boolean slowMotionHalfSpeed = false;
    private volatile int activeTool = TOOL_ARROW;
    private volatile int activeColor = COLOR_MADDEN_YELLOW;
    private final CopyOnWriteArrayList<TelestratorStroke> strokes = new CopyOnWriteArrayList<>();
    private volatile TelestratorStroke inProgressStroke = null;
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

    public boolean isSlowMotionHalfSpeed() {
        return slowMotionHalfSpeed;
    }

    public void setSlowMotionHalfSpeed(boolean enabled) {
        this.slowMotionHalfSpeed = enabled;
        if (liveOverlayView != null) liveOverlayView.invalidate();
    }

    public int getActiveTool() {
        return activeTool;
    }

    public void setActiveTool(int tool) {
        this.activeTool = tool;
        if (liveOverlayView != null) liveOverlayView.invalidate();
    }

    public int getActiveColor() {
        return activeColor;
    }

    public void setActiveColor(int color) {
        this.activeColor = color;
        if (liveOverlayView != null) liveOverlayView.invalidate();
    }

    public int getTelestratorStrokeCount() {
        return strokes.size();
    }

    public void undoLastTelestratorStroke() {
        if (!strokes.isEmpty()) {
            strokes.remove(strokes.size() - 1);
            if (liveOverlayView != null) liveOverlayView.invalidate();
        }
    }

    public void clearTelestratorStrokes() {
        strokes.clear();
        inProgressStroke = null;
        if (liveOverlayView != null) liveOverlayView.invalidate();
    }

    public File exportTelestratorStillPng() throws Exception {
        File dir = new File(context.getCacheDir(), "shares");
        if (!dir.exists()) dir.mkdirs();
        File outFile = new File(dir, "SidelineFamily-Telestrator.png");
        Bitmap camSnap = null;
        if (cameraAvailable && textureView != null && textureView.isAvailable()) {
            try {
                camSnap = textureView.getBitmap(VIDEO_W, VIDEO_H);
            } catch (Throwable ignored) {
            }
        }
        Bitmap out = Bitmap.createBitmap(VIDEO_W, VIDEO_H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        List<TelestratorStroke> snapshot = snapshotAllStrokes();
        drawFullBroadcastFrameWithTelestrator(
                c,
                VIDEO_W,
                VIDEO_H,
                camSnap,
                stateProvider.getLatestGameState(),
                12,
                40,
                snapshot,
                slowMotionHalfSpeed,
                false);
        if (camSnap != null && !camSnap.isRecycled()) {
            camSnap.recycle();
        }
        try (FileOutputStream fos = new FileOutputStream(outFile)) {
            out.compress(Bitmap.CompressFormat.PNG, 96, fos);
        }
        out.recycle();
        return outFile;
    }

    private List<TelestratorStroke> snapshotAllStrokes() {
        List<TelestratorStroke> list = new ArrayList<>(strokes);
        TelestratorStroke cur = inProgressStroke;
        if (cur != null && cur.points.size() >= 2) {
            list.add(cur);
        }
        return list;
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
            final boolean isSlowMo = slowMotionHalfSpeed;
            final File outFile = new File(
                    dir,
                    isSlowMo ? "SidelineFamily-SlowMo-Highlight.mp4" : "SidelineFamily-Highlight.mp4");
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

            int totalCaptureFrames = targetSec * FPS;
            int frameRepeats = isSlowMo ? 2 : 1;
            long captureIntervalMs = 1000L / FPS;
            int lastReportedSec = -1;
            long encodedSampleIdx = 0L;

            for (int frameIdx = 0; frameIdx < totalCaptureFrames && recording; frameIdx++) {
                long frameStart = System.currentTimeMillis();
                final Bitmap camSnap = captureCurrentCameraBitmapSafely();
                GameState g = stateProvider.getLatestGameState();
                List<TelestratorStroke> currentStrokes = snapshotAllStrokes();

                for (int rep = 0; rep < frameRepeats && recording; rep++) {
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
                            drawFullBroadcastFrameWithTelestrator(
                                    canvas,
                                    VIDEO_W,
                                    VIDEO_H,
                                    camSnap,
                                    g,
                                    frameIdx,
                                    totalCaptureFrames,
                                    currentStrokes,
                                    isSlowMo,
                                    true);
                        } finally {
                            try {
                                inputSurface.unlockCanvasAndPost(canvas);
                            } catch (Throwable ignored) {
                            }
                        }
                    }

                    long[] muxState = drainEncoderWithFixedPts(
                            encoder, muxer, bufferInfo, trackIndex, muxerStarted, encodedSampleIdx, false);
                    trackIndex = (int) muxState[0];
                    muxerStarted = muxState[1] == 1L;
                    encodedSampleIdx = muxState[2];
                }

                if (camSnap != null && !camSnap.isRecycled()) {
                    camSnap.recycle();
                }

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
                long sleepMs = captureIntervalMs - took;
                if (sleepMs > 2) {
                    try {
                        Thread.sleep(sleepMs);
                    } catch (InterruptedException ignored) {
                        break;
                    }
                }
            }

            encoder.signalEndOfInputStream();
            long[] muxState = drainEncoderWithFixedPts(
                    encoder, muxer, bufferInfo, trackIndex, muxerStarted, encodedSampleIdx, true);
            muxerStarted = muxState[1] == 1L;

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

    private static long[] drainEncoderWithFixedPts(
            MediaCodec encoder,
            MediaMuxer muxer,
            MediaCodec.BufferInfo info,
            int trackIdx,
            boolean started,
            long sampleIdx,
            boolean endOfStream) {
        int spinCount = 0;
        long frameDurationUs = 1_000_000L / FPS;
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
                        info.presentationTimeUs = sampleIdx * frameDurationUs;
                        sampleIdx++;
                        muxer.writeSampleData(trackIdx, encodedData, info);
                    }
                }
                encoder.releaseOutputBuffer(outIdx, false);
                if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                    break;
                }
            }
        }
        return new long[] {trackIdx, started ? 1L : 0L, sampleIdx};
    }

    public static void drawFullBroadcastFrame(
            Canvas c,
            int w,
            int h,
            Bitmap cameraFrame,
            GameState g,
            int frameIdx,
            int totalFrames) {
        drawFullBroadcastFrameWithTelestrator(
                c, w, h, cameraFrame, g, frameIdx, totalFrames, null, false, true);
    }

    public static void drawFullBroadcastFrameWithTelestrator(
            Canvas c,
            int w,
            int h,
            Bitmap cameraFrame,
            GameState g,
            int frameIdx,
            int totalFrames,
            List<TelestratorStroke> telestratorStrokes,
            boolean slowMoActive,
            boolean showRecDot) {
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

        drawTelestratorLayer(c, w, h, telestratorStrokes);
        drawBurnedScorebugOverlay(c, w, h, g, showRecDot, slowMoActive,
                telestratorStrokes != null && !telestratorStrokes.isEmpty());
    }

    public static void drawTelestratorLayer(
            Canvas c, int w, int h, List<TelestratorStroke> strokeList) {
        if (c == null || strokeList == null || strokeList.isEmpty()) return;

        Paint glowP = new Paint(Paint.ANTI_ALIAS_FLAG);
        glowP.setStyle(Paint.Style.STROKE);
        glowP.setStrokeCap(Paint.Cap.ROUND);
        glowP.setStrokeJoin(Paint.Join.ROUND);

        Paint lineP = new Paint(Paint.ANTI_ALIAS_FLAG);
        lineP.setStyle(Paint.Style.STROKE);
        lineP.setStrokeCap(Paint.Cap.ROUND);
        lineP.setStrokeJoin(Paint.Join.ROUND);

        float strokePx = Math.max(5f, w * 0.0125f);
        glowP.setStrokeWidth(strokePx * 2.15f);
        lineP.setStrokeWidth(strokePx);

        for (TelestratorStroke st : strokeList) {
            if (st == null || st.points.size() < 2) continue;
            int col = 0xFF000000 | (st.color & 0x00FFFFFF);
            glowP.setColor(0x58000000);
            lineP.setColor(col);

            if (st.tool == TOOL_CIRCLE) {
                float[] p0 = st.points.get(0);
                float[] p1 = st.points.get(st.points.size() - 1);
                float x0 = p0[0] * w;
                float y0 = p0[1] * h;
                float x1 = p1[0] * w;
                float y1 = p1[1] * h;
                RectF oval = new RectF(
                        Math.min(x0, x1), Math.min(y0, y1),
                        Math.max(x0, x1), Math.max(y0, y1));
                if (oval.width() < 18f) oval.inset(-14f, 0f);
                if (oval.height() < 18f) oval.inset(0f, -14f);

                Paint fillSpot = new Paint(Paint.ANTI_ALIAS_FLAG);
                fillSpot.setStyle(Paint.Style.FILL);
                fillSpot.setColor((0x24 << 24) | (col & 0x00FFFFFF));
                c.drawOval(oval, fillSpot);
                c.drawOval(oval, glowP);
                c.drawOval(oval, lineP);
            } else {
                Path path = new Path();
                float[] first = st.points.get(0);
                path.moveTo(first[0] * w, first[1] * h);
                for (int i = 1; i < st.points.size(); i++) {
                    float[] pt = st.points.get(i);
                    path.lineTo(pt[0] * w, pt[1] * h);
                }
                c.drawPath(path, glowP);
                c.drawPath(path, lineP);

                if (st.tool == TOOL_ARROW) {
                    float[] end = st.points.get(st.points.size() - 1);
                    int refIdx = Math.max(0, st.points.size() - 4);
                    float[] prev = st.points.get(refIdx);
                    float ex = end[0] * w;
                    float ey = end[1] * h;
                    float dx = ex - (prev[0] * w);
                    float dy = ey - (prev[1] * h);
                    double len = Math.hypot(dx, dy);
                    if (len > 4.0) {
                        double ang = Math.atan2(dy, dx);
                        float headLen = strokePx * 3.4f;
                        double wing = Math.toRadians(29.0);
                        Path head = new Path();
                        head.moveTo(
                                (float) (ex - headLen * Math.cos(ang - wing)),
                                (float) (ey - headLen * Math.sin(ang - wing)));
                        head.lineTo(ex, ey);
                        head.lineTo(
                                (float) (ex - headLen * Math.cos(ang + wing)),
                                (float) (ey - headLen * Math.sin(ang + wing)));
                        c.drawPath(head, glowP);
                        c.drawPath(head, lineP);
                    }
                }
            }
        }
    }

    public static void drawBurnedScorebugOverlay(
            Canvas c, int w, int h, GameState g, boolean showRecDot) {
        drawBurnedScorebugOverlay(c, w, h, g, showRecDot, false, false);
    }

    public static void drawBurnedScorebugOverlay(
            Canvas c,
            int w,
            int h,
            GameState g,
            boolean showRecDot,
            boolean slowMoActive,
            boolean telestratorActive) {
        if (g == null) return;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        // Top-left LIVE BROADCAST pill
        float pad = w * 0.04f;
        p.setColor(0xCC0A1219);
        c.drawRoundRect(new RectF(pad, pad, pad + 264f, pad + 44f), 22f, 22f, p);
        p.setColor(showRecDot ? 0xFFFF4D5E : 0xFF4ADE80);
        c.drawCircle(pad + 22f, pad + 22f, 7f, p);
        p.setColor(Color.WHITE);
        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        p.setTextSize(18f);
        c.drawText("SIDELINE FAMILY HD", pad + 38f, pad + 28f, p);

        // Top-right Slow-Mo / Telestrator Film-Room Badge
        if (slowMoActive || telestratorActive) {
            String tag = slowMoActive && telestratorActive
                    ? "0.5× SLOW-MO • TELESTRATOR"
                    : (slowMoActive ? "0.5× SLOW-MO REPLAY" : "COACH TELESTRATOR");
            p.setTextSize(16.5f);
            float tw = p.measureText(tag) + 32f;
            RectF badgeRect = new RectF(w - pad - tw, pad, w - pad, pad + 44f);
            p.setColor(0xE6141E28);
            c.drawRoundRect(badgeRect, 22f, 22f, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2f);
            p.setColor(0xFFFCC934);
            c.drawRoundRect(badgeRect, 22f, 22f, p);
            p.setStyle(Paint.Style.FILL);
            p.setTextAlign(Paint.Align.CENTER);
            c.drawText(tag, badgeRect.centerX(), pad + 28f, p);
            p.setTextAlign(Paint.Align.LEFT);
        }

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
        String awayLabel = (("away".equals(g.possession) ? "● " : "") + g.awayName)
                .toUpperCase(Locale.US);
        if (awayLabel.length() > 13) awayLabel = awayLabel.substring(0, 13);
        c.drawText(awayLabel, awayRect.left + 14f, awayRect.centerY() + 8f, p);

        String homeLabel = (("home".equals(g.possession) ? "● " : "") + g.homeName)
                .toUpperCase(Locale.US);
        if (homeLabel.length() > 13) homeLabel = homeLabel.substring(0, 13);
        c.drawText(homeLabel, homeRect.left + 14f, homeRect.centerY() + 8f, p);

        p.setTextAlign(Paint.Align.RIGHT);
        p.setTextSize(38f);
        p.setFontFeatureSettings("tnum");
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
        public boolean onTouchEvent(MotionEvent event) {
            if (activeTool == TOOL_OFF || getWidth() <= 0 || getHeight() <= 0) {
                return super.onTouchEvent(event);
            }
            float nx = Math.max(0.01f, Math.min(0.99f, event.getX() / getWidth()));
            float ny = Math.max(0.01f, Math.min(0.99f, event.getY() / getHeight()));
            int action = event.getActionMasked();

            if (action == MotionEvent.ACTION_DOWN) {
                ViewParent parent = getParent();
                if (parent != null) parent.requestDisallowInterceptTouchEvent(true);
                TelestratorStroke st = new TelestratorStroke(activeTool, activeColor);
                st.points.add(new float[] {nx, ny});
                inProgressStroke = st;
                invalidate();
                return true;
            } else if (action == MotionEvent.ACTION_MOVE) {
                TelestratorStroke st = inProgressStroke;
                if (st != null) {
                    if (st.tool == TOOL_CIRCLE) {
                        if (st.points.size() == 1) {
                            st.points.add(new float[] {nx, ny});
                        } else {
                            st.points.set(1, new float[] {nx, ny});
                        }
                    } else {
                        float[] last = st.points.get(st.points.size() - 1);
                        if (Math.hypot(nx - last[0], ny - last[1]) >= 0.012) {
                            st.points.add(new float[] {nx, ny});
                        }
                    }
                    invalidate();
                }
                return true;
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                TelestratorStroke st = inProgressStroke;
                inProgressStroke = null;
                if (st != null && st.points.size() >= 2) {
                    strokes.add(st);
                }
                invalidate();
                return true;
            }
            return super.onTouchEvent(event);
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
                p.setTextSize(24f);
                p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
                canvas.drawText(
                        hasCameraPermission()
                                ? "Initializing Pixel Camera Viewfinder..."
                                : "Turf Replay + Telestrator Ready (Draw Routes on Screen!)",
                        w * 0.5f,
                        h * 0.34f,
                        p);
            }

            List<TelestratorStroke> allStrokes = snapshotAllStrokes();
            drawTelestratorLayer(canvas, w, h, allStrokes);

            canvas.save();
            float scale = (float) w / VIDEO_W;
            canvas.scale(scale, scale);
            drawBurnedScorebugOverlay(
                    canvas,
                    VIDEO_W,
                    (int) (h / Math.max(0.2f, scale)),
                    g,
                    recording,
                    slowMotionHalfSpeed,
                    !allStrokes.isEmpty());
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
