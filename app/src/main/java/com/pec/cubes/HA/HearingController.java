package com.pec.cubes.HA;

import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Queue;
import java.util.Set;

public class HearingController {

    // === Singleton ===
    private static volatile HearingController instance;
    public static HearingController get() {
        if (instance == null) {
            synchronized (HearingController.class) {
                if (instance == null) instance = new HearingController();
            }
        }
        return instance;
    }

    private HearingController() {
        // init BLE, subscribe to WirelessControl notifications for left/right volume if موجود
        // on notification -> update cache + notify listeners
        startQueueThread();
    }

    // === Cache (آخرین مقادیر خوانده شده) ===
    private int cachedLeft = -1;   // -1 یعنی نامعتبر/خاموش/نمی‌دانیم
    private int cachedRight = -1;
    private long lastSyncMs = 0;

    // شنونده‌ها برای خبر دادن به UI
    public interface Listener {
        void onVolumes(int left, int right);   // می‌تواند -1 باشد
        void onSyncState(boolean syncing);
        void onError(String msg);
    }
    private final Set<Listener> listeners = new HashSet<>();
    public void addListener(Listener l) { listeners.add(l); if (l!=null) l.onVolumes(cachedLeft, cachedRight); }
    public void removeListener(Listener l) { listeners.remove(l); }

    private void notifyVolumes() {
        for (Listener l: listeners) l.onVolumes(cachedLeft, cachedRight);
    }
    private void notifySync(boolean s) {
        for (Listener l: listeners) l.onSyncState(s);
    }

    // === صف BLE تک‌ریسمانی ===
    private HandlerThread bleThread;
    private Handler bleHandler;
    private final Queue<Runnable> queue = new ArrayDeque<>();
    private boolean busy = false;

    private void startQueueThread() {
        bleThread = new HandlerThread("ble-queue");
        bleThread.start();
        bleHandler = new Handler(bleThread.getLooper());
    }

    private synchronized void enqueue(Runnable r) {
        queue.add(r);
        drain();
    }
    private synchronized void drain() {
        if (busy) return;
        Runnable r = queue.poll();
        if (r != null) {
            busy = true;
            bleHandler.post(r);
        }
    }
    private synchronized void done() {
        busy = false;
        drain();
    }

    // === Read های ترکیبی (چپ/راست پشت‌سرهم) ===
    public void refreshBoth() {
        notifySync(true);
        enqueue(() -> {
            int l = readLeftInternal();   // از WirelessControl بخوان
            int r = readRightInternal();

            cachedLeft = l;
            cachedRight = r;
            lastSyncMs = System.currentTimeMillis();

            runOnUi(() -> {
                notifyVolumes();
                notifySync(false);
            });
            done();
        });
    }

    // شمای داخلی خواندن — جایگزین کن با API واقعی‌ات
    private int readLeftInternal() {
        // int v = wirelessControl.getVolumeLeft(); // شما دارید
        // return v; // اگر نتوانست بخواند مقدار منفی می‌دهد
        return cachedLeft; // placeholder: این را با کد واقعی‌ات عوض کن
    }
    private int readRightInternal() {
        return cachedRight; // placeholder
    }

    // === Debounce روی setVolume ها ===
    private final Handler uiHandler = new Handler(Looper.getMainLooper());
    private Integer pendingLeft = null, pendingRight = null;
    private final Runnable sendLeft = () -> {
        final Integer v = pendingLeft; pendingLeft = null;
        if (v == null) return;
        enqueue(() -> {
            boolean ok = writeLeftInternal(v);
            if (ok) cachedLeft = v;
            runOnUi(this::notifyVolumes);
            done();
        });
    };
    private final Runnable sendRight = () -> {
        final Integer v = pendingRight; pendingRight = null;
        if (v == null) return;
        enqueue(() -> {
            boolean ok = writeRightInternal(v);
            if (ok) cachedRight = v;
            runOnUi(this::notifyVolumes);
            done();
        });
    };

    public void setLeftDebounced(int v) {
        cachedLeft = v;            // Optimistic UI
        notifyVolumes();
        pendingLeft = v;
        uiHandler.removeCallbacks(sendLeft);
        uiHandler.postDelayed(sendLeft, 200); // 150-250ms خوبه
    }
    public void setRightDebounced(int v) {
        cachedRight = v;           // Optimistic UI
        notifyVolumes();
        pendingRight = v;
        uiHandler.removeCallbacks(sendRight);
        uiHandler.postDelayed(sendRight, 200);
    }

    private boolean writeLeftInternal(int v) {
        // return wirelessControl.setVolumeLeft(v); // true/false
        return true; // placeholder
    }
    private boolean writeRightInternal(int v) {
        return true; // placeholder
    }

    // === Utility ===
    private void runOnUi(Runnable r) { uiHandler.post(r); }

    // === کمک‌های کوچک ===
    public int getCachedLeft() { return cachedLeft; }
    public int getCachedRight(){ return cachedRight; }
    public boolean isCacheStale(long maxAgeMs) {
        return System.currentTimeMillis() - lastSyncMs > maxAgeMs;
    }

    // فراخوانی از Notification های WirelessControl:
    public void onVolumeNotification(boolean isLeft, int value) {
        if (isLeft) cachedLeft = value; else cachedRight = value;
        lastSyncMs = System.currentTimeMillis();
        runOnUi(this::notifyVolumes);
    }
}
