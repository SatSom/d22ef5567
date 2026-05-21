package com.pec.cubes.HA;


import android.annotation.SuppressLint;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.ark.ArkException;
import com.ark.Library;
import com.ark.ProductManager;
import com.clj.fastble.BleManager;
import com.clj.fastble.callback.BleScanCallback;
import com.clj.fastble.data.BleDevice;
import com.clj.fastble.scan.BleScanRuleConfig;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.onsemi.androidble.BleUtil;
import com.pec.cubes.Interfaces.ConnectionDeviceCallback;
import com.pec.cubes.R;
import com.pec.cubes.Utils.EventsHadlers.EventReceiver;
import com.pec.cubes.Utils.SDKEventManager;
import com.pec.cubes.Utils.SDKSUtils;
import com.pec.cubes.devices.DeviceData;
import com.pec.cubes.devices.HA_ItemModel;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;

import android.bluetooth.BluetoothAdapter;
import android.widget.Toast;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Observer;


@SuppressLint("MissingPermission")
public class DeviceManager {

    // Ezairo var:
    private static ProductManager productManager;
    private static Library ezairoLib;

    private final String TAG = DeviceManager.class.getName();
    private static final String PREF_NAME = "DevicePreferences";
    private static final String KEY_DEVICE_LIST = "ha_item_list";

    private static DeviceManager instance;
    private final Gson gson;
    private ArrayList<HA_ItemModel> itemList;
    private int idConnection = -1;
    private ArrayList<HA_Model> modelList;

    /**
     * Safe defaults returned by the *Live() accessors when there is no
     * connected pair yet (idConnection == -1, or out of range). Without these
     * the accessors did getItems().get(-1) and crashed with
     * IndexOutOfBoundsException the moment a fragment (e.g. MuteFragment via
     * SharedViewModel.bindToDevices) observed them before a pair connected.
     */
    private static final MutableLiveData<Integer> DEFAULT_VOLUME    = new MutableLiveData<>(-1);
    private static final MutableLiveData<Boolean> DEFAULT_CONNECTED  = new MutableLiveData<>(false);
    private static final MutableLiveData<Double>  DEFAULT_BATTERY    = new MutableLiveData<>(0.0);
    private static final MutableLiveData<Integer> DEFAULT_MEMORY     = new MutableLiveData<>(-1);

    /** True only when idConnection points at a real entry in the item list. */
    private boolean hasValidConnection() {
        return idConnection >= 0 && idConnection < getItems().size();
    }

    /**
     * The active item id. Drives which HA_ItemModel's per-side LiveData the
     * *Live() accessors return - so SharedViewModel.bindToDevices (which is
     * called once and snapshots the LiveData refs) needs this set BEFORE
     * HomeFragment / MuteFragment / VolumeSplitFragment is opened. Otherwise
     * bindToDevices captures DEFAULT_CONNECTED/DEFAULT_VOLUME forever and
     * the UI is dashed + sliders grayed.
     *
     * softConnect() already sets this at line ~347 once a tap completes.
     * The other path that needs it is the DeviceListFragment click handler's
     * "item already connected" immediate-navigate branch (taken right after
     * a fresh pair, when createModelAndItem set item.setConnected(true)).
     */
    public void setIdConnection(int id) {
        this.idConnection = id;
    }


    // سازنده خصوصی برای جلوگیری از نمونه‌سازی مستقیم
    private DeviceManager() {
        gson = new GsonBuilder()
                .registerTypeAdapter(EventReceiver.class, new EventReceiverAdapter())
                .create();

        itemList = new ArrayList<>();
        modelList = new ArrayList<>();
    }

    // متد برای دسترسی به نمونه Singleton
    public static synchronized DeviceManager getInstance() {
        if (instance == null) {
            instance = new DeviceManager();
        }
        return instance;
    }

    public static Library getEzairoLib() {
        return ezairoLib;
    }

    public static ProductManager getProductManager() {
        return productManager;
    }

    /** Idempotency guard for firstTimeInitialisation. Both SplashActivity and
     *  MainActivity now call into it; the second caller no-ops. Without this
     *  loadFromPrefs would build itemList twice (loadItems appends without
     *  clearing) and we'd end up with duplicate HA_ItemModels. */
    private static volatile boolean firstTimeInitDone = false;

    public synchronized void firstTimeInitialisation(Context context) {
        if (firstTimeInitDone) return;
        firstTimeInitDone = true;
        BleUtil.BleManager_Init(context);
        SDKSUtils.instance().extractLib(context);
        productManager = SDKSUtils.instance().getProductManager();
        ezairoLib = SDKSUtils.instance().getLibrary();
        Log.d(TAG, "Initialized device manager ");
        try {
            SDKEventManager.instance().setProductManager(productManager);
            SDKEventManager.instance().execute();
        } catch (ArkException e) {
            Log.e(TAG, "SDK event manager failed to start: " + e.getMessage());
        }

        loadFromPrefs(context);
    }

