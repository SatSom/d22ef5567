package com.pec.cubes.HA;

import android.util.Log;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Per-adaptor serial write queue with optional last-write-wins coalescing.
 *
 * <p>Submitting with {@code coalesce=true} updates a per-key slot and enqueues a
 * worker; only the worker that finds a value in the slot performs the actual
 * call. Rapid bursts (slider drags) collapse to one effective SDK write with
 * the most recent value.
 *
 * <p>Submitting with {@code coalesce=false} runs every call in order, which is
 * the right behavior for discrete events (memory switch, mute toggle).
 *
 * <p>One instance per {@code CommunicationAdaptor}. Left and right aids each
 * own a queue so binaural writes can proceed in parallel; writes to the same
 * aid serialize.
 *
 * <p>Ported verbatim from the stable Cube-build-7822bca reference repo.
 */
public class WriteQueue {

    private static final String TAG = "WriteQueue";

    private final String label;
    private final ExecutorService exec = Executors.newSingleThreadExecutor();
    private final ConcurrentHashMap<String, Runnable> coalesced = new ConcurrentHashMap<>();

    public WriteQueue(String label) {
        this.label = label;
    }

    public void submit(String key, boolean coalesce, Runnable sdkCall) {
        if (coalesce) {
            Runnable prev = coalesced.put(key, sdkCall);
            if (prev != null) {
                Log.d(TAG, label + ": coalesced key=" + key);
            }
            exec.execute(() -> {
                Runnable latest = coalesced.remove(key);
                if (latest == null) return; // a peer worker already ran the latest value
                runSafely(key, latest);
            });
        } else {
            exec.execute(() -> runSafely(key, sdkCall));
        }
    }

    private void runSafely(String key, Runnable r) {
        try {
            r.run();
            Log.d(TAG, label + ": wrote key=" + key);
        } catch (Throwable t) {
            Log.e(TAG, label + ": queued write failed key=" + key, t);
        }
    }

    public void shutdown() {
        exec.shutdown();
    }
}
