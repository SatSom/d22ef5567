package com.pec.cubes.HA;


import android.annotation.SuppressLint;
import android.bluetooth.BluetoothDevice;
import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.clj.fastble.BleManager;
import com.clj.fastble.callback.BleReadCallback;
import com.clj.fastble.callback.BleScanCallback;
import com.clj.fastble.data.BleDevice;
import com.clj.fastble.exception.BleException;
import com.clj.fastble.scan.BleScanRuleConfig;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.pec.cubes.Interfaces.PairMacDeviceCallBack;
import com.pec.cubes.R;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@SuppressLint("MissingPermission")
public class DeviceManager {

    private final String TAG = DeviceManager.class.getName();
    private static final String PREF_NAME = "DevicePreferences";
    private static final String KEY_DEVICES = "m_devices";

    private static DeviceManager instance;
    private Gson gson;
    private ArrayList<Device> m_devices;

    // سازنده خصوصی برای جلوگیری از نمونه‌سازی مستقیم
    private DeviceManager() {
        gson = new Gson();
        m_devices = new ArrayList<>();
    }

    // متد برای دسترسی به نمونه Singleton
    public static synchronized DeviceManager getInstance() {
        if (instance == null) {
            instance = new DeviceManager();
        }
        return instance;
    }

    // دریافت لیست دستگاه‌ها از SharedPreferences
    private void loadDevices(Context context) {
        if (m_devices.isEmpty()) { // فقط یک بار لیست بارگذاری می‌شود
            SharedPreferences sharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
            String json = sharedPreferences.getString(KEY_DEVICES, null);
            if (json != null) {
                Type type = new TypeToken<ArrayList<Device>>() {}.getType();
                m_devices = gson.fromJson(json, type);
            }
        }
    }

    // ذخیره لیست دستگاه‌ها در SharedPreferences
    private void saveDevices(Context context) {
        SharedPreferences sharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        String json = gson.toJson(m_devices);
        editor.putString(KEY_DEVICES, json);
        editor.apply();
    }

    // افزودن دستگاه به لیست
    public void addDevice(Context context, Device device) {
        loadDevices(context); // بارگذاری لیست در صورت نیاز
        m_devices.add(device);
        saveDevices(context); // ذخیره لیست به‌روزرسانی‌شده
    }

    public ArrayList<Device> getDevices(Context context) {
        loadDevices(context);
        return m_devices;
    }

    // حذف دستگاه با index از لیست
    public void removeDeviceByIndex(Context context, int index) {
        loadDevices(context); // بارگذاری لیست در صورت نیاز
        if (index >= 0 && index < m_devices.size()) {
            m_devices.remove(index);
            saveDevices(context); // ذخیره لیست به‌روزرسانی‌شده
        } else {
            throw new IndexOutOfBoundsException("Invalid index: " + index);
        }
    }

    // پاک کردن لیست دستگاه‌ها
    public void clearDevices(Context context) {
        loadDevices(context); // بارگذاری لیست در صورت نیاز
        m_devices.clear();
        saveDevices(context); // ذخیره لیست خالی
    }

    public CompletableFuture<String> getPairMacAddress(String mainMac) {
        return CompletableFuture.supplyAsync(() -> {


            return "";
        });
    }

    private Device findDeviceByMac(String macAddress) {
        for (Device device : m_devices) {
            if (device.getMacAddress().equals(macAddress)) return device;
        }
        return null;
    }

    public void addDevice(Context context, String macAddress, Device.Side side, String pairedMacAddress, Device.Side pairedSide) {
        loadDevices(context);

        // جلوگیری از افزودن دستگاه تکراری
        for (Device device : m_devices) {
            if (device.getMacAddress().equals(macAddress)) return;
        }

        Device newDevice = new Device(macAddress, side, pairedMacAddress, pairedSide);
        m_devices.add(newDevice);
        saveDevices(context);
    }

    private ArrayList<String> getSavedMacs(Context context)
    {
        ArrayList<String> macs = new ArrayList<>();
        for (Device d : m_devices)
            macs.add(d.getMacAddress());
        return macs;
    }
    private ArrayList<String> getMacsOfPairedBluetoothDevices(Context context) {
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


    public ConnectionStatus connectToHearingAids(Context context) {
        loadDevices(context);
        ConnectionManager btManager = ConnectionManager.getInstance();

        ConnectionStatus status = ConnectionStatus.NOT_CONNECTED;

        ArrayList<String> savedMacs = getSavedMacs(context);
        status = canConnect(context, savedMacs);
        if (status != ConnectionStatus.NOT_CONNECTED) return status;

        ArrayList<String> pairedDevicesMac = getMacsOfPairedBluetoothDevices(context);
        status = canConnect(context, pairedDevicesMac);
        if (status != ConnectionStatus.NOT_CONNECTED) return status;

        ArrayList<String> foundMacs = getMacsOfDevicesScan(context).join();
        status = canConnect(context, foundMacs);
        return status;
    }

    private ConnectionStatus canConnect(Context context, ArrayList<String> macAddresses) {
        for (String mac : macAddresses) {
            Device device = findDeviceByMac(mac);
            if (device == null) continue;

            boolean isConnected = ConnectionManager.getInstance().toConnect(mac).join();
            if (!isConnected) continue;

            if (m_devices.isEmpty()) {
                String pairedMac = getPairMacAddress(mac).join();
                if (pairedMac != null && ConnectionManager.getInstance().toConnect(pairedMac).join()) {
                    Device newDevice = new Device(mac, Device.Side.CENTRAL_LEFT, pairedMac, Device.Side.PERIPHERAL_RIGHT);
                    addDevice(context, newDevice);
                    return ConnectionStatus.CONNECTED;
                } else {
//                    ConnectionManager.getInstance().disconnect();
//                    return ConnectionStatus.PARTIAL_FAILURE;
                    return ConnectionStatus.PARTIAL_SUCCESS;
                }
            } else {
                String pairedMac = device.getPairedMacAddress();
                if (ConnectionManager.getInstance().toConnect(pairedMac).join()) {
                    return ConnectionStatus.CONNECTED;
                } else {
                    return ConnectionStatus.PARTIAL_SUCCESS;
                }
            }
        }

        return ConnectionStatus.NOT_CONNECTED;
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

    public void newScan(Context context)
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

                canConnect(context, macs);
            }
        });
    }

    public enum ConnectionStatus {
        CONNECTED,      // اتصال موفق (true)
        NOT_CONNECTED,  // عدم امکان اتصال (false)
        PARTIAL_SUCCESS,// فقط به یکی از دو دستگاه متصل شده (نیمهtrue)
        PARTIAL_FAILURE // متصل به یکی اما در m_devices ذخیره نشده (نیمهfalse)
    }
}