    boolean isSavedAddress(String mac)
    {
        if (modelList.isEmpty()) return false;

        for (int i = 0; i < modelList.size(); i++)
        {
            if (modelList.get(i).getLeftMacAddress().equals(mac) || modelList.get(i).getRightMacAddress().equals(mac))
                return true;
        }
        return false;
    }

    // دریافت لیست دستگاه‌ها از SharedPreferences
    private void loadFromPrefs(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String json = prefs.getString(KEY_DEVICE_LIST, null);
        if (json != null) {
            Type type = new TypeToken<List<HA_Model>>() {}.getType();
            List<HA_Model> listModel = gson.fromJson(json, type);

            modelList.clear();
            if (listModel != null && !listModel.isEmpty()) {
                // Collapse duplicates already persisted from earlier runs (before
                // HA_Model.equals existed) so a wiped/old prefs file with many
                // repeated Q30/Q10 entries doesn't reload as a long dup list.
                int sizeBefore = listModel.size();
                java.util.LinkedHashSet<HA_Model> seen = new java.util.LinkedHashSet<>(listModel);
                modelList.addAll(seen);
                if (seen.size() != sizeBefore) {
                    android.util.Log.d("DeviceManager",
                            "loadFromPrefs collapsed " + sizeBefore + " entries to " + seen.size());
                    saveToPrefs(context);
                }
            }
            loadItems();
        }
    }

    // ذخیره لیست دستگاه‌ها در SharedPreferences
    private void saveToPrefs(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        String json = gson.toJson(modelList);
        editor.putString(KEY_DEVICE_LIST, json);
        editor.apply();
    }

    private void loadItems()
    {
        for (int i = 0; i < modelList.size(); ++i)
        {
            HA_ItemModel newHA = new HA_ItemModel(i
                    , modelList.get(i).getModelName()
                    , new Device(modelList.get(i).getLeftDeviceData())
                    , new Device(modelList.get(i).getRightDeviceData()));
            itemList.add(newHA);
        }
    }

    public ArrayList<HA_ItemModel> getItems() {
        return itemList;
    }

    public ArrayList<HA_Model> getModels() {
        return modelList;
    }

    /**
     * Re-trigger adaptor.connect() on every Device for every saved item.
     * Used by BleSyncService when the BT adapter cycles or an ACL_CONNECTED
     * lands for one of our MACs - we want to chase the OS's own auto-reconnect
     * so the user doesn't pay a fresh ~7 s GATT discovery on next app open.
     */
    /**
     * Callback for {@link #awaitItemFullyReady}. {@link #onReady()} fires
     * once both sides of the paired item have populated all four readiness
     * signals (connected, battery, volume, memory). {@link #onTimeout(String)}
     * fires if the timeout elapses first; the missing-signals string is
     * human-readable for surfacing in toasts/logs.
     */
    public interface ReadyCallback {
        void onReady();
        void onTimeout(String missing);
    }

