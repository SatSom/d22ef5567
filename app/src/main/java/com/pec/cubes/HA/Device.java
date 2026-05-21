package com.pec.cubes.HA;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import java.util.concurrent.atomic.AtomicBoolean;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.ark.ArkException;
import com.ark.AsyncResult;
import com.ark.CommunicationAdaptor;
import com.ark.CommunicationPort;
import com.ark.DeviceInfo;
import com.ark.Parameter;
import com.ark.ParameterList;
import com.ark.ParameterMemory;
import com.ark.ParameterMemoryList;
import com.ark.ParameterSpace;
import com.ark.Product;
import com.ark.ProductDefinition;
import com.ark.ProductDefinitionList;
import com.ark.WirelessCommunicationAdaptorStateType;
import com.ark.WirelessControl;
import com.pec.cubes.Interfaces.ConnectionDeviceCallback;
import com.pec.cubes.MainActivity;
import com.pec.cubes.Utils.Events.BatteryEvents.BatteryStateChangedEvent;
import com.pec.cubes.Utils.Events.ConnectionEvents.ConnectionStateChangedEvent;
import com.pec.cubes.Utils.Events.CurrentMemoryCharacteristicChangedEvent;
import com.pec.cubes.Utils.Events.CurrentMemoryECCharacteristicChangedEvent;
import com.pec.cubes.Utils.Events.VolumeEvents.VolumeChangeEvent;
import com.pec.cubes.Utils.EventsHadlers.EventBus;
import com.pec.cubes.Utils.EventsHadlers.EventReceiver;
import com.pec.cubes.devices.DeviceData;

import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;

import timber.log.Timber;

public class Device {
    private final String TAG = Device.class.getName() + "Hear";
    private final String password = "EF0FDB0C01E2B47132D1AED0";
    //----------------------------------------------------------- Lib Vars:
    public CommunicationAdaptor communicationAdaptor;
    public WirelessControl wirelessControl;
    public Product product;
    public ProductDefinitionList productList;
    public ProductDefinition productDefinition;
    public ParameterMemoryList memories;
    public ParameterMemory memoryA;
    public ParameterMemory systemMemory;
    public ParameterList parameters;
    public ParameterList systemParameters;
    //---------------------------------------
    //----------------------------------------------------------- Lib Vars.
    /**
     * Variable indicating if this HA is connected or not
     */
    public int connectionStatus = 1;
    private ConnectionDeviceCallback connectionDeviceCallback;

    /**
     * Guards Device.init() so the heavy setWirelessControlAndMemoryValues()
     * (new CommunicationAdaptor + adaptor.connect() + verifyConnect chain)
     * runs at most once per Device. Lets MainActivity warm-init in the
     * background while the user is still on the splash screen; if the user
     * then taps a row, softConnect.init() becomes a no-op and softConnect2LIB
     * just waits for the listener to fire - which we also pre-fire below if
     * the connection already completed before the listener was attached.
     */
    private final AtomicBoolean initStarted = new AtomicBoolean(false);

    /**
     * True after the post-connect parameter reads have populated LiveData:
     *  - saved-aid path: whenConnected's volume + memory + EC reads
     *  - new-aid path:   verifyConnect's unlock + initializeDevice + scratch
     * Lets softConnect2LIB safely wait for "fully ready" instead of just
     * "kConnected fired", so HomeFragment never lands on default values.
     */
    private final AtomicBoolean deepInitComplete = new AtomicBoolean(false);

    public void setConnectionListener(ConnectionDeviceCallback listener) {
        this.connectionDeviceCallback = listener;
        // Race fix: if init had already brought the link up (and possibly
        // also run the deep reads) before softConnect attached its listener,
        // synthesize the appropriate signal so softConnect2LIB.future doesn't
        // hang for 61 s waiting for an event that already fired.
        if (listener != null && Boolean.TRUE.equals(isConnected.getValue())) {
            try {
                if (deepInitComplete.get()) listener.onDeepSuccess();
                else                       listener.onSuccess();
            } catch (Exception ignored) {}
        }
    }
//    private final List<DeviceStatusListener> listeners = new ArrayList<>();

    private final DeviceData deviceData;

    /**
     * Per-Device serial write queue. ProductManager.getWirelessControl()
     * returns ONE singleton shared by both left and right Device instances,
     * so a binaural setVolume must atomically (a) point that singleton at
     * THIS Device's CommunicationAdaptor via setCommunicationAdaptor(), then
     * (b) call setVolume - if the OTHER Device's setVolume slips between
     * those two calls, our write lands on the wrong aid. The queue
     * serialises writes per-Device and the synchronized(wc) block inside
     * each runnable serialises the (re-target + write) pair against the
     * peer Device. For volume (coalesce=true) rapid slider bursts collapse
     * to one effective SDK call; for memory (coalesce=false) every tap
     * goes through in order.
     *
     * Ported from the stable Cube-build-7822bca reference - see
     * HA/WriteQueue.java.
     */
    private final WriteQueue writeQueue;

    /**
     * EXPERIMENT (reversible): after the first/OS-bonded aid is up, its system
     * memory yields the binaural peer's MAC. The original author sketched a
     * peer Device here (Device.java:636) but left it commented out and never
     * compiling. This switch enables a real attempt to connect that peer
     * directly via the SDK, bypassing the connect2BT() bond gate that returns
     * false for the non-OS-bonded aid (the ASHA single-bond limit). Flip to
     * false to fully revert to the original single-link behaviour.
     */
    public static final boolean DEBUG_TRY_PEER_CONNECT = false;

