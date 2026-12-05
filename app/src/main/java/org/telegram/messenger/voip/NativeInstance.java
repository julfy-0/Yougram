package org.telegram.messenger.voip;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import org.webrtc.ContextUtils;
import org.webrtc.VideoSink;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public class NativeInstance {
    static {
        System.loadLibrary("yougram_voip");
    }

    private long nativePtr; // читается из C++ по имени

    /**
     * Читается из C++ по имени в stopNative (сохранение persistent state). Раньше поля не было:
     * JNI получал NoSuchFieldError на нативном потоке, и приложение падало при завершении звонка.
     */
    private String persistentStateFilePath;

    private Instance.OnStateUpdatedListener onStateUpdatedListener;
    private Instance.OnSignalBarsUpdatedListener onSignalBarsUpdatedListener;
    private Instance.OnSignalingDataListener onSignalDataListener;
    private Instance.OnRemoteMediaStateUpdatedListener onRemoteMediaStateUpdatedListener;

    // ---- групповые звонки (голосовые чаты) ----
    public interface PayloadCallback { void run(int ssrc, String json); }
    public interface AudioLevelsCallback { void run(int[] uids, float[] levels, boolean[] voice); }
    public interface VideoSourcesCallback { void run(long taskPtr, int[] ssrcs); }
    public interface RequestBroadcastPartCallback { void run(long timestamp, long duration, int videoChannel, int quality); }
    public interface RequestCurrentTimeCallback { void run(long taskPtr); }

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private PayloadCallback payloadCallback;
    private volatile AudioLevelsCallback audioLevelsCallback;
    private VideoSourcesCallback unknownParticipantsCallback;
    private RequestBroadcastPartCallback requestBroadcastPartCallback;
    private RequestBroadcastPartCallback cancelRequestBroadcastPartCallback;
    private RequestCurrentTimeCallback requestCurrentTimeCallback;
    private boolean isGroup;

    private volatile Instance.FinalState finalState;
    private volatile CountDownLatch stopBarrier;
    private boolean stopRequested;

    /**
     * [remoteSink] обязателен и не должен быть null: нативный код оборачивает его при создании
     * и вызывает на каждом кадре собеседника (для аудиозвонка кадров просто не будет).
     */
    public static NativeInstance make(String version, Instance.Config config, String persistentStatePath,
                                      Instance.Endpoint[] endpoints, Instance.Proxy proxy, int networkType,
                                      Instance.EncryptionKey key, VideoSink remoteSink, float aspectRatio) {
        NativeInstance instance = new NativeInstance();
        instance.persistentStateFilePath = persistentStatePath;
        instance.nativePtr = makeNativeInstance(version, instance, config, persistentStatePath, endpoints,
                proxy, networkType, key, remoteSink, 0L, aspectRatio);
        if (instance.nativePtr == 0L) {
            throw new IllegalStateException("tgcalls: не удалось создать экземпляр");
        }
        return instance;
    }

    /**
     * Экземпляр голосового чата. Обратные вызовы приходят в главный поток. Без видео, демонстрации экрана
     * и конференций (videoCapturer = 0). Порт NativeInstance.makeGroup из Telegram-Android.
     */
    public static NativeInstance makeGroup(Context context, String logPath, boolean noiseSuppression,
                                           PayloadCallback payloadCallback,
                                           AudioLevelsCallback audioLevelsCallback,
                                           VideoSourcesCallback unknownParticipantsCallback,
                                           RequestBroadcastPartCallback requestBroadcastPartCallback,
                                           RequestBroadcastPartCallback cancelRequestBroadcastPartCallback,
                                           RequestCurrentTimeCallback requestCurrentTimeCallback) {
        ContextUtils.initialize(context.getApplicationContext());
        NativeInstance instance = new NativeInstance();
        instance.payloadCallback = payloadCallback;
        instance.audioLevelsCallback = audioLevelsCallback;
        instance.unknownParticipantsCallback = unknownParticipantsCallback;
        instance.requestBroadcastPartCallback = requestBroadcastPartCallback;
        instance.cancelRequestBroadcastPartCallback = cancelRequestBroadcastPartCallback;
        instance.requestCurrentTimeCallback = requestCurrentTimeCallback;
        instance.isGroup = true;
        instance.nativePtr = makeGroupNativeInstance(instance, logPath, false, 0L, false, noiseSuppression, false);
        if (instance.nativePtr == 0L) {
            throw new IllegalStateException("tgcalls: не удалось создать групповой экземпляр");
        }
        return instance;
    }

    /**
     * Второй групповой экземпляр для демонстрации экрана (screencast = true). [videoCapturer] — указатель из
     * [createVideoCapturer] с типом [CAPTURE_SCREEN]. Аудио и запросы частей эфира не используются.
     */
    public static NativeInstance makeGroupScreen(Context context, String logPath, long videoCapturer,
                                                 PayloadCallback payloadCallback) {
        ContextUtils.initialize(context.getApplicationContext());
        NativeInstance instance = new NativeInstance();
        instance.payloadCallback = payloadCallback;
        instance.isGroup = true;
        instance.nativePtr = makeGroupNativeInstance(instance, logPath, false, videoCapturer, true, false, false);
        if (instance.nativePtr == 0L) {
            throw new IllegalStateException("tgcalls: не удалось создать экземпляр демонстрации экрана");
        }
        return instance;
    }

    /** Тип захвата для [createVideoCapturer]: 0 — основная камера, 1 — фронтальная, 2 — экран. */
    public static final int CAPTURE_SCREEN = 2;

    /** Создаёт нативный источник кадров (камера или экран) и подключает к нему превью [localSink]. 0 — не удалось. */
    public static native long createVideoCapturer(VideoSink localSink, int type);
    /** Освобождает источник из [createVideoCapturer]; вызывать после остановки экземпляра, который его использовал. */
    public static native void destroyVideoCapturer(long videoCapturer);

    public boolean isGroup() { return isGroup; }

    public void setOnStateUpdatedListener(Instance.OnStateUpdatedListener l) { onStateUpdatedListener = l; }
    public void setOnSignalBarsUpdatedListener(Instance.OnSignalBarsUpdatedListener l) { onSignalBarsUpdatedListener = l; }
    public void setOnSignalDataListener(Instance.OnSignalingDataListener l) { onSignalDataListener = l; }
    public void setOnRemoteMediaStateUpdatedListener(Instance.OnRemoteMediaStateUpdatedListener l) { onRemoteMediaStateUpdatedListener = l; }

    // ---- вызываются из C++ по именам ----
    private void onStateUpdated(int state) {
        Instance.OnStateUpdatedListener l = onStateUpdatedListener;
        if (l != null) l.onStateUpdated(state);
    }

    private void onSignalBarsUpdated(int bars) {
        Instance.OnSignalBarsUpdatedListener l = onSignalBarsUpdatedListener;
        if (l != null) l.onSignalBarsUpdated(bars);
    }

    private void onSignalingData(byte[] data) {
        Instance.OnSignalingDataListener l = onSignalDataListener;
        if (l != null) l.onSignalingData(data);
    }

    private void onRemoteMediaStateUpdated(int audioState, int videoState) {
        Instance.OnRemoteMediaStateUpdatedListener l = onRemoteMediaStateUpdatedListener;
        if (l != null) l.onMediaStateUpdated(audioState, videoState);
    }

    private void onAudioLevelsUpdated(int[] uids, float[] levels, boolean[] voice) {
        AudioLevelsCallback cb = audioLevelsCallback;
        if (cb == null || uids == null || uids.length == 0) return;
        mainHandler.post(() -> cb.run(uids, levels, voice));
    }

    // ---- групповые обратные вызовы, вызываются из C++ по именам ----
    private void onNetworkStateUpdated(boolean connected, boolean inTransition) {
        mainHandler.post(() -> {
            Instance.OnStateUpdatedListener l = onStateUpdatedListener;
            if (l != null) l.onStateUpdated(connected ? 1 : 0);
        });
    }

    private void onParticipantDescriptionsRequired(long taskPtr, int[] ssrcs) {
        VideoSourcesCallback cb = unknownParticipantsCallback;
        if (cb != null) mainHandler.post(() -> cb.run(taskPtr, ssrcs));
    }

    private void onEmitJoinPayload(String json, int ssrc) {
        PayloadCallback cb = payloadCallback;
        if (cb != null) mainHandler.post(() -> cb.run(ssrc, json));
    }

    private void onRequestBroadcastPart(long timestamp, long duration, int videoChannel, int quality) {
        RequestBroadcastPartCallback cb = requestBroadcastPartCallback;
        if (cb != null) cb.run(timestamp, duration, videoChannel, quality);
    }

    private void onCancelRequestBroadcastPart(long timestamp, int videoChannel, int quality) {
        RequestBroadcastPartCallback cb = cancelRequestBroadcastPartCallback;
        if (cb != null) cb.run(timestamp, 0, 0, 0);
    }

    private void onCancelRequestMediaChannelDescription(long taskPtr) { }

    private void requestCurrentTime(long taskPtr) {
        RequestCurrentTimeCallback cb = requestCurrentTimeCallback;
        if (cb != null) cb.run(taskPtr);
    }

    private void onStop(Instance.FinalState state) {
        finalState = state;
        CountDownLatch b = stopBarrier;
        if (b != null) b.countDown();
    }
    // -------------------------------------

    /**
     * Блокирующий вызов: только не с главного потока. Повторный вызов ничего не делает:
     * после остановки C++ освобождает holder, и любой следующий нативный вызов был бы use-after-free.
     */
    public Instance.FinalState stop() {
        CountDownLatch barrier = new CountDownLatch(1);
        synchronized (this) {
            if (stopRequested) return finalState;
            stopRequested = true;
            stopBarrier = barrier;
        }
        stopNative();
        try {
            barrier.await(5, TimeUnit.SECONDS);
        } catch (InterruptedException ignored) {
        }
        return finalState;
    }

    /** Блокирующий вызов, не с главного потока. Повторный вызов ничего не делает (после остановки holder освобождён). */
    public void stopGroup() {
        synchronized (this) {
            if (stopRequested) return;
            stopRequested = true;
        }
        stopGroupNative();
    }

    private static native long makeGroupNativeInstance(NativeInstance instance, String persistentStateFilePath,
                                                       boolean highQuality, long videoCapturer, boolean screencast,
                                                       boolean noiseSupression, boolean conference);

    private static native long makeNativeInstance(String version, NativeInstance instance, Instance.Config config,
                                                  String persistentStateFilePath, Instance.Endpoint[] endpoints,
                                                  Instance.Proxy proxy, int networkType,
                                                  Instance.EncryptionKey encryptionKey, Object remoteSink,
                                                  long videoCapturer, float aspectRatio);

    public static native String[] getAllVersions();
    public native void setNetworkType(int networkType);
    public native void setMuteMicrophone(boolean mute);
    public native void setBufferSize(int size);
    public native void setEchoCancellationStrength(int strength);
    public native void setAudioOutputGainControlEnabled(boolean enabled);
    public native void onSignalingDataReceive(byte[] data);
    public native String getLastError();
    public native String getDebugInfo();
    public native Instance.TrafficStats getTrafficStats();
    public native byte[] getPersistentState();
    private native void stopNative();

    // ---- видео ----
    /** Создаёт камеру внутри tgcalls и подключает её к звонку. [type]: 1 — фронтальная, 0 — основная. */
    public native void setupOutgoingVideo(VideoSink localSink, int type);
    /** См. Instance.VIDEO_STATE_*. */
    public native void setVideoState(int state);
    public native void switchCamera(boolean front);
    public native boolean hasVideoCapturer();

    // ---- голосовой чат ----
    public native void setJoinResponsePayload(String payload);
    public native void resetGroupInstance(boolean set, boolean disconnect);
    public native void onMediaDescriptionAvailable(long taskPtr, VoIPService.RequestedParticipant[] participants);
    public native void setVolume(int ssrc, double volume);
    public native void setNoiseSuppressionEnabled(boolean value);
    private native void stopGroupNative();

    // ---- просмотр эфира (broadcast / RTMP), только звук ----
    /** Переводит движок в режим приёма частей трансляции вместо входа через WebRTC. */
    public native void prepareForStream(boolean isRtmpStream);
    /**
     * Ответ на запрос части: [buffer] — direct ByteBuffer; null и size = 0 — часть ещё не готова, null и size != 0 —
     * нужна повторная синхронизация. [responseTs] — серверное время ответа в миллисекундах.
     */
    public native void onStreamPartAvailable(long ts, java.nio.ByteBuffer buffer, int size, long responseTs, int videoChannel, int quality);
    /** Ответ на requestCurrentTime: серверное время трансляции в миллисекундах. */
    public native void onRequestTimeComplete(long taskPtr, long currentTime);

    // ---- видео участников и эфира (приём) ----
    public static final int VIDEO_QUALITY_THUMBNAIL = 0;
    public static final int VIDEO_QUALITY_MEDIUM = 1;
    public static final int VIDEO_QUALITY_FULL = 2;

    /** Группа SSRC видеопотока; нативный код читает поля semantics (String) и ssrcs (int[]) по имени. */
    public static final class SsrcGroup {
        public String semantics;
        public int[] ssrcs;

        public SsrcGroup(String semantics, int[] ssrcs) {
            this.semantics = semantics;
            this.ssrcs = ssrcs;
        }
    }

    /**
     * Подписывает [remoteSink] на видео участника с идентификатором [endpointId]. Возвращает нативный
     * указатель приёмника (0 — не удалось), он нужен для [removeIncomingVideoOutput]. Для эфира RTMP
     * endpointId = "unified", ssrcGroups пустой.
     */
    public native long addIncomingVideoOutput(int quality, String endpointId, SsrcGroup[] ssrcGroups, VideoSink remoteSink, long userId);
    /** Отписывает приёмник; 0 — отписать все (не использовать для одного). */
    public native void removeIncomingVideoOutput(long nativeRemoteSink);
    public native void setVideoEndpointQuality(String endpointId, int quality);
}
