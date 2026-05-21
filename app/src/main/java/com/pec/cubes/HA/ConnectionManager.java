package com.pec.cubes.HA;

import android.Manifest;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;

import com.clj.fastble.BleManager;
import com.clj.fastble.callback.BleGattCallback;
import com.clj.fastble.callback.BleReadCallback;
import com.clj.fastble.callback.BleWriteCallback;
import com.clj.fastble.data.BleDevice;
import com.clj.fastble.exception.BleException;
import com.pec.cubes.R;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class ConnectionManager {
    private static final String TAG = "ConnectionManager";
    private static volatile ConnectionManager instance;

    private static final String SERVICE_UUID = "4F85A001-8262-11E5-84A0-0002A5D5C51B"; // UUID سرویس خود را اینجا وارد کنید
    private static final String VOLUME_CHARACTERISTIC_UUID = "4F85A002-8262-11E5-84A0-0002A5D5C51B"; // UUID خصوصیت کنترل صدا
    private static final String MEMORY_CHARACTERISTIC_UUID = "4F85A003-8262-11E5-84A0-0002A5D5C51B"; // UUID خصوصیت مموری

    private FragmentActivity activity;
    private BluetoothAdapter bluetoothAdapter;
    private PermissionCallback permissionCallback;
    private Runnable onPermissionGrantedCallback;
    private ActivityResultLauncher<String[]> permissionLauncher;
    private OnBluetoothGpsReadyListener bluetoothGpsReadyListener;

    private boolean receiversRegistered = false;

    private boolean lastGpsState = false; // وضعیت قبلی GPS
    // برای جلوگیری از فراخوانی های مکرر
    private long lastGpsStatusChangeTime = 0;
    private static final long GPS_STATUS_THROTTLE_MS = 10; // حداقل یک ثانیه بین هر اعلان

    private ConnectionState currentState = ConnectionState.CONNECTED;

    private static BleDevice btDeviceLeft, btDeviceRight;


    public boolean getDevicesConnection()
    {
        return btDeviceLeft != null || btDeviceRight != null;
    }
    // Singleton pattern implementation
    private ConnectionManager() {
        // Private constructor to prevent instantiation
    }

    /*public static synchronized ConnectionManager getInstance() {
        if (instance == null) {
            instance = new ConnectionManager();
        }
        return instance;
    }*/
    public static synchronized ConnectionManager getInstance() {
        if (instance == null) {
            synchronized (ConnectionManager.class) {
                if (instance == null) {
                    instance = new ConnectionManager();
                }
            }
        }
        return instance;
    }

    // در کلاس ConnectionManager
    public View setupWithFragmentView(Fragment fragment, LayoutInflater inflater, ViewGroup container,
                                      Bundle savedInstanceState, int layoutResId,
                                      OnBluetoothGpsReadyListener listener) {

        // مقداردهی ConnectionManager
        initialize(fragment.requireActivity());
        setBluetoothGpsReadyListener(listener);

        // ایجاد view فرگمنت
        return inflater.inflate(layoutResId, container, false);
    }

    // Initialize method instead of constructor
    public void initialize(FragmentActivity activity) {
        this.activity = activity;
        BleManager.getInstance().init(activity.getApplication());

        // Initialize BluetoothAdapter
        BluetoothManager bluetoothManager = (BluetoothManager) activity.getSystemService(Context.BLUETOOTH_SERVICE);
        if (bluetoothManager != null) {
            bluetoothAdapter = bluetoothManager.getAdapter();
        }

        btDeviceLeft = null;
        btDeviceRight = null;

        // Initialize permission launcher
        setupPermissionLauncher();

        // ثبت BroadcastReceiver
        registerReceivers();
    }


    // Setup permission launcher
    private void setupPermissionLauncher() {
        permissionLauncher = activity.registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(),
                this::handlePermissionsResult
        );
    }

    // Set permission callback
    public void setPermissionCallback(PermissionCallback callback) {
        this.permissionCallback = callback;
    }

    // Set listener for Bluetooth and GPS ready status
    public void setBluetoothGpsReadyListener(OnBluetoothGpsReadyListener listener) {
        this.bluetoothGpsReadyListener = listener;
    }

    // Handle permissions result
    public void handlePermissionsResult(Map<String, Boolean> result) {
        boolean allGranted = true;
        for (Boolean granted : result.values()) {
            if (!granted) {
                allGranted = false;
                break;
            }
        }

        if (allGranted) {
            Toast.makeText(activity, "All permissions were granted!", Toast.LENGTH_SHORT).show();
            if (permissionCallback != null) {
                permissionCallback.onPermissionGranted();
            }
            if (onPermissionGrantedCallback != null) {
                onPermissionGrantedCallback.run();
            }
        } else {
            Toast.makeText(activity, "Some permissions have not been granted! Please enable permissions.", Toast.LENGTH_LONG).show();
            if (permissionCallback != null) {
                permissionCallback.onPermissionDenied();
            }
        }
    }

    // Connect to device by MAC address
    public CompletableFuture<Boolean> toConnect(String macAddress) {
        CompletableFuture<Boolean> future = new CompletableFuture<>();

        BleManager.getInstance().connect(macAddress, new BleGattCallback() {
            @Override
            public void onStartConnect() {
                Log.d(TAG, "🔄 تلاش برای اتصال...");
            }

            @Override
            public void onConnectFail(BleDevice bleDevice, BleException exception) {
                Log.d(TAG, "❌ اتصال ناموفق!");
                future.complete(false);
            }

            @Override
            public void onConnectSuccess(BleDevice bleDevice, BluetoothGatt gatt, int status) {
                Log.d(TAG, "✅ اتصال موفقیت‌آمیز بود!");

                if (bleDevice.getName().equals(activity.getString(R.string.ha_central_name)))
                {
                    btDeviceLeft = null;
                    btDeviceLeft = bleDevice;
                }
                else if (bleDevice.getName().equals(activity.getString(R.string.ha_peripheral_name)))
                {
                    btDeviceRight = null;
                    btDeviceRight = bleDevice;
                }

                Log.d(TAG, btDeviceLeft + ", " + btDeviceRight);

                BluetoothDevice rawDevice = bleDevice.getDevice();
                int bondState = rawDevice.getBondState();
                if (bondState == BluetoothDevice.BOND_BONDED) {
                    Log.d(TAG, "onConnectSuccess: already BOND_BONDED " + rawDevice.getAddress());
                    future.complete(true);
                    return;
                }
                // BOND_NONE or BOND_BONDING: wait until the OS finishes
                // bonding before reporting success, so Android can cache the
                // encrypted GATT service catalog for fast future reconnects.
                // Previously we fired createBond() and immediately
                // future.complete(true), which is why one aid often ended up
                // bonded only by accident and the peer requested fresh GATT
                // discovery (~7 s) on every cold start.
                waitForBondThenComplete(rawDevice, future, bondState);
            }

            @Override
            public void onDisConnected(boolean isActiveDisConnected, BleDevice bleDevice, BluetoothGatt gatt, int status) {

                Log.d(TAG, "🔌 اتصال قطع شد!");

                if (btDeviceLeft == bleDevice)
                    btDeviceLeft = null;
                else if (btDeviceRight == bleDevice)
                    btDeviceRight = null;

                future.complete(false);
            }
        });

        return future;
    }

    /**
     * Block (asynchronously) on the OS bond completing before completing
     * the connect future. Triggers createBond() if state is BOND_NONE, then
     * registers a one-shot ACTION_BOND_STATE_CHANGED receiver filtered on
     * this MAC and waits for BOND_BONDED (success) or BOND_NONE-after-
     * BONDING (failure, GATT still usable). Always completes the future
     * after a hard timeout so a stuck bond can't deadlock the pair flow.
     */
    private void waitForBondThenComplete(BluetoothDevice device,
                                         CompletableFuture<Boolean> future,
                                         int initialState) {
        final String macTarget = device.getAddress();
        final IntentFilter filter = new IntentFilter(BluetoothDevice.ACTION_BOND_STATE_CHANGED);
        final BroadcastReceiver[] holder = new BroadcastReceiver[1];
        final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());

        final Runnable timeout = () -> {
            if (future.isDone()) return;
            try { activity.unregisterReceiver(holder[0]); } catch (Exception ignored) {}
            int state = device.getBondState();
            Log.w(TAG, "bond timeout for " + macTarget + " state=" + state + "; completing anyway");
            future.complete(true); // GATT is up; bond may still land later
        };

        holder[0] = new BroadcastReceiver() {
            @Override
            public void onReceive(Context ctx, Intent intent) {
                BluetoothDevice d = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                if (d == null || !macTarget.equalsIgnoreCase(d.getAddress())) return;
                int state = d.getBondState();
                if (state == BluetoothDevice.BOND_BONDED) {
                    Log.i(TAG, "bond completed " + macTarget);
                    handler.removeCallbacks(timeout);
                    try { activity.unregisterReceiver(this); } catch (Exception ignored) {}
                    if (!future.isDone()) future.complete(true);
                } else if (state == BluetoothDevice.BOND_NONE) {
                    // Final state BOND_NONE means the bond was rejected or
                    // cancelled. GATT is still up so the user can control
                    // this session; we just won't have a cached catalog for
                    // the next one. Don't fail the future.
                    Log.w(TAG, "bond rejected/cancelled for " + macTarget);
                    handler.removeCallbacks(timeout);
                    try { activity.unregisterReceiver(this); } catch (Exception ignored) {}
                    if (!future.isDone()) future.complete(true);
                }
                // BOND_BONDING: keep waiting.
            }
        };
        activity.registerReceiver(holder[0], filter);

        if (initialState == BluetoothDevice.BOND_NONE) {
            Log.d(TAG, "createBond() " + macTarget);
            device.createBond();
        }
        handler.postDelayed(timeout, 20_000L);
    }

    // Disconnect all devices
    public void disconnect() {
        btDeviceLeft = btDeviceRight = null;
        BleManager.getInstance().disconnectAllDevice();
    }

    // Check if all required permissions are granted
    private boolean hasAllPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) { // Android 13+
            return ContextCompat.checkSelfPermission(activity, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED &&
                    ContextCompat.checkSelfPermission(activity, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED;// &&
//                    ContextCompat.checkSelfPermission(activity, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED &&
//                    ContextCompat.checkSelfPermission(activity, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) { // Android 12
            return ContextCompat.checkSelfPermission(activity, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED &&
                    ContextCompat.checkSelfPermission(activity, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED;// &&
//                    ContextCompat.checkSelfPermission(activity, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        } else { // Below Android 12
            return true;//ContextCompat.checkSelfPermission(activity, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        }
    }

    // Request permissions and run callback when granted
    private void requestPermissionsAndRun(Runnable onGranted) {
        this.onPermissionGrantedCallback = onGranted;

        if (hasAllPermissions()) {
            onPermissionGrantedCallback.run();
        } else {
            List<String> permissions = new ArrayList<>();

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                permissions.add(Manifest.permission.BLUETOOTH_SCAN);
                permissions.add(Manifest.permission.BLUETOOTH_CONNECT);
//                permissions.add(Manifest.permission.ACCESS_FINE_LOCATION);
//                permissions.add(Manifest.permission.POST_NOTIFICATIONS);
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                permissions.add(Manifest.permission.BLUETOOTH_SCAN);
                permissions.add(Manifest.permission.BLUETOOTH_CONNECT);
//                permissions.add(Manifest.permission.ACCESS_FINE_LOCATION);
            } /*else {
                permissions.add(Manifest.permission.ACCESS_FINE_LOCATION);
            }*/

            permissionLauncher.launch(permissions.toArray(new String[0]));
        }
    }

    // Show permission dialog
    private void showPermissionDialog() {
        new AlertDialog.Builder(activity, R.style.DarkDialogTheme)
                .setTitle("Need for access")
                .setMessage("To use this CUBE app, please enable the required permissions!")
                .setPositiveButton("Check", (dialog, which) -> {
                    dialog.dismiss();
                    requestPermissionsAndRun(() -> {
                        // Check Bluetooth and GPS state after permissions granted
                        checkBluetoothAndGPSState();
                    });
                })
                .setCancelable(false)
                .show();
    }

    // Open app settings
    private void openAppSettings() {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        Uri uri = Uri.fromParts("package", activity.getPackageName(), null);
        intent.setData(uri);
        activity.startActivity(intent);
    }

    // Check Bluetooth state
    private void checkBluetoothState() {
        if (bluetoothAdapter == null) {
            Toast.makeText(activity, "The device does not support Bluetooth.", Toast.LENGTH_LONG).show();
            return;
        }

        if (!bluetoothAdapter.isEnabled()) {
            Intent enableBTIntent = new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (ContextCompat.checkSelfPermission(activity, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED) {
                    activity.startActivity(enableBTIntent);
                }
            } else {
                activity.startActivity(enableBTIntent);
            }
        }
    }

    // Check GPS state
    private void checkGPSState() {
        Intent locationIntent = new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS);
        activity.startActivity(locationIntent);
    }

    // Show retry Bluetooth dialog
    private void showRetryBTDialog() {
        new AlertDialog.Builder(activity, R.style.DarkDialogTheme)
                .setTitle("Enabling Bluetooth")
                .setMessage("Bluetooth must be enabled to use app CUBE. Would you like to try again?")
                .setPositiveButton("Yes", (dialog, which) -> checkBluetoothState())
                .setCancelable(false)
                .show();
    }

    // Show retry GPS dialog
    private void showRetryGPSDialog() {
        new AlertDialog.Builder(activity, R.style.DarkDialogTheme)
                .setTitle("Enabling GPS")
                .setMessage("GPS must be enabled to use app CUBE. Would you like to try again?")
                .setPositiveButton("Yes", (dialog, which) -> checkGPSState())
                .setCancelable(false)
                .show();
    }

    /**
     * Method to check permissions, Bluetooth and GPS in onResume
     * This should be called from Activity/Fragment's onResume method
     */
    public boolean check_Permissions_BluetoothAndGPS() {
        boolean allGranted = hasAllPermissions();

        if (allGranted) {
           return checkBluetoothAndGPSState();
        } else {
            showPermissionDialog();
        }
        return false;
    }

    // Check Bluetooth and GPS state
    public boolean checkBluetoothAndGPSState() {
//        LocationManager locationManager = (LocationManager) activity.getSystemService(Context.LOCATION_SERVICE);
        boolean isBluetoothEnabled = bluetoothAdapter != null && bluetoothAdapter.isEnabled();
        boolean isGpsEnabled = true;//locationManager != null && locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER);

        if (isGpsEnabled && isBluetoothEnabled) {
            // Both Bluetooth and GPS are enabled
            if (bluetoothGpsReadyListener != null) {
                bluetoothGpsReadyListener.onBluetoothGpsReady();
            }
            return true;
        } else if (!isGpsEnabled && !isBluetoothEnabled) {
            // Both Bluetooth and GPS are disabled
            showRetryGPSDialog();
        } else if (!isGpsEnabled) {
            // Only GPS is disabled
            showRetryGPSDialog();
        } else {
            // Only Bluetooth is disabled
            showRetryBTDialog();
        }
        return false;
    }

    // Interface for Permission Callback
    public interface PermissionCallback {
        void onPermissionGranted();
        void onPermissionDenied();
    }

    // Interface for Bluetooth and GPS ready status
    public interface OnBluetoothGpsReadyListener {
        void onBluetoothGpsReady();
        void onBluetoothOrGpsDisconnected();
    }

    public void clearBluetoothGpsReadyListener() {
        this.bluetoothGpsReadyListener = null;
    }

    private final BroadcastReceiver bluetoothStateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            final String action = intent.getAction();

            if (action.equals(BluetoothAdapter.ACTION_STATE_CHANGED)) {
                final int state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR);

                switch (state) {
                    case BluetoothAdapter.STATE_OFF:
                        Log.d(TAG, "بلوتوث خاموش شد!");
                        // قطع تمام اتصالات
                        disconnect();
                        // اطلاع رسانی به شنونده‌ها
                        evaluateConnectionState();
                        break;
                    case BluetoothAdapter.STATE_TURNING_OFF:
                        Log.d(TAG, "بلوتوث در حال خاموش شدن است...");
                        break;
                    case BluetoothAdapter.STATE_ON:
                        Log.d(TAG, "بلوتوث روشن شد!");
                        // بررسی مجدد وضعیت GPS
                        checkBluetoothAndGPSState();
                        break;
                    case BluetoothAdapter.STATE_TURNING_ON:
                        Log.d(TAG, "بلوتوث در حال روشن شدن است...");
                        break;
                }
            }

            // چک کردن تغییرات وضعیت GPS نیز اضافه شود
            /*if (action.equals(LocationManager.PROVIDERS_CHANGED_ACTION)) {
                LocationManager locationManager = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
                boolean isGpsEnabled = locationManager != null && locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER);

                if (!isGpsEnabled) {
                    Log.d(TAG, "GPS خاموش شد!");
                    evaluateConnectionState();
                } else {
                    Log.d(TAG, "GPS روشن شد!");
                    checkBluetoothAndGPSState();
                }
            }*/
        }
    };

    // اضافه کردن متد ثبت و حذف BroadcastReceiver
    /*public void registerReceivers() {
        IntentFilter filter = new IntentFilter();
        filter.addAction(BluetoothAdapter.ACTION_STATE_CHANGED);
        filter.addAction(LocationManager.PROVIDERS_CHANGED_ACTION);
        activity.registerReceiver(bluetoothStateReceiver, filter);
    }

    public void unregisterReceivers() {
        try {
            activity.unregisterReceiver(bluetoothStateReceiver);
        } catch (IllegalArgumentException e) {
            // در صورتی که قبلاً لغو ثبت شده باشد
            Log.e(TAG, "Error unregistering receiver", e);
        }
    }*/

    public void registerReceivers() {
        if (!receiversRegistered) {
            IntentFilter filter = new IntentFilter();
            filter.addAction(BluetoothAdapter.ACTION_STATE_CHANGED);
//            filter.addAction(LocationManager.PROVIDERS_CHANGED_ACTION);
            activity.registerReceiver(bluetoothStateReceiver, filter);
            receiversRegistered = true;
        }
    }

    public void unregisterReceivers() {
        if (receiversRegistered) {
            try {
                activity.unregisterReceiver(bluetoothStateReceiver);
                receiversRegistered = false;
            } catch (IllegalArgumentException e) {
                Log.e(TAG, "Error unregistering receiver", e);
            }
        }
    }


    enum ConnectionState {
        CONNECTED,
        DISCONNECTED_GPS,
        DISCONNECTED_BLUETOOTH,
        DISCONNECTED_BOTH
    }

    private void evaluateConnectionState() {
        LocationManager locationManager = (LocationManager) activity.getSystemService(Context.LOCATION_SERVICE);
        boolean isBt = bluetoothAdapter != null && bluetoothAdapter.isEnabled();
        boolean isGps = true;//locationManager != null && locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER);


        ConnectionState newState;

        if (isGps && isBt) {
            newState = ConnectionState.CONNECTED;
        } else if (!isGps && isBt) {
            newState = ConnectionState.DISCONNECTED_GPS;
        } else if (isGps && !isBt) {
            newState = ConnectionState.DISCONNECTED_BLUETOOTH;
        } else {
            newState = ConnectionState.DISCONNECTED_BOTH;
        }

        // فقط اگر وضعیت تغییر کرده
        if (newState != currentState) {
            currentState = newState;

            if (newState != ConnectionState.CONNECTED && bluetoothGpsReadyListener != null) {
                bluetoothGpsReadyListener.onBluetoothOrGpsDisconnected();
            }
        }
    }
    /*
    public void setVolumes(int value)
    {
//        value = getSdkValue(value);
        Log.v(TAG, " bluetooth devices: " + btDeviceLeft + ", " + btDeviceRight);
        if (btDeviceLeft != null)
            setVolume(btDeviceLeft, value);
        if (btDeviceRight != null)
            setVolume(btDeviceRight, value);
    }
    public void setVolumeLeft(int value)
    {
        if (btDeviceLeft != null)
            setVolume(btDeviceLeft, value);
    }
    public void setVolumeRight(int value)
    {
        if (btDeviceRight != null)
            setVolume(btDeviceRight, value);
    }


    public CompletableFuture<Integer> getVolumeLeft()
    {
        if (btDeviceLeft == null) {
            CompletableFuture<Integer> failed = new CompletableFuture<>();
            failed.completeExceptionally(
                    new IllegalStateException("Left BT device is not available")
            );
            return failed;
        }
        return getVolumeAsync(btDeviceLeft);
    }
    public CompletableFuture<Integer> getVolumeRight()
    {
        if (btDeviceRight == null) {
            return CompletableFuture.failedFuture(
                    new IllegalStateException("Right BT device is not available")
            );
        }
        return getVolumeAsync(btDeviceRight);
    }

    public void setMemories(int value)
    {
        if (btDeviceLeft != null)
            setMemory(btDeviceLeft, value);
        if (btDeviceRight != null)
            setMemory(btDeviceRight, value);
    }

    public CompletableFuture<Integer> getMemoryAsync()
    {
        if (btDeviceLeft == null) {
            if (btDeviceRight == null) {
                return CompletableFuture.failedFuture(
                        new IllegalStateException("Both BT device is not available")
                );
            }
            return readMemoryAsync(btDeviceRight);
        }
        return readMemoryAsync(btDeviceLeft);
    }



    private void setVolume(BleDevice bleDevice, int value) {
        value *= 10;
        Log.v(TAG, "setting value: " + value);

        byte[] data = new byte[]{(byte) value};
        BleManager.getInstance().write(
                bleDevice,
                SERVICE_UUID,
                VOLUME_CHARACTERISTIC_UUID,
                data,
                new BleWriteCallback() {
                    @Override
                    public void onWriteSuccess(int current, int total, byte[] justWrite) {
//                        Toast.makeText(requireActivity(), "مقدار صدا با موفقیت تنظیم شد", Toast.LENGTH_SHORT).show();
                        Log.v(TAG, "onWriteSuccess setVolume " + current + ", " + total + ", " + justWrite);
                    }

                    @Override
                    public void onWriteFailure(BleException exception) {
//                        Toast.makeText(requireActivity(), "خطا در تنظیم صدا: " + exception.getDescription(), Toast.LENGTH_SHORT).show();
                        Log.v(TAG, "onWriteFailure setVolume");
                    }
                }
        );
    }*/

    public CompletableFuture<Integer> getVolumeAsync(BleDevice device) {
        CompletableFuture<Integer> fut = new CompletableFuture<>();

        BleManager.getInstance().read(
                device,
                SERVICE_UUID,
                VOLUME_CHARACTERISTIC_UUID,
                new BleReadCallback() {
                    @Override public void onReadSuccess(byte[] data) {
                        try {
                            StringBuilder hexString = new StringBuilder();
                            for (byte b : data) {
                                hexString.append(String.format("%02X ", b));
                            }
//                        Log.d(TAG, "Volume Hex: " + hexString.toString());

                            String hex = hexString.toString();                  // مثلا "06 \n"
                            hex = hex.trim()
                                    .replace(" ", "")
                                    .replace("\n", "")
                                    .replace("\r", "")
                                    .replace("\t", "");
                            if (hex.startsWith("0x") || hex.startsWith("0X")) {
                                hex = hex.substring(2);
                            }
                            int value = Integer.parseInt(hex, 16);

                            Log.d(TAG, " final Volume Value: " + value);

                            fut.complete(value/10);
                        } catch (Throwable t) {
                            fut.completeExceptionally(t);
                        }
                    }
                    @Override public void onReadFailure(BleException e) {
                        Log.v(TAG, "onWriteFailure setVolume" + e);
//                        fut.completeExceptionally(e.);
                        fut.completeExceptionally(
                                new IllegalStateException("BT device is not available")
                        );
                    }
                }
        );
        return fut;
    }


    private void setMemory(BleDevice bleDevice, int value) {
        byte[] data = new byte[]{(byte) value};
        BleManager.getInstance().write(
                bleDevice,
                SERVICE_UUID,
                MEMORY_CHARACTERISTIC_UUID,
                data,
                new BleWriteCallback() {
                    @Override
                    public void onWriteSuccess(int current, int total, byte[] justWrite) {
//                        Toast.makeText(requireActivity(), "مقدار مموری با موفقیت تنظیم شد", Toast.LENGTH_SHORT).show();
                        Log.v(TAG, "onWriteSuccess setMemory");
                    }

                    @Override
                    public void onWriteFailure(BleException exception) {
//                        Toast.makeText(requireActivity(), "خطا در تنظیم مموری: " + exception.getDescription(), Toast.LENGTH_SHORT).show();
                        Log.v(TAG, "onWriteFailure setMemory");
                    }
                }
        );
    }

    private CompletableFuture<Integer> readMemoryAsync(BleDevice bleDevice) {

        CompletableFuture<Integer> fut = new CompletableFuture<>();
        BleManager.getInstance().read(
                bleDevice,
                SERVICE_UUID,
                MEMORY_CHARACTERISTIC_UUID,
                new BleReadCallback() {
                    @Override public void onReadSuccess(byte[] data) {
                        try {
                            StringBuilder hexString = new StringBuilder();
                            for (byte b : data) {
                                hexString.append(String.format("%02X ", b));
                            }
//                        Log.d(TAG, "Volume Hex: " + hexString.toString());

                            String hex = hexString.toString();                  // مثلا "06 \n"
                            hex = hex.trim()
                                    .replace(" ", "")
                                    .replace("\n", "")
                                    .replace("\r", "")
                                    .replace("\t", "");
                            if (hex.startsWith("0x") || hex.startsWith("0X")) {
                                hex = hex.substring(2);
                            }
                            int value = Integer.parseInt(hex, 16);

                            Log.d(TAG, " final Memory Value: " + value);

                            fut.complete(value);
                        } catch (Throwable t) {
                            fut.completeExceptionally(t);
                        }
                    }
                    @Override public void onReadFailure(BleException e) {
                        Log.v(TAG, "onWriteFailure Memory" + e);
//                        fut.completeExceptionally(e.);
                        fut.completeExceptionally(
                                new IllegalStateException("BT device is not available")
                        );
                    }
                }
        );
        return fut;
    }

    private static final int[] sdkValues = {
            -96,    // 0
            -68,   // 1
            -52,   // 2
            -40,    // 3
            -31,   // 4
            -24,   // 5
            -18,    // 6
            -12,   // 7
            -8,    // 8
            -3,    // 9
            0       // 10
    };

    // متدی برای دریافت مقدار SDK متناظر
    public static int getSdkValue(int volume) {
        if (volume < 0 || volume > 10) {
            throw new IllegalArgumentException("Volume must be between 0 and 10");
        }
        return sdkValues[volume];
    }

}