    /**
     * Retains peer Device instances so they are not GC'd and so we never spin
     * up a second adaptor for the same peer MAC (keyed by peer MAC).
     */
    private static final java.util.concurrent.ConcurrentHashMap<String, Device> PEER_DEVICES
            = new java.util.concurrent.ConcurrentHashMap<>();

    private MutableLiveData<Double> batteryLevel = new MutableLiveData<>(0.0);

    private MutableLiveData<Boolean> isConnected = new MutableLiveData<>(false);


    // بالای کلاس Device
    private final MutableLiveData<Integer> volumeLive = new MutableLiveData<>(-1);
    public LiveData<Integer> getVolumeLive() { return volumeLive; }

    // در volumeChangeEvent:
    private EventReceiver<VolumeChangeEvent> volumeChangeEvent = new EventReceiver<VolumeChangeEvent>() {
        @Override public void onEvent(String name, VolumeChangeEvent data) {
            if (!data.address.equals(deviceData.getAddress())) return;
            // Math.round (not integer truncation) so a quantised echo of e.g.
            // 85 maps to UI 9 instead of UI 8 - matches the user's intent
            // when the aid landed half a step off.
            int v = (int) Math.round(data.volume / 10.0);
            Integer pending = pendingWrittenVolume;
            long age = SystemClock.uptimeMillis() - pendingVolumeWriteAtMs;
            if (pending != null && age < PENDING_TIMEOUT_MS) {
                if (v == pending) {
                    pendingWrittenVolume = null;   // echo matched, accept
                } else {
                    Log.d(TAG, "suppress stale volume echo: incoming=" + v
                            + " pending=" + pending);
                    return;
                }
            } else {
                pendingWrittenVolume = null;        // window expired
            }
            if (volume != v) {
                volume = v;
                volumeLive.postValue(v);
            }
        }
    };


    private final MutableLiveData<Integer> memoryECLive = new MutableLiveData<>(-1);
    public LiveData<Integer> getMemoryECLive() { return memoryECLive; }
    private EventReceiver<CurrentMemoryECCharacteristicChangedEvent> currentMemoryECChangedEventHandler = new EventReceiver<CurrentMemoryECCharacteristicChangedEvent>() {
        @Override
        public void onEvent(String name, CurrentMemoryECCharacteristicChangedEvent data) {
            if (data.address.equals(deviceData.getAddress())) {
                Log.d(TAG, "My EC memory: " + data.currentMemoryEC);
                if (data.currentMemoryEC != currentMemoryEC) {

                    currentMemoryEC = data.currentMemoryEC;
                    memoryECLive.postValue(currentMemoryEC);
                }
            }
        }
    };

    private final MutableLiveData<Integer> memoryLive = new MutableLiveData<>(-1);
    public LiveData<Integer> getMemoryLive() { return memoryLive; }
    private EventReceiver<CurrentMemoryCharacteristicChangedEvent> currentMemoryChangedEventHandler = new EventReceiver<CurrentMemoryCharacteristicChangedEvent>() {
        @Override
        public void onEvent(String name, CurrentMemoryCharacteristicChangedEvent data) {
            if (!data.address.equals(deviceData.getAddress())) return;
            // Time-windowed suppression. The memory event's int code does
            // NOT share the UI's 0..N scale (it's the ParameterSpace enum
            // ordinal), so we can't value-compare against our pending write
            // - we just drop ANY echo inside the window. After it expires
            // we trust whatever the SDK reports.
            long age = SystemClock.uptimeMillis() - pendingMemoryWriteAtMs;
            if (age < PENDING_TIMEOUT_MS) {
                Log.d(TAG, "suppress memory echo within pending window: incoming="
                        + data.currentMemory);
                return;
            }
            if (data.currentMemory != currentMemory) {
                try {
                    Log.e(TAG, "m1: " + data.currentMemory + ", m2EC: " + wirelessControl.getECMemory());
                }
                catch (ArkException e) {
                    Log.e(TAG, "can't get memory because " + e.getMessage());
                }

                currentMemory = data.currentMemory;
                memoryLive.postValue(currentMemory);
            }
        }
    };

    /**
     * Expected-echo suppression window. After we issue a setVolume /
     * setCurrentMemory write, the SDK fires its own change event with the
     * value the aid actually applied - which may NOT match what we asked
     * for. Two real-world cases:
     *  - Quantisation: we send 90 (UI value 9 * 10), the aid clamps to 85,
     *    echo arrives as 85, integer-div 85/10 = 8 -> slider snaps from
     *    9 to 8 on release.
     *  - Stale event: the SDK sometimes fires the *previous* value once
     *    more right after we submit a new one.
     * For PENDING_TIMEOUT_MS ms after a write, the receiver compares the
     * incoming value against the last write and DROPS mismatches. After
     * the window expires we treat the next event as authoritative.
     */
    private static final long PENDING_TIMEOUT_MS = 1500L;
    private volatile Integer pendingWrittenVolume = null;   // UI-scale (1..10)
    private volatile long pendingVolumeWriteAtMs = 0L;
    private volatile long pendingMemoryWriteAtMs = 0L;       // memory uses
            // ParameterSpace enum, so we only window the time - any incoming
            // event during the window is dropped, since the event's int code
            // doesn't share the user-side 0..N scale.

