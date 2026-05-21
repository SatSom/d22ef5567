# Volume & Memory Write Stability

Branch: `feat/volume-memory-stability` (off `master`, pre-merge as of writing).

## The problem (as reported)

- **Volume jumps**: dragging the single-slider to 9 sometimes snapped to 8 on release.
- **Cross-screen inconsistency**: changing volume in the single-slider page, then immediately switching to the split-slider page, briefly showed the old value before a "Synced" toast snapped to the new one.
- **Memory bounce**: similar snap-back on the program selector.
- **Binaural asymmetry**: one aid (central) felt real-time, the other (peripheral) lagged ~500 ms.
- **Earlier dev attempt** (commits `ed3b086` + `b69bfbc`) had implemented partial echo-suppression then reverted it.

## Final state: shipped on `feat/volume-memory-stability`

Five effective commits (after revert noise) net the following changes:

| Commit | Change | Layer |
|---|---|---|
| `18491c8` | Echo suppression + `Math.round` on volume division | `HA/Device.java` receiver |
| `290a00b` | `MuteFragment` slider tracking uses full delta, not `++/--` per event | UI |
| `04c46f9` | New `HA/WriteQueue.java` + per-Device serial executor + `synchronized(wc) { setCommunicationAdaptor + setVolume }` | `HA/Device.java` writer |
| (reverts in between — see "False starts" below) | | |
| `abb6d0c` | SDK event loop moved from `AsyncTask.execute` shared pool to a dedicated `HandlerThread("sdk-event-loop")` | `Utils/SDKEventManager.java` |

User-confirmed result: **"working flawlessly"** — including the previously-stubborn 500 ms peripheral lag.

## What each fix actually does

### 1. Echo suppression + rounding (`Device.java`, commit `18491c8`)

The SDK's `VolumeChangeEvent` arrives back asynchronously after our `setVolume` write, sometimes with the aid's *quantised* value (e.g. we asked for 90, the aid landed on 85). The original code did:

```java
int v = data.volume / 10;          // integer truncation: 85/10 = 8
if (volume != v) volumeLive.postValue(v);
```

So a write of UI value `9` (SDK 90) could echo back as 85 → integer-truncated to UI 8 → slider snaps from 9 to 8. Fixed with:

- **`Math.round(data.volume / 10.0)`** — 85 rounds to 9 instead of truncating to 8.
- **Pending-write window** — `setVolume` records the requested value and a timestamp; for `PENDING_TIMEOUT_MS` (1500 ms) after a write, any echo whose value disagrees with the pending one is dropped. After the window, the next event is accepted as authoritative. Memory uses time-only suppression since its echo value doesn't share the UI scale.

### 2. Slider delta tracking (`MuteFragment.java`, commit `290a00b`)

`MuteFragment.onValueChanging` incremented `leftValueV++` / `rightValueV++` once per event, regardless of how far the slider moved. A fast drag could fire one event with `delta=4` and only advance the counter by 1 — so on release we wrote 6 to the aid instead of 9, and the slider visibly snapped down. Replaced with `+=delta` so the per-side counters track actual slider motion.

### 3. WriteQueue + atomic adaptor re-target (`Device.java` + new `WriteQueue.java`, commit `04c46f9`)

Two latent binaural races, both ported from the stable `Cube-build-7822bca` reference:

- **Burst writes overwhelming the SDK pipe**: rapid slider activity could queue many SDK calls. Now each Device owns a `WriteQueue` (single-thread `ExecutorService` + per-key coalescing slot). Volume submits with `coalesce=true` so a burst collapses to one effective write with the most recent value; memory submits with `coalesce=false` so every tap goes through in order.
- **Cross-Device adaptor races**: even though `ProductManager.getWirelessControl()` was *thought* to be a singleton, the runnable still does `synchronized(wc) { wc.setCommunicationAdaptor(adaptor); wc.setVolume(scaled); }` so the (re-target + write) pair is atomic against any peer-Device interference.

### 4. SDK event loop on dedicated `HandlerThread` (`SDKEventManager.java`, commit `abb6d0c`)

**This is the fix that eliminated the 500 ms peripheral lag.**

Our event loop ran on `AsyncTask.execute(runnable)` — Android's shared, low-priority thread pool. The stable reference ran it on `new HandlerThread("sdk-event-loop")`. The hypothesis: the SDK's internal write scheduling depends on the inbound event pipe (`eventHandler.getEvent()` blocking call) draining promptly. On the shared pool, the loop competed with every other `AsyncTask` in the process and could be deprioritised; on a dedicated thread, it drains immediately.

The change includes:

