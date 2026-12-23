package org.telegram.messenger.voip;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.media.projection.MediaProjection;
import android.os.Handler;
import android.os.HandlerThread;
import android.util.Log;

import org.telegram.messenger.ApplicationLoader;
import org.webrtc.CameraVideoCapturer;
import org.webrtc.Camera2Enumerator;
import org.webrtc.CapturerObserver;
import org.webrtc.ContextUtils;
import org.webrtc.EglBase;
import org.webrtc.ScreenCapturerAndroid;
import android.content.Intent;
import android.util.DisplayMetrics;
import org.webrtc.SurfaceTextureHelper;
import org.webrtc.VideoCapturer;
import org.webrtc.VideoFrame;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Камера для tgcalls. Нативный код сам создаёт экземпляр (AndroidContext) и зовёт init/onStateChanged/onDestroy
 * по именам, а кадры отдаёт нативному источнику через CapturerObserver.
 * Раньше здесь была заглушка, поэтому исходящее видео никуда не уходило.
 */
public class VideoCapturerDevice {
    private static final String TAG = "VideoCapturerDevice";
    private static final int CAPTURE_WIDTH = 1280;
    private static final int CAPTURE_HEIGHT = 720;
    private static final int CAPTURE_FPS = 30;
    private static final int MAX_RETRIES = 5;
    private static final int STATE_ACTIVE = 2;

    private static EglBase eglBase;
    private static final List<VideoCapturerDevice> LIVE = new CopyOnWriteArrayList<>();

    private final boolean screencast;
    private final Object lock = new Object();

    private HandlerThread thread;
    private Handler handler;
    private boolean destroyed;
    private long nativePtr;
    private CapturerObserver session;
    private boolean retryPending;

    // JNI передаёт адрес C++ объекта только на время init. Отложенная подготовка
    // камеры и повторные попытки работают исключительно с Java-наблюдателем.
    private final class SessionObserver implements CapturerObserver {
        private final CapturerObserver target;
        SessionObserver(CapturerObserver target) { this.target = target; }
        @Override public void onCapturerStarted(boolean ok) {
            synchronized (lock) { if (session == this) target.onCapturerStarted(ok); }
        }
        @Override public void onCapturerStopped() {
            synchronized (lock) { if (session == this) target.onCapturerStopped(); }
        }
        @Override public void onFrameCaptured(VideoFrame frame) {
            synchronized (lock) { if (session == this && wantActive) target.onFrameCaptured(frame); }
        }
    }
    private boolean wantActive;

    // Только с потока handler.
    private VideoCapturer videoCapturer;
    private SurfaceTextureHelper surfaceTextureHelper;
    private boolean capturing;
    private int retries;

    public VideoCapturerDevice(boolean screencast) {
        this.screencast = screencast;
        LIVE.add(this);
    }

    public static MediaProjection getMediaProjection() { return null; }

    /** Результат запроса разрешения на захват экрана и обратный вызов, если система или пользователь остановили захват. */
    private static volatile Intent screenData;
    private static volatile Runnable screenStopListener;

    public static void setScreenSession(Intent data, Runnable onStopped) {
        screenData = data;
        screenStopListener = onStopped;
    }

    public static void clearScreenSession() {
        screenData = null;
        screenStopListener = null;
    }

    /** Останавливает захват экрана (блокирует поток, не вызывать с главного). */
    public static void releaseScreenCapturers() {
        for (VideoCapturerDevice d : LIVE) if (d.screencast) d.releaseCameraBlocking();
    }

    public static synchronized EglBase.Context getSharedEGLContext() {
        if (eglBase == null) {
            eglBase = EglBase.create(null, EglBase.CONFIG_PLAIN);
        }
        return eglBase.getEglBaseContext();
    }

    /** Останавливает и освобождает все камеры. Блокирует вызывающий поток, не вызывать с главного. */
    public static void releaseAllCameras() {
        for (VideoCapturerDevice d : LIVE) if (!d.screencast) d.releaseCameraBlocking();
    }

    // ---- вызываются из C++ по именам ----