    /**
     * The volume of the hearing aid, we expect this to be 5 by default
     */
    private int volume = 100;
    /**
     * The current memory of the hearing aid, we expect this to be 0 by default
     */
    public int currentMemory = 0;
    public int currentMemoryEC = 0;

    private String firmwareVersion;
    private boolean cleanUp = false;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    /** Delay before retrying adaptor.connect() after a disconnect event. */
    private static final long RECONNECT_DELAY_MS = 1500L;
    /** Token used to de-dupe pending reconnect runnables on the main handler. */
    private final Object RECONNECT_TOKEN = new Object();


    // سازنده کامل: فقط در DeviceManager استفاده کن
    public Device(DeviceData data) {
        this.deviceData = data;
        this.writeQueue = new WriteQueue(
                (data != null && data.getSide() != null) ? data.getSide().name() : "device");
//        init(); // همه چی اینجا اجرا میشه
    }

    // متد init مستقل (موقع canConnect دوباره نمی‌زنیم)
    public void init() {
        if (!initStarted.compareAndSet(false, true)) {
            Log.d(TAG, "init: already started for " + deviceData.getAddress() + ", skipping");
            return;
        }
        Log.d(TAG, "**initialize device **");
        initParameters();
        setWirelessControlAndMemoryValues();
        registerReceiver();
    }

    public int getVolume()
    {
        if(wirelessControl == null)    return -1;

        try {
            // Math.round (not integer truncation) - see the comment on
            // volumeChangeEvent. Keeps reads consistent with the receiver.
            return (int) Math.round(wirelessControl.getVolume() / 10.0);
        } catch (ArkException e) {
            Log.e(TAG, "can't get volume because " + e.getMessage());
            return -1;
        }
    }

    public boolean setVolume(int value)
    {
        if (wirelessControl == null) return false;
        // Record the UI-scale value the user asked for BEFORE issuing the
        // write, so the receiver can recognise a matching echo and reject
        // mismatches inside PENDING_TIMEOUT_MS.
        pendingWrittenVolume = value;
        pendingVolumeWriteAtMs = SystemClock.uptimeMillis();
        final int scaled = value * 10;
        final WirelessControl wc = wirelessControl;
        // ProductManager.getWirelessControl() in this SDK build returns a
        // FRESH WirelessControl per call (verified empirically by identity-
        // hash diagnostic - left and right Devices logged different wc=#).
        // Each Device's wc is permanently bound to its own
        // CommunicationAdaptor by setWirelessControlAndMemoryValues, so no
        // synchronisation is needed here and no per-write re-target is
        // needed - left and right write truly in parallel on their own
        // executor threads. The stable Cube-build-7822bca reference assumed
        // a shared singleton (comment in its Device.java); if a future SDK
        // upgrade ever does return a singleton, re-add the
        // synchronized(wc) { wc.setCommunicationAdaptor(adaptor);
        // wc.setVolume(scaled); } pattern.
        writeQueue.submit("volume", true, () -> {
            try {
                wc.setVolume(scaled);
            } catch (ArkException e) {
                Log.e(TAG, "can't set volume because " + e.getMessage());
            }
        });
        return true;
    }

    public int getMemory()
    {
        if(wirelessControl == null)    return -1;


        try {
            Log.d(TAG, "curr mem: " + wirelessControl.getCurrentMemory().value() + ", mem2: " + wirelessControl.getECMemory());

            return wirelessControl.getCurrentMemory().value();
        } catch (ArkException e) {
            Log.e(TAG, "can't get memory because " + e.getMessage());
            return -1;
        }
    }

    public int getMemoryEC()
    {
        if(wirelessControl == null)    return -1;


        try {
            Log.d(TAG, "EC; mem1: " + wirelessControl.getECMemory().value());

            return wirelessControl.getECMemory().value();
        } catch (ArkException e) {
            Log.e(TAG, "can't get EC memory because " + e.getMessage());
            return -1;
        }
    }

    public boolean setMemory(int value)
    {
        ParameterSpace memory =ParameterSpace.kNvmMemory0;
        switch (value)
        {
            case 0:
                memory = ParameterSpace.kNvmMemory0;
                break;
            case 1:
                memory = ParameterSpace.kNvmMemory1;
                break;
            case 2:
                memory = ParameterSpace.kNvmMemory2;
                break;
            case 3:
                memory = ParameterSpace.kNvmMemory3;
                break;
            case 4:
                memory = ParameterSpace.kNvmMemory4;
                break;
            case 5:
                memory = ParameterSpace.kNvmMemory5;
                break;
            case 6:
                memory = ParameterSpace.kNvmMemory6;
                break;
            case 7:
                memory = ParameterSpace.kNvmMemory7;
                break;
            case 8:
                memory = ParameterSpace.kNvmMemory8;
                break;
            default:
                memory = ParameterSpace.kNvmMemory8;
                break;
        }
        if (wirelessControl == null) return false;
        // Open the suppression window so any in-flight echo from the previous
        // memory state can't override the user's just-issued selection.
        pendingMemoryWriteAtMs = SystemClock.uptimeMillis();
        final ParameterSpace target = memory;
        final WirelessControl wc = wirelessControl;
        // See the rationale in setVolume - per-Device wc, no lock needed.
        writeQueue.submit("memory", false, () -> {
            try {
                wc.setCurrentMemory(target);
            } catch (ArkException e) {
                Log.e(TAG, "can't set memory because " + e.getMessage());
            }
        });
        return true;
    }