- Dedicated `HandlerThread` named `sdk-event-loop`.
- `volatile boolean eventLoopRunning` for clean shutdown.
- `shutdown()` method that flips the flag, calls `eventHandler.exit()` to unblock `getEvent()`, then `quitSafely()` + bounded `join()`.
- Idempotent `execute()` so re-entry through `firstTimeInitialisation` doesn't spawn a second loop.
- Catch-all `Throwable` inside the loop so an unexpected SDK throw can't kill it.

Empirically: after this commit, the user reported both aids changing simultaneously. The asymmetric lag is gone.

## False starts (and what they taught us)

| Commit | Idea | Why it failed | What we kept |
|---|---|---|---|
| `a62f6c1` | Post `volumeLive` optimistically inside `setVolume` so cross-fragment reads see the user's intent before the SDK echo lands | Two LiveData sources of truth (write-side optimistic vs receiver-side echo) collided. Reverted in `41267cf`. | The pending-write window from `18491c8` already covered this case once the writes were properly queued. |
| `86c3033` | Drop `synchronized(wc)` + per-write `setCommunicationAdaptor`, since we measured WCs were distinct Java instances per Device | Caused disconnects + instability. Reverted in `8a609dc`. The native SDK layer apparently shares state below Java-identity (event handler coordination, GATT pipe ordering), so racing parallel writes broke the link. | Confirmed empirically that the lock is required at the application layer despite Java-instance separation. |

## How we identified the event-loop bottleneck

Diagnostic instrumentation inside the `writeQueue` runnable, timing each step:

```java
synchronized (wc) {
    long t0 = SystemClock.uptimeMillis();
    wc.setCommunicationAdaptor(adaptor);
    long t1 = SystemClock.uptimeMillis();
    wc.setVolume(scaled);
    long t2 = SystemClock.uptimeMillis();
    Log.i(TAG, "TIMING " + side + " setAdaptor=" + (t1-t0) + "ms"
            + " setVolume=" + (t2-t1) + "ms");
}
```

Result on hardware (RMX3710):

```
CENTRAL_LEFT       v=5  setAdaptor=0ms  setVolume=9ms
PERIPHERAL_RIGHT   v=5  setAdaptor=1ms  setVolume=5ms
CENTRAL_LEFT       v=6  setAdaptor=0ms  setVolume=7ms
PERIPHERAL_RIGHT   v=6  setAdaptor=0ms  setVolume=8ms
```

Both SDK calls returned in **<10 ms** — the 500 ms was entirely downstream of our code. That ruled out app-layer parallelism as the fix, pointed at the SDK's internal pipe, and led us to compare the event-loop driver against the stable reference.

The diagnostic was removed in `abb6d0c` once the answer was clear.

## Reference: the WriteQueue interface

`HA/WriteQueue.java`:

```java
public class WriteQueue {
    public WriteQueue(String label);

    /** Submit an SDK call to this Device's serial executor.
     *  - coalesce=true: per-key last-write-wins; rapid bursts collapse.
     *  - coalesce=false: every call runs in order.
     */
    public void submit(String key, boolean coalesce, Runnable sdkCall);

    public void shutdown();
}
```

Usage in `Device.setVolume`:

```java
writeQueue.submit("volume", true, () -> {
    synchronized (wc) {
        wc.setCommunicationAdaptor(adaptor);
        wc.setVolume(scaled);
    }
});
```

## Files touched on this branch

```
app/src/main/java/com/pec/cubes/HA/Device.java
app/src/main/java/com/pec/cubes/HA/WriteQueue.java          (new)
app/src/main/java/com/pec/cubes/MuteFragment.java
app/src/main/java/com/pec/cubes/Utils/SDKEventManager.java
docs/volume-memory-stability.md                              (this file)
```

## Open follow-ups (not blocking ship)

- The "VolumeSplitFragment Synced toasts" toast wasn't dropped — currently fires when the LiveData echo arrives after a fragment switch. Not noticed in latest testing, but the stable reference removed it. Keep as a follow-up if it becomes annoying.
- The `BleSyncService.shutdown()` lifecycle does not yet call `SDKEventManager.shutdown()`. Currently fine because the FG service doesn't normally stop, but if the service ever exits cleanly the event-loop thread will leak. One-line hookup in `BleSyncService.onDestroy`.

## Lessons that generalise

1. **Measure before optimising.** The TIMING diagnostic immediately ruled out our entire suspected layer (the `setVolume` call) and pointed us at the right one.
2. **The stable reference is gold.** Even when its code comments were wrong (the WC-singleton claim was incorrect for our SDK build), the *behavioural patterns* it had baked in (locking, WriteQueue, dedicated event-loop thread) were each load-bearing for reasons we could verify after the fact.
3. **Reverts are part of the work.** Three reverts on this branch (`a62f6c1` → `41267cf`, `86c3033` → `8a609dc`, plus the earlier `ed3b086` → `b69bfbc`). The branch history honestly records each hypothesis that didn't pan out. Worth keeping.