    private void init(long ptr, String name) {
        synchronized (lock) {
            if (destroyed || ptr == 0) return;
            CapturerObserver target = nativeGetJavaVideoCapturerObserver(ptr);
            if (target == null) return;
            CapturerObserver observer = new SessionObserver(target);
            nativePtr = ptr;
            session = observer;
            retries = 0;
            retryPending = false;
            Handler h = ensureThread();
            if (screencast) h.post(() -> setupScreen(observer));
            else h.post(() -> setup(observer, name));
        }
    }

    private void onStateChanged(long ptr, int state) {
        Handler h;
        synchronized (lock) {
            if (destroyed || session == null || nativePtr != ptr) return;
            wantActive = state == STATE_ACTIVE;
            h = handler;
        }
        if (h != null) h.post(this::applyState);
    }

    private void onAspectRatioRequested(float aspectRatio) { }

    public void onDestroy() {
        Handler h;
        HandlerThread t;
        synchronized (lock) {
            destroyed = true;
            nativePtr = 0;
            session = null;
            wantActive = false;
            h = handler;
            t = thread;
            handler = null;
            thread = null;
        }
        LIVE.remove(this);
        if (h != null) {
            h.post(() -> {
                disposeCapturer();
                if (t != null) t.quitSafely();
            });
        }
    }

    private static native CapturerObserver nativeGetJavaVideoCapturerObserver(long ptr);

    // ---- внутреннее ----

    private Handler ensureThread() {
        if (handler == null) {
            thread = new HandlerThread("VideoCapturerDevice");
            thread.start();
            handler = new Handler(thread.getLooper());
        }
        return handler;
    }

    private static Context appContext() {
        Context c = null;
        try { c = ContextUtils.getApplicationContext(); } catch (Throwable ignored) { }
        return c != null ? c : ApplicationLoader.applicationContext;
    }

    private void setup(CapturerObserver observer, String name) {
        synchronized (lock) {
            if (session != observer) return;
            retryPending = false;
        }
        disposeCapturer();
        Context ctx = appContext();
        if (ctx == null) {
            Log.w(TAG, "нет контекста приложения");
            return;
        }
        if (ctx.checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            Log.w(TAG, "нет разрешения CAMERA");
            return;
        }
        try {
            Camera2Enumerator enumerator = new Camera2Enumerator(ctx);
            String[] names = enumerator.getDeviceNames();
            final boolean front = name == null || "front".equals(name);
            String selected = null;
            for (String n : names) {
                if (enumerator.isFrontFacing(n) == front) { selected = n; break; }
            }
            if (selected == null && names.length > 0) selected = names[0];
            if (selected == null) {
                Log.w(TAG, "камер нет");
                return;
            }
            VideoCapturer capturer = enumerator.createCapturer(selected, new CameraVideoCapturer.CameraEventsHandler() {
                @Override public void onCameraError(String d) { Log.w(TAG, "camera error: " + d); retryLater(observer, name); }
                @Override public void onCameraDisconnected() { Log.w(TAG, "camera disconnected"); retryLater(observer, name); }
                @Override public void onCameraFreezed(String d) { Log.w(TAG, "camera froze: " + d); retryLater(observer, name); }
                @Override public void onCameraOpening(String d) { }
                @Override public void onFirstFrameAvailable() { synchronized (lock) { if (session == observer) retries = 0; } }
                @Override public void onCameraClosed() { }
            });
            if (capturer == null) return;

            videoCapturer = capturer;
            surfaceTextureHelper = SurfaceTextureHelper.create("VideoCapturerThread", getSharedEGLContext());
            if (surfaceTextureHelper == null) throw new IllegalStateException("EGL unavailable");
            boolean current;
            synchronized (lock) { current = session == observer; }
            if (!current) {
                disposeCapturer();
                return;
            }
            capturer.initialize(surfaceTextureHelper, ctx, observer);
            applyState();
        } catch (Throwable e) {
            Log.e(TAG, "setup failed", e);
            disposeCapturer();
        }
    }