    /**
     * Constructor for a hearing aid.
     * This method saves the side locally that it represents and registers to receive all events that
     * pertain to it (such as volume level change etc.)
     *
//     * @param data The side on which the hearing aid will be worn, this is immutable
     */
//    public Device(DeviceData data) {
//        this.deviceData = data;
//        initParameters();
//        setWirelessControlAndMemoryValues();
//
//        registerReceiver();
//    }

    public DeviceData getDeviceData() {
        return deviceData;
    }

    public LiveData<Double> getBatteryLevel() {
        return batteryLevel;
    }

    public LiveData<Boolean> getConnectionStatus() {
        return isConnected;
    }

    public void updateBattery(double level) {
        batteryLevel.postValue(level);
//        DeviceManager.getInstance().notifyDeviceUpdate();
    }

    public void updateConnection(boolean status) {
//        isConnected.setValue(status);
        isConnected.postValue(status);

    }


    private void initParameters() {
        try {
            productList = DeviceManager.getEzairoLib().getProducts();

            // For the purposes of the sample code here just get the first product in the list
            // There is only one product defined in the demo library used here
            productDefinition = productList.getItem(0);

            // Create an instance of this product from its definition
            product = productDefinition.createProduct();

            // From the product get the parameter memory list
            memories = product.getMemories();

            // For the purposes of the sample code here just get the first memory in the list
            memoryA = memories.getItem(0);

            // From the product get the system memory
            systemMemory = product.getSystemMemory();

            // Get the parameter list from the first memory
            parameters = memoryA.getParameters();

            // Get the parameter list from system memory
            systemParameters = systemMemory.getParameters();
        } catch (ArkException e) {
            Log.e(TAG, e.getMessage());
        }
    }

    private void setWirelessControlAndMemoryValues() {
        CompletableFuture.runAsync(() -> {
            try {
                communicationAdaptor =
                        DeviceManager.getProductManager().createWirelessCommunicationInterface(deviceData.getAddress());
                communicationAdaptor.setEventHandler(DeviceManager.getProductManager().getEventHandler());
                wirelessControl = DeviceManager.getProductManager().getWirelessControl();
                wirelessControl.setCommunicationAdaptor(communicationAdaptor);
                Log.d(TAG, "adaptor wired for " + deviceData.getAddress() + ", connecting...");
                toConnectDevice();
            } catch (ArkException e) {
                Log.e(TAG, "adaptor wiring failed for " + deviceData.getAddress() + ": " + e.getMessage());
            }
        });
    }

    private void toConnectDevice() {

        CompletableFuture.runAsync(() -> {
            try {
                Log.d(TAG, "try to connect communicationAdaptor.connect()");
                communicationAdaptor.connect();
            } catch (ArkException e) {
                Log.e(TAG, e.getMessage());
            }
        });
    }

    /**
     * Re-trigger the SDK adaptor.connect() without going through init() again.
     * Used by BleSyncService when the BT adapter cycles off then on - we want
     * to race the OS's own bond auto-reconnect so the GATT chain is up by the
     * time the user opens the app. Safe to call repeatedly; no-op if the
     * adaptor was never created.
     */
    public void reconnect() {
        if (communicationAdaptor == null) {
            Log.w(TAG, "reconnect: adaptor null for " + deviceData.getAddress());
            return;
        }
        CompletableFuture.runAsync(() -> {
            try {
                Log.d(TAG, "reconnect " + deviceData.getAddress());
                communicationAdaptor.connect();
            } catch (ArkException e) {
                Log.e(TAG, "reconnect failed for " + deviceData.getAddress() + ": " + e.getMessage());
            }
        });
    }

    public void toDisconnectDevice() {

        if (Boolean.FALSE.equals(isConnected.getValue())) return;
        CompletableFuture.runAsync(() -> {
            try {
                communicationAdaptor.disconnect();
            } catch (ArkException e) {
                Log.e(TAG, e.getMessage());
            }
        });
    }

    private void whenDisconnected() {
        updateConnection(false);
        updateBattery(0);

        volume = -1;
        volumeLive.postValue(-1);

        memoryLive.postValue(-1);
        currentMemory = -1;

        memoryECLive.postValue(-1);
        currentMemoryEC = -1;

        // Reconnect-on-disconnect must NOT hammer the SDK event thread. The
        // original code called adaptor.connect() synchronously from inside the
        // ConnectionStateChangedHandler, so a flaky link produced a tight
        // disconnect-connect loop on the same callback thread. Schedule on the
        // main Handler with a small backoff, cancelling any pending retry so
        // we never queue more than one in-flight reconnect at a time. Also
        // clear deepInitComplete so the race-fix in setConnectionListener
        // doesn't synthesize a stale onDeepSuccess on the next reconnect.
        deepInitComplete.set(false);
        mainHandler.removeCallbacksAndMessages(RECONNECT_TOKEN);
        mainHandler.postAtTime(() -> {
            try {
                Log.e(TAG, "Attempting Reconnect thread " + Thread.currentThread());
                communicationAdaptor.connect();
            } catch (ArkException e) {
                Log.e(TAG, "reconnect " + e.getMessage());
            }
        }, RECONNECT_TOKEN, android.os.SystemClock.uptimeMillis() + RECONNECT_DELAY_MS);
//        isConfigured = false;
        // if (Configuration.instance().autoConnect && autoConnect) {
        //     try {
        //         Log.e(TAG, "Attempting Reconnect");
        //         communicationAdaptor.connect();
        //     } catch (ArkException e) {
        //         Log.e(TAG, e.getMessage());
        //     }
        // } else {
        if (cleanUp) {
            try {
                communicationAdaptor.closeDevice();
            } catch (ArkException e) {
                Log.e(TAG, e.getMessage());
                e.printStackTrace();
            }
            unregisterReceivers();
        }

        // }
    }

