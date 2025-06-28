package com.pec.cubes.HA;


import android.annotation.SuppressLint;
import android.bluetooth.BluetoothDevice;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.ark.ArkException;
import com.ark.Library;
import com.ark.ProductManager;
import com.clj.fastble.BleManager;
import com.clj.fastble.callback.BleReadCallback;
import com.clj.fastble.callback.BleScanCallback;
import com.clj.fastble.data.BleDevice;
import com.clj.fastble.exception.BleException;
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
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;

import android.bluetooth.BluetoothAdapter;
import android.widget.Toast;

import timber.log.Timber;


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
    private ArrayList<HA_Model> modelList;
    private Runnable deviceUpdateListener;

//    private MutableLiveData<List<HA_Model>> modelsLiveData = new MutableLiveData<>();
//    private Map<String, Device> deviceMap = new HashMap<>();



//    private final List<DeviceStatusListener> listeners;

    // سازنده خصوصی برای جلوگیری از نمونه‌سازی مستقیم
    private DeviceManager() {
//        gson = new Gson();
        gson = new GsonBuilder()
                .registerTypeAdapter(EventReceiver.class, new EventReceiverAdapter())
                .create();

        itemList = new ArrayList<>();
        modelList = new ArrayList<>();
//        listeners = new ArrayList<>();
    }

    // متد برای دسترسی به نمونه Singleton
    public static synchronized DeviceManager getInstance() {
        if (instance == null) {
            instance = new DeviceManager();
        }
        return instance;
    }

//    public interface DeviceStatusListener {
//        void onDeviceUpdated(Device device);
//    }

    public static Library getEzairoLib() {
        return ezairoLib;
    }

    public static ProductManager getProductManager() {
        return productManager;
    }

//    public void addStatusListener(DeviceStatusListener listener) {
//        if (!listeners.contains(listener)) {
//            listeners.add(listener);
//        }
//    }

//    public void removeStatusListener(DeviceStatusListener listener) {
//        listeners.remove(listener);
//    }
//
//    // زمانی که وضعیت باتری تغییر می‌کند
//    public void notifyBatteryChanged(Device device, int newLevel) {
//        for (DeviceStatusListener listener : listeners) {
//            listener.onBatteryLevelChanged(device, newLevel);
//        }
//    }
//
//    // زمانی که اتصال تغییر می‌کند
//    public void notifyConnectionChanged(Device device, boolean isConnected) {
//        for (DeviceStatusListener listener : listeners) {
//            listener.onConnectionChanged(device, isConnected);
//        }
//    }
//    این متدها باید از داخل کلاس Device هنگام تغییر مقدارها فراخوانی بشن.



    // ========= Public API ===========
    public void firstTimeInitialisation(Context context) {
        BleUtil.BleManager_Init(context);
        SDKSUtils.instance().extractLib(context);
        productManager = SDKSUtils.instance().getProductManager();
        ezairoLib = SDKSUtils.instance().getLibrary();
        Log.d(TAG, "Initialized device manager ");
        try {
//            productManager = ProductManager.getInstance();
//            String libraryPath = SDKSUtils.extractAsset(context, "E7160SL.library");
//            ezairoLib = productManager.loadLibraryFromFile(libraryPath);
            SDKEventManager.instance().setProductManager(productManager);
            SDKEventManager.instance().execute();
        } catch (ArkException e) {
            Log.e(TAG, "I can't because of " + e.getMessage());
        }
        onStart();
    }
    private void onStart() {
//        EventBus.registerReceiver(bleAdapterEventEventReceiver, BLEAdapterEvent.class.getName());
    }

    boolean existIntoAddresses(String mac)
    {
        if (modelList.isEmpty()) return false;

        Log.d(TAG, "0-check mac: " + mac);
        Log.d(TAG, "1-check left mac: " + modelList.get(0).getLeftMacAddress());
        Log.d(TAG, "2-check right mac: " + modelList.get(0).getRightMacAddress());
        //? TODO check indices
        return modelList.get(0).getLeftMacAddress().equals(mac) || modelList.get(0).getRightMacAddress().equals(mac);
    }

    // دریافت لیست دستگاه‌ها از SharedPreferences
    public void loadFromPrefs(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String json = prefs.getString(KEY_DEVICE_LIST, null);
        if (json != null) {
            Type type = new TypeToken<List<HA_Model>>() {}.getType();
            List<HA_Model> listModel = gson.fromJson(json, type);

            // بعد از deserialize، Deviceها را دوباره بساز:
           /* for (HA_ItemModel item : listModel) {
                if (item.getLeftDeviceData() != null) {
                    item.setLeftDevice(new Device(item.getLeftDeviceData()));
                }

                if (item.getRightDeviceData() != null) {
                    item.setRightDevice(new Device(item.getRightDeviceData()));
                }
            }*/


            modelList.clear();
            if (listModel != null) {
                modelList.addAll(listModel);
            }
        }
    }

    // ذخیره لیست دستگاه‌ها در SharedPreferences
    public void saveToPrefs(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        String json = gson.toJson(modelList);
        editor.putString(KEY_DEVICE_LIST, json);
        editor.apply();
    }

    public ArrayList<HA_ItemModel> getItems(Context context) {
        if (!itemList.isEmpty())
            return itemList;

        getModels(context);// TODO more pair devices

        if (modelList.isEmpty()) return itemList;

        HA_ItemModel newHA = new HA_ItemModel(modelList.get(0).getModelName()
                ,new Device(modelList.get(0).getLeftDeviceData())
                ,new Device(modelList.get(0).getRightDeviceData()));
        itemList.add(newHA);
        return itemList;
    }

    public ArrayList<HA_Model> getModels(Context context) {
        loadFromPrefs(context);
        return modelList;
    }