    /**
     * Block (asynchronously) until both Devices of the given {@link HA_ItemModel}
     * report fully initialised: connected + battery > 0 + volume >= 0 +
     * memory >= 0, both sides. Used by the first-pair flow so the
     * "Searching..." dialog doesn't dismiss until the user can actually
     * control both aids - the previous behaviour returned PARTIAL_SUCCESS
     * the moment one side was up and let the user into HomeFragment with
     * the other side still mid-handshake.
     *
     * <p>Observers are registered on the main thread via
     * {@code observeForever} and removed once either path resolves. A
     * one-shot timer enforces the timeout. Idempotent against multiple
     * resolutions via the {@code resolved} AtomicBoolean.
     */
    public void awaitItemFullyReady(HA_ItemModel item, long timeoutMs, ReadyCallback callback) {
        if (item == null || item.getLeftDevice() == null || item.getRightDevice() == null) {
            callback.onTimeout("item or its devices were null");
            return;
        }
        final Device left = item.getLeftDevice();
        final Device right = item.getRightDevice();
        final Handler handler = new Handler(Looper.getMainLooper());
        final AtomicBoolean resolved = new AtomicBoolean(false);

        // Holders so the cleanup closure can reach the observers even though
        // we initialise them inside the main-thread post below.
        @SuppressWarnings("unchecked")
        final Observer<Boolean>[] connObs   = new Observer[2];
        @SuppressWarnings("unchecked")
        final Observer<Double>[]  battObs   = new Observer[2];
        @SuppressWarnings("unchecked")
        final Observer<Integer>[] volObs    = new Observer[2];
        @SuppressWarnings("unchecked")
        final Observer<Integer>[] memObs    = new Observer[2];

        final Runnable cleanup = () -> {
            try { if (connObs[0] != null) left .getConnectionStatus().removeObserver(connObs[0]); } catch (Exception ignored) {}
            try { if (connObs[1] != null) right.getConnectionStatus().removeObserver(connObs[1]); } catch (Exception ignored) {}
            try { if (battObs[0] != null) left .getBatteryLevel()    .removeObserver(battObs[0]); } catch (Exception ignored) {}
            try { if (battObs[1] != null) right.getBatteryLevel()    .removeObserver(battObs[1]); } catch (Exception ignored) {}
            try { if (volObs [0] != null) left .getVolumeLive()      .removeObserver(volObs [0]); } catch (Exception ignored) {}
            try { if (volObs [1] != null) right.getVolumeLive()      .removeObserver(volObs [1]); } catch (Exception ignored) {}
            try { if (memObs [0] != null) left .getMemoryLive()      .removeObserver(memObs [0]); } catch (Exception ignored) {}
            try { if (memObs [1] != null) right.getMemoryLive()      .removeObserver(memObs [1]); } catch (Exception ignored) {}
        };

        // Snapshot util - format a per-side line for logs / timeout report.
        final java.util.function.Function<Device, String> snapshot = d -> {
            Boolean c = d.getConnectionStatus().getValue();
            Double  b = d.getBatteryLevel().getValue();
            Integer v = d.getVolumeLive().getValue();
            Integer m = d.getMemoryLive().getValue();
            return d.getDeviceData().getSide() + "{conn=" + c + " bat=" + b + " vol=" + v + " mem=" + m + "}";
        };

        final Runnable check = () -> {
            if (resolved.get()) return;
            boolean leftReady = Boolean.TRUE.equals(left.getConnectionStatus().getValue())
                    && left.getBatteryLevel().getValue() != null && left.getBatteryLevel().getValue() > 0
                    && left.getVolumeLive().getValue()   != null && left.getVolumeLive().getValue()   >= 0
                    && left.getMemoryLive().getValue()   != null && left.getMemoryLive().getValue()   >= 0;
            boolean rightReady = Boolean.TRUE.equals(right.getConnectionStatus().getValue())
                    && right.getBatteryLevel().getValue() != null && right.getBatteryLevel().getValue() > 0
                    && right.getVolumeLive().getValue()   != null && right.getVolumeLive().getValue()   >= 0
                    && right.getMemoryLive().getValue()   != null && right.getMemoryLive().getValue()   >= 0;
            if (leftReady && rightReady && resolved.compareAndSet(false, true)) {
                Log.i(TAG, "awaitItemFullyReady READY " + snapshot.apply(left) + " " + snapshot.apply(right));
                cleanup.run();
                callback.onReady();
            }
        };

        final Runnable timeoutR = () -> {
            if (resolved.compareAndSet(false, true)) {
                String state = snapshot.apply(left) + " " + snapshot.apply(right);
                Log.w(TAG, "awaitItemFullyReady TIMEOUT after " + timeoutMs + "ms: " + state);
                cleanup.run();
                callback.onTimeout(state);
            }
        };

        handler.post(() -> {
            connObs[0] = v -> check.run();
            connObs[1] = v -> check.run();
            battObs[0] = v -> check.run();
            battObs[1] = v -> check.run();
            volObs [0] = v -> check.run();
            volObs [1] = v -> check.run();
            memObs [0] = v -> check.run();
            memObs [1] = v -> check.run();

            left .getConnectionStatus().observeForever(connObs[0]);
            right.getConnectionStatus().observeForever(connObs[1]);
            left .getBatteryLevel()    .observeForever(battObs[0]);
            right.getBatteryLevel()    .observeForever(battObs[1]);
            left .getVolumeLive()      .observeForever(volObs [0]);
            right.getVolumeLive()      .observeForever(volObs [1]);
            left .getMemoryLive()      .observeForever(memObs [0]);
            right.getMemoryLive()      .observeForever(memObs [1]);

            // One eager check in case the LiveData were already populated
            // by warm-init before this helper was called.
            check.run();
            handler.postDelayed(timeoutR, timeoutMs);
        });
    }

    public void reconnectAllSaved() {
        if (itemList == null || itemList.isEmpty()) return;
        Log.d(TAG, "reconnectAllSaved (" + itemList.size() + " item(s))");
        for (HA_ItemModel item : itemList) {
            if (item.getLeftDevice()  != null) item.getLeftDevice().reconnect();
            if (item.getRightDevice() != null) item.getRightDevice().reconnect();
        }
    }

    /**
     * Reconnect the Device whose MAC matches the argument, if any. Used by
     * the BleSyncService's ACL_CONNECTED broadcast hook so we can race the
     * SDK adaptor up as soon as the OS reports the BLE link is back.
     */
    public void reconnectIfSaved(String mac) {
        if (mac == null || itemList == null) return;
        for (HA_ItemModel item : itemList) {
            Device l = item.getLeftDevice();
            Device r = item.getRightDevice();
            if (l != null && l.getDeviceData() != null
                    && mac.equalsIgnoreCase(l.getDeviceData().getAddress())) {
                l.reconnect();
            }
            if (r != null && r.getDeviceData() != null
                    && mac.equalsIgnoreCase(r.getDeviceData().getAddress())) {
                r.reconnect();
            }
        }
    }