    private void whenConnected() {
        Log.d(TAG, "whenConnected " + deviceData.getAddress());
        try {
            updateBattery(wirelessControl.getBatteryLevel());
            updateConnection(true);

            // Bundle the three reads into a single allOf so we know when ALL
            // post-connect LiveData are populated, then fire onDeepSuccess.
            // Was: volume was a fire-and-forget future, only mem/memEC were
            // allOf'd, and nothing told softConnect2LIB when the reads were
            // done - leaving HomeFragment to paint default LiveData and
            // produce the dashes-on-first-pair / dashes-on-warm-tap symptom.
            CompletableFuture<Integer> volF = CompletableFuture.supplyAsync(() -> {
                try { return (int) Math.round(wirelessControl.getVolume() / 10.0); }
                catch (ArkException e) { Log.e(TAG, "vol init read failed: " + e.getMessage()); return -1; }
            });

            CompletableFuture<Integer> memF = CompletableFuture.supplyAsync(() -> {
                try { return wirelessControl.getCurrentMemory().value(); }
                catch (ArkException e) { Log.e(TAG, "memory init read failed: " + e.getMessage()); return -1; }
            });

            CompletableFuture<Integer> memECF = CompletableFuture.supplyAsync(() -> {
                try { return wirelessControl.getECMemory().value(); }
                catch (ArkException e) { Log.e(TAG, "memory EC init read failed: " + e.getMessage()); return -1; }
            });

            CompletableFuture.allOf(volF, memF, memECF)
                    .thenAccept(ignored -> {
                        int v   = volF.join();
                        int m   = memF.join();
                        int mEC = memECF.join();

                        if (v   >= 0) { volume         = v;   volumeLive.postValue(v); }
                        if (m   >= 0) { currentMemory   = m;   memoryLive.postValue(m); }
                        if (mEC >= 0) { currentMemoryEC = mEC; memoryECLive.postValue(mEC); }

                        // All reads done: this is the saved-aid equivalent
                        // of verifyConnect's "**OK device **" point. Fire
                        // the deep-success signal so softConnect2LIB can
                        // complete its future and navigate to a fully
                        // populated HomeFragment.
                        deepInitComplete.set(true);
                        if (connectionDeviceCallback != null) {
                            try { connectionDeviceCallback.onDeepSuccess(); }
                            catch (Exception ignored2) {}
                        }
                    });


        } catch (ArkException e/*| ExecutionException | InterruptedException | TimeoutException e*/) {
            Log.e(TAG, e.getMessage());
        }

    }

    private void whenNewConnected() {
        Log.d(TAG, "whenNewConnected " + deviceData.getAddress());
        try {
            updateBattery(wirelessControl.getBatteryLevel());

            Log.v(TAG, "value: " + wirelessControl.getBatteryLevel());
            //sync values to whats saved if not default
//            if (volume != wirelessControl.getVolume())
//                wirelessControl.setVolume(volume);
        } catch (ArkException e) {
            Log.e(TAG, e.getMessage());
        }

        verifyConnect().thenAccept(connectDeviceState ->
                {
                    Timber.tag(TAG).v("Connect Device State: %s", connectDeviceState);
                    updateConnection(connectDeviceState);

                    if (connectDeviceState)
                    {
                        CompletableFuture.supplyAsync(() -> {
                            try { return (int) Math.round(wirelessControl.getVolume() / 10.0); }
                            catch (ArkException e) { Log.e(TAG, "new vol init read failed: " + e.getMessage()); return -1; }
                        }).thenAccept(v -> {
                            if (v >= 0) { volume = v; volumeLive.postValue(v); }
                        });

//                        CompletableFuture.supplyAsync(() -> {
//                            try { return wirelessControl.getCurrentMemory().value(); }
//                            catch (ArkException e) { Log.e(TAG, "new vol init read failed: " + e.getMessage()); return -1; }
//                        }).thenAccept(v -> {
//                            if (v >= 0) { currentMemory = v; memoryLive.postValue(v); }
//                        });
                        CompletableFuture<Integer> memF =
                                CompletableFuture.supplyAsync(() -> {
                                    try {
                                        return wirelessControl.getCurrentMemory().value();
                                    } catch (ArkException e) {
                                        Log.e(TAG, "memory init read failed: " + e.getMessage());
                                        return -1;
                                    }
                                });

                        CompletableFuture<Integer> memECF =
                                CompletableFuture.supplyAsync(() -> {
                                    try {
                                        return wirelessControl.getECMemory().value();
                                    } catch (ArkException e) {
                                        Log.e(TAG, "memory EC init read failed: " + e.getMessage());
                                        return -1;
                                    }
                                });

                        CompletableFuture.allOf(memF, memECF)
                                .thenAccept(ignored -> {
                                    int m = memF.join();
                                    int mEC = memECF.join();

                                    if (m >= 0) {
                                        currentMemory = m;
                                        memoryLive.postValue(m);
                                    }
                                    if (mEC >= 0) {
                                        currentMemoryEC = mEC;
                                        memoryECLive.postValue(mEC);
                                    }
                                });

                    }

                }
        );
    }