    /** Захват экрана: нужен результат системного запроса ([setScreenSession]) и служба типа mediaProjection. */
    private void setupScreen(CapturerObserver observer) {
        synchronized (lock) {
            if (session != observer) return;
        }
        disposeCapturer();
        Context ctx = appContext();
        Intent data = screenData;
        if (ctx == null || data == null) {
            Log.w(TAG, "нет данных разрешения на захват экрана");
            return;
        }
        try {
            VideoCapturer capturer = new ScreenCapturerAndroid(data, new MediaProjection.Callback() {
                @Override public void onStop() {
                    Runnable r = screenStopListener;
                    if (r != null) r.run();
                }
            });
            videoCapturer = capturer;
            surfaceTextureHelper = SurfaceTextureHelper.create("ScreenCapturerThread", getSharedEGLContext());
            if (surfaceTextureHelper == null) throw new IllegalStateException("EGL unavailable");
            boolean current;
            synchronized (lock) { current = session == observer; }
            if (!current) {
                disposeCapturer();
                return;
            }
            capturer.initialize(surfaceTextureHelper, ctx, observer);
            applyState();
        } catch (Throwable e) {
            Log.e(TAG, "setupScreen failed", e);
            disposeCapturer();
            Runnable r = screenStopListener;
            if (r != null) r.run();
        }
    }

    /** Размер кадра: экран с большей стороной не более 1280, стороны чётные. */
    private int[] screenSize() {
        Context ctx = appContext();
        if (ctx == null) return new int[]{CAPTURE_WIDTH, CAPTURE_HEIGHT};
        DisplayMetrics dm = ctx.getResources().getDisplayMetrics();
        float k = 1280f / Math.max(dm.widthPixels, dm.heightPixels);
        if (k > 1f) k = 1f;
        int w = Math.max(2, Math.round(dm.widthPixels * k) & ~1);
        int h = Math.max(2, Math.round(dm.heightPixels * k) & ~1);
        return new int[]{w, h};
    }

    private void applyState() {
        VideoCapturer c = videoCapturer;
        if (c == null) return;
        boolean want;
        synchronized (lock) { want = wantActive && !destroyed; }
        try {
            if (want && !capturing) {
                if (screencast) {
                    int[] sz = screenSize();
                    c.startCapture(sz[0], sz[1], CAPTURE_FPS);
                } else {
                    c.startCapture(CAPTURE_WIDTH, CAPTURE_HEIGHT, CAPTURE_FPS);
                }
                capturing = true;
            } else if (!want && capturing) {
                c.stopCapture();
                capturing = false;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Throwable e) {
            Log.e(TAG, "applyState failed", e);
        }
    }

    private void retryLater(CapturerObserver observer, String name) {
        Handler h;
        int attempt;
        synchronized (lock) {
            if (session != observer || retryPending || !wantActive) return;
            h = handler;
            attempt = retries;
            if (attempt >= MAX_RETRIES) return;
            retryPending = true;
            retries = attempt + 1;
        }
        if (h != null) h.postDelayed(() -> setup(observer, name), 800L * (attempt + 1));
    }

    /** Только с потока handler. */
    private void disposeCapturer() {
        VideoCapturer c = videoCapturer;
        SurfaceTextureHelper h = surfaceTextureHelper;
        videoCapturer = null;
        surfaceTextureHelper = null;
        if (c != null) {
            try { if (capturing) c.stopCapture(); } catch (Throwable ignored) { }
            try { c.dispose(); } catch (Throwable ignored) { }
        }
        capturing = false;
        if (h != null) {
            try { h.dispose(); } catch (Throwable ignored) { }
        }
    }

    /**
     * Камера обязана остановиться до уничтожения нативного источника кадров, иначе поздний кадр
     * попадёт в освобождённую память. Поэтому ждём завершения на потоке камеры.
     */
    private void releaseCameraBlocking() {
        Handler h;
        synchronized (lock) {
            wantActive = false;
            nativePtr = 0;
            session = null;
            h = handler;
        }
        if (h == null) return;
        CountDownLatch done = new CountDownLatch(1);
        boolean posted = h.post(() -> {
            try { disposeCapturer(); } finally { done.countDown(); }
        });
        if (!posted) return;
        try {
            done.await(2, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