    /**
     * Pre-warm the SDK connection for every saved item on a background thread.
     * Called once from MainActivity.onCreate so by the time the user has gone
     * past the splash screen and reached the list, much of the
     * adaptor.connect() + verifyConnect() chain has already run. When the user
     * taps a row softConnect's device.init() becomes a no-op (initStarted
     * guard) and softConnect2LIB sees Device.isConnected already true via
     * setConnectionListener's race-fix, completing the future immediately.
     *
     * Safe-fail: if aids are off / out of range, adaptor.connect throws
     * inside the async block; the failure is logged inside Device and the
     * user still has the normal softConnect path on tap.
     */
    public void warmInitSavedPair(Context context) {
        if (itemList == null || itemList.isEmpty()) return;
        Log.d(TAG, "warmInitSavedPair: pre-warming " + itemList.size() + " saved item(s)");
        CompletableFuture.runAsync(() -> {
            for (HA_ItemModel item : itemList) {
                try {
                    Device left = item.getLeftDevice();
                    Device right = item.getRightDevice();
                    if (left != null) left.init();
                    if (right != null) right.init();
                } catch (Exception e) {
                    Log.w(TAG, "warmInitSavedPair: skipping item due to " + e.getMessage());
                }
            }
        });
    }


    // حذف دستگاه با index از لیست
    /*public void removeDeviceByIndex(Context context, int index) {// TODO modify
        loadFromPrefs(context); // بارگذاری لیست در صورت نیاز
        if (index >= 0 && index < modelList.size()) {
            modelList.remove(index);
            saveToPrefs(context); // ذخیره لیست به‌روزرسانی‌شده
        } else {
            throw new IndexOutOfBoundsException("Invalid index: " + index);
        }
    }

    // پاک کردن لیست دستگاه‌ها
    public void clearDevices(Context context) {
        loadFromPrefs(context); // بارگذاری لیست در صورت نیاز
        modelList.clear();
        saveToPrefs(context); // ذخیره لیست خالی
    }*/

    public void disconnectAllExcept(int hearingAidPosition)
    {
        for (int i = 0; i < DeviceManager.getInstance().getItems().size(); ++i)
            if (i != hearingAidPosition)
            {
                getItems().get(i).getLeftDevice().toDisconnectDevice();
                getItems().get(i).getRightDevice().toDisconnectDevice();
            }
    }

    private Device getNewDeviceFromMacWithSide(Context context, String macAddress, String pAddress, DeviceData.Side side, String serial)
    {
        Device newDevice = null;
        newDevice = new Device(new DeviceData(macAddress, pAddress, side, serial));
        return newDevice;
    }

    // macAddress is for a device that around the mobile and pairedMacAddress maybe not!
    private Device getNewDeviceFromMac(Context context, String macAddress, String pAddress)
    {
        Device newDevice = null;
        if (isCentralDevice(context, macAddress))
            newDevice = new Device(new DeviceData(macAddress, pAddress, DeviceData.Side.CENTRAL_LEFT, ""));
        else
            newDevice = new Device(new DeviceData(macAddress, pAddress, DeviceData.Side.PERIPHERAL_RIGHT, ""));
        return newDevice;
    }

    private boolean isCentralDevice(Context context, String macAddress)
    {
        BluetoothAdapter bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
        BluetoothDevice bluetoothDevice = bluetoothAdapter.getRemoteDevice(macAddress);
        String name = bluetoothDevice.getName();
        return name.equals(context.getString(R.string.ha_central_name));
    }

    private Device getSavedDeviceByMac(String macAddress) {
        for (HA_Model model : modelList) {// TODO fix create device from deviceData if needed
            if (model.getLeftDeviceData().getAddress().equals(macAddress))
                return new Device(model.getLeftDeviceData());
            if (model.getRightDeviceData().getAddress().equals(macAddress))
                return new Device(model.getRightDeviceData());
        }
        return null;
    }

    // افزودن دستگاه به لیست
    private void addModel_Item(Context context, HA_Model newModel, HA_ItemModel newItemModel) {

        // جلوگیری از افزودن دستگاه تکراری
        for (HA_Model _model : modelList)
            if (_model.equals(newModel)) return;

        modelList.add(newModel);
        itemList.add(newItemModel);
        saveToPrefs(context);
    }