    public CompletableFuture<Boolean> verifyConnect()
    {
        return CompletableFuture.supplyAsync(() -> {
            try {
                DeviceInfo cdi = communicationAdaptor.detectDevice();

                String info = MessageFormat.format("LibraryId {0}\n", cdi.getLibraryId());
                info += MessageFormat.format("ProductId {0}\n", cdi.getProductId());
                info += MessageFormat.format("ChipId {0}\n", cdi.getChipId());
                info += MessageFormat.format("ChipVersion {0}\n", cdi.getChipVersion());
                info += MessageFormat.format("HybridId {0}\n", cdi.getHybridId());
                info += MessageFormat.format("FirmwareId {0}\n", cdi.getFirmwareId());
                info += MessageFormat.format("SerialId {0}\n", cdi.getSerialId());
                info += MessageFormat.format("IsValid {0}\n", cdi.isIsValid());
                info += MessageFormat.format("ParameterLockState {0}\n", cdi.isParameterLockState());
                info += MessageFormat.format("RadioBootloaderVersion {0}\n", cdi.getRadioBootloaderVersion());
                info += MessageFormat.format("RadioSoftDeviceVersion {0}\n", cdi.getRadioSoftDeviceVersion());
                info += MessageFormat.format("RadioApplicationVersion {0}\n", cdi.getRadioApplicationVersion());
                info += MessageFormat.format("HybridSerial {0}\n", cdi.getHybridSerial());
                info += MessageFormat.format("HybridRevision {0}\n", cdi.getHybridRevision());
                info += MessageFormat.format("FirmwareVersion {0}\n", cdi.getFirmwareVersion());

//                communicationAdaptor.lockParameterAccess();
                int[] keys = convertHexStringToIntArray(password, 96, 4);
                communicationAdaptor.unlockParameterAccess(keys[0], keys[1], keys[2], keys[3]);

                product.initializeDevice(communicationAdaptor);
                Log.i(TAG, info);

                deviceData.setSerialNumber(cdi.getSerialId()+"");
                setFirmwareVersion(cdi.getFirmwareVersion());

                communicationAdaptor.setVerifyNvmWrites(false);

//                wirelessControl.setCurrentMemory(ParameterSpace.kNvmMemory7);

                if (deviceData.getPeerAddress().length() < 5)
                {
                    AsyncResult asyncLeft = null;
                    asyncLeft = product.beginReadParameters(ParameterSpace.kSystemActiveMemory);
                    WaitUntilFinished(asyncLeft);
                    Log.d(TAG, "kSystemActiveMemory: " + asyncLeft.isIsFinished());
                /*asyncLeft = product.beginReadParameters(ParameterSpace.kActiveMemory);
                WaitUntilFinished(asyncLeft);
                Log.d(TAG, "kActiveMemory: " + asyncLeft.isIsFinished());
                asyncLeft = product.beginReadParameters(ParameterSpace.kNvmMemory1);
                WaitUntilFinished(asyncLeft);
                Log.d(TAG, "kNvmMemory1: " + asyncLeft.isIsFinished());
                asyncLeft = product.beginReadParameters(ParameterSpace.kNvmMemory2);
                WaitUntilFinished(asyncLeft);
                Log.d(TAG, "kNvmMemory2: " + asyncLeft.isIsFinished());
                asyncLeft = product.beginReadParameters(ParameterSpace.kNvmMemory3);
                WaitUntilFinished(asyncLeft);
                Log.d(TAG, "kNvmMemory3: " + asyncLeft.isIsFinished());*/

                    Parameter param1 = systemParameters.getById("X_RF_BinauralPeerAddress1");
                    Log.d(TAG, "parameter1: " + param1.getId() + ", " + param1.getName()
                            + ", " + param1.getType() + ", " +  param1.getValue());
                    Parameter param2 = systemParameters.getById("X_RF_BinauralPeerAddress2");
                    Log.d(TAG, "parameter2: " + param2.getId() + ", " + param2.getName()
                            + ", " + param2.getType() + ", " + param2.getValue());

                    String macPeer = decimalsToMac(param1.getValue(), param2.getValue());
                    Log.e(TAG, "peer mac: " + macPeer);
                    deviceData.setPeerAddress(macPeer);

                    // --- PEER-CONNECT experiment (was: commented-out sketch) ---
                    if (DEBUG_TRY_PEER_CONNECT
                            && macPeer != null && macPeer.length() >= 17
                            && !macPeer.equalsIgnoreCase(deviceData.getAddress())
                            && PEER_DEVICES.get(macPeer) == null) {

                        DeviceData.Side peerSide =
                                (deviceData.getSide() == DeviceData.Side.PERIPHERAL_RIGHT)
                                        ? DeviceData.Side.CENTRAL_LEFT
                                        : DeviceData.Side.PERIPHERAL_RIGHT;

                        Log.e(TAG, "PEER-CONNECT: spinning up Device for peer "
                                + macPeer + " side=" + peerSide
                                + " (owner " + deviceData.getAddress() + ")");

                        Device peer = new Device(
                                new DeviceData(macPeer, deviceData.getAddress(), peerSide, ""));
                        PEER_DEVICES.put(macPeer, peer);
                        try {
                            peer.init();
                        } catch (Exception ex) {
                            Log.e(TAG, "PEER-CONNECT: peer.init() failed: " + ex.getMessage());
                            PEER_DEVICES.remove(macPeer);
                        }
                    }
                    // --- end PEER-CONNECT experiment ---
                }

//                Log.i(TAG, "info memory: " + wirelessControl.getCurrentMemory().name() +
//                        ", " + wirelessControl.getCurrentMemory().value());
                Log.i(TAG, "verifyConnect complete for " + deviceData.getAddress());

            } catch (Exception e) {
                Log.e(TAG, "I Can't to detect device because " + e.getMessage());
                // Null-guard: warm-init from MainActivity runs verifyConnect()
                // without attaching a listener (softConnect attaches one later).
                if (connectionDeviceCallback != null)
                    connectionDeviceCallback.onFailure(e.getMessage());
                return false;
            }
            // New-aid path complement to whenConnected's allOf branch.
            deepInitComplete.set(true);
            if (connectionDeviceCallback != null)
                connectionDeviceCallback.onDeepSuccess();
            return true;
        });
    }