//    public void updateBattery(String address, int battery) {
//        for (HA_ItemModel model : deviceModelList) {
//            Device left = model.getLeftDevice();
//            Device right = model.getRightDevice();
//
//            if (left != null && left.getAddress().equals(address)) {
//                left.setBattery(battery);
//                notifyDeviceUpdated(left);
//                return;
//            }
//            if (right != null && right.getAddress().equals(address)) {
//                right.setBattery(battery);
//                notifyDeviceUpdated(right);
//                return;
//            }
//        }
//    }
//
//    public void updateConnection(String address, boolean isConnected) {
//        for (HA_ItemModel model : deviceModelList) {
//            Device left = model.getLeftDevice();
//            Device right = model.getRightDevice();
//
//            if (left != null && left.getAddress().equals(address)) {
//                left.setConnected(isConnected);
//                notifyDeviceUpdated(left);
//                return;
//            }
//            if (right != null && right.getAddress().equals(address)) {
//                right.setConnected(isConnected);
//                notifyDeviceUpdated(right);
//                return;
//            }
//        }
//    }

    // حذف دستگاه با index از لیست
    public void removeDeviceByIndex(Context context, int index) {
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
    }

    // macAddress is for a device that around the mobile and pairedMacAddress maybe not!
    private Device getNewDeviceFromMac(Context context, String macAddress)
    {
        Device newDevice = null;
        if (isCentralDevice(context, macAddress))
            newDevice = new Device(new DeviceData(macAddress, "", DeviceData.Side.CENTRAL_LEFT, ""));
        else
            newDevice = new Device(new DeviceData(macAddress, "", DeviceData.Side.PERIPHERAL_RIGHT, ""));
        return newDevice;
    }

    private Device getNewDeviceFromMac2(Context context, String macAddress, String pAddress )
    {
        Device newDevice = null;
            newDevice = new Device(new DeviceData(macAddress, pAddress, DeviceData.Side.PERIPHERAL_RIGHT, "3"));
        return newDevice;
    }
    private boolean isCentralDevice(Context context, String macAddress)
    {
        BluetoothAdapter bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
        BluetoothDevice bluetoothDevice = bluetoothAdapter.getRemoteDevice(macAddress);
        String name = bluetoothDevice.getName();
        return name.equals(context.getString(R.string.ha_central_name));
    }

    private Device findDeviceModelByMac_fromSaveList(String macAddress) {
        for (HA_Model model : modelList) {// TODO fix create device from deviceData if needed
            if (model.getLeftDeviceData().getAddress().equals(macAddress))
                return new Device(model.getLeftDeviceData());
            if (model.getRightDeviceData().getAddress().equals(macAddress))
                return new Device(model.getRightDeviceData());
        }
        return null;
    }

    // افزودن دستگاه به لیست
    private void addModel(Context context, HA_Model model) {
        loadFromPrefs(context);

        Log.d(TAG, "loaded");

        if (modelList == null)
            Log.d(TAG, "loaded and null ");

        // جلوگیری از افزودن دستگاه تکراری
        for (HA_Model _model : modelList)
            if (_model.equals(model)) return;

        Log.d(TAG, "checked");

        modelList.add(model);
        Log.d(TAG, "added inner");
        saveToPrefs(context);
        Log.d(TAG, "saved");
        Log.d(TAG, "isEmpty: " + getItems(context).isEmpty());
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

    public CompletableFuture<ConnectionStatus> connectToHearingAids(Context context) {
        loadFromPrefs(context);

        return CompletableFuture.supplyAsync(() -> {
            ConnectionStatus result;

            // بررسی دستگاه‌های ذخیره شده
//            ArrayList<String> savedMacs = getSavedMacs(context);
//            result = canConnect(context, savedMacs);
//            if (result != ConnectionStatus.NOT_CONNECTED) return result;

//            Log.d(TAG, "not in saved");

            // بررسی دستگاه‌های جفت شده بلوتوث
            ArrayList<String> boundedDevicesMac = getMacsOfBounded_BTDevices(context);
            Log.d(TAG, "boundedDevicesMac: " + boundedDevicesMac);
            result = canConnect(context, boundedDevicesMac);

            return result;
            /*if (result != ConnectionStatus.NOT_CONNECTED) return result;

            Log.d(TAG, "not in paired bt devices");

            // جستجو برای دستگاه‌های جدید
            try {
                ArrayList<String> foundMacs = getMacsOfDevicesScan(context).get(5, TimeUnit.SECONDS);
                Log.d(TAG, "scan bt devices");
                result = canConnect(context, foundMacs);
                return result;
            } catch (Exception e) {
                Log.e(TAG, "Error during device scan: " + e.getMessage());
//                return ConnectionStatus.NOT_CONNECTED;
                return ConnectionStatus.NOT_CONNECTED;
            }*/
        });
    }

    private ConnectionStatus canConnect(Context context, ArrayList<String> macAddresses) {
        Device device1 = null, device2 = null;
        AtomicBoolean deviceConnection = new AtomicBoolean(false);

        for (String mac : macAddresses)
        {
            Device device = null;//findDeviceModelByMac_fromSaveList(mac);
            try {
                // مرحله اول: اتصال ساده از طریق toConnect (اولیه)
                boolean isConnected = ConnectionManager.getInstance().toConnect(mac).get(35, TimeUnit.SECONDS);
                Log.v(TAG, "isConnected: " + isConnected + ", " + mac);
                if (!isConnected) continue;

                // اگر ذخیره نبود
                if (device == null)
                {
                    device1 = getNewDeviceFromMac(context, mac);
                    Log.v(TAG,"my device: " + device1 + ", side: " + device1.getDeviceData().getSide());
                            // مرحله دوم: اتصال واقعی با onConnected و onConnectionFailed
                    deviceConnection.set(waitForDeviceConnection(device1, context));
                    Log.v(TAG, "deviceConnection.get(): " + deviceConnection.get() + ", " + mac);
                    if (!deviceConnection.get()) continue; // اگر واقعی هم نشد، برو سراغ بعدی

                    String peerMac = device1.getDeviceData().getPeerAddress();
                    Log.d(TAG, ";D goes to connect peer :" + peerMac + ", empty: " + peerMac.isEmpty());
                    if (peerMac != null && !peerMac.isEmpty()) {
                        boolean isPeerConnected = ConnectionManager.getInstance().toConnect(peerMac).get(35, TimeUnit.SECONDS);
                        if (isPeerConnected)
                        {
                            device2 = getNewDeviceFromMac(context, peerMac);
                            deviceConnection.set(waitForDeviceConnection(device2, context));

                            Log.v(TAG, "main mac: " + mac + ", peer mac: " + peerMac);
                            HA_ItemModel newHA_Itemmodel = new HA_ItemModel("Q10", device1, device2);

                            itemList.add(newHA_Itemmodel);

                            HA_Model newHA_model = new HA_Model("0", "Q10", device1.getDeviceData(), device2.getDeviceData());

                            addModel(context, newHA_model);


                            Log.d(TAG, "holooooo");
                            if (!deviceConnection.get()) return ConnectionStatus.PARTIAL_SUCCESS;

//                            return ConnectionStatus.CONNECTED;
                            return ConnectionStatus.CONNECTED;
                        } else {
                            Log.v(TAG, "1-main mac: " + mac + ", peer mac: " + peerMac);
                            Log.v(TAG, device1 +", " + device2);
                            device2 = getNewDeviceFromMac2(context, peerMac, mac);
                            HA_ItemModel newHA_Itemmodel = new HA_ItemModel("Q10", device1, device2);
                            Log.d(TAG, "add action");
                            HA_Model newHA_model = new HA_Model("0", "Q10", device1.getDeviceData(), device2.getDeviceData());
                            itemList.add(newHA_Itemmodel);
                            addModel(context, newHA_model);
//                            return ConnectionStatus.PARTIAL_SUCCESS;
                            return ConnectionStatus.PARTIAL_SUCCESS;
                        }
                    } else {
                        device1.toDisconnectDevice();
                        ConnectionManager.getInstance().disconnect();
                        continue;//return ConnectionStatus.NOT_CONNECTED;
                    }
                } else {
                    // in saved data
                    // مرحله دوم: اتصال واقعی با onConnected و onConnectionFailed
                    deviceConnection.set(waitForDeviceConnection(device, context));
                    if (!deviceConnection.get()) continue; // اگر واقعی هم نشد، برو سراغ بعدی

                    String peerMac = device.getDeviceData().getPeerAddress();
                    if (peerMac != null && !peerMac.isEmpty()) {
                        boolean isPeerConnected = ConnectionManager.getInstance().toConnect(peerMac).get(15, TimeUnit.SECONDS);
                        if (isPeerConnected) {
                            device2 = null;//findDeviceModelByMac_fromSaveList(peerMac);
//                            if (device2 == null) return ConnectionStatus.PARTIAL_SUCCESS;
                            if (device2 == null) return ConnectionStatus.PARTIAL_SUCCESS;

                            deviceConnection.set(waitForDeviceConnection(device2, context));
//                            if (!deviceConnection.get()) return ConnectionStatus.PARTIAL_SUCCESS;
                            if (!deviceConnection.get()) return ConnectionStatus.PARTIAL_SUCCESS;

                            return ConnectionStatus.CONNECTED;
                        } else {
                            return ConnectionStatus.PARTIAL_SUCCESS;
                        }
                    } else {
                        return ConnectionStatus.PARTIAL_SUCCESS;
                    }
                }

            } catch (Exception e) {
                if (device1 != null) device1.toDisconnectDevice();
                if (device2 != null) device2.toDisconnectDevice();
                ConnectionManager.getInstance().disconnect();
                Log.e(TAG, "My Error connecting to device " + mac + ": " + e.getMessage());
                return ConnectionStatus.NOT_CONNECTED;
            }
        }

        return ConnectionStatus.NOT_CONNECTED;
    }


    private  boolean waitForDeviceConnection(Device device, Context context) throws ExecutionException, InterruptedException, TimeoutException {
        CompletableFuture<Boolean> future = new CompletableFuture<>();
        device.setConnectionListener(new ConnectionDeviceCallback() {
            @Override
            public void onSuccess() {
                new Handler(Looper.getMainLooper()).post(() ->
                        Toast.makeText(context, "msg: ok", Toast.LENGTH_LONG).show()
                );
                future.complete(true);
            }

            @Override
            public void onFailure(String errorMessage) {
                new Handler(Looper.getMainLooper()).post(() ->
                        Toast.makeText(context, "msg: " + errorMessage, Toast.LENGTH_LONG).show()
                );
                future.complete(false);
            }
        });

        Log.v(TAG, "real ok");
//        device.toConnectDevice(); // شروع اتصال واقعی
        return future.get(61, TimeUnit.SECONDS);
    }

    public void changeMemories(int value)
    {
        ConnectionManager.getInstance().setMemories(value);
    }
    public void changeVolumes(int value)
    {
        ConnectionManager.getInstance().setVolumes(value);
    }

    public void getBatteryUUID(BleDevice bleDevice)
    {
        UUID Battery_Service_UUID = UUID.fromString("0000180F-0000-1000-8000-00805f9b34fb");
        UUID Battery_Level_UUID = UUID.fromString("00002a19-0000-1000-8000-00805f9b34fb");

        BleManager.getInstance().read(
                bleDevice,
                Battery_Service_UUID.toString(),
                Battery_Level_UUID.toString(),
                new BleReadCallback() {
                    @Override
                    public void onReadSuccess(byte[] data) {
                        Log.v(TAG, "data => " + (int)data[0]);
                    }

                    @Override
                    public void onReadFailure(BleException exception) {
                        Log.v(TAG, "cant read data");
                    }
                });
    }

    public void changeEQ(Context context)
    {
//        ArrayList<HA_ItemModel> list = getDevices(context);
//        //! TODO for each device is ready not first
//        if (Boolean.TRUE.equals(list.get(0).getLeftDevice().getConnectionStatus().getValue()))
//        {
//            list.get(0).getLeftDevice().getClass();
//        }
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

                ConnectionStatus result = canConnect(context, macs);
                future.complete(result);
            }
        });

        return future;
    }

//    public void registerDeviceUpdateListener(Runnable listener) {
//        this.deviceUpdateListener = listener;
//    }
//
//    public void unregisterDeviceUpdateListener() {
//        this.deviceUpdateListener = null;
//    }
//
//    public void notifyDeviceUpdate() {
//        if (deviceUpdateListener != null) {
//            deviceUpdateListener.run();
//        }
//    }

    public enum ConnectionStatus {
        CONNECTED,      // اتصال موفق (true)
        NOT_CONNECTED,  // عدم امکان اتصال (false)
        PARTIAL_SUCCESS,// فقط به یکی از دو دستگاه متصل شده (نیمهtrue)
        PARTIAL_FAILURE // متصل به یکی اما در m_devices ذخیره نشده (نیمهfalse)
    }
}