    private ArrayList<String> getSavedMacs(Context context)
    {
        ArrayList<String> macs = new ArrayList<>();
        for (HA_Model d : modelList)
        {
            macs.add(d.getLeftDeviceData().getAddress());
            macs.add(d.getRightDeviceData().getAddress());
        }
        return macs;
    }
    private ArrayList<String> getMacsOfBounded_BTDevices(Context context) {
        Set<BluetoothDevice> pairedDevices = BleManager.getInstance().getBluetoothAdapter().getBondedDevices();
        ArrayList<String> macs = new ArrayList<>();

        for (BluetoothDevice device : pairedDevices) {
            String deviceName = device.getName();

            if (deviceName.equals(context.getString(R.string.ha_central_name)) ||
                    deviceName.equals(context.getString(R.string.ha_peripheral_name)))
            {
                macs.add(device.getAddress());
            }
        }
        return macs;
    }

    public CompletableFuture<ConnectionStatus> softConnect(Context context, HA_ItemModel item) {
        return CompletableFuture.supplyAsync(() -> {

            try {
                // Stage 5: skip connect2BT (FastBLE 10s+ connect) when the OS
                // already considers the MAC GATT-connected in this process -
                // e.g. warm-init in MainActivity.onCreate opened the SDK's
                // CommunicationAdaptor which uses BluetoothGatt under the
                // hood, so the MAC shows up in
                // BluetoothManager.getConnectedDevices(GATT). connect2BT in
                // that case is a no-op cost; skipping it drops warm tap from
                // ~7 s to ~1 s. If the OS doesn't show the MAC, fall through
                // to connect2BT as before.
                java.util.HashSet<String> osLiveMacs = new java.util.HashSet<>();
                try {
                    BluetoothManager btMgr = (BluetoothManager)
                            context.getSystemService(Context.BLUETOOTH_SERVICE);
                    if (btMgr != null) {
                        for (BluetoothDevice d : btMgr.getConnectedDevices(BluetoothProfile.GATT)) {
                            if (d.getAddress() != null)
                                osLiveMacs.add(d.getAddress().toUpperCase());
                        }
                    }
                } catch (SecurityException | IllegalStateException e) {
                    Log.w(TAG, "softConnect: OS GATT list unavailable: " + e.getMessage());
                }

                String leftMac  = item.getLeftDevice().getDeviceData().getAddress();
                String rightMac = item.getRightDevice().getDeviceData().getAddress();

                boolean connLeft  = osLiveMacs.contains(leftMac.toUpperCase())
                        || connect2BT(leftMac);
                boolean connRight = osLiveMacs.contains(rightMac.toUpperCase())
                        || connect2BT(rightMac);

                Log.d(TAG, leftMac + ", " + connLeft + ", " + connRight
                        + " (osLive=" + osLiveMacs + ")");

                if (!connRight && !connLeft) return ConnectionStatus.NOT_CONNECTED;
                if (connLeft)
                {
                    item.getLeftDevice().init();
                    connLeft = softConnect2LIB(item.getLeftDevice(), context);
                }

                if (connRight)
                {
                    item.getRightDevice().init();
                    connRight = softConnect2LIB(item.getRightDevice(), context);
                }

                idConnection = item.getId();

                if (!connRight && !connLeft) return ConnectionStatus.NOT_CONNECTED;
                else if (!connRight && connLeft) return ConnectionStatus.PARTIAL_SUCCESS;
                else if (connRight && !connLeft) return ConnectionStatus.PARTIAL_SUCCESS;
                else return ConnectionStatus.CONNECTED;

            } catch (ExecutionException | InterruptedException | TimeoutException e) {
                item.getLeftDevice().toDisconnectDevice();
                item.getRightDevice().toDisconnectDevice();
                ConnectionManager.getInstance().disconnect();
                Log.e(TAG, "My Error soft connecting to device " + "mac" + ": " + e.getMessage());
                return ConnectionStatus.NOT_CONNECTED;
            }
        });
    }

    private  boolean softConnect2LIB(Device device, Context context) throws ExecutionException, InterruptedException, TimeoutException {
        CompletableFuture<Boolean> future = new CompletableFuture<>();
        device.setConnectionListener(new ConnectionDeviceCallback() {
            @Override
            public void onSuccess() {
                new Handler(Looper.getMainLooper()).post(() ->
                        Toast.makeText(context, device.getDeviceData().getSide() + " .: connected :."/*"msg: ok"*/, Toast.LENGTH_SHORT).show()
                );
                // Was: future.complete(true) - fires at kConnected, before
                // post-connect reads have populated volume/memory LiveData,
                // which caused the dashes-on-first-pair symptom. Both
                // whenConnected (saved aids) and verifyConnect (new aids)
                // now fire onDeepSuccess once their reads finish.
            }

            @Override
            public void onDeepSuccess() {
                future.complete(true);
            }

            @Override
            public void onFailure(String errorMessage) {
                new Handler(Looper.getMainLooper()).post(() ->
                        Toast.makeText(context, "soft msg: " + errorMessage, Toast.LENGTH_SHORT).show()
                );
                future.complete(false);
            }
        });

        return future.get(61, TimeUnit.SECONDS);
    }