    public void cleanup() {
        cleanUp = true;
    }

    /**
     * Method to register this hearing aid for all events it would be interested in such as the
     * volume level change event etc.
     */
    void registerReceiver() {
        EventBus.registerReceiver(currentMemoryECChangedEventHandler, CurrentMemoryECCharacteristicChangedEvent.class.getName());
        EventBus.registerReceiver(currentMemoryChangedEventHandler, CurrentMemoryCharacteristicChangedEvent.class.getName());
        EventBus.registerReceiver(BatteryStateChangedHandler, BatteryStateChangedEvent.class.getName());
        EventBus.registerReceiver(volumeChangeEvent, VolumeChangeEvent.class.getName());
        EventBus.registerReceiver(ConnectionStateChangedHandler, ConnectionStateChangedEvent.class.getName());
    }

    /**
     * Method to register this hearing aid for all events it would be interested in such as the
     * volume level change event etc.
     */
    public void unregisterReceivers() {
        EventBus.unregisterReceiver(BatteryStateChangedHandler);
        EventBus.unregisterReceiver(ConnectionStateChangedHandler);
        EventBus.unregisterReceiver(volumeChangeEvent);
        EventBus.unregisterReceiver(currentMemoryChangedEventHandler);
        EventBus.unregisterReceiver(currentMemoryECChangedEventHandler);
    }



    private EventReceiver<ConnectionStateChangedEvent> ConnectionStateChangedHandler
            = new EventReceiver<ConnectionStateChangedEvent>() {
        @Override
        public void onEvent(String name, ConnectionStateChangedEvent data) {
            if (data.address.equals(deviceData.getAddress())) {
                connectionStatus = data.connectionStatus;
                if (WirelessCommunicationAdaptorStateType.kDisconnected.ordinal() == data.connectionStatus) {
                    Log.i(TAG, "kDisconnected " + deviceData.getSide() + " " + deviceData.getAddress());
                    whenDisconnected();
                } else if (WirelessCommunicationAdaptorStateType.kConnected.ordinal() == data.connectionStatus) {
                    Log.i(TAG, "kConnected " + deviceData.getSide() + " " + deviceData.getAddress());
                    // Null-guard: warm-init may bring this up before any
                    // softConnect-attached listener exists. setConnectionListener
                    // catches that case by firing onSuccess on attach.
                    if (connectionDeviceCallback != null)
                        connectionDeviceCallback.onSuccess();
                    if (DeviceManager.getInstance().isSavedAddress(deviceData.getAddress())) {
                        whenConnected();
                    } else {
                        whenNewConnected();
                    }
                }
                else {
                    Log.d(TAG, "ignored adaptor state " + data.connectionStatus
                            + " for " + deviceData.getAddress());
                }
//                issueConfigurationChangedEvent();
            }
        }
    };
    private EventReceiver<BatteryStateChangedEvent> BatteryStateChangedHandler
            = new EventReceiver<BatteryStateChangedEvent>() {
        @Override
        public void onEvent(String name, BatteryStateChangedEvent data) {
            if (data.address.equals(deviceData.getAddress())) {
                if (data.level != batteryLevel.getValue()) {
                    updateBattery(data.level);
                }
            }

        }
    };





//    private DeviceStatusListener statusListener;
//
//    public interface DeviceStatusListener {
//        void onBatteryChanged(int newBattery);
//        void onConnectionChanged(boolean isConnected);
//    }

//    public void setStatusListener(DeviceStatusListener listener) {
//        this.statusListener = listener;
//    }



    public String getFirmwareVersion() {
        return firmwareVersion;
    }
    public void setFirmwareVersion(String firmwareVersion) {
        this.firmwareVersion = firmwareVersion;
    }




    static private  boolean validateHexString(String hexString, int lengthInBits) {
        if (lengthInBits % 4 != 0) {
            return false;
        }

        int maxSize = lengthInBits / 4;
        boolean isHex = Pattern.matches("\\A\\b[0-9a-fA-F]+\\b\\Z", hexString);

        return isHex && hexString.length() <= maxSize;
    }

    static private  String[] splitHexString(String hexString, int lengthInBits, int splitNumber) {
        int lengthInHexChars = lengthInBits / 4;
        int maxSizeInHexChars = lengthInHexChars / splitNumber;
        String[] splitString = new String[splitNumber];
        String segment = hexString;

        for (int i = 0; i < splitNumber; i++) {
            if (segment.length() > maxSizeInHexChars) {
                splitString[i] = segment.substring(segment.length() - maxSizeInHexChars);
                segment = segment.substring(0, segment.length() - maxSizeInHexChars);
            } else if (segment.length() > 0) {
                splitString[i] = segment;
                segment = "";
            } else {
                splitString[i] = "0";
            }
        }

        return splitString;
    }