    public CompletableFuture<ConnectionStatus> connectToFirstHearingAids(Context context) {

        return CompletableFuture.supplyAsync(() -> {
            ConnectionStatus result = ConnectionStatus.NOT_CONNECTED;

            // بررسی دستگاه‌های ذخیره شده
//            ArrayList<String> savedMacs = getSavedMacs(context);
//            result = canConnect(context, savedMacs);
//            if (result != ConnectionStatus.NOT_CONNECTED) return result;

//            Log.d(TAG, "not in saved");

            // بررسی دستگاه‌های جفت شده بلوتوث
            ArrayList<String> boundedDevicesMac = getMacsOfBounded_BTDevices(context);
            Log.d(TAG, "boundedDevicesMac: " + boundedDevicesMac);
            result = canConnectNewDevices(context, boundedDevicesMac);

//            if (result != ConnectionStatus.NOT_CONNECTED) return result;

            Log.d(TAG, "result: " + result);

            // جستجو برای دستگاه‌های جدید
            /*try {
                ArrayList<String> foundMacs = getMacsOfDevicesScan(context).get(5, TimeUnit.SECONDS);
                Log.d(TAG, "scan bt devices");
                result = canConnect(context, foundMacs);
                return result;
            } catch (Exception e) {
                Log.e(TAG, "Error during device scan: " + e.getMessage());
//                return ConnectionStatus.NOT_CONNECTED;
                return ConnectionStatus.NOT_CONNECTED;
            }*/
            return result;
        });
    }

    private ConnectionStatus canConnectNewDevices(Context context, ArrayList<String> macAddresses) {
        Device device1 = null, device2 = null;

        try {
            return connectUnsavedMacs(context, macAddresses, device1, device2);
        } catch (ExecutionException | TimeoutException | InterruptedException e) {
            if (device1 != null) device1.toDisconnectDevice();
            if (device2 != null) device2.toDisconnectDevice();
            ConnectionManager.getInstance().disconnect();
            Log.e(TAG, "My Error connecting to device " + macAddresses + ": " + e.getMessage());
            return ConnectionStatus.NOT_CONNECTED;
        }
    }

    private ConnectionStatus connectUnsavedMacs(Context context, ArrayList<String> macAddresses, Device device1, Device device2)
            throws ExecutionException, InterruptedException, TimeoutException
    {
        for (String mac : macAddresses)
        {
            if (isSavedAddress(mac)) continue;

            if (!connect2BT(mac)) continue;

            device1 = getNewDeviceFromMac(context, mac, "");
            device1.init();
            if (!connect2LIB(device1, context)) continue; // اگر واقعی هم نشد، برو سراغ بعدی

            String peerMac = device1.getDeviceData().getPeerAddress();
            if (peerMac != null && !peerMac.isEmpty())
            {
                if (connect2BT(peerMac))
                {
                    device2 = getNewDeviceFromMac(context, peerMac, mac);
                    device2.init();

                    if (!connect2LIB(device2, context))
                    {
                        createModelAndItem(context, modelList.size(), device1, device2);
                        return ConnectionStatus.PARTIAL_SUCCESS;
                    }

                    createModelAndItem(context, modelList.size(), device1, device2);
                    return ConnectionStatus.CONNECTED;
                } else {
                    device2 = getNewDeviceFromMac(context, peerMac, mac);
                    createModelAndItem(context, modelList.size(), device1, device2);

                    return ConnectionStatus.PARTIAL_SUCCESS;
                }
            } else {
                device1.toDisconnectDevice();
                ConnectionManager.getInstance().disconnect();
                continue;//return ConnectionStatus.NOT_CONNECTED;
            }
        }
        return ConnectionStatus.NOT_CONNECTED;
    }

    public boolean connect2BT(String mac) throws ExecutionException, InterruptedException, TimeoutException {
        return ConnectionManager.getInstance().toConnect(mac).get(35, TimeUnit.SECONDS);
    }

    private  boolean connect2LIB(Device device, Context context) throws ExecutionException, InterruptedException, TimeoutException {
        CompletableFuture<Boolean> future = new CompletableFuture<>();
        device.setConnectionListener(new ConnectionDeviceCallback() {
            @Override
            public void onSuccess() {

            }

            @Override
            public void onDeepSuccess() {
                new Handler(Looper.getMainLooper()).post(() ->
                        Toast.makeText(context, "msg: ok", Toast.LENGTH_SHORT).show()
                );
                future.complete(true);
            }

            @Override
            public void onFailure(String errorMessage) {
                new Handler(Looper.getMainLooper()).post(() ->
                        Toast.makeText(context, "msg: " + errorMessage, Toast.LENGTH_SHORT).show()
                );
                future.complete(false);
            }
        });

        Log.v(TAG, "real ok");
//        device.toConnectDevice(); // شروع اتصال واقعی
        return future.get(65, TimeUnit.SECONDS);
    }