    static public int[] convertHexStringToIntArray(String hexString, int lengthInBits, int splitNumber) {
        if (hexString == null) {
            return null;
        }

        if (validateHexString(hexString, lengthInBits)) {
            String[] splitString = splitHexString(hexString, lengthInBits, splitNumber);
            int[] splitInt = new int[splitString.length];

            for (int i = 0; i < splitString.length; i++) {
                splitInt[i] = Integer.parseUnsignedInt(splitString[i], 16);
            }

            return splitInt;
        } else {
            return null;
        }
    }

    private String decimalsToMac(int first, int last) {
        String firstHex = String.format("%06X", first);
        String lastHex = String.format("%06X", last);

        String mac = "";
        for (int i = 0; i < 6; i += 2) {
            mac += firstHex.substring(i, i + 2) + ":";
        }
        for (int i = 0; i < 6; i += 2) {
            mac += lastHex.substring(i, i + 2);
            if (i < 4) mac += ":";
        }

        return mac;
    }

    private ArrayList<Integer> macToDecimals(String mac) {
        String[] parts = mac.split(":");
        String firstThree = String.join("", Arrays.copyOfRange(parts, 0, 3));
        String lastThree = String.join("", Arrays.copyOfRange(parts, 3, 6));

        int firstDecimal = Integer.parseInt(firstThree, 16);
        int lastDecimal = Integer.parseInt(lastThree, 16);

        ArrayList<Integer> arrayList = new ArrayList<Integer>();
        arrayList.add(firstDecimal); arrayList.add(lastDecimal);
        return arrayList;
    }

    //------------------------------------------------------------------------------------- SD func:
    private void ReadParametersAsync(CommunicationPort port, ParameterSpace memory, MainActivity.ReadWriteMode mode) throws ArkException, InterruptedException {
//        if (!_connectionmanager.StillThere(port))
//        {
//            throw new InvalidOperationException("Check device failed");
//        }
        ArrayList<ParameterSpace> steplist = new ArrayList<>();
        switch (mode)
        {
            case NVM:
                // Restore Current Memory from NVM"
                steplist.add(memory);
                steplist.add(ParameterSpace.kSystemNvmMemory);
                break;
            case RAM:
                // Read RAM
                steplist.add(ParameterSpace.kActiveMemory);
                steplist.add(ParameterSpace.kSystemActiveMemory);
                break;
            default:
                throw new RuntimeException();
        }

        ReadParametersBlocking(steplist);
    }
    /// <summary>
    /// Read parameters
    /// </summary>
    /// <param name="steplist"></param>
    /// <param name="progress"></param>
    /// <returns></returns>
    private void ReadParametersBlocking(List<ParameterSpace> steplist) throws ArkException, InterruptedException {
        for (int i = 0; i < steplist.size(); i++)
        {
            var step = steplist.get(i);
            var monitor = product.beginReadParameters(step);
            int lastreportedpr = 0;

            while (!monitor.isIsFinished())
            {
                // wait
                wait(50);
                var maxsteps = monitor.getProgressMaximum();
                var pr = monitor.getProgressValue();
                if (maxsteps > 0)
                {
                    if (lastreportedpr != pr)
                    {
                        var diff = pr - lastreportedpr;
                        lastreportedpr = pr;
                        int progress = (int)((((double)pr / maxsteps) * ((double)100 / steplist.size())) + ((double)i * 100 / steplist.size()));
                        Log.d(TAG, "progress: " + progress);
                    }
                }
            }
            monitor.getResult(); // will throw error if needed
        }
    }

    private boolean WaitUntilFinished(AsyncResult asyncResult) throws Exception {
        // This helper function will monitor the AsyncResult instance returned by all
        // SDK asynchronous API calls (ones that are prefixed with "begin"). It will wait
        // until the AsyncResult indicates that the API call has completed and that the
        // progress value increments.

        int timeOut;
        int sleep = 50; //ms
        boolean isFinished = false;
        int progress = 0;
        int previous_progress = 0;
        int print_progress = 0;
        int initial_timeout = 60000; //ms -> 60 seconds

        timeOut = initial_timeout;

        Log.i(TAG, "WaitUntilFinished Async call started.  Waiting to finished...");
        while (!isFinished && (timeOut > 0)) {
            isFinished = asyncResult.isIsFinished();
            progress = asyncResult.getProgressValue();
            Thread.sleep(sleep);

            if (progress >= print_progress + 5) {
                Log.i(TAG, "WaitUntilFinished Progress: " + progress);
                print_progress = progress;
            }

            // Decrement the timeout only if we are not making progress.
            // If the progress bar is moving then reset the timeout.
            // We need the way we handle the timeout to be a bit dynamic to account
            // for some programmers that are much slower than others
            timeOut = (progress > previous_progress) ? initial_timeout : timeOut - sleep;
            previous_progress = progress;
        }

        // Once an asynchronous call has completed its progress value will always be 100
        try {
            asyncResult.getResult();
        }
        catch  ( ArkException e) {
            Log.i(TAG, e.getMessage());
            throw e;
        }
        progress = asyncResult.getProgressValue();


        Log.i(TAG, "WaitUntilFinished Async call finished, " + progress);
        return isFinished;
    }

}