    private void createModelAndItem(Context context, int id, Device device1, Device device2) {
        HA_ItemModel newHA_Itemmodel = new HA_ItemModel(id,"Q10", device1, device2);
        newHA_Itemmodel.setConnected(true);
        HA_Model newHA_model = new HA_Model(modelList.size(), "Q10", device1.getDeviceData(), device2.getDeviceData());

        if (modelList.size() > 1)
        {
            itemList.get(modelList.size() -1).setConnected(false);
            itemList.get(modelList.size() -1).getLeftDevice().toDisconnectDevice();
            itemList.get(modelList.size() -1).getRightDevice().toDisconnectDevice();
        }

        addModel_Item(context, newHA_model, newHA_Itemmodel);
    }

    /**
     * Debug-only switch for the hardcoded fake Q30 demo pair below. The MACs
     * here (60:C0:BF:AF:17:7A + placeholder 02:00:00:00:00:00) are invented
     * test data, NOT real hardware, and createModelAndItemQ30 was being called
     * unconditionally from DevicesFragment.onCreateView every time the screen
     * opened — so a fake "Q30" always appeared in the list regardless of which
     * real aids were present. Left in place (reversible) but off by default;
     * flip to true only for offline UI testing without hardware.
     */
    public static final boolean DEBUG_INJECT_FAKE_Q30 = false;

    public void createModelAndItemQ30(Context context) {

        if (!DEBUG_INJECT_FAKE_Q30) return;

        Log.d(TAG, "0--createModelAndItemQ30");
        if (isSavedAddress("60:C0:BF:AF:17:7A")) return;

        Log.d(TAG, "1--createModelAndItemQ30");

        Device device1 = getNewDeviceFromMacWithSide(context, "60:C0:BF:AF:17:7A", "02:00:00:00:00:00", DeviceData.Side.CENTRAL_LEFT, "2511A001");
        Device device2 = getNewDeviceFromMacWithSide(context, "02:00:00:00:00:00", "60:C0:BF:AF:17:7A", DeviceData.Side.PERIPHERAL_RIGHT, "2511A002");

        HA_ItemModel newHA_Itemmodel = new HA_ItemModel(modelList.size(),"Q30", device1, device2);
        newHA_Itemmodel.setConnected(false);
        HA_Model newHA_model = new HA_Model(modelList.size(), "Q30", device1.getDeviceData(), device2.getDeviceData());

        addModel_Item(context, newHA_model, newHA_Itemmodel);
    }

    public LiveData<Integer> leftVolumeLive() {
        if (!hasValidConnection()) return DEFAULT_VOLUME;
        return getItems().get(idConnection).getLeftDevice().getVolumeLive();
    }
    public LiveData<Integer> rightVolumeLive() {
        if (!hasValidConnection()) return DEFAULT_VOLUME;
        return getItems().get(idConnection).getRightDevice().getVolumeLive();
    }
    public LiveData<Boolean> leftConnectedLive() {
        if (!hasValidConnection()) return DEFAULT_CONNECTED;
        return getItems().get(idConnection).getLeftDevice().getConnectionStatus();
    }
    public LiveData<Boolean> rightConnectedLive() {
        if (!hasValidConnection()) return DEFAULT_CONNECTED;
        return getItems().get(idConnection).getRightDevice().getConnectionStatus();
    }

    public LiveData<Double> leftBatteryLive() {
        if (!hasValidConnection()) return DEFAULT_BATTERY;
        return getItems().get(idConnection).getLeftDevice().getBatteryLevel();
    }
    public LiveData<Double> rightBatteryLive() {
        if (!hasValidConnection()) return DEFAULT_BATTERY;
        return getItems().get(idConnection).getRightDevice().getBatteryLevel();
    }

    public LiveData<Integer> leftMemoryLive() {
        if (!hasValidConnection()) return DEFAULT_MEMORY;
        return getItems().get(idConnection).getLeftDevice().getMemoryLive();
    }
    public LiveData<Integer> rightMemoryLive() {
        if (!hasValidConnection()) return DEFAULT_MEMORY;
        return getItems().get(idConnection).getRightDevice().getMemoryLive();
    }

    public LiveData<Integer> leftMemoryECLive() {
        if (!hasValidConnection()) return DEFAULT_MEMORY;
        return getItems().get(idConnection).getLeftDevice().getMemoryECLive();
    }
    public LiveData<Integer> rightMemoryECLive() {
        if (!hasValidConnection()) return DEFAULT_MEMORY;
        return getItems().get(idConnection).getRightDevice().getMemoryECLive();
    }


    /*
    public int getVolumeHA_left()
    {
        return getItems().get(idConnection).getLeftDevice().getVolume();
    }
    public int getVolumeHA_right()
    {
        return getItems().get(idConnection).getRightDevice().getVolume();
    }
    */
    public boolean setVolumeHA_left(int value)
    {
        return getItems().get(idConnection).getLeftDevice().setVolume(value);
    }
    public boolean setVolumeHA_right(int value)
    {
        return getItems().get(idConnection).getRightDevice().setVolume(value);
    }

    public boolean setMemory_left(int value)
    {
        return getItems().get(idConnection).getLeftDevice().setMemory(value);
    }
    public boolean setMemory_right(int value)
    {
        return getItems().get(idConnection).getRightDevice().setMemory(value);
    }

    private ConnectionStatus connectSavedMacs(Context context, ArrayList<String> macAddresses, Device device1, Device device2, AtomicBoolean deviceConnection)
            throws ExecutionException, InterruptedException, TimeoutException {
        for (String mac : macAddresses)
        {
            device1 = getSavedDeviceByMac(mac);
            if (!connect2BT(mac)) continue;

            // in saved data
            deviceConnection.set(connect2LIB(device1, context));
            if (!deviceConnection.get()) continue;

            String peerMac = device1.getDeviceData().getPeerAddress();
            if (peerMac != null && !peerMac.isEmpty()) {

                if (connect2BT(peerMac)) {
                    device2 = getSavedDeviceByMac(peerMac);

                    if (device2 == null) return ConnectionStatus.PARTIAL_SUCCESS;

                    deviceConnection.set(connect2LIB(device2, context));
                    if (!deviceConnection.get()) return ConnectionStatus.PARTIAL_SUCCESS;

                    return ConnectionStatus.CONNECTED;
                } else {
                    return ConnectionStatus.PARTIAL_SUCCESS;
                }
            } else {
                return ConnectionStatus.PARTIAL_SUCCESS;
            }
        }
        return ConnectionStatus.NOT_CONNECTED;
    }


    public CompletableFuture<ConnectionStatus> newScan(Context context) {
        CompletableFuture<ConnectionStatus> future = new CompletableFuture<>();

        ArrayList<String> macs = new ArrayList<>();
        BleScanRuleConfig scanRuleConfig = new BleScanRuleConfig.Builder()
                .setAutoConnect(false)
                .setScanTimeOut(2000)
                .build();
        BleManager.getInstance().initScanRule(scanRuleConfig);

        BleManager.getInstance().scan(new BleScanCallback() {
            @Override
            public void onScanStarted(boolean success) {
                if (!success) {
                    future.complete(ConnectionStatus.NOT_CONNECTED);
                }
            }

            @Override
            public void onScanning(BleDevice bleDevice) { }

            @Override
            public void onScanFinished(List<BleDevice> scanResultList) {
                for (BleDevice b : scanResultList) {
                    if (b != null && b.getName() != null &&
                            (b.getName().equals(context.getString(R.string.ha_central_name)) ||
                                    b.getName().equals(context.getString(R.string.ha_peripheral_name)))) {
                        macs.add(b.getMac());
                    }
                }

                ConnectionStatus result = canConnectNewDevices(context, macs);
                future.complete(result);
            }
        });

        return future;
    }

    private CompletableFuture<ArrayList<String>> getMacsOfDevicesScan(Context context)
    {
        ArrayList<String> macs = new ArrayList<>();
        BleScanRuleConfig scanRuleConfig = new BleScanRuleConfig.Builder()
//                .setServiceUuids(serviceUuids)
//                .setDeviceName(true, names)
//                .setDeviceMac(mac)
                .setAutoConnect(false)
                .setScanTimeOut(2000)
                .build();
        BleManager.getInstance().initScanRule(scanRuleConfig);

        return CompletableFuture.supplyAsync(() -> {
            BleManager.getInstance().scan(new BleScanCallback() {
                @Override
                public void onScanStarted(boolean success) {        }
                @Override
                public void onScanning(BleDevice bleDevice) {        }
                @Override
                public void onScanFinished(List<BleDevice> scanResultList) {
                    for (var b : scanResultList)
                        if (b != null && b.getName() != null &&
                                (b.getName().equals(context.getString(R.string.ha_central_name)) ||
                                        b.getName().equals(context.getString(R.string.ha_peripheral_name))))
                            macs.add(b.getMac());
                }
            });

            return macs;
        });
    }
    public enum ConnectionStatus {
        CONNECTED,      // اتصال موفق (true)
        NOT_CONNECTED,  // عدم امکان اتصال (false)
        PARTIAL_SUCCESS,// فقط به یکی از دو دستگاه متصل شده (نیمهtrue)
        PARTIAL_FAILURE // متصل به یکی اما در m_devices ذخیره نشده (نیمهfalse)
    }
